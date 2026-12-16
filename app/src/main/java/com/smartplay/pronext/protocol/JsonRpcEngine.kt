package com.smartplay.pronext.protocol

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class RpcNotification(
    val method: String,
    val params: JsonObject
)

data class WireLogEntry(
    val timestampMs: Long,
    val direction: String, // "TX", "RX", "SYS"
    val summary: String,
    val rawJson: String = ""
)

class JsonRpcEngine(
    private val sendRawFrame: suspend (ByteArray) -> Boolean
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val nextId = AtomicInteger(1)
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<JsonObject>>()

    private val _notifications = MutableSharedFlow<RpcNotification>(extraBufferCapacity = 128)
    val notifications: SharedFlow<RpcNotification> = _notifications.asSharedFlow()

    private val _logs = MutableSharedFlow<WireLogEntry>(extraBufferCapacity = 256)
    val logs: SharedFlow<WireLogEntry> = _logs.asSharedFlow()

    fun emitSystemLog(summary: String, detail: String = "") {
        _logs.tryEmit(WireLogEntry(System.currentTimeMillis(), "SYS", summary, detail))
    }

    suspend fun request(
        method: String,
        params: JsonObject? = null,
        timeoutMs: Long = 2500L
    ): JsonObject? {
        val id = nextId.getAndIncrement()
        val payloadObj = buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", id)
            put("method", method)
            if (params != null) {
                put("params", params)
            }
        }
        val jsonText = payloadObj.toString()
        val deferred = CompletableDeferred<JsonObject>()
        pending[id] = deferred

        val frame = OspCodec.encodeFrame(jsonText)
        _logs.tryEmit(WireLogEntry(System.currentTimeMillis(), "TX", "$method (id=$id)", jsonText))
        val sent = sendRawFrame(frame)
        if (!sent) {
            pending.remove(id)
            return null
        }

        val response = withTimeoutOrNull(timeoutMs) { deferred.await() }
        pending.remove(id)
        return response
    }

    suspend fun notify(method: String, params: JsonObject? = null): Boolean {
        val payloadObj = buildJsonObject {
            put("jsonrpc", "2.0")
            put("method", method)
            if (params != null) {
                put("params", params)
            }
        }
        val jsonText = payloadObj.toString()
        val frame = OspCodec.encodeFrame(jsonText)
        _logs.tryEmit(WireLogEntry(System.currentTimeMillis(), "TX", method, jsonText))
        return sendRawFrame(frame)
    }

    fun onIncomingJson(rawJson: String, checksumValid: Boolean) {
        val parsed = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
        if (parsed == null) {
            _logs.tryEmit(
                WireLogEntry(
                    System.currentTimeMillis(),
                    "RX",
                    "Non-JSON frame (${rawJson.length} chars, csum=${if (checksumValid) "ok" else "warn"})",
                    rawJson.take(300)
                )
            )
            return
        }

        val method = (parsed["method"] as? JsonPrimitive)?.content
        val id = (parsed["id"] as? JsonPrimitive)?.intOrNull

        if (id != null && method == null) {
            val summary = if (parsed.containsKey("error")) "Response error (id=$id)" else "Response ok (id=$id)"
            _logs.tryEmit(WireLogEntry(System.currentTimeMillis(), "RX", summary, rawJson))
            pending.remove(id)?.complete(parsed)
            return
        }

        if (method != null) {
            val paramsObj = extractObject(parsed["params"]) ?: JsonObject(emptyMap())
            _logs.tryEmit(WireLogEntry(System.currentTimeMillis(), "RX", method, rawJson))
            _notifications.tryEmit(RpcNotification(method, paramsObj))
        }
    }

    fun failAllPending() {
        val keys = pending.keys.toList()
        for (k in keys) {
            pending.remove(k)?.cancel()
        }
    }

    private fun extractObject(element: JsonElement?): JsonObject? {
        return element as? JsonObject
    }
}
