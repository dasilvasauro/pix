package com.pix.studio

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pix.studio.collage.CollageRenderer
import com.pix.studio.collage.ColorPaletteExtractor
import com.pix.studio.engine.AutoEnhanceAnalyzer
import com.pix.studio.engine.GpuPhotoEngine
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.model.AccentOption
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.CaptionFontStyle
import com.pix.studio.model.CollageAspect
import com.pix.studio.model.CollageItem
import com.pix.studio.model.CollageLayoutMode
import com.pix.studio.model.CollageState
import com.pix.studio.model.EditState
import com.pix.studio.model.FrameStyle
import com.pix.studio.model.PixPreferences
import com.pix.studio.model.Recipe
import com.pix.studio.model.RecipeRepository
import com.pix.studio.util.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

enum class PixDestination {
    HOME,
    EDITOR,
    COLLAGE,
    SETTINGS
}

data class PixUiState(
    val destination: PixDestination = PixDestination.HOME,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val accentOption: AccentOption = AccentOption.SYSTEM,

    // Editor state
    val sourceBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val filterThumbnails: Map<String, Bitmap> = emptyMap(),
    val editState: EditState = EditState.DEFAULT,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isLoadingImage: Boolean = false,
    val isExporting: Boolean = false,

    // Recipes
    val recipes: List<Recipe> = emptyList(),
    val pendingRecipeToApply: Recipe? = null,

    // Collage state
    val collageState: CollageState = CollageState(),
    val extractedColors: List<Int> = emptyList(),
    val isExportingCollage: Boolean = false,

    // Ephemeral toast message
    val statusMessage: String? = null
)

class PixViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PixPreferences(application)
    val feedback = AsmrFeedbackEngine(application).apply {
        soundEnabled = prefs.soundEnabled
        hapticsEnabled = prefs.hapticsEnabled
    }
    val collageRenderer = CollageRenderer(application)
    private val gpuEngine = GpuPhotoEngine()
    private val recipeRepository = RecipeRepository(application)

    private val _uiState = MutableStateFlow(
        PixUiState(
            soundEnabled = prefs.soundEnabled,
            hapticsEnabled = prefs.hapticsEnabled,
            accentOption = prefs.accentOption,
            recipes = recipeRepository.loadAll()
        )
    )
    val uiState: StateFlow<PixUiState> = _uiState.asStateFlow()

    // Pre-downscaled bitmap used during active slider drags for real-time 60fps-feel rendering
    private var interactiveSourceBitmap: Bitmap? = null

    // Conflated non-cancelling GPU render trigger (false = fast interactive 720px, true = crisp 1440px)
    private val renderRequests = MutableSharedFlow<Boolean>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val undoStack = ArrayDeque<EditState>()
    private val redoStack = ArrayDeque<EditState>()
    private var thumbJob: Job? = null
    private var messageJob: Job? = null
    private var lastCommittedState: EditState = EditState.DEFAULT

    init {
        viewModelScope.launch {
            renderRequests.collect { highRes ->
                val fullSrc = _uiState.value.sourceBitmap ?: return@collect
                val targetState = _uiState.value.editState
                val useInteractive = !highRes && interactiveSourceBitmap != null
                val src = if (useInteractive) interactiveSourceBitmap!! else fullSrc
                val maxDim = if (highRes) 1440 else 720
                val rendered = gpuEngine.render(
                    source = src,
                    state = targetState,
                    maxDimension = maxDim
                )
                // Only drop frame if a brand-new photo replaced sourceBitmap
                if (_uiState.value.sourceBitmap === fullSrc) {
                    _uiState.update { it.copy(previewBitmap = rendered) }
                }
            }
        }
    }

    private fun prepareInteractiveBitmap(source: Bitmap): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= 768) return source
        val s = 768f / largest.toFloat()
        val w = max(16, (source.width * s).roundToInt())
        val h = max(16, (source.height * s).roundToInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun requestRender(highRes: Boolean) {
        renderRequests.tryEmit(highRes)
    }

    fun navigate(destination: PixDestination) {
        feedback.playUiPop()
        _uiState.update { it.copy(destination = destination) }
    }

    fun setAccentOption(option: AccentOption) {
        feedback.playUiPop()
        prefs.accentOption = option
        _uiState.update { it.copy(accentOption = option) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        feedback.soundEnabled = next
        prefs.soundEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) feedback.playUiPop()
        showMessage(if (next) "Sons ativados" else "Sons desativados")
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        feedback.hapticsEnabled = next
        prefs.hapticsEnabled = next
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) feedback.playDialTick(1f)
    }

    private fun showMessage(text: String) {
        messageJob?.cancel()
        _uiState.update { it.copy(statusMessage = text) }
        messageJob = viewModelScope.launch {
            delay(2400)
            _uiState.update { current ->
                if (current.statusMessage == text) current.copy(statusMessage = null) else current
            }
        }
    }

    // --- Photo Loading & Editor ---

    fun openPhotoForEdit(uri: Uri, recipeToApply: Recipe? = _uiState.value.pendingRecipeToApply) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingImage = true,
                    destination = PixDestination.EDITOR,
                    pendingRecipeToApply = null
                )
            }
            val bmp = ImageIo.loadBitmapWithExif(getApplication(), uri, maxDimension = 2560)
            if (bmp == null) {
                _uiState.update { it.copy(isLoadingImage = false, destination = PixDestination.HOME) }
                showMessage("Não foi possível abrir esta foto.")
                return@launch
            }
            interactiveSourceBitmap = withContext(Dispatchers.Default) {
                prepareInteractiveBitmap(bmp)
            }
            val initialEdit = recipeToApply?.editState?.withoutGeometry() ?: EditState.DEFAULT
            undoStack.clear()
            redoStack.clear()
            lastCommittedState = initialEdit

            _uiState.update {
                it.copy(
                    sourceBitmap = bmp,
                    previewBitmap = bmp,
                    editState = initialEdit,
                    filterThumbnails = emptyMap(),
                    canUndo = false,
                    canRedo = false,
                    isLoadingImage = false
                )
            }
            feedback.playShutter()
            requestRender(highRes = true)
            generateFilterThumbnails(interactiveSourceBitmap ?: bmp)
            if (recipeToApply != null) {
                showMessage("Receita \"${recipeToApply.name}\" aplicada")
            }
        }
    }

    fun selectRecipeFromHome(recipe: Recipe) {
        feedback.playUiPop()
        _uiState.update { it.copy(pendingRecipeToApply = recipe) }
    }

    fun updateEditState(transform: (EditState) -> EditState, commitHistory: Boolean = false) {
        val current = _uiState.value.editState
        val next = transform(current)
        if (next == current) return
        if (commitHistory) {
            pushUndoSnapshot(lastCommittedState)
            lastCommittedState = next
        }
        _uiState.update {
            it.copy(
                editState = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        // Interactive drags render fast 720px frames immediately without cancelling previous GPU frame
        requestRender(highRes = commitHistory)
    }

    fun commitCurrentEdit() {
        val cur = _uiState.value.editState
        if (cur != lastCommittedState) {
            pushUndoSnapshot(lastCommittedState)
            lastCommittedState = cur
            _uiState.update {
                it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
            }
        }
        // Upgrade preview to crisp 1440px once finger releases slider
        requestRender(highRes = true)
    }

    private fun pushUndoSnapshot(snapshot: EditState) {
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.addLast(snapshot)
        while (undoStack.size > 35) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        feedback.playDialTick(0.85f)
        val cur = _uiState.value.editState
        redoStack.addLast(cur)
        val prev = undoStack.removeLast()
        lastCommittedState = prev
        _uiState.update {
            it.copy(
                editState = prev,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        requestRender(highRes = true)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        feedback.playDialTick(0.95f)
        val cur = _uiState.value.editState
        undoStack.addLast(cur)
        val next = redoStack.removeLast()
        lastCommittedState = next
        _uiState.update {
            it.copy(
                editState = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        requestRender(highRes = true)
    }

    fun resetEdits() {
        feedback.playDialZero()
        updateEditState({ EditState.DEFAULT }, commitHistory = true)
        showMessage("Ajustes restaurados")
    }

    fun applyAutoEnhance() {
        val source = _uiState.value.sourceBitmap ?: return
        viewModelScope.launch {
            val deltas = withContext(Dispatchers.Default) {
                AutoEnhanceAnalyzer.analyze(source)
            }
            feedback.playShutter()
            updateEditState({ cur ->
                cur.copy(
                    exposure = deltas.exposure,
                    contrast = deltas.contrast,
                    highlights = deltas.highlights,
                    shadows = deltas.shadows,
                    temperature = deltas.temperature,
                    tint = deltas.tint,
                    clarity = deltas.clarity,
                    sharpness = deltas.sharpness,
                    vibrance = deltas.vibrance
                )
            }, commitHistory = true)
            showMessage("Auto-equilíbrio aplicado")
        }
    }

    private fun generateFilterThumbnails(source: Bitmap) {
        thumbJob?.cancel()
        thumbJob = viewModelScope.launch {
            val map = LinkedHashMap<String, Bitmap>()
            for (preset in CameraFilters.ALL) {
                val thumb = gpuEngine.renderThumbnail(source, preset, size = 152)
                map[preset.id] = thumb
                if (map.size % 3 == 0 || map.size == CameraFilters.ALL.size) {
                    _uiState.update { it.copy(filterThumbnails = map.toMap()) }
                }
            }
        }
    }

    // --- Recipes ---

    fun saveRecipe(name: String, tag: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val recipe = Recipe(
            name = cleanName,
            tag = tag.trim().ifEmpty { "Autoral" },
            editState = _uiState.value.editState.withoutGeometry()
        )
        val updated = recipeRepository.saveUserRecipe(recipe)
        feedback.playPolaroidSnap()
        _uiState.update { it.copy(recipes = updated) }
        showMessage("Receita \"$cleanName\" salva!")
    }

    fun applyRecipe(recipe: Recipe) {
        feedback.playShutter()
        updateEditState({ cur -> cur.applyRecipe(recipe.editState) }, commitHistory = true)
        showMessage("Receita \"${recipe.name}\" aplicada")
    }

    fun deleteRecipe(id: String) {
        feedback.playUiPop()
        val updated = recipeRepository.deleteRecipe(id)
        _uiState.update { it.copy(recipes = updated) }
        showMessage("Receita removida")
    }

    fun importRecipeCode(code: String): Boolean {
        val parsed = recipeRepository.importFromCode(code) ?: return false
        val updated = recipeRepository.saveUserRecipe(parsed)
        feedback.playPolaroidSnap()
        _uiState.update { it.copy(recipes = updated) }
        showMessage("Receita \"${parsed.name}\" importada!")
        return true
    }

    // --- Export & Handoff to Collage ---

    fun exportEditedPhoto(shareAfter: Boolean = false) {
        val source = _uiState.value.sourceBitmap ?: return
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            feedback.playShutter()
            val fullRes = gpuEngine.render(
                source = source,
                state = _uiState.value.editState,
                maxDimension = 3200
            )
            val uri = ImageIo.saveToGallery(getApplication(), fullRes, prefix = "PIX")
            _uiState.update { it.copy(isExporting = false) }
            if (uri != null) {
                showMessage("Foto salva em Imagens/PIX")
                if (shareAfter) {
                    ImageIo.shareBitmap(getApplication(), fullRes)
                }
            } else {
                showMessage("Erro ao salvar na galeria")
            }
        }
    }

    fun sendEditedPhotoToCollage() {
        val source = _uiState.value.sourceBitmap ?: return
        viewModelScope.launch {
            feedback.playPolaroidSnap()
            val rendered = gpuEngine.render(
                source = source,
                state = _uiState.value.editState,
                maxDimension = 1800
            )
            addBitmapsToCollage(listOf(rendered))
            _uiState.update { it.copy(destination = PixDestination.COLLAGE) }
            showMessage("Adicionada à colagem")
        }
    }

    // --- Collage & Polaroid Studio ---

    fun openCollageWithUris(uris: List<Uri>) {
        if (uris.isEmpty()) {
            _uiState.update { it.copy(destination = PixDestination.COLLAGE) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(destination = PixDestination.COLLAGE) }
            val loaded = uris.take(8).mapNotNull { uri ->
                ImageIo.loadBitmapWithExif(getApplication(), uri, maxDimension = 1600)
            }
            if (loaded.isNotEmpty()) {
                feedback.playPolaroidSnap()
                addBitmapsToCollage(loaded)
            }
        }
    }

    private suspend fun addBitmapsToCollage(bitmaps: List<Bitmap>) {
        val current = _uiState.value.collageState
        val baseIndex = current.items.size
        val defaultFrames = listOf(
            FrameStyle.REAL_POLAROID_CLASSIC,
            FrameStyle.REAL_POLAROID_MINI,
            FrameStyle.REAL_POLAROID_VINTAGE,
            FrameStyle.REAL_POLAROID_WIDE
        )
        val newItems = bitmaps.mapIndexed { i, bmp ->
            val idx = baseIndex + i
            val offset = idx % 4
            val initX = when {
                baseIndex == 0 && bitmaps.size == 1 -> 0.5f
                else -> 0.34f + (offset % 2) * 0.32f
            }
            val initY = when {
                baseIndex == 0 && bitmaps.size == 1 -> 0.5f
                else -> 0.36f + (offset / 2) * 0.28f
            }
            val rot = when {
                baseIndex == 0 && bitmaps.size == 1 -> 0f
                offset % 2 == 0 -> -5.5f + offset
                else -> 5.0f - offset
            }
            val style = defaultFrames[idx % defaultFrames.size]
            CollageItem(
                id = UUID.randomUUID().toString(),
                bitmap = bmp,
                x = initX,
                y = initY,
                scale = if (baseIndex == 0 && bitmaps.size == 1) 0.78f else 0.54f,
                rotationDeg = rot,
                zIndex = idx,
                frameStyle = style
            )
        }
        val combined = current.items + newItems
        val arranged = if (current.layoutMode != CollageLayoutMode.FREEFORM) {
            collageRenderer.applyLayoutPreset(combined, current.layoutMode)
        } else combined

        val palette = withContext(Dispatchers.Default) {
            ColorPaletteExtractor.extractPalette(arranged.map { it.bitmap })
        }
        _uiState.update {
            it.copy(
                collageState = current.copy(
                    items = arranged,
                    selectedItemId = newItems.lastOrNull()?.id ?: current.selectedItemId
                ),
                extractedColors = palette
            )
        }
    }

    fun selectCollageItem(id: String?) {
        _uiState.update { st ->
            val maxZ = st.collageState.items.maxOfOrNull { it.zIndex } ?: 0
            val updated = if (id != null) {
                st.collageState.items.map { item ->
                    if (item.id == id && item.zIndex < maxZ) item.copy(zIndex = maxZ + 1) else item
                }
            } else st.collageState.items
            st.copy(
                collageState = st.collageState.copy(
                    items = updated,
                    selectedItemId = id
                )
            )
        }
    }

    fun transformCollageItem(
        id: String,
        dxNorm: Float,
        dyNorm: Float,
        scaleFactor: Float,
        newRotationDeg: Float
    ) {
        _uiState.update { st ->
            val updated = st.collageState.items.map { item ->
                if (item.id != id) item else {
                    item.copy(
                        x = (item.x + dxNorm).coerceIn(0.05f, 0.95f),
                        y = (item.y + dyNorm).coerceIn(0.05f, 0.95f),
                        scale = (item.scale * scaleFactor).coerceIn(0.24f, 1.25f),
                        rotationDeg = newRotationDeg
                    )
                }
            }
            st.copy(collageState = st.collageState.copy(items = updated))
        }
    }

    fun setSelectedRotation(degrees: Float) {
        val wrapped = ((degrees + 180f) % 360f + 360f) % 360f - 180f
        updateSelectedCollageItem { it.copy(rotationDeg = wrapped) }
    }

    fun adjustSelectedPhotoFraming(dx: Float, dy: Float, zoomFactor: Float) {
        updateSelectedCollageItem { item ->
            val nextZoom = (item.photoZoom * zoomFactor).coerceIn(1f, 3f)
            item.copy(
                photoZoom = nextZoom,
                photoOffsetX = (item.photoOffsetX + dx).coerceIn(-1f, 1f),
                photoOffsetY = (item.photoOffsetY + dy).coerceIn(-1f, 1f)
            )
        }
    }

    fun setSelectedPhotoZoom(zoom: Float) {
        updateSelectedCollageItem { it.copy(photoZoom = zoom.coerceIn(1f, 3f)) }
    }

    fun resetSelectedPhotoFraming() {
        feedback.playDialZero()
        updateSelectedCollageItem {
            it.copy(photoZoom = 1f, photoOffsetX = 0f, photoOffsetY = 0f)
        }
    }

    fun setSelectedFrameStyle(style: FrameStyle) {
        feedback.playPolaroidSnap()
        updateSelectedCollageItem { it.copy(frameStyle = style) }
    }

    fun setSelectedBorderColor(colorArgb: Int) {
        updateSelectedCollageItem { it.copy(borderColorArgb = colorArgb) }
    }

    fun setSelectedCaption(caption: String, font: CaptionFontStyle? = null) {
        updateSelectedCollageItem {
            it.copy(caption = caption, captionFont = font ?: it.captionFont)
        }
    }

    fun toggleSelectedShadow() {
        feedback.playUiPop()
        updateSelectedCollageItem { it.copy(showShadow = !it.showShadow) }
    }

    fun removeSelectedCollageItem() {
        val sel = _uiState.value.collageState.selectedItemId ?: return
        feedback.playUiPop()
        _uiState.update { st ->
            val remaining = st.collageState.items.filterNot { it.id == sel }
            st.copy(
                collageState = st.collageState.copy(
                    items = remaining,
                    selectedItemId = remaining.lastOrNull()?.id
                )
            )
        }
    }

    fun setCollageBackground(colorArgb: Int) {
        _uiState.update { st ->
            st.copy(collageState = st.collageState.copy(backgroundColorArgb = colorArgb))
        }
    }

    fun setCollageAspect(aspect: CollageAspect) {
        feedback.playUiPop()
        _uiState.update { st ->
            st.copy(collageState = st.collageState.copy(aspect = aspect))
        }
    }

    fun setCollageLayout(mode: CollageLayoutMode) {
        feedback.playPolaroidSnap()
        _uiState.update { st ->
            val arranged = collageRenderer.applyLayoutPreset(st.collageState.items, mode)
            st.copy(
                collageState = st.collageState.copy(
                    layoutMode = mode,
                    items = arranged
                )
            )
        }
    }

    fun exportCollage(shareAfter: Boolean = false) {
        val state = _uiState.value.collageState
        if (state.items.isEmpty() || _uiState.value.isExportingCollage) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingCollage = true) }
            feedback.playShutter()
            val bmp = withContext(Dispatchers.Default) {
                collageRenderer.renderCollage(state, targetWidth = 2160, highlightSelectedId = null)
            }
            val uri = ImageIo.saveToGallery(getApplication(), bmp, prefix = "PIX_Collage")
            _uiState.update { it.copy(isExportingCollage = false) }
            if (uri != null) {
                showMessage("Colagem salva em Imagens/PIX")
                if (shareAfter) ImageIo.shareBitmap(getApplication(), bmp)
            } else {
                showMessage("Erro ao exportar colagem")
            }
        }
    }

    private fun updateSelectedCollageItem(transform: (CollageItem) -> CollageItem) {
        _uiState.update { st ->
            val sel = st.collageState.selectedItemId ?: st.collageState.items.lastOrNull()?.id
                ?: return@update st
            val updated = st.collageState.items.map { item ->
                if (item.id == sel) transform(item) else item
            }
            st.copy(collageState = st.collageState.copy(items = updated, selectedItemId = sel))
        }
    }

    internal fun loadBitmapForTesting(bitmap: Bitmap) {
        interactiveSourceBitmap = prepareInteractiveBitmap(bitmap)
        undoStack.clear()
        redoStack.clear()
        lastCommittedState = EditState.DEFAULT
        _uiState.update {
            it.copy(
                sourceBitmap = bitmap,
                previewBitmap = bitmap,
                editState = EditState.DEFAULT,
                filterThumbnails = emptyMap(),
                canUndo = false,
                canRedo = false,
                isLoadingImage = false,
                destination = PixDestination.EDITOR
            )
        }
        requestRender(highRes = true)
        generateFilterThumbnails(interactiveSourceBitmap ?: bitmap)
    }

    internal fun loadCollageForTesting(bitmaps: List<Bitmap>) {
        if (bitmaps.isEmpty()) return
        val items = mutableListOf<CollageItem>()
        items.add(
            CollageItem(
                id = "test_real_classic",
                bitmap = bitmaps[0],
                x = 0.36f,
                y = 0.37f,
                scale = 0.62f,
                rotationDeg = -5.2f,
                zIndex = 0,
                frameStyle = FrameStyle.REAL_POLAROID_CLASSIC,
                showShadow = true
            )
        )
        if (bitmaps.size >= 2) {
            items.add(
                CollageItem(
                    id = "test_flat_rose",
                    bitmap = bitmaps[1],
                    x = 0.66f,
                    y = 0.64f,
                    scale = 0.56f,
                    rotationDeg = 4.6f,
                    zIndex = 1,
                    frameStyle = FrameStyle.FLAT_POLAROID_MINI,
                    borderColorArgb = 0xFFC8A5A1.toInt(),
                    caption = "28.12.26 ♡",
                    captionFont = CaptionFontStyle.SERIF_ITALIC,
                    showShadow = true
                )
            )
        }
        val palette = ColorPaletteExtractor.extractPalette(bitmaps)
        _uiState.update {
            it.copy(
                collageState = CollageState(
                    aspect = CollageAspect.PORTRAIT_4_5,
                    layoutMode = CollageLayoutMode.FREEFORM,
                    backgroundColorArgb = 0xFF141418.toInt(),
                    items = items,
                    selectedItemId = items.last().id
                ),
                extractedColors = palette,
                destination = PixDestination.COLLAGE
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        gpuEngine.release()
        feedback.release()
    }
}
