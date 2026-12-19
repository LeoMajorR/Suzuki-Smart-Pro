package com.smartplay.pronext.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.protocol.WireLogEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WireLogStore(context: Context) {
    private val file = File(context.filesDir, "smartplay_wire_logs.jsonl")
    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadRecent(limit: Int = 400): List<WireLogEntry> = synchronized(lock) {
        if (!file.exists()) return emptyList()
        val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
        return lines
            .asReversed()
            .asSequence()
            .mapNotNull { line -> runCatching { json.decodeFromString<WireLogEntry>(line) }.getOrNull() }
            .take(limit)
            .toList()
    }

    fun append(entry: WireLogEntry) = synchronized(lock) {
        runCatching {
            file.appendText(json.encodeToString(entry) + "\n")
            if (file.length() > 750_000L) {
                val kept = file.readLines().takeLast(1500)
                file.writeText(kept.joinToString("\n", postfix = "\n"))
            }
        }
    }

    fun clear() = synchronized(lock) {
        runCatching {
            if (file.exists()) file.writeText("")
        }
    }
}

@Serializable
data class SmartPlayExportBundle(
    val exportedAtIso: String,
    val appPackage: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val deviceManufacturer: String,
    val deviceModel: String,
    val androidSdk: Int,
    val connectionState: String,
    val connectionMessage: String,
    val remoteName: String,
    val remoteAddress: String,
    val carSnapshot: CarSnapshot,
    val savedProfile: SavedSyncProfile,
    val rawDataStoreKeys: Map<String, String>,
    val wireLogCount: Int,
    val wireLogs: List<WireLogEntry>
)

object DiagnosticExporter {
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun suggestedFilename(nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMs))
        return "smartplay_export_$stamp.json"
    }

    suspend fun buildExportJson(
        context: Context,
        repository: CarStateRepository,
        connection: ConnectionStatus,
        logs: List<WireLogEntry>
    ): String {
        val now = System.currentTimeMillis()
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date(now))
        val pkgInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode
            }
        } else {
            2
        }

        val bundle = SmartPlayExportBundle(
            exportedAtIso = iso,
            appPackage = context.packageName,
            appVersionName = pkgInfo?.versionName ?: "1.0.1",
            appVersionCode = versionCode,
            deviceManufacturer = Build.MANUFACTURER,
            deviceModel = Build.MODEL,
            androidSdk = Build.VERSION.SDK_INT,
            connectionState = connection.state.name,
            connectionMessage = connection.message,
            remoteName = connection.remoteName,
            remoteAddress = connection.remoteAddress,
            carSnapshot = repository.snapshot.value,
            savedProfile = repository.profile.value,
            rawDataStoreKeys = repository.readRawDataStoreDump(),
            wireLogCount = logs.size,
            wireLogs = logs
        )
        return prettyJson.encodeToString(bundle)
    }

    fun writeExportUri(context: Context, jsonContent: String): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean exports older than 24h to keep cache tidy
        val cutoff = System.currentTimeMillis() - 86_400_000L
        dir.listFiles()?.forEach { f ->
            if (f.lastModified() < cutoff) f.delete()
        }
        val outFile = File(dir, suggestedFilename())
        outFile.writeText(jsonContent)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun buildHistoryCsv(snapshot: CarSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("Category,Label,Value,Unit")
        snapshot.history.efficiencyPerTrip.forEach {
            sb.appendLine("Trip Efficiency,\"${it.label}\",${it.value},${it.unit}")
        }
        snapshot.history.efficiencyPerRefuel.forEach {
            sb.appendLine("Refuel Efficiency,\"${it.label}\",${it.value},${it.unit}")
        }
        snapshot.history.ecoScorePerTrip.forEach {
            sb.appendLine("Trip Eco Score,\"${it.label}\",${it.value},${it.unit}")
        }
        snapshot.history.ecoScorePerRefuel.forEach {
            sb.appendLine("Refuel Eco Score,\"${it.label}\",${it.value},${it.unit}")
        }
        snapshot.history.avgSpeedHistory.forEach {
            sb.appendLine("Average Speed,\"${it.label}\",${it.value},${it.unit}")
        }
        return sb.toString()
    }

    fun createHistoryCsvShareIntent(context: Context, snapshot: CarSnapshot): Intent {
        val csv = buildHistoryCsv(snapshot)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "smartplay_history_$stamp.csv")
        outFile.writeText(csv)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SmartPlay Pro Next Trip & Refuel History")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Export Trip History CSV")
    }

    fun createShareIntent(context: Context, jsonContent: String): Intent {
        val uri = writeExportUri(context, jsonContent)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SmartPlay Pro Next Data & Wire Logs")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Export SmartPlay Data & Logs")
    }
}
