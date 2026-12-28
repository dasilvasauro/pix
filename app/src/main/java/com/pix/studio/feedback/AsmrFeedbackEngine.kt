package com.pix.studio.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure JVM procedural PCM WAV synthesizer (44.1 kHz, 16-bit mono).
 * Exposed independently so JVM unit tests verify WAV headers, durations, RMS, and peak safety.
 */
object AsmrWaveSynthesizer {

    const val SAMPLE_RATE = 44100

    fun synthesizeDialTick(): ByteArray {
        val count = (SAMPLE_RATE * 0.014).toInt()
        val samples = FloatArray(count)
        val rng = Random(17)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val transient = exp(-t * 920.0) * (sin(2.0 * PI * 2650.0 * t) * 0.55 + sin(2.0 * PI * 5150.0 * t) * 0.35)
            val body = exp(-t * 420.0) * sin(2.0 * PI * 740.0 * t) * 0.35
            val microNoise = exp(-t * 1400.0) * rng.nextDouble(-1.0, 1.0) * 0.25
            samples[i] = ((transient + body + microNoise) * 0.75).toFloat()
        }
        return encodeWav(samples, SAMPLE_RATE)
    }

    fun synthesizeDialZero(): ByteArray {
        val count = (SAMPLE_RATE * 0.026).toInt()
        val samples = FloatArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val click1 = exp(-t * 680.0) * (sin(2.0 * PI * 1950.0 * t) * 0.5 + sin(2.0 * PI * 3800.0 * t) * 0.3)
            val thock = exp(-t * 280.0) * sin(2.0 * PI * 340.0 * t) * 0.55
            val t2 = t - 0.008
            val click2 = if (t2 > 0.0) exp(-t2 * 950.0) * sin(2.0 * PI * 2900.0 * t2) * 0.32 else 0.0
            val texture = exp(-t * 1100.0) * rng.nextDouble(-1.0, 1.0) * 0.18
            samples[i] = ((click1 + thock + click2 + texture) * 0.80).toFloat()
        }
        return encodeWav(samples, SAMPLE_RATE)
    }

    fun synthesizeSoftShutter(): ByteArray {
        val count = (SAMPLE_RATE * 0.044).toInt()
        val samples = FloatArray(count)
        val rng = Random(99)
        var prevNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val raw = rng.nextDouble(-1.0, 1.0)
            val filtered = prevNoise * 0.68 + raw * 0.32
            prevNoise = filtered
            val leaf1 = exp(-t * 360.0) * filtered * 0.65
            val body1 = exp(-t * 240.0) * sin(2.0 * PI * 220.0 * t) * 0.42
            val t2 = t - 0.017
            val leaf2 = if (t2 > 0.0) exp(-t2 * 440.0) * (filtered * 0.42 + sin(2.0 * PI * 1450.0 * t2) * 0.18) else 0.0
            samples[i] = ((leaf1 + body1 + leaf2) * 0.85).toFloat()
        }
        return encodeWav(samples, SAMPLE_RATE)
    }

    fun synthesizePolaroidSnap(): ByteArray {
        val count = (SAMPLE_RATE * 0.034).toInt()
        val samples = FloatArray(count)
        val rng = Random(123)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.55 + n * 0.45
            val paperSnap = exp(-t * 280.0) * (lp - n * 0.3) * 0.72
            val hollowCard = exp(-t * 210.0) * sin(2.0 * PI * 420.0 * t) * 0.36
            val crispEdge = exp(-t * 800.0) * sin(2.0 * PI * 2350.0 * t) * 0.25
            samples[i] = ((paperSnap + hollowCard + crispEdge) * 0.82).toFloat()
        }
        return encodeWav(samples, SAMPLE_RATE)
    }

    fun synthesizeUiPop(): ByteArray {
        val count = (SAMPLE_RATE * 0.016).toInt()
        val samples = FloatArray(count)
        val rng = Random(31)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.62 + n * 0.38
            val brushed = exp(-t * 950.0) * lp * 0.50
            val body = exp(-t * 520.0) * sin(2.0 * PI * 270.0 * t) * 0.34
            val edge = exp(-t * 1600.0) * sin(2.0 * PI * 1850.0 * t) * 0.16
            samples[i] = ((brushed + body + edge) * 0.62).toFloat()
        }
        return encodeWav(samples, SAMPLE_RATE)
    }

    private fun encodeWav(samples: FloatArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataSize)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(1)
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * 2)
        buf.putShort(2)
        buf.putShort(16)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataSize)
        for (s in samples) {
            val pcm = (s.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            buf.putShort(pcm)
        }
        return buf.array()
    }
}

/**
 * ASMR analog sound & Samsung haptic feedback controller backed by [AsmrWaveSynthesizer].
 */
class AsmrFeedbackEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var soundPool: SoundPool? = null
    private var tickId = 0
    private var zeroId = 0
    private var shutterId = 0
    private var polaroidSnapId = 0
    private var popId = 0

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    @Volatile
    private var lastTickTimeMs: Long = 0L

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()

            scope.launch {
                val audioDir = File(appContext.cacheDir, "audio").apply { mkdirs() }
                tickId = loadSynthesized(audioDir, "dial_tick.wav", AsmrWaveSynthesizer.synthesizeDialTick())
                zeroId = loadSynthesized(audioDir, "dial_zero.wav", AsmrWaveSynthesizer.synthesizeDialZero())
                shutterId = loadSynthesized(audioDir, "shutter_soft.wav", AsmrWaveSynthesizer.synthesizeSoftShutter())
                polaroidSnapId = loadSynthesized(audioDir, "polaroid_snap.wav", AsmrWaveSynthesizer.synthesizePolaroidSnap())
                popId = loadSynthesized(audioDir, "ui_pop.wav", AsmrWaveSynthesizer.synthesizeUiPop())
            }
        } catch (_: Exception) {
            // Audio optional on devices without audio service
        }
    }

    private fun loadSynthesized(dir: File, name: String, pcmBytes: ByteArray): Int {
        return try {
            val file = File(dir, name)
            FileOutputStream(file).use { it.write(pcmBytes) }
            soundPool?.load(file.absolutePath, 1) ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun playDialTick(intensity: Float = 1f) {
        val now = System.currentTimeMillis()
        if (now - lastTickTimeMs < 22L) return
        lastTickTimeMs = now

        if (soundEnabled && tickId != 0) {
            val rate = 0.96f + Random.nextFloat() * 0.09f
            val vol = (0.28f * intensity).coerceIn(0.08f, 0.35f)
            soundPool?.play(tickId, vol, vol, 1, 0, rate)
        }
        if (hapticsEnabled) {
            vibratePrimitiveOrOneShot(
                primitive = VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                primitiveScale = (0.38f * intensity).coerceIn(0.2f, 0.55f),
                fallbackMs = 8L,
                fallbackAmp = 45
            )
        }
    }

    fun playDialZero() {
        lastTickTimeMs = System.currentTimeMillis()
        if (soundEnabled && zeroId != 0) {
            soundPool?.play(zeroId, 0.42f, 0.42f, 2, 0, 1.0f)
        }
        if (hapticsEnabled) {
            vibratePrimitiveOrOneShot(
                primitive = VibrationEffect.Composition.PRIMITIVE_CLICK,
                primitiveScale = 0.72f,
                fallbackMs = 16L,
                fallbackAmp = 115
            )
        }
    }

    fun playShutter() {
        if (soundEnabled && shutterId != 0) {
            soundPool?.play(shutterId, 0.46f, 0.46f, 2, 0, 1.0f)
        }
        if (hapticsEnabled) {
            vibratePrimitiveOrOneShot(
                primitive = VibrationEffect.Composition.PRIMITIVE_THUD,
                primitiveScale = 0.65f,
                fallbackMs = 20L,
                fallbackAmp = 140
            )
        }
    }

    fun playPolaroidSnap() {
        if (soundEnabled && polaroidSnapId != 0) {
            val rate = 0.97f + Random.nextFloat() * 0.06f
            soundPool?.play(polaroidSnapId, 0.40f, 0.40f, 2, 0, rate)
        }
        if (hapticsEnabled) {
            vibratePrimitiveOrOneShot(
                primitive = VibrationEffect.Composition.PRIMITIVE_CLICK,
                primitiveScale = 0.58f,
                fallbackMs = 14L,
                fallbackAmp = 95
            )
        }
    }

    fun playUiPop() {
        if (soundEnabled && popId != 0) {
            soundPool?.play(popId, 0.15f, 0.15f, 1, 0, 1.0f)
        }
        if (hapticsEnabled) {
            vibratePrimitiveOrOneShot(
                primitive = VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                primitiveScale = 0.26f,
                fallbackMs = 5L,
                fallbackAmp = 30
            )
        }
    }

    private fun vibratePrimitiveOrOneShot(
        primitive: Int,
        primitiveScale: Float,
        fallbackMs: Long,
        fallbackAmp: Int
    ) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vib.areAllPrimitivesSupported(primitive)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(primitive, primitiveScale)
                    .compose()
                vib.vibrate(effect)
            } else {
                val effect = VibrationEffect.createOneShot(fallbackMs, fallbackAmp.coerceIn(1, 255))
                vib.vibrate(effect)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            soundPool?.release()
            soundPool = null
        } catch (_: Exception) {
        }
    }
}
