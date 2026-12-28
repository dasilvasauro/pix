package com.pix.studio.collage

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Extracts harmonious border color swatches directly from photos
 * so users can tint 2D Polaroids and classic frames to match their image.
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
                    // Skip near-pure-black / noise pixels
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

    private fun colorDistance(c1: Int, c2: Int): Int {
        return abs(Color.red(c1) - Color.red(c2)) +
            abs(Color.green(c1) - Color.green(c2)) +
            abs(Color.blue(c1) - Color.blue(c2))
    }
}
