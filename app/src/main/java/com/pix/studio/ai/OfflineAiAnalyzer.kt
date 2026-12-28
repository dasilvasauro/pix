package com.pix.studio.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.pix.studio.model.EditState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class DetectedSubject(
    val id: Int,
    val label: String,
    val confidence: Float,
    val boundsNormalized: RectF // 0..1 left, top, right, bottom
)

data class AiAnalysisResult(
    val subjectMaskBitmap: Bitmap?,
    val detectedObjects: List<DetectedSubject>,
    val sceneLabels: List<String>,
    val hasPerson: Boolean,
    val suggestedFilterId: String,
    val suggestedFilterName: String,
    val suggestedReason: String,
    val autoEnhanceDeltas: EditState
)

/**
 * 100% offline bundled on-device AI analyzer powered by ML Kit:
 *  - Selfie Segmentation (foreground person matte)
 *  - Object Detection & Classification (multi-object boxes + synthetic soft focus mask fallback)
 *  - Image Labeling (scene classification + smart camera preset recommendation)
 *  - RGB Histogram Auto-Enhance (auto-exposure, contrast balance, gentle WB)
 */
class OfflineAiAnalyzer {

    private val objectDetector by lazy {
        val opts = ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
        ObjectDetection.getClient(opts)
    }

    private val selfieSegmenter by lazy {
        val opts = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(opts)
    }

