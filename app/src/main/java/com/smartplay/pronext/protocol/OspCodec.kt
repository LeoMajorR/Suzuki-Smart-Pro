package com.smartplay.pronext.protocol

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/**
 * Codec for the Maruti Suzuki SmartPlay Pro binary RFCOMM framing protocol
 * (extracted from `package:osp_flutter` in `libapp.so`).
 *
 * Frame layout:
 * - Bytes 0..3:  Magic `[0xDE, 0xCA, 0xFF, 0xCE]`
 * - Bytes 4..7:  Unpadded UTF-8 payload byte length (uint32 Big-Endian)
 * - Bytes 8..11: Checksum (uint32 Big-Endian) = `(-sum32(magic + len + paddedPayload)) mod 2^32`
 * - Bytes 12..:  UTF-8 JSON-RPC 2.0 payload padded with `0x00` to a multiple of 4 bytes
 */
object OspCodec {

    val MAGIC = byteArrayOf(0xDE.toByte(), 0xCA.toByte(), 0xFF.toByte(), 0xCE.toByte())
    const val HEADER_SIZE = 12
    const val MAX_PAYLOAD_BYTES = 1_048_576

    fun paddedLength(unpaddedLength: Int): Int = (unpaddedLength + 3) and 3.inv()

    fun encodeFrame(jsonPayload: String): ByteArray {
        val payload = jsonPayload.toByteArray(StandardCharsets.UTF_8)
        return encodeBytes(payload)
    }

    fun encodeBytes(payload: ByteArray): ByteArray {
        val len = payload.size
        val paddedLen = paddedLength(len)
        val frame = ByteArray(HEADER_SIZE + paddedLen)

        System.arraycopy(MAGIC, 0, frame, 0, 4)
        writeUInt32BE(frame, 4, len.toUInt())
        // Bytes 8..11 stay 0x00 during checksum summation
        System.arraycopy(payload, 0, frame, HEADER_SIZE, len)

        // Sum 32-bit Big-Endian words across [magic (4B)] + [len (4B)] + [paddedPayload (4N B)]
        var sum = 0u
        sum += readUInt32BE(frame, 0)
        sum += readUInt32BE(frame, 4)
        var offset = HEADER_SIZE
        while (offset < frame.size) {
            sum += readUInt32BE(frame, offset)
            offset += 4
        }

        val checksum = (-sum.toInt()).toUInt()
        writeUInt32BE(frame, 8, checksum)
        return frame
    }

    fun verifyFrameChecksum(frame: ByteArray, startOffset: Int, paddedPayloadLen: Int): Boolean {
        val totalLen = HEADER_SIZE + paddedPayloadLen
        if (startOffset < 0 || startOffset + totalLen > frame.size || totalLen % 4 != 0) {
            return false
        }
        var sum = 0u
        var i = startOffset
        val end = startOffset + totalLen
        while (i < end) {
            sum += readUInt32BE(frame, i)
            i += 4
        }
        return sum == 0u
    }

    internal fun readUInt32BE(buf: ByteArray, offset: Int): UInt {
        val b0 = (buf[offset].toInt() and 0xFF).toUInt()
        val b1 = (buf[offset + 1].toInt() and 0xFF).toUInt()
        val b2 = (buf[offset + 2].toInt() and 0xFF).toUInt()
        val b3 = (buf[offset + 3].toInt() and 0xFF).toUInt()
        return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }

    internal fun writeUInt32BE(buf: ByteArray, offset: Int, value: UInt) {
        buf[offset] = ((value shr 24) and 0xFFu).toByte()
        buf[offset + 1] = ((value shr 16) and 0xFFu).toByte()
        buf[offset + 2] = ((value shr 8) and 0xFFu).toByte()
        buf[offset + 3] = (value and 0xFFu).toByte()
    }
}

data class DecodedFrame(
    val json: String,
    val checksumValid: Boolean,
    val rawPayloadSize: Int
)

/**
 * Streaming RFCOMM deframer that resynchronizes on `0xDE 0xCA 0xFF 0xCE`
 * and extracts complete JSON-RPC 2.0 payloads across arbitrary socket read boundaries.
 */
class OspDeframer {
    private val buffer = ByteArrayOutputStream(8192)

    @Synchronized
    fun reset() {
        buffer.reset()
    }

    @Synchronized
    fun feed(chunk: ByteArray, length: Int = chunk.size): List<DecodedFrame> {
        if (length <= 0) return emptyList()
        buffer.write(chunk, 0, length)
        val data = buffer.toByteArray()
        val frames = mutableListOf<DecodedFrame>()
        var cursor = 0

        while (cursor < data.size) {
            val magicIdx = findMagic(data, cursor)
            if (magicIdx < 0) {
                // Keep at most 3 trailing bytes in case a magic header spans chunks
                val keepFrom = maxOf(cursor, data.size - 3)
                replaceBuffer(data, keepFrom)
                return frames
            }
            cursor = magicIdx

            if (data.size - cursor < OspCodec.HEADER_SIZE) {
                break
            }

            val payloadLenLong = OspCodec.readUInt32BE(data, cursor + 4).toLong()
            if (payloadLenLong <= 0L || payloadLenLong > OspCodec.MAX_PAYLOAD_BYTES) {
                // Corrupt header; advance past the false magic byte and resync
                cursor += 1
                continue
            }

            val payloadLen = payloadLenLong.toInt()
            val paddedLen = OspCodec.paddedLength(payloadLen)
            val totalFrameLen = OspCodec.HEADER_SIZE + paddedLen
            if (data.size - cursor < totalFrameLen) {
                break
            }

            val checksumOk = OspCodec.verifyFrameChecksum(data, cursor, paddedLen)
            val json = String(data, cursor + OspCodec.HEADER_SIZE, payloadLen, StandardCharsets.UTF_8)
            frames += DecodedFrame(json = json, checksumValid = checksumOk, rawPayloadSize = payloadLen)
            cursor += totalFrameLen
        }

        replaceBuffer(data, cursor)
        return frames
    }

    private fun replaceBuffer(data: ByteArray, fromIndex: Int) {
        buffer.reset()
        if (fromIndex < data.size) {
            buffer.write(data, fromIndex, data.size - fromIndex)
        }
    }

    private fun findMagic(data: ByteArray, start: Int): Int {
        val limit = data.size - 4
        var i = start
        while (i <= limit) {
            if (data[i] == OspCodec.MAGIC[0] &&
                data[i + 1] == OspCodec.MAGIC[1] &&
                data[i + 2] == OspCodec.MAGIC[2] &&
                data[i + 3] == OspCodec.MAGIC[3]
            ) {
                return i
            }
            i++
        }
        return -1
    }
}
