package com.pix.studio.model

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * Serializable atomic edit delta so every single modification in a photo's history
 * can be toggled ON/OFF independently or deleted, and replayed deterministically onto EditState.
 */
@Serializable
sealed class EditDelta {

    @Serializable
    data class Filter(val filterId: String, val strength: Float) : EditDelta()

    @Serializable
    data class Adjust(val toolName: String, val value: Float) : EditDelta()

    @Serializable
    data class HslBandChange(val bandIndex: Int, val channel: HslChannel) : EditDelta()

    @Serializable
    data class Bokeh(
        val mode: BokehMode,
        val strength: Float,
        val focusX: Float,
        val focusY: Float,
        val focusRadius: Float,
        val tiltAngle: Float
    ) : EditDelta()

    @Serializable
    data class Fisheye(
        val strength: Float,
        val circular: Boolean,
        val centerX: Float,
        val centerY: Float
    ) : EditDelta()

    @Serializable
    data class Crop(
        val aspectRatio: CropAspect,
        val rotationQuarterTurns: Int,
        val flipHorizontal: Boolean,
        val straightenDegrees: Float
    ) : EditDelta()

    @Serializable
    data class DateStamp(val config: DateStampConfig) : EditDelta()

    @Serializable
    data class AutoEnhance(
        val exposure: Float,
        val contrast: Float,
        val highlights: Float,
        val shadows: Float,
        val temperature: Float,
        val tint: Float,
        val clarity: Float,
        val sharpness: Float,
        val vibrance: Float
    ) : EditDelta()

    @Serializable
    data class RecipeApplied(val recipeName: String, val state: EditState) : EditDelta()
}

@Serializable
data class EditHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val category: String,
    val delta: EditDelta,
    val enabled: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis()
)

object EditHistoryEngine {

    fun recomputeEditState(
        entries: List<EditHistoryEntry>,
        baseState: EditState = EditState.DEFAULT
    ): EditState {
        var state = baseState
        for (entry in entries) {
            if (!entry.enabled) continue
            state = applyDelta(state, entry.delta)
        }
        return state
    }

    fun applyDelta(state: EditState, delta: EditDelta): EditState = when (delta) {
        is EditDelta.Filter -> state.copy(
            filterId = delta.filterId,
            filterStrength = delta.strength.coerceIn(0f, 1f)
        )
        is EditDelta.Adjust -> {
            val tool = AdjustTool.entries.firstOrNull { it.name == delta.toolName }
            tool?.set(state, delta.value) ?: state
        }
        is EditDelta.HslBandChange -> {
            val list = state.normalizedHsl().toMutableList()
            if (delta.bandIndex in list.indices) {
                list[delta.bandIndex] = delta.channel
            }
            state.copy(hsl = list)
        }
        is EditDelta.Bokeh -> state.copy(
            bokehMode = delta.mode,
            bokehStrength = delta.strength.coerceIn(0f, 1f),
            bokehFocusX = delta.focusX.coerceIn(0f, 1f),
            bokehFocusY = delta.focusY.coerceIn(0f, 1f),
            bokehFocusRadius = delta.focusRadius,
            bokehTiltAngle = delta.tiltAngle
        )
        is EditDelta.Fisheye -> state.copy(
            fisheyeStrength = delta.strength.coerceIn(0f, 1f),
            fisheyeCircular = delta.circular,
            fisheyeCenterX = delta.centerX.coerceIn(0.12f, 0.88f),
            fisheyeCenterY = delta.centerY.coerceIn(0.12f, 0.88f)
        )
        is EditDelta.Crop -> state.copy(
            aspectRatio = delta.aspectRatio,
            rotationQuarterTurns = ((delta.rotationQuarterTurns % 4) + 4) % 4,
            flipHorizontal = delta.flipHorizontal,
            straightenDegrees = delta.straightenDegrees
        )
        is EditDelta.DateStamp -> state.copy(dateStamp = delta.config)
        is EditDelta.AutoEnhance -> state.copy(
            exposure = delta.exposure,
            contrast = delta.contrast,
            highlights = delta.highlights,
            shadows = delta.shadows,
            temperature = delta.temperature,
            tint = delta.tint,
            clarity = delta.clarity,
            sharpness = delta.sharpness,
            vibrance = delta.vibrance
        )
        is EditDelta.RecipeApplied -> state.applyRecipe(delta.state)
    }

