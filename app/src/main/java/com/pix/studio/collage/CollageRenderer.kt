package com.pix.studio.collage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.pix.studio.model.CaptionFontStyle
import com.pix.studio.model.CollageItem
import com.pix.studio.model.CollageLayoutMode
import com.pix.studio.model.CollageState
import com.pix.studio.model.FrameCategory
import com.pix.studio.model.FrameStyle
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Renders both interactive preview frames and crisp high-resolution collage exports
 * supporting Realistic Nano Banana Polaroids, Flat 2D Polaroids (editable color),
 * and Classic / 35mm / One UI rounded frames.
 */
class CollageRenderer(context: Context) {

    private val appContext = context.applicationContext
    private val assetFrameCache = HashMap<String, Bitmap>()

    fun getAssetFrame(path: String): Bitmap? {
        assetFrameCache[path]?.let { if (!it.isRecycled) return it }
        return try {
            appContext.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)?.also { bmp ->
                    assetFrameCache[path] = bmp
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun applyLayoutPreset(
        items: List<CollageItem>,
        mode: CollageLayoutMode
    ): List<CollageItem> {
        if (items.isEmpty()) return items
        return when (mode) {
            CollageLayoutMode.FREEFORM -> items
            CollageLayoutMode.SINGLE_HERO -> items.mapIndexed { idx, item ->
                if (idx == items.lastIndex) {
                    item.copy(x = 0.5f, y = 0.5f, scale = 0.80f, rotationDeg = 0f, zIndex = idx)
                } else {
                    item.copy(x = 0.18f + (idx % 3) * 0.12f, y = 0.82f, scale = 0.34f, rotationDeg = -6f + idx * 5f, zIndex = idx)
                }
            }
            CollageLayoutMode.POLAROID_SCATTER -> {
                val templates = listOf(
                    Triple(0.35f, 0.34f, -6.5f),
                    Triple(0.66f, 0.42f, 5.2f),
                    Triple(0.38f, 0.69f, 3.8f),
                    Triple(0.68f, 0.72f, -4.5f)
                )
                items.mapIndexed { idx, item ->
                    val t = templates[idx % templates.size]
                    val s = when (items.size) {
                        1 -> 0.76f
                        2 -> 0.56f
                        else -> 0.48f
                    }
                    item.copy(x = t.first, y = t.second, scale = s, rotationDeg = t.third, zIndex = idx)
                }
            }
            CollageLayoutMode.DUO_SIDE -> items.mapIndexed { idx, item ->
                val col = idx % 2
                val x = if (col == 0) 0.275f else 0.725f
                val row = idx / 2
                val totalRows = (items.size + 1) / 2
                val y = (row + 0.5f) / max(1, totalRows)
                item.copy(x = x, y = y, scale = 0.43f, rotationDeg = 0f, zIndex = idx)
            }
            CollageLayoutMode.TRIO_EDITORIAL -> items.mapIndexed { idx, item ->
                when (idx % 3) {
                    0 -> item.copy(x = 0.5f, y = 0.29f, scale = 0.76f, rotationDeg = 0f, zIndex = idx)
                    1 -> item.copy(x = 0.275f, y = 0.74f, scale = 0.42f, rotationDeg = -1.5f, zIndex = idx)
                    else -> item.copy(x = 0.725f, y = 0.74f, scale = 0.42f, rotationDeg = 1.5f, zIndex = idx)
                }
            }
            CollageLayoutMode.QUAD_GRID -> items.mapIndexed { idx, item ->
                val col = idx % 2
                val row = (idx / 2) % 2
                val x = if (col == 0) 0.275f else 0.725f
                val y = if (row == 0) 0.29f else 0.71f
                item.copy(x = x, y = y, scale = 0.43f, rotationDeg = 0f, zIndex = idx)
            }
        }
    }

    fun renderCollage(
        state: CollageState,
        targetWidth: Int = 2160,
        highlightSelectedId: String? = null
    ): Bitmap {
        val targetHeight = (targetWidth / state.aspect.ratio).roundToInt().coerceAtLeast(100)
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(state.backgroundColorArgb)

        val sorted = state.items.sortedBy { it.zIndex }
        for (item in sorted) {
            drawCollageItem(
                canvas = canvas,
                item = item,
                canvasW = targetWidth.toFloat(),
                canvasH = targetHeight.toFloat(),
                isSelected = item.id == highlightSelectedId
            )
        }
        return out
    }

    fun drawCollageItem(
        canvas: Canvas,
        item: CollageItem,
        canvasW: Float,
        canvasH: Float,
        isSelected: Boolean
    ) {
        val style = item.frameStyle
        val cardW = canvasW * item.scale
        val cardH = cardW / style.cardAspect
        val cx = item.x * canvasW
        val cy = item.y * canvasH
        val rect = RectF(-cardW / 2f, -cardH / 2f, cardW / 2f, cardH / 2f)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(item.rotationDeg)

        // Subtle studio drop shadow
        if (item.showShadow && style != FrameStyle.BORDERLESS) {
            drawSoftCardShadow(canvas, rect, cardW * style.cornerRadiusRatio, cardW)
        }

        // Photo window rect inside the card
        val wn = style.windowNormalized
        val winRect = RectF(
            rect.left + wn.left * cardW,
            rect.top + wn.top * cardH,
            rect.left + wn.right * cardW,
            rect.top + wn.bottom * cardH
        )

        when (style.category) {
            FrameCategory.POLAROID_REAL -> {
                val frameBmp = style.assetPath?.let { getAssetFrame(it) }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                if (frameBmp != null) {
                    canvas.drawBitmap(frameBmp, null, rect, paint)
                } else {
                    paint.color = Color.parseColor("#F5F2EB")
                    canvas.drawRect(rect, paint)
                }
                // Place photo cleanly inside measured aperture
                drawCenterCroppedBitmap(canvas, item.bitmap, winRect, 0f, item.photoZoom, item.photoOffsetX, item.photoOffsetY)
                // Delicate inner recessed cardstock bevel shadow so photo feels tucked inside paper
                drawInnerBevelShadow(canvas, winRect, max(2f, cardW * 0.008f))
            }

            FrameCategory.POLAROID_2D -> {
                val corner = cardW * style.cornerRadiusRatio
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.borderColorArgb
                }
                canvas.drawRoundRect(rect, corner, corner, bgPaint)
                drawCenterCroppedBitmap(canvas, item.bitmap, winRect, corner * 0.35f, item.photoZoom, item.photoOffsetX, item.photoOffsetY)
                drawInnerHairlineBorder(canvas, winRect, item.borderColorArgb)
            }

            FrameCategory.CLASSIC -> {
                if (style == FrameStyle.CLASSIC_FILM_35MM) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.borderColorArgb
                    }
                    val corner = cardW * style.cornerRadiusRatio
                    canvas.drawRoundRect(rect, corner, corner, bgPaint)
                    drawFilmSprockets(canvas, rect, cardW, cardH, item.borderColorArgb)
                    drawCenterCroppedBitmap(canvas, item.bitmap, winRect, corner * 0.3f, item.photoZoom, item.photoOffsetX, item.photoOffsetY)
                } else if (style == FrameStyle.BORDERLESS) {
                    drawCenterCroppedBitmap(canvas, item.bitmap, winRect, cardW * style.cornerRadiusRatio, item.photoZoom, item.photoOffsetX, item.photoOffsetY)
                } else {
                    val corner = cardW * style.cornerRadiusRatio
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.borderColorArgb
                    }
                    canvas.drawRoundRect(rect, corner, corner, bgPaint)
                    val innerCorner = (corner - cardW * 0.025f).coerceAtLeast(0f)
                    drawCenterCroppedBitmap(canvas, item.bitmap, winRect, innerCorner, item.photoZoom, item.photoOffsetX, item.photoOffsetY)
                }
            }
        }

        // Chin caption (on Polaroids & Editorial Matte)
        if (style.supportsCaption && item.caption.isNotBlank()) {
            drawChinCaption(canvas, item.caption, item.captionFont, rect, winRect, cardW, style, item.borderColorArgb)
        }

        // Subtle selection outline in interactive preview only
        if (isSelected) {
            val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = max(2f, canvasW * 0.0045f)
                color = Color.argb(235, 216, 199, 176)
            }
            val pad = canvasW * 0.008f
            val selRect = RectF(rect.left - pad, rect.top - pad, rect.right + pad, rect.bottom + pad)
            canvas.drawRoundRect(selRect, cardW * 0.02f, cardW * 0.02f, selPaint)
        }

        canvas.restore()
    }

    private fun drawSoftCardShadow(canvas: Canvas, rect: RectF, corner: Float, cardW: Float) {
        val layers = 4
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in layers downTo 1) {
            val spread = cardW * 0.007f * i
            val alpha = 14 + (layers - i) * 7
            shadowPaint.color = Color.argb(alpha, 0, 0, 0)
            val sRect = RectF(
                rect.left - spread * 0.6f,
                rect.top + spread * 0.45f,
                rect.right + spread * 0.6f,
                rect.bottom + spread * 1.25f
            )
            canvas.drawRoundRect(sRect, corner + spread * 0.5f, corner + spread * 0.5f, shadowPaint)
        }
    }

    private fun drawCenterCroppedBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        dest: RectF,
        cornerRadius: Float,
        photoZoom: Float = 1f,
        photoOffsetX: Float = 0f,
        photoOffsetY: Float = 0f
    ) {
        canvas.save()
        if (cornerRadius > 0.5f) {
            val path = Path().apply { addRoundRect(dest, cornerRadius, cornerRadius, Path.Direction.CW) }
            canvas.clipPath(path)
        } else {
            canvas.clipRect(dest)
        }

        val srcAspect = bmp.width.toFloat() / max(1, bmp.height).toFloat()
        val dstAspect = dest.width() / max(1f, dest.height())
        val baseCropW: Float
        val baseCropH: Float
        if (srcAspect > dstAspect) {
            baseCropH = bmp.height.toFloat()
            baseCropW = baseCropH * dstAspect
        } else {
            baseCropW = bmp.width.toFloat()
            baseCropH = baseCropW / dstAspect
        }

        val z = photoZoom.coerceIn(1f, 3f)
        val cropW = (baseCropW / z).roundToInt().coerceIn(1, bmp.width)
        val cropH = (baseCropH / z).roundToInt().coerceIn(1, bmp.height)
        val slackX = (bmp.width - cropW).coerceAtLeast(0)
        val slackY = (bmp.height - cropH).coerceAtLeast(0)

        // photoOffsetX/Y in -1..1 maps linearly within the safe crop slack so no blank edges ever appear
        val x0 = (slackX * 0.5f * (1f - photoOffsetX.coerceIn(-1f, 1f))).roundToInt().coerceIn(0, slackX)
        val y0 = (slackY * 0.5f * (1f - photoOffsetY.coerceIn(-1f, 1f))).roundToInt().coerceIn(0, slackY)
        val srcRect = Rect(x0, y0, x0 + cropW, y0 + cropH)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bmp, srcRect, dest, paint)
        canvas.restore()
    }

    private fun drawInnerBevelShadow(canvas: Canvas, winRect: RectF, size: Float) {
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, winRect.top, 0f, winRect.top + size,
                Color.argb(95, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(winRect.left, winRect.top, winRect.right, winRect.top + size, topPaint)

        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                winRect.left, 0f, winRect.left + size, 0f,
                Color.argb(75, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(winRect.left, winRect.top, winRect.left + size, winRect.bottom, leftPaint)

        val bottomHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 255, 255, 255)
            strokeWidth = max(1f, size * 0.25f)
        }
        canvas.drawLine(winRect.left, winRect.bottom, winRect.right, winRect.bottom, bottomHighlight)
    }

    private fun drawInnerHairlineBorder(canvas: Canvas, winRect: RectF, borderColor: Int) {
        val lum = (Color.red(borderColor) * 0.299 + Color.green(borderColor) * 0.587 + Color.blue(borderColor) * 0.114)
        val lineColor = if (lum > 140) Color.argb(28, 0, 0, 0) else Color.argb(35, 255, 255, 255)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = lineColor
        }
        canvas.drawRect(winRect, p)
    }

    private fun drawFilmSprockets(
        canvas: Canvas,
        rect: RectF,
        cardW: Float,
        cardH: Float,
        bgColor: Int
    ) {
        val lum = Color.red(bgColor) * 0.299 + Color.green(bgColor) * 0.587 + Color.blue(bgColor) * 0.114
        val holeColor = if (lum > 128) Color.argb(220, 20, 20, 24) else Color.argb(230, 242, 240, 235)
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = holeColor }

        val holeW = cardW * 0.055f
        val holeH = cardH * 0.036f
        val count = 11
        val step = (cardH * 0.90f) / count
        val startY = rect.top + cardH * 0.05f + (step - holeH) / 2f
        val leftX = rect.left + cardW * 0.038f
        val rightX = rect.right - cardW * 0.038f - holeW
        val r = holeW * 0.22f

        for (i in 0 until count) {
            val y = startY + i * step
            canvas.drawRoundRect(RectF(leftX, y, leftX + holeW, y + holeH), r, r, holePaint)
            canvas.drawRoundRect(RectF(rightX, y, rightX + holeW, y + holeH), r, r, holePaint)
        }
    }

    private fun drawChinCaption(
        canvas: Canvas,
        text: String,
        fontStyle: CaptionFontStyle,
        cardRect: RectF,
        winRect: RectF,
        cardW: Float,
        style: FrameStyle,
        borderColor: Int
    ) {
        val effectiveBg = if (style.category == FrameCategory.POLAROID_REAL) Color.parseColor("#F5F2EC") else borderColor
        val lum = Color.red(effectiveBg) * 0.299 + Color.green(effectiveBg) * 0.587 + Color.blue(effectiveBg) * 0.114
        val inkColor = if (lum > 135) Color.argb(220, 42, 38, 34) else Color.argb(235, 244, 240, 232)

        val typeface = when (fontStyle) {
            CaptionFontStyle.EDITORIAL -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            CaptionFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            CaptionFontStyle.SERIF_ITALIC -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }

        val chinHeight = cardRect.bottom - winRect.bottom
        val textSize = (chinHeight * 0.28f).coerceIn(cardW * 0.036f, cardW * 0.068f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            letterSpacing = if (fontStyle == CaptionFontStyle.MONO) 0.10f else 0.02f
        }
        val baseline = winRect.bottom + chinHeight * 0.52f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, 0f, baseline, paint)
    }
}
