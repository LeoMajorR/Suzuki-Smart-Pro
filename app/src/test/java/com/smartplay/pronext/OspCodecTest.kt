package com.smartplay.pronext

import com.smartplay.pronext.protocol.OspCodec
import com.smartplay.pronext.protocol.OspDeframer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OspCodecTest {

    @Test
    fun encodeAndDeframeRoundTripMatchesHeaderLayout() {
        val json = """{"jsonrpc":"2.0","id":1,"method":"common.requestVolume"}"""
        val frame = OspCodec.encodeFrame(json)

        // Magic header DE CA FF CE
        assertArrayEquals(
            byteArrayOf(0xDE.toByte(), 0xCA.toByte(), 0xFF.toByte(), 0xCE.toByte()),
            frame.copyOfRange(0, 4)
        )

        val unpaddedLen = json.toByteArray().size
        val paddedLen = (unpaddedLen + 3) and 3.inv()
        assertEquals(12 + paddedLen, frame.size)
        assertTrue(OspCodec.verifyFrameChecksum(frame, 0, paddedLen))

        // Feed fragmented byte slices with leading noise to test resync
        val noisy = byteArrayOf(0x01, 0x02, 0xDE.toByte(), 0x00) + frame
        val deframer = OspDeframer()
        val results = mutableListOf<String>()
        for (i in noisy.indices step 5) {
            val end = minOf(i + 5, noisy.size)
            val chunk = noisy.copyOfRange(i, end)
            deframer.feed(chunk).forEach { results += it.json }
        }
        assertEquals(listOf(json), results)
    }
}