    /**
     * Infers a clean human-readable history entry by comparing [prev] and [next] EditState.
     */
    fun inferEntry(prev: EditState, next: EditState): EditHistoryEntry? {
        if (prev == next) return null
        if (prev.filterId != next.filterId || (prev.filterStrength != next.filterStrength && next.filterId != "none")) {
            val fName = CameraFilters.findById(next.filterId).name
            val pct = (next.filterStrength * 100).toInt()
            return EditHistoryEntry(
                label = if (next.filterId == "none") "Filtro removido" else "Filtro $fName ($pct%)",
                category = "Filtro",
                delta = EditDelta.Filter(next.filterId, next.filterStrength)
            )
        }
        for (tool in AdjustTool.entries) {
            val ov = tool.get(prev)
            val nv = tool.get(next)
            if (kotlin.math.abs(ov - nv) > 0.001f) {
                val disp = (nv * 100f).toInt()
                val sign = if (disp > 0 && tool.min < 0f) "+" else ""
                return EditHistoryEntry(
                    label = "${tool.label} $sign$disp",
                    category = tool.category.label,
                    delta = EditDelta.Adjust(tool.name, nv)
                )
            }
        }
        val prevHsl = prev.normalizedHsl()
        val nextHsl = next.normalizedHsl()
        for (i in 0 until 8) {
            if (prevHsl[i] != nextHsl[i]) {
                return EditHistoryEntry(
                    label = "HSL ${HslBand.NAMES[i]}",
                    category = "HSL",
                    delta = EditDelta.HslBandChange(i, nextHsl[i])
                )
            }
        }
        if (prev.bokehMode != next.bokehMode ||
            prev.bokehStrength != next.bokehStrength ||
            prev.bokehFocusX != next.bokehFocusX ||
            prev.bokehFocusY != next.bokehFocusY
        ) {
            return EditHistoryEntry(
                label = "Bokeh ${next.bokehMode.label}",
                category = "Óptica",
                delta = EditDelta.Bokeh(
                    mode = next.bokehMode,
                    strength = next.bokehStrength,
                    focusX = next.bokehFocusX,
                    focusY = next.bokehFocusY,
                    focusRadius = next.bokehFocusRadius,
                    tiltAngle = next.bokehTiltAngle
                )
            )
        }
        if (prev.fisheyeStrength != next.fisheyeStrength ||
            prev.fisheyeCircular != next.fisheyeCircular ||
            prev.fisheyeCenterX != next.fisheyeCenterX ||
            prev.fisheyeCenterY != next.fisheyeCenterY
        ) {
            val pct = (next.fisheyeStrength * 100).toInt()
            val modeLbl = if (next.fisheyeCircular) "Circular" else "Cheia"
            return EditHistoryEntry(
                label = "Fisheye $modeLbl $pct%",
                category = "Óptica",
                delta = EditDelta.Fisheye(
                    strength = next.fisheyeStrength,
                    circular = next.fisheyeCircular,
                    centerX = next.fisheyeCenterX,
                    centerY = next.fisheyeCenterY
                )
            )
        }
        if (prev.aspectRatio != next.aspectRatio ||
            prev.rotationQuarterTurns != next.rotationQuarterTurns ||
            prev.flipHorizontal != next.flipHorizontal ||
            prev.straightenDegrees != next.straightenDegrees
        ) {
            return EditHistoryEntry(
                label = "Recorte ${next.aspectRatio.label}",
                category = "Recorte",
                delta = EditDelta.Crop(
                    aspectRatio = next.aspectRatio,
                    rotationQuarterTurns = next.rotationQuarterTurns,
                    flipHorizontal = next.flipHorizontal,
                    straightenDegrees = next.straightenDegrees
                )
            )
        }
        if (prev.dateStamp != next.dateStamp) {
            return EditHistoryEntry(
                label = if (next.dateStamp.enabled) "Data (${next.dateStamp.font.label})" else "Data removida",
                category = "Data",
                delta = EditDelta.DateStamp(next.dateStamp)
            )
        }
        return null
    }
}

/**
 * Persists per-photo edit history (up to 100 entries per photo) in app filesDir.
 */
class EditHistoryRepository(context: Context) {
    private val dir = File(context.filesDir, "edit_history").apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun fileFor(key: String): File {
        val digest = MessageDigest.getInstance("SHA-1").digest(key.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(20)
        return File(dir, "h_$hex.json")
    }

    fun load(photoKey: String): List<EditHistoryEntry> {
        if (photoKey.isBlank()) return emptyList()
        return try {
            val f = fileFor(photoKey)
            if (!f.exists()) emptyList()
            else json.decodeFromString<List<EditHistoryEntry>>(f.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(photoKey: String, entries: List<EditHistoryEntry>) {
        if (photoKey.isBlank()) return
        try {
            val trimmed = if (entries.size > MAX_ENTRIES) entries.takeLast(MAX_ENTRIES) else entries
            fileFor(photoKey).writeText(json.encodeToString(trimmed), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    fun delete(photoKey: String) {
        if (photoKey.isBlank()) return
        try {
            fileFor(photoKey).delete()
        } catch (_: Exception) {
        }
    }

    companion object {
        const val MAX_ENTRIES = 100
    }
}
