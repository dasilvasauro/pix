package com.pix.studio

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import com.pix.studio.model.CollectionPhoto
import com.pix.studio.model.CollectionRepository
import com.pix.studio.model.EditState
import com.pix.studio.model.FilterCategory
import com.pix.studio.model.FrameStyle
import com.pix.studio.model.PhotoFormatFilter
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
    COLLECTION,
    EDITOR,
    COLLAGE,
    SETTINGS
}

data class PixUiState(
    val destination: PixDestination = PixDestination.HOME,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val accentOption: AccentOption = AccentOption.SYSTEM,
    val hasPlayedLaunchFlash: Boolean = false,

    // Global elegant top loading bar
    val loadingLabel: String? = null,
    val loadingProgress: Float? = null,

    // Editor state
    val sourceBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val filterThumbnails: Map<String, Bitmap> = emptyMap(),
    val editState: EditState = EditState.DEFAULT,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isLoadingImage: Boolean = false,
    val isExporting: Boolean = false,
    val isRenderingThumbnails: Boolean = false,

    // Batch editing (from Collection, max 10)
    val activeBatchPhotos: List<CollectionPhoto> = emptyList(),
    val activeBatchIndex: Int = 0,
    val batchThumbnails: Map<String, Bitmap> = emptyMap(),
    val excludedBatchIds: Set<String> = emptySet(),

    // Collection screen
    val collectionPhotos: List<CollectionPhoto> = emptyList(),
    val collectionThumbs: Map<String, Bitmap> = emptyMap(),
    val collectionFormatFilter: PhotoFormatFilter = PhotoFormatFilter.ALL,
    val selectedBatchIds: List<String> = emptyList(),

    // Recipes & Folders
    val recipes: List<Recipe> = emptyList(),
    val recipeFolders: List<String> = emptyList(),
    val recipeThumbnails: Map<String, Bitmap> = emptyMap(),
    val defaultReferenceBitmap: Bitmap? = null,
    val pendingRecipeToApply: Recipe? = null,

    // Collage state
    val collageState: CollageState = CollageState(),
    val extractedColors: List<Int> = emptyList(),
    val harmoniousColors: List<Int> = emptyList(),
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
    private val collectionRepository = CollectionRepository(application)

    private val _uiState = MutableStateFlow(
        PixUiState(
            soundEnabled = prefs.soundEnabled,
            hapticsEnabled = prefs.hapticsEnabled,
            accentOption = prefs.accentOption,
            recipes = recipeRepository.loadAll(),
            recipeFolders = recipeRepository.loadFolders()
        )
    )
    val uiState: StateFlow<PixUiState> = _uiState.asStateFlow()

    // Pre-downscaled bitmap used during active slider drags for real-time 60fps-feel rendering
    private var interactiveSourceBitmap: Bitmap? = null
    private var currentActiveFilterCategory: FilterCategory = FilterCategory.CAMERAS

    // Conflated non-cancelling GPU render trigger (false = fast interactive 720px, true = crisp 1440px)
    private val renderRequests = MutableSharedFlow<Boolean>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val undoStack = ArrayDeque<EditState>()
    private val redoStack = ArrayDeque<EditState>()
    private var thumbJob: Job? = null
    private var recipeThumbJob: Job? = null
    private var messageJob: Job? = null
    private var lastCommittedState: EditState = EditState.DEFAULT

    init {
        viewModelScope.launch {
            renderRequests.collect { highRes ->
                val st = _uiState.value
                val fullSrc = st.sourceBitmap ?: return@collect
                val activeBatchId = st.activeBatchPhotos.getOrNull(st.activeBatchIndex)?.id
                if (activeBatchId != null && activeBatchId in st.excludedBatchIds) {
                    _uiState.update { it.copy(previewBitmap = fullSrc) }
                    return@collect
                }
                val targetState = st.editState
                val useInteractive = !highRes && interactiveSourceBitmap != null
                val src = if (useInteractive) interactiveSourceBitmap!! else fullSrc
                val maxDim = if (highRes) 1440 else 720
                val rendered = gpuEngine.render(
                    source = src,
                    state = targetState,
                    maxDimension = maxDim
                )
                if (_uiState.value.sourceBitmap === fullSrc) {
                    _uiState.update { it.copy(previewBitmap = rendered) }
                }
            }
        }
        // Load default cafe reference photo for Recipe live previews immediately
        viewModelScope.launch {
            val refBmp = withContext(Dispatchers.IO) {
                loadDefaultReferenceBitmap()
            }
            if (refBmp != null) {
                _uiState.update { it.copy(defaultReferenceBitmap = refBmp) }
                // Avoid racing GpuPhotoEngine EGL init with MainActivity initial HWUI SwiftShader context
                delay(450)
                refreshRecipeThumbnails(refBmp)
            }
        }
    }

    private fun loadDefaultReferenceBitmap(): Bitmap? {
        return try {
            getApplication<Application>().assets
                .open("reference/recipe_reference_cafe.jpg")
                .use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun beginLoading(label: String, progress: Float? = null) {
        _uiState.update { it.copy(loadingLabel = label, loadingProgress = progress) }
    }

    private fun updateLoading(label: String, progress: Float?) {
        _uiState.update { it.copy(loadingLabel = label, loadingProgress = progress) }
    }

    private fun endLoading() {
        _uiState.update { it.copy(loadingLabel = null, loadingProgress = null) }
    }

    fun markLaunchFlashPlayed() {
        _uiState.update { it.copy(hasPlayedLaunchFlash = true) }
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
        if (destination == PixDestination.HOME) {
            // Ensure recipe thumbnails stay fresh with current photo or default cafe
            val targetRef = interactiveSourceBitmap ?: _uiState.value.defaultReferenceBitmap
            if (targetRef != null && _uiState.value.recipeThumbnails.size < _uiState.value.recipes.size) {
                refreshRecipeThumbnails(targetRef)
            }
        }
    }

    fun openCollection() {
        feedback.playUiPop()
        _uiState.update { it.copy(destination = PixDestination.COLLECTION) }
        refreshCollection()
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

    // --- Collection & Batch Editing ---

    fun refreshCollection() {
        viewModelScope.launch {
            beginLoading("CARREGANDO COLEÇÃO", null)
            val photos = collectionRepository.loadAllPhotos()
            val validIds = photos.mapTo(HashSet()) { it.id }
            _uiState.update { st ->
                st.copy(
                    collectionPhotos = photos,
                    selectedBatchIds = st.selectedBatchIds.filter { it in validIds }
                )
            }
            endLoading()

            // Load thumbnails progressively
            val cache = _uiState.value.collectionThumbs.toMutableMap()
            for (photo in photos) {
                if (cache.containsKey(photo.id)) continue
                val thumb = collectionRepository.loadThumbBitmap(photo, targetSize = 260)
                if (thumb != null) {
                    cache[photo.id] = thumb
                    if (cache.size % 3 == 0 || cache.size == photos.size) {
                        _uiState.update { it.copy(collectionThumbs = cache.toMap()) }
                    }
                }
            }
            _uiState.update { it.copy(collectionThumbs = cache.toMap()) }
        }
    }

    fun setCollectionFormatFilter(filter: PhotoFormatFilter) {
        feedback.playUiPop()
        _uiState.update { it.copy(collectionFormatFilter = filter) }
    }

    fun stagePhotosToCollection(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val capped = uris.take(CollectionRepository.MAX_BATCH_SELECTION)
            var added = 0
            capped.forEachIndexed { idx, uri ->
                updateLoading(
                    label = "ADICIONANDO ${idx + 1}/${capped.size}",
                    progress = (idx.toFloat() / capped.size.toFloat())
                )
                val staged = collectionRepository.stageUri(uri)
                if (staged != null) added++
            }
            endLoading()
            feedback.playPolaroidSnap()
            if (added > 0) {
                showMessage("$added foto(s) na coleção")
            } else {
                showMessage("Erro ao adicionar fotos")
            }
            refreshCollection()
        }
    }

    fun removeStagedPhoto(id: String) {
        feedback.playUiPop()
        collectionRepository.removeStagedPhoto(id)
        _uiState.update { st ->
            st.copy(
                collectionPhotos = st.collectionPhotos.filterNot { it.id == id },
                collectionThumbs = st.collectionThumbs - id,
                selectedBatchIds = st.selectedBatchIds - id
            )
        }
        showMessage("Removida da fila")
    }

    fun toggleBatchSelection(id: String) {
        val cur = _uiState.value.selectedBatchIds
        if (id in cur) {
            feedback.playDialTick(0.8f)
            _uiState.update { it.copy(selectedBatchIds = cur - id) }
        } else {
            if (cur.size >= CollectionRepository.MAX_BATCH_SELECTION) {
                showMessage("Máximo de 10 fotos por lote")
                return
            }
            feedback.playDialTick(1f)
            _uiState.update { it.copy(selectedBatchIds = cur + id) }
        }
    }

    fun clearBatchSelection() {
        feedback.playUiPop()
        _uiState.update { it.copy(selectedBatchIds = emptyList()) }
    }

    fun openCollectionPhotoSingle(photo: CollectionPhoto) {
        _uiState.update {
            it.copy(
                activeBatchPhotos = emptyList(),
                activeBatchIndex = 0,
                batchThumbnails = emptyMap(),
                excludedBatchIds = emptySet()
            )
        }
        openPhotoForEdit(photo.uri)
    }

    fun startBatchEdit() {
        val st = _uiState.value
        val byId = st.collectionPhotos.associateBy { it.id }
        val selected = st.selectedBatchIds.mapNotNull { byId[it] }.take(CollectionRepository.MAX_BATCH_SELECTION)
        if (selected.isEmpty()) return

        viewModelScope.launch {
            beginLoading("PREPARANDO LOTE 1/${selected.size}", 0f)
            val first = selected.first()
            val bmp = ImageIo.loadBitmapWithExif(getApplication(), first.uri, maxDimension = 2560)
            if (bmp == null) {
                endLoading()
                showMessage("Erro ao abrir primeira foto")
                return@launch
            }
            interactiveSourceBitmap = withContext(Dispatchers.Default) {
                prepareInteractiveBitmap(bmp)
            }
            undoStack.clear()
            redoStack.clear()
            lastCommittedState = EditState.DEFAULT

            val thumbs = mutableMapOf<String, Bitmap>()
            selected.forEachIndexed { idx, p ->
                st.collectionThumbs[p.id]?.let { thumbs[p.id] = it }
                if (!thumbs.containsKey(p.id)) {
                    collectionRepository.loadThumbBitmap(p, targetSize = 140)?.let { thumbs[p.id] = it }
                }
                updateLoading(
                    label = "PREPARANDO LOTE ${idx + 1}/${selected.size}",
                    progress = (idx + 1f) / selected.size.toFloat()
                )
            }

            _uiState.update {
                it.copy(
                    destination = PixDestination.EDITOR,
                    sourceBitmap = bmp,
                    previewBitmap = bmp,
                    editState = EditState.DEFAULT,
                    filterThumbnails = emptyMap(),
                    canUndo = false,
                    canRedo = false,
                    activeBatchPhotos = selected,
                    activeBatchIndex = 0,
                    batchThumbnails = thumbs,
                    excludedBatchIds = emptySet(),
                    selectedBatchIds = emptyList()
                )
            }
            endLoading()
            feedback.playShutter()
            requestRender(highRes = true)
            ensureCategoryThumbnails(currentActiveFilterCategory)
            showMessage("Modo lote: ${selected.size} fotos")
        }
    }

    fun selectBatchPreview(index: Int) {
        val batch = _uiState.value.activeBatchPhotos
        if (index !in batch.indices || index == _uiState.value.activeBatchIndex) return
        val target = batch[index]
        viewModelScope.launch {
            beginLoading("CARREGANDO FOTO ${index + 1}/${batch.size}", null)
            val bmp = ImageIo.loadBitmapWithExif(getApplication(), target.uri, maxDimension = 2560)
            if (bmp == null) {
                endLoading()
                showMessage("Não foi possível carregar")
                return@launch
            }
            interactiveSourceBitmap = withContext(Dispatchers.Default) {
                prepareInteractiveBitmap(bmp)
            }
            _uiState.update {
                it.copy(
                    sourceBitmap = bmp,
                    previewBitmap = bmp,
                    activeBatchIndex = index,
                    filterThumbnails = emptyMap()
                )
            }
            endLoading()
            feedback.playDialTick(0.9f)
            requestRender(highRes = true)
            ensureCategoryThumbnails(currentActiveFilterCategory)
        }
    }

    fun toggleBatchPhotoExcluded(photoId: String) {
        val st = _uiState.value
        if (st.activeBatchPhotos.none { it.id == photoId }) return
        val wasExcluded = photoId in st.excludedBatchIds
        val nextExcluded = if (wasExcluded) st.excludedBatchIds - photoId else st.excludedBatchIds + photoId
        feedback.playDialTick(if (wasExcluded) 0.95f else 0.75f)
        _uiState.update { it.copy(excludedBatchIds = nextExcluded) }
        showMessage(if (wasExcluded) "Incluída no lote" else "Fora do lote")
        if (st.activeBatchPhotos.getOrNull(st.activeBatchIndex)?.id == photoId) {
            requestRender(highRes = true)
        }
    }

    fun removeBatchPhoto(photoId: String) {
        val st = _uiState.value
        val idx = st.activeBatchPhotos.indexOfFirst { it.id == photoId }
        if (idx < 0) return
        val updated = st.activeBatchPhotos.filterNot { it.id == photoId }
        val updatedExcluded = st.excludedBatchIds - photoId
        val updatedThumbs = st.batchThumbnails - photoId
        feedback.playUiPop()

        if (updated.isEmpty()) {
            _uiState.update {
                it.copy(
                    activeBatchPhotos = emptyList(),
                    activeBatchIndex = 0,
                    batchThumbnails = emptyMap(),
                    excludedBatchIds = emptySet()
                )
            }
            showMessage("Lote encerrado")
            return
        }

        val nextIdx = if (idx < st.activeBatchIndex) {
            (st.activeBatchIndex - 1).coerceIn(0, updated.lastIndex)
        } else {
            st.activeBatchIndex.coerceIn(0, updated.lastIndex)
        }
        val activeChanged = idx == st.activeBatchIndex
        _uiState.update {
            it.copy(
                activeBatchPhotos = updated,
                activeBatchIndex = nextIdx,
                batchThumbnails = updatedThumbs,
                excludedBatchIds = updatedExcluded
            )
        }
        showMessage("Foto removida do lote")
        if (activeChanged) {
            val target = updated[nextIdx]
            viewModelScope.launch {
                val bmp = ImageIo.loadBitmapWithExif(getApplication(), target.uri, maxDimension = 2560)
                if (bmp != null) {
                    interactiveSourceBitmap = withContext(Dispatchers.Default) {
                        prepareInteractiveBitmap(bmp)
                    }
                    _uiState.update {
                        it.copy(
                            sourceBitmap = bmp,
                            previewBitmap = bmp,
                            filterThumbnails = emptyMap()
                        )
                    }
                    requestRender(highRes = true)
                    ensureCategoryThumbnails(currentActiveFilterCategory)
                }
            }
        }
    }

    fun exportBatchEdits() {
        val st = _uiState.value
        val batch = st.activeBatchPhotos
        if (batch.isEmpty() || st.isExporting) return
        val targets = batch.filterNot { it.id in st.excludedBatchIds }
        if (targets.isEmpty()) {
            showMessage("Nenhuma foto incluída no lote")
            return
        }
        val appliedState = st.editState
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            feedback.playShutter()
            var savedCount = 0
            targets.forEachIndexed { idx, photo ->
                updateLoading(
                    label = "SALVANDO LOTE ${idx + 1}/${targets.size}",
                    progress = idx.toFloat() / targets.size.toFloat()
                )
                val src = ImageIo.loadBitmapWithExif(getApplication(), photo.uri, maxDimension = 2800)
                if (src != null) {
                    val rendered = gpuEngine.render(src, appliedState, maxDimension = 2800)
                    val uri = ImageIo.saveToGallery(getApplication(), rendered, prefix = "PIX_LOTE")
                    if (uri != null) savedCount++
                    if (rendered !== src) rendered.recycle()
                    src.recycle()
                }
            }
            endLoading()
            _uiState.update { it.copy(isExporting = false) }
            showMessage("$savedCount/${targets.size} salvas em PIX")
        }
    }

    fun exitBatchEdit() {
        feedback.playUiPop()
        _uiState.update {
            it.copy(
                activeBatchPhotos = emptyList(),
                activeBatchIndex = 0,
                batchThumbnails = emptyMap(),
                excludedBatchIds = emptySet()
            )
        }
    }

    // --- Photo Loading & Editor ---

    fun openPhotoForEdit(uri: Uri, recipeToApply: Recipe? = _uiState.value.pendingRecipeToApply) {
        viewModelScope.launch {
            beginLoading("ABRINDO FOTO", null)
            _uiState.update {
                it.copy(
                    isLoadingImage = true,
                    destination = PixDestination.EDITOR,
                    pendingRecipeToApply = null
                )
            }
            val bmp = ImageIo.loadBitmapWithExif(getApplication(), uri, maxDimension = 2560)
            if (bmp == null) {
                endLoading()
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
            endLoading()
            feedback.playShutter()
            requestRender(highRes = true)
            ensureCategoryThumbnails(currentActiveFilterCategory)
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
            beginLoading("ANALISANDO LUZ", null)
            val deltas = withContext(Dispatchers.Default) {
                AutoEnhanceAnalyzer.analyze(source)
            }
            endLoading()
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

    fun ensureCategoryThumbnails(category: FilterCategory) {
        currentActiveFilterCategory = category
        val src = interactiveSourceBitmap ?: _uiState.value.sourceBitmap ?: return
        val activeIds = CameraFilters.byCategory(category).mapTo(HashSet()) { it.id }
        val existing = _uiState.value.filterThumbnails
        val missing = CameraFilters.byCategory(category).filter { it.id !in existing }
        if (missing.isEmpty()) return

        thumbJob?.cancel()
        thumbJob = viewModelScope.launch {
            _uiState.update { it.copy(isRenderingThumbnails = true) }
            try {
                // Keep memory bounded even after browsing all 174 filters
                val map = LinkedHashMap<String, Bitmap>()
                if (existing.size > 58) {
                    existing.forEach { (k, v) -> if (k in activeIds) map[k] = v }
                } else {
                    map.putAll(existing)
                }
                var sinceEmit = 0
                for (preset in missing) {
                    val thumb = gpuEngine.renderThumbnail(src, preset, size = 112)
                    map[preset.id] = thumb
                    sinceEmit++
                    if (sinceEmit >= 4 || preset == missing.last()) {
                        sinceEmit = 0
                        _uiState.update { it.copy(filterThumbnails = map.toMap()) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isRenderingThumbnails = false) }
            }
        }
    }

    fun ensureRecipeThumbnailsForCurrentPhoto() {
        val src = interactiveSourceBitmap ?: _uiState.value.sourceBitmap ?: _uiState.value.defaultReferenceBitmap ?: return
        refreshRecipeThumbnails(src)
    }

    fun refreshRecipeThumbnails(referenceSource: Bitmap? = null) {
        val src = referenceSource
            ?: interactiveSourceBitmap
            ?: _uiState.value.sourceBitmap
            ?: _uiState.value.defaultReferenceBitmap
            ?: return
        val recipes = _uiState.value.recipes
        recipeThumbJob?.cancel()
        recipeThumbJob = viewModelScope.launch {
            _uiState.update { it.copy(isRenderingThumbnails = true) }
            try {
                val map = LinkedHashMap<String, Bitmap>()
                for (recipe in recipes) {
                    val thumb = gpuEngine.renderStateThumbnail(
                        source = src,
                        state = recipe.editState.withoutGeometry(),
                        size = 112
                    )
                    map[recipe.id] = thumb
                    if (map.size % 2 == 0 || map.size == recipes.size) {
                        _uiState.update { it.copy(recipeThumbnails = map.toMap()) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isRenderingThumbnails = false) }
            }
        }
    }

    // --- Recipes & Folders ---

    fun createRecipeFolder(rawName: String) {
        val clean = rawName.trim()
        if (clean.isEmpty()) return
        val updated = recipeRepository.addFolder(clean)
        feedback.playUiPop()
        _uiState.update { it.copy(recipeFolders = updated) }
        showMessage("Pasta \"$clean\" criada")
    }

    fun deleteRecipeFolder(name: String) {
        val (folders, recipes) = recipeRepository.deleteFolder(name)
        feedback.playUiPop()
        _uiState.update { it.copy(recipeFolders = folders, recipes = recipes) }
        showMessage("Pasta removida")
    }

    fun saveRecipe(name: String, tag: String, folder: String = Recipe.DEFAULT_FOLDER) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val targetFolder = folder.trim().ifEmpty { Recipe.DEFAULT_FOLDER }
        val recipe = Recipe(
            name = cleanName,
            tag = tag.trim().ifEmpty { "Autoral" },
            folder = targetFolder,
            editState = _uiState.value.editState.withoutGeometry()
        )
        val updated = recipeRepository.saveUserRecipe(recipe)
        val folders = recipeRepository.loadFolders()
        feedback.playPolaroidSnap()
        _uiState.update { it.copy(recipes = updated, recipeFolders = folders) }
        refreshRecipeThumbnails()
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
        _uiState.update { it.copy(recipes = updated, recipeThumbnails = it.recipeThumbnails - id) }
        showMessage("Receita removida")
    }

    fun importRecipeCode(code: String): Boolean {
        val parsed = recipeRepository.importFromCode(code) ?: return false
        val updated = recipeRepository.saveUserRecipe(parsed)
        val folders = recipeRepository.loadFolders()
        feedback.playPolaroidSnap()
        _uiState.update { it.copy(recipes = updated, recipeFolders = folders) }
        refreshRecipeThumbnails()
        showMessage("Receita \"${parsed.name}\" importada!")
        return true
    }

    // --- Export, Native Share & Handoff to Collage ---

    fun exportEditedPhoto(shareAfter: Boolean = false) {
        val source = _uiState.value.sourceBitmap ?: return
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            beginLoading(if (shareAfter) "PREPARANDO COMPARTILHAMENTO" else "SALVANDO FOTO", null)
            feedback.playShutter()
            val fullRes = gpuEngine.render(
                source = source,
                state = _uiState.value.editState,
                maxDimension = if (shareAfter) 2400 else 3200
            )
            val uri = if (!shareAfter) ImageIo.saveToGallery(getApplication(), fullRes, prefix = "PIX") else null
            endLoading()
            _uiState.update { it.copy(isExporting = false) }
            if (shareAfter) {
                ImageIo.shareBitmap(getApplication(), fullRes)
            } else if (uri != null) {
                showMessage("Foto salva em Imagens/PIX")
            } else {
                showMessage("Erro ao salvar na galeria")
            }
        }
    }

    fun shareEditedPhoto() = exportEditedPhoto(shareAfter = true)

    fun sendEditedPhotoToCollage() {
        val source = _uiState.value.sourceBitmap ?: return
        viewModelScope.launch {
            beginLoading("ENVIANDO PARA COLAGEM", null)
            feedback.playPolaroidSnap()
            val rendered = gpuEngine.render(
                source = source,
                state = _uiState.value.editState,
                maxDimension = 1800
            )
            addBitmapsToCollage(listOf(rendered))
            endLoading()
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
            val capped = uris.take(8)
            beginLoading("CARREGANDO COLAGEM", 0f)
            val loaded = capped.mapIndexedNotNull { idx, uri ->
                updateLoading("CARREGANDO ${idx + 1}/${capped.size}", idx.toFloat() / capped.size.toFloat())
                ImageIo.loadBitmapWithExif(getApplication(), uri, maxDimension = 1600)
            }
            if (loaded.isNotEmpty()) {
                feedback.playPolaroidSnap()
                addBitmapsToCollage(loaded)
            }
            endLoading()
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

        val (palette, harmonious) = withContext(Dispatchers.Default) {
            val allBmps = arranged.map { it.bitmap }
            ColorPaletteExtractor.extractPalette(allBmps) to
                ColorPaletteExtractor.extractHarmoniousPalette(allBmps)
        }
        _uiState.update {
            it.copy(
                collageState = current.copy(
                    items = arranged,
                    selectedItemId = newItems.lastOrNull()?.id ?: current.selectedItemId
                ),
                extractedColors = palette,
                harmoniousColors = harmonious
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
            beginLoading(if (shareAfter) "PREPARANDO COLAGEM" else "EXPORTANDO COLAGEM", null)
            feedback.playShutter()
            val bmp = withContext(Dispatchers.Default) {
                collageRenderer.renderCollage(state, targetWidth = 2160, highlightSelectedId = null)
            }
            val uri = if (!shareAfter) ImageIo.saveToGallery(getApplication(), bmp, prefix = "PIX_Collage") else null
            endLoading()
            _uiState.update { it.copy(isExportingCollage = false) }
            if (shareAfter) {
                ImageIo.shareBitmap(getApplication(), bmp)
            } else if (uri != null) {
                showMessage("Colagem salva em Imagens/PIX")
            } else {
                showMessage("Erro ao exportar colagem")
            }
        }
    }

    fun shareCollage() = exportCollage(shareAfter = true)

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
        ensureCategoryThumbnails(currentActiveFilterCategory)
    }

    internal fun loadBatchForTesting(bitmaps: List<Bitmap>, excludedIndices: Set<Int> = emptySet()) {
        if (bitmaps.isEmpty()) return
        val photos = bitmaps.mapIndexed { idx, bmp ->
            CollectionPhoto(
                id = "test_batch_$idx",
                uri = Uri.EMPTY,
                displayName = "LOTE_$idx",
                width = bmp.width,
                height = bmp.height,
                dateAddedSec = System.currentTimeMillis() / 1000L - idx * 30L,
                isStaged = true
            )
        }
        val thumbs = photos.mapIndexed { idx, p ->
            val src = bitmaps[idx]
            val maxSide = max(src.width, src.height)
            val scaled = if (maxSide > 160) {
                val s = 160f / maxSide.toFloat()
                Bitmap.createScaledBitmap(src, max(16, (src.width * s).roundToInt()), max(16, (src.height * s).roundToInt()), true)
            } else src
            p.id to scaled
        }.toMap()
        val excluded = excludedIndices.mapNotNull { photos.getOrNull(it)?.id }.toSet()
        interactiveSourceBitmap = prepareInteractiveBitmap(bitmaps.first())
        _uiState.update {
            it.copy(
                sourceBitmap = bitmaps.first(),
                previewBitmap = bitmaps.first(),
                activeBatchPhotos = photos,
                activeBatchIndex = 0,
                batchThumbnails = thumbs,
                excludedBatchIds = excluded,
                filterThumbnails = emptyMap(),
                destination = PixDestination.EDITOR
            )
        }
        requestRender(highRes = true)
        ensureCategoryThumbnails(currentActiveFilterCategory)
    }

    internal fun loadCollectionForTesting(bitmaps: List<Bitmap>, preselectCount: Int = 2) {
        val photos = bitmaps.mapIndexed { idx, bmp ->
            CollectionPhoto(
                id = "test_col_$idx",
                uri = Uri.EMPTY,
                displayName = "PIX_TEST_$idx",
                width = bmp.width,
                height = bmp.height,
                dateAddedSec = System.currentTimeMillis() / 1000L - idx * 60L,
                isStaged = idx % 2 == 0
            )
        }
        val thumbs = photos.mapIndexed { idx, p ->
            val src = bitmaps[idx]
            val maxSide = max(src.width, src.height)
            val scaled = if (maxSide > 260) {
                val s = 260f / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    src,
                    max(16, (src.width * s).roundToInt()),
                    max(16, (src.height * s).roundToInt()),
                    true
                )
            } else src
            p.id to scaled
        }.toMap()
        _uiState.update {
            it.copy(
                collectionPhotos = photos,
                collectionThumbs = thumbs,
                collectionFormatFilter = PhotoFormatFilter.ALL,
                selectedBatchIds = photos.take(preselectCount).map { p -> p.id },
                destination = PixDestination.COLLECTION
            )
        }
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
        val harmonious = ColorPaletteExtractor.extractHarmoniousPalette(bitmaps)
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
                harmoniousColors = harmonious,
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
