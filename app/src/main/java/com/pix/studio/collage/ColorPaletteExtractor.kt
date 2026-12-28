package com.pix.studio.collage

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Extracts dominant and harmonious border/background color swatches directly from photos
 * so users can tint 2D Polaroids and match collage canvases to their image.
 */
object ColorPaletteExtractor {

    fun extractPalette(bitmaps: List<Bitmap>, maxColors: Int = 6): List<Int> {
        if (bitmaps.isEmpty()) return emptyList()
        val buckets = HashMap<Int, LongArray>() // quantized key -> [count, rSum, gSum, bSum]

        for (bmp in bitmaps.take(4)) {
            val step = max(1, min(bmp.width, bmp.height) / 36)
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    val p = bmp.getPixel(x, y)
                    val r = Color.red(p)
                    val g = Color.green(p)
                    val b = Color.blue(p)
                    if (r + g + b in 45..735) {
                        val key = ((r / 32) shl 8) or ((g / 32) shl 4) or (b / 32)
                        val acc = buckets.getOrPut(key) { LongArray(4) }
                        acc[0]++
                        acc[1] += r
                        acc[2] += g
                        acc[3] += b
                    }
                    x += step
                }
                y += step
            }
        }

        val sorted = buckets.values
            .sortedByDescending { it[0] }
            .map { acc ->
                val c = max(1L, acc[0])
                Color.rgb((acc[1] / c).toInt(), (acc[2] / c).toInt(), (acc[3] / c).toInt())
            }

        val chosen = mutableListOf<Int>()
        for (color in sorted) {
            if (chosen.size >= maxColors) break
            val distinct = chosen.all { colorDistance(it, color) > 48 }
            if (distinct) chosen.add(color)
        }
        return chosen
    }

    /**
     * Generates a curated background palette derived from the photo:
     * dominant tones plus a soft light tint and deep harmonious shade.
     */
    fun extractHarmoniousPalette(bitmaps: List<Bitmap>, maxColors: Int = 6): List<Int> {
        val dominant = extractPalette(bitmaps, maxColors = 4)
        if (dominant.isEmpty()) return emptyList()

        val result = mutableListOf<Int>()
        val primaryHsv = FloatArray(3)
        Color.colorToHSV(dominant.first(), primaryHsv)

        // 1) Deep muted editorial shade harmonious with dominant hue
        val deepShade = Color.HSVToColor(
            floatArrayOf(primaryHsv[0], (primaryHsv[1] * 0.42f).coerceIn(0.08f, 0.38f), 0.14f)
        )
        result.add(deepShade)

        // 2) Dominant photo colors
        dominant.forEach { c ->
            if (result.size < maxColors && result.all { colorDistance(it, c) > 36 }) {
                result.add(c)
            }
        }

        // 3) Soft airy tint harmonized with primary hue
        if (result.size < maxColors) {
            val softTint = Color.HSVToColor(
                floatArrayOf(primaryHsv[0], (primaryHsv[1] * 0.24f).coerceIn(0.04f, 0.20f), 0.90f)
            )
            if (result.all { colorDistance(it, softTint) > 36 }) {
                result.add(softTint)
            }
        }

        // 4) Analogous complement muted shade if space remains
        if (result.size < maxColors) {
            val compHue = (primaryHsv[0] + 180f) % 360f
            val mutedComp = Color.HSVToColor(
                floatArrayOf(compHue, (primaryHsv[1] * 0.32f).coerceIn(0.08f, 0.28f), 0.24f)
            )
            if (result.all { colorDistance(it, mutedComp) > 36 }) {
                result.add(mutedComp)
            }
        }

        return result.take(maxColors)
    }

    private fun colorDistance(c1: Int, c2: Int): Int {
        return abs(Color.red(c1) - Color.red(c2)) +
            abs(Color.green(c1) - Color.green(c2)) +
            abs(Color.blue(c1) - Color.blue(c2))
    }
}
