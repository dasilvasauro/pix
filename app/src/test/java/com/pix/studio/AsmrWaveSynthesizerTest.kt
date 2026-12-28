package com.pix.studio

import com.pix.studio.feedback.AsmrWaveSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

class AsmrWaveSynthesizerTest {

    private fun validateWav(name: String, bytes: ByteArray, minMs: Double, maxMs: Double) {
        assertTrue("$name: WAV must be larger than 44-byte header", bytes.size > 44)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        val fmt = String(bytes, 12, 4, Charsets.US_ASCII)
        val data = String(bytes, 36, 4, Charsets.US_ASCII)
        assertEquals("$name: RIFF header", "RIFF", riff)
        assertEquals("$name: WAVE header", "WAVE", wave)
        assertEquals("$name: fmt header", "fmt ", fmt)
        assertEquals("$name: data header", "data", data)

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val audioFormat = buf.getShort(20).toInt()
        val channels = buf.getShort(22).toInt()
        val sampleRate = buf.getInt(24)
        val bitsPerSample = buf.getShort(34).toInt()
        val dataBytes = buf.getInt(40)

        assertEquals("$name: PCM format", 1, audioFormat)
        assertEquals("$name: mono channel", 1, channels)
        assertEquals("$name: sample rate", AsmrWaveSynthesizer.SAMPLE_RATE, sampleRate)
        assertEquals("$name: 16-bit depth", 16, bitsPerSample)
        assertEquals("$name: payload matches file length", bytes.size - 44, dataBytes)

        val sampleCount = dataBytes / 2
        val durationMs = sampleCount * 1000.0 / sampleRate
        assertTrue("$name: duration ${durationMs}ms out of [$minMs, $maxMs]", durationMs in minMs..maxMs)

        var sumSq = 0.0
        var maxPeak = 0
        for (i in 0 until sampleCount) {
            val s = buf.getShort(44 + i * 2).toInt()
            sumSq += s.toDouble() * s.toDouble()
            maxPeak = maxOf(maxPeak, abs(s))
        }
        val rms = sqrt(sumSq / sampleCount) / 32767.0
        assertTrue("$name: audio must not be silent (rms=$rms)", rms > 0.01)
        assertTrue("$name: audio peak should avoid harsh clipping (peak=$maxPeak)", maxPeak in 1000..32767)
    }

    @Test
    fun allFiveAsmrSoundsHaveValidHeadersAndCleanDynamics() {
        validateWav("dialTick", AsmrWaveSynthesizer.synthesizeDialTick(), 10.0, 22.0)
        validateWav("dialZero", AsmrWaveSynthesizer.synthesizeDialZero(), 18.0, 35.0)
        validateWav("softShutter", AsmrWaveSynthesizer.synthesizeSoftShutter(), 30.0, 60.0)
        validateWav("polaroidSnap", AsmrWaveSynthesizer.synthesizePolaroidSnap(), 22.0, 48.0)
        validateWav("uiPop", AsmrWaveSynthesizer.synthesizeUiPop(), 14.0, 34.0)
    }
}