    private val imageLabeler by lazy {
        val opts = ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.58f)
            .build()
        ImageLabeling.getClient(opts)
    }

    suspend fun analyze(source: Bitmap): AiAnalysisResult = withContext(Dispatchers.Default) {
        val scale = min(1f, 640f / max(source.width, source.height).toFloat())
        val smallW = max(64, (source.width * scale).roundToInt())
        val smallH = max(64, (source.height * scale).roundToInt())
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val inputImage = InputImage.fromBitmap(small, 0)

        val result = coroutineScope {
            val objectsDeferred = async { runObjectDetection(inputImage, smallW, smallH) }
            val segDeferred = async { runSegmentation(inputImage) }
            val labelsDeferred = async { runImageLabeling(inputImage) }
            val enhanceDeferred = async { computeAutoEnhance(small) }

            val objects = objectsDeferred.await()
            val (segMask, hasPerson) = segDeferred.await()
            val labels = labelsDeferred.await()
            val autoEnhance = enhanceDeferred.await()

            // If no person detected by Selfie Segmentation, synthesize a soft optical mask
            // around the primary detected object so AI Bokeh works on pets, food, flowers & products!
            val finalMask = segMask ?: objects.firstOrNull()?.let { obj ->
                buildObjectSoftMask(smallW, smallH, obj.boundsNormalized)
            }

            val suggestion = recommendFilter(labels, hasPerson, objects)

            AiAnalysisResult(
                subjectMaskBitmap = finalMask,
                detectedObjects = objects,
                sceneLabels = labels,
                hasPerson = hasPerson,
                suggestedFilterId = suggestion.first,
                suggestedFilterName = suggestion.second,
                suggestedReason = suggestion.third,
                autoEnhanceDeltas = autoEnhance
            )
        }

        if (small !== source) small.recycle()
        result
    }

    private suspend fun runObjectDetection(
        image: InputImage,
        w: Int,
        h: Int
    ): List<DetectedSubject> {
        val detected = awaitTaskOrNull(objectDetector.process(image)) ?: return emptyList()
        return detected.mapIndexed { idx, obj ->
            val box = obj.boundingBox
            val topLabel = obj.labels.maxByOrNull { it.confidence }
            val localized = localizeLabel(topLabel?.text ?: "Objeto")
            DetectedSubject(
                id = idx,
                label = localized,
                confidence = topLabel?.confidence ?: 0.72f,
                boundsNormalized = RectF(
                    (box.left.toFloat() / w).coerceIn(0f, 1f),
                    (box.top.toFloat() / h).coerceIn(0f, 1f),
                    (box.right.toFloat() / w).coerceIn(0f, 1f),
                    (box.bottom.toFloat() / h).coerceIn(0f, 1f)
                )
            )
        }
    }

    private suspend fun runSegmentation(image: InputImage): Pair<Bitmap?, Boolean> {
        val mask = awaitTaskOrNull(selfieSegmenter.process(image)) ?: return null to false
        val mw = mask.width
        val mh = mask.height
        val buf = mask.buffer
        buf.order(ByteOrder.nativeOrder())
        buf.rewind()

        val pixels = IntArray(mw * mh)
        var fgCount = 0
        val total = mw * mh
        for (i in 0 until total) {
            val conf = buf.getFloat().coerceIn(0f, 1f)
            if (conf > 0.55f) fgCount++
            val a = (conf * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or 0x00FFFFFF
        }

        val coverage = fgCount.toFloat() / max(total, 1).toFloat()
        if (coverage < 0.025f) {
            return null to false
        }
        val bmp = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, mw, 0, 0, mw, mh)
        return bmp to true
    }

    private suspend fun runImageLabeling(image: InputImage): List<String> {
        val labels = awaitTaskOrNull(imageLabeler.process(image)) ?: return emptyList()
        return labels
            .sortedByDescending { it.confidence }
            .take(5)
            .map { localizeLabel(it.text) }
            .distinct()
    }

    private fun buildObjectSoftMask(w: Int, h: Int, normBox: RectF): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = normBox.centerX() * w
        val cy = normBox.centerY() * h
        val rx = max(normBox.width() * w * 0.72f, 24f)
        val ry = max(normBox.height() * h * 0.72f, 24f)
        val radius = max(rx, ry)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(rx / radius, ry / radius)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0f, 0f, radius,
                intArrayOf(
                    Color.argb(255, 255, 255, 255),
                    Color.argb(235, 255, 255, 255),
                    Color.argb(0, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(0f, 0f, radius, paint)
        canvas.restore()
        return bmp
    }

    private fun computeAutoEnhance(bitmap: Bitmap): EditState {
        val w = bitmap.width
        val h = bitmap.height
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

        val exposureFix = ((0.50 - meanLum) * 0.72).toFloat().coerceIn(-0.28f, 0.34f)
        val spread = (p95 - p05) / 255f
        val contrastFix = if (spread < 0.62f) ((0.65f - spread) * 0.45f).coerceIn(0f, 0.24f) else -0.04f
        val shadowLift = if (p05 < 18) 0.20f else if (p05 < 32) 0.12f else 0.04f
        val highlightRecover = if (p95 > 240) -0.22f else if (p95 > 224) -0.14f else -0.06f

        // Gentle gray-world color balance neutralization (limited so sunset shots stay warm)
        val rAvg = rSum / count
        val gAvg = gSum / count
        val bAvg = bSum / count
        val wbDiff = ((bAvg - rAvg) / 255.0).toFloat()
        val tempFix = (wbDiff * 0.26f).coerceIn(-0.12f, 0.12f)
        val tintFix = (((rAvg + bAvg) * 0.5 - gAvg) / 255.0).toFloat().let { (-it * 0.18f).coerceIn(-0.08f, 0.08f) }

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

    private fun recommendFilter(
        labels: List<String>,
        hasPerson: Boolean,
        objects: List<DetectedSubject>
    ): Triple<String, String, String> {
        val joined = (labels + objects.map { it.label }).joinToString(" ").lowercase()
        return when {
            hasPerson -> Triple(
                "iphone",
                "iPhone",
                "Retrato detectado — ciência de cor natural com tons de pele equilibrados."
            )
            joined.contains("comida") || joined.contains("bebida") || joined.contains("café") -> Triple(
                "iphone_amber",
                "iPhone Amber",
                "Gastronomia detectada — realce âmbar apetitoso e contraste quente."
            )
            joined.contains("noite") || joined.contains("luz") || joined.contains("neon") -> Triple(
                "cinestill_800t",
                "CineStill 800T",
                "Cena noturna detectada — sombras cinematográficas em tungstênio."
            )
            joined.contains("planta") || joined.contains("flor") || joined.contains("natureza") || joined.contains("céu") -> Triple(
                "classic_chrome",
                "Classic Chrome",
                "Natureza detectada — verdes editoriais suaves e azuis profundos."
            )
            else -> Triple(
                "iphone",
                "iPhone",
                "Equilíbrio Photonic Engine para realçar luz, pele e contraste natural."
            )
        }
    }

    private fun localizeLabel(raw: String): String = when (raw.lowercase()) {
        "fashion good" -> "Moda"
        "home good" -> "Objeto"
        "food" -> "Comida"
        "place" -> "Lugar"
        "plant" -> "Planta"
        "smile" -> "Sorriso"
        "person", "human" -> "Pessoa"
        "sky" -> "Céu"
        "flower" -> "Flor"
        "dog" -> "Cachorro"
        "cat" -> "Gato"
        "pet" -> "Pet"
        "sunset", "sunrise" -> "Pôr do Sol"
        "beach" -> "Praia"
        "car", "vehicle" -> "Veículo"
        "architecture", "building" -> "Arquitetura"
        "coffee", "drink", "beverage" -> "Bebida"
        "night" -> "Noite"
        "portrait" -> "Retrato"
        "nature", "tree", "forest" -> "Natureza"
        "light" -> "Luz"
        else -> raw
    }

    private suspend fun <T> awaitTaskOrNull(task: Task<T>): T? =
        suspendCancellableCoroutine { cont ->
            task
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
                .addOnCanceledListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    fun close() {
        try { objectDetector.close() } catch (_: Exception) {}
        try { selfieSegmenter.close() } catch (_: Exception) {}
        try { imageLabeler.close() } catch (_: Exception) {}
    }
}
