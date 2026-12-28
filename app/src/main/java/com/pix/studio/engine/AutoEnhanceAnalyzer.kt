package com.pix.studio.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.pix.studio.model.EditState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure deterministic RGB histogram analyzer for one-tap Auto-Enhance
 * (no machine learning models or network calls).
 */
object AutoEnhanceAnalyzer {

    fun analyze(bitmap: Bitmap): EditState {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return EditState()

        val step = max(1, min(w, h) / 72)
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        var count = 0
        val lumHist = IntArray(256)

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bitmap.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                rSum += r
                gSum += g
                bSum += b
                val l = (0.2126 * r + 0.7152 * g + 0.0722 * b).roundToInt().coerceIn(0, 255)
                lumHist[l]++
                count++
                x += step
            }
            y += step
        }
        if (count == 0) return EditState()

        val meanLum = (0.2126 * (rSum / count) + 0.7152 * (gSum / count) + 0.0722 * (bSum / count)) / 255.0
        var p05 = 0
        var p95 = 255
        var acc = 0
        for (i in 0..255) {
            acc += lumHist[i]
            if (acc >= count * 0.05) {
                p05 = i
                break
            }
        }
        acc = 0
        for (i in 255 downTo 0) {
            acc += lumHist[i]
            if (acc >= count * 0.05) {
                p95 = i
                break
            }
        }

        val exposureFix = ((0.50 - meanLum) * 0.72).toFloat().coerceIn(-0.34f, 0.38f)
        val spread = (p95 - p05) / 255f
        val contrastFix = if (spread < 0.62f) ((0.65f - spread) * 0.45f).coerceIn(0f, 0.24f) else -0.04f
        val shadowLift = when {
            p05 < 18 -> 0.20f
            p05 < 32 -> 0.12f
            else -> 0.04f
        }
        val highlightRecover = when {
            p95 > 240 -> -0.22f
            p95 > 224 -> -0.14f
            else -> -0.06f
        }

        // Gentle gray-world color balance neutralization (clamped so sunset shots stay warm)
        val rAvg = rSum / count
        val gAvg = gSum / count
        val bAvg = bSum / count
        val wbDiff = ((bAvg - rAvg) / 255.0).toFloat()
        val tempFix = (wbDiff * 0.26f).coerceIn(-0.12f, 0.12f)
        val tintFix = (((rAvg + bAvg) * 0.5 - gAvg) / 255.0).toFloat().let {
            (-it * 0.18f).coerceIn(-0.08f, 0.08f)
        }

        return EditState(
            exposure = exposureFix,
            contrast = contrastFix,
            highlights = highlightRecover,
            shadows = shadowLift,
            temperature = tempFix,
            tint = tintFix,
            clarity = 0.09f,
            sharpness = 0.10f,
            vibrance = 0.08f
        )
    }
}
