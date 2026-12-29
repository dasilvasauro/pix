package com.pix.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.pix.studio.R
import com.pix.studio.model.DateStampConfig
import com.pix.studio.model.DateStampFont
import com.pix.studio.model.DateStampFormat
import com.pix.studio.model.DateStampPosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Renders authentic analog camera Quartz/35mm date stamps onto bitmaps
 * using bundled offline fonts (VT323 Quartz LED, Share Tech Mono, Roboto Condensed, Editorial Serif)
 * in Brazilian date format with optional warm optical LED bloom.
 */
object DateStampRenderer {

    private var cachedQuartz: Typeface? = null
    private var cachedMono: Typeface? = null
    private var cachedCondensed: Typeface? = null

    fun formatDate(config: DateStampConfig): String {
        val ms = if (config.dateMillis > 0L) config.dateMillis else System.currentTimeMillis()
        val sdf = SimpleDateFormat(config.format.pattern, Locale("pt", "BR"))
        return sdf.format(Date(ms))
    }

    fun formatBrFull(millis: Long): String {
        val ms = if (millis > 0L) millis else System.currentTimeMillis()
        return SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(ms))
    }

    fun parseBrDate(input: String): Long? {
        val clean = input.trim()
        val patterns = listOf("dd/MM/yyyy", "dd/MM/yy", "dd-MM-yyyy", "dd.MM.yyyy")
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale("pt", "BR")).apply { isLenient = false }
                val parsed = sdf.parse(clean)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun applyDateStamp(
        context: Context,
        source: Bitmap,
        config: DateStampConfig
    ): Bitmap {
        if (!config.enabled) return source

        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val text = formatDate(config)
        val shortSide = min(out.width, out.height).toFloat()
        val baseSize = (shortSide * 0.044f * config.scale.coerceIn(0.6f, 1.8f)).coerceAtLeast(16f)

        val typeface = resolveTypeface(context, config.font)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = if (config.font == DateStampFont.QUARTZ_LED) baseSize * 1.24f else baseSize
            letterSpacing = if (config.font == DateStampFont.FILM_MONO || config.font == DateStampFont.QUARTZ_LED) 0.08f else 0.03f
            color = config.colorArgb
        }

        val textWidth = textPaint.measureText(text)
        val fm = textPaint.fontMetrics
        val textHeight = fm.descent - fm.ascent

        val marginX = max(14f, out.width * 0.048f)
        val marginY = max(14f, out.height * 0.045f)

        val x = when (config.position) {
            DateStampPosition.BOTTOM_LEFT, DateStampPosition.TOP_LEFT -> marginX
            DateStampPosition.BOTTOM_RIGHT, DateStampPosition.TOP_RIGHT -> out.width - marginX - textWidth
        }
        val baselineY = when (config.position) {
            DateStampPosition.TOP_LEFT, DateStampPosition.TOP_RIGHT -> marginY - fm.ascent
            DateStampPosition.BOTTOM_LEFT, DateStampPosition.BOTTOM_RIGHT -> out.height - marginY - fm.descent
        }

        // Authentic Quartz LED warm optical bloom on surrounding emulsion
        if (config.showGlow) {
            val r = Color.red(config.colorArgb)
            val g = Color.green(config.colorArgb)
            val b = Color.blue(config.colorArgb)
            val glowPaint = Paint(textPaint).apply {
                color = Color.argb(140, r, g, b)
                setShadowLayer(max(4f, textHeight * 0.42f), 0f, 0f, Color.argb(210, r, g, b))
            }
            canvas.drawText(text, x, baselineY, glowPaint)
            // Slightly brighter hot core
            val corePaint = Paint(textPaint).apply {
                color = Color.argb(
                    235,
                    min(255, r + 42),
                    min(255, g + 38),
                    min(255, b + 28)
                )
            }
            canvas.drawText(text, x, baselineY, corePaint)
        } else {
            val shadowPaint = Paint(textPaint).apply {
                setShadowLayer(max(2f, textHeight * 0.14f), 1f, 1.5f, Color.argb(165, 0, 0, 0))
            }
            canvas.drawText(text, x, baselineY, shadowPaint)
        }
        return out
    }

    private fun resolveTypeface(context: Context, font: DateStampFont): Typeface {
        return try {
            when (font) {
                DateStampFont.QUARTZ_LED -> cachedQuartz
                    ?: ResourcesCompat.getFont(context, R.font.vt323_regular)?.also { cachedQuartz = it }
                    ?: Typeface.MONOSPACE
                DateStampFont.FILM_MONO -> cachedMono
                    ?: ResourcesCompat.getFont(context, R.font.share_tech_mono)?.also { cachedMono = it }
                    ?: Typeface.MONOSPACE
                DateStampFont.VINTAGE_SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                DateStampFont.CLEAN_CONDENSED -> cachedCondensed
                    ?: ResourcesCompat.getFont(context, R.font.roboto_condensed_bold)?.also { cachedCondensed = it }
                    ?: Typeface.DEFAULT_BOLD
            }
        } catch (_: Exception) {
            Typeface.MONOSPACE
        }
    }
}
