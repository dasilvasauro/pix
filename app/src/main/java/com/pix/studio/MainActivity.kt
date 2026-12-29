package com.pix.studio

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.ui.components.PixTopLoadingBar
import com.pix.studio.ui.screens.CollageScreen
import com.pix.studio.ui.screens.CollectionScreen
import com.pix.studio.ui.screens.EditorScreen
import com.pix.studio.ui.screens.SettingsScreen
import com.pix.studio.ui.screens.StudioHomeScreen
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixTheme
import com.pix.studio.ui.theme.PixUiFont

class MainActivity : ComponentActivity() {

    private val viewModel: PixViewModel by viewModels()
    internal val pixViewModel: PixViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            PixTheme(accentOption = uiState.accentOption) {
                val accent = LocalPixAccent.current

                val singlePhotoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) viewModel.openPhotoForEdit(uri)
                }

                val multiPhotoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
                ) { uris ->
                    if (uris.isNotEmpty()) viewModel.openCollageWithUris(uris)
                }

                val collectionPhotoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
                ) { uris ->
                    if (uris.isNotEmpty()) viewModel.stagePhotosToCollection(uris)
                }

                val launchSinglePhoto: () -> Unit = {
                    singlePhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
                val launchMultiPhoto: () -> Unit = {
                    multiPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
                val launchCollectionPicker: () -> Unit = {
                    collectionPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PixColors.Void)
                ) {
                    AnimatedContent(
                        targetState = uiState.destination,
                        transitionSpec = {
                            val involvesEditor = targetState == PixDestination.EDITOR ||
                                initialState == PixDestination.EDITOR
                            if (involvesEditor) {
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 420,
                                        delayMillis = 90,
                                        easing = FastOutSlowInEasing
                                    )
                                ) togetherWith fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 240,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            } else {
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 240,
                                        easing = FastOutSlowInEasing
                                    )
                                ) togetherWith fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 180,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        },
                        label = "pixScreenNav"
                    ) { dest ->
                        when (dest) {
                            PixDestination.HOME -> StudioHomeScreen(
                                recipes = uiState.recipes,
                                recipeThumbnails = uiState.recipeThumbnails,
                                collectionCount = uiState.collectionPhotos.size,
                                hasActivePhoto = uiState.sourceBitmap != null,
                                hasCollageItems = uiState.collageState.items.isNotEmpty(),
                                hasPlayedLaunchFlash = uiState.hasPlayedLaunchFlash,
                                feedback = viewModel.feedback,
                                onLaunchFlashFinished = viewModel::markLaunchFlashPlayed,
                                onOpenSettings = { viewModel.navigate(PixDestination.SETTINGS) },
                                onOpenCollection = { viewModel.openCollection() },
                                onPickPhoto = launchSinglePhoto,
                                onResumeEditor = { viewModel.navigate(PixDestination.EDITOR) },
                                onPickCollagePhotos = launchMultiPhoto,
                                onResumeCollage = { viewModel.navigate(PixDestination.COLLAGE) },
                                onRecipeClick = { recipe ->
                                    viewModel.selectRecipeFromHome(recipe)
                                    launchSinglePhoto()
                                }
                            )

                            PixDestination.COLLECTION -> CollectionScreen(
                                photos = uiState.collectionPhotos,
                                thumbnails = uiState.collectionThumbs,
                                formatFilter = uiState.collectionFormatFilter,
                                selectedBatchIds = uiState.selectedBatchIds,
                                feedback = viewModel.feedback,
                                onBack = { viewModel.navigate(PixDestination.HOME) },
                                onAddPhotos = launchCollectionPicker,
                                onSelectFilter = viewModel::setCollectionFormatFilter,
                                onOpenSinglePhoto = viewModel::openCollectionPhotoSingle,
                                onSendPhotoToCollage = viewModel::sendCollectionPhotoToCollage,
                                onSharePhoto = viewModel::shareCollectionPhoto,
                                onToggleBatchSelection = viewModel::toggleBatchSelection,
                                onClearBatchSelection = viewModel::clearBatchSelection,
                                onRemoveStaged = viewModel::removeStagedPhoto,
                                onStartBatchEdit = viewModel::startBatchEdit
                            )

                            PixDestination.SETTINGS -> SettingsScreen(
                                soundEnabled = uiState.soundEnabled,
                                hapticsEnabled = uiState.hapticsEnabled,
                                accentOption = uiState.accentOption,
                                onSelectAccent = viewModel::setAccentOption,
                                onToggleSound = viewModel::toggleSound,
                                onToggleHaptics = viewModel::toggleHaptics,
                                onBack = { viewModel.navigate(PixDestination.HOME) }
                            )

                            PixDestination.EDITOR -> EditorScreen(
                                uiState = uiState,
                                feedback = viewModel.feedback,
                                onBack = { viewModel.navigate(PixDestination.HOME) },
                                onUndo = viewModel::undo,
                                onRedo = viewModel::redo,
                                onReset = viewModel::resetEdits,
                                onExport = viewModel::exportEditedPhoto,
                                onShare = viewModel::shareEditedPhoto,
                                onSendToCollage = viewModel::sendEditedPhotoToCollage,
                                onUpdateEdit = viewModel::updateEditState,
                                onCommitEdit = viewModel::commitCurrentEdit,
                                onAutoEnhance = viewModel::applyAutoEnhance,
                                onSelectFilterCategory = viewModel::ensureCategoryThumbnails,
                                onSelectBatchIndex = viewModel::selectBatchPreview,
                                onRemoveBatchPhoto = viewModel::removeBatchPhoto,
                                onToggleBatchExclude = viewModel::toggleBatchPhotoExcluded,
                                onExportBatch = viewModel::exportBatchEdits,
                                onExitBatch = viewModel::exitBatchEdit,
                                onCreateFolder = viewModel::createRecipeFolder,
                                onOpenRecipesTab = viewModel::ensureRecipeThumbnailsForCurrentPhoto,
                                onSaveRecipe = viewModel::saveRecipe,
                                onApplyRecipe = viewModel::applyRecipe,
                                onDeleteRecipe = viewModel::deleteRecipe,
                                onImportRecipeCode = viewModel::importRecipeCode,
                                onToggleHistoryEntry = viewModel::toggleHistoryEntry,
                                onDeleteHistoryEntry = viewModel::deleteHistoryEntry,
                                onClearHistory = viewModel::clearHistory,
                                onApplyCollageEdit = viewModel::applyEditToCollageItem,
                                onCancelCollageEdit = viewModel::cancelCollageItemEdit
                            )

                            PixDestination.COLLAGE -> CollageScreen(
                                collageState = uiState.collageState,
                                extractedColors = uiState.extractedColors,
                                harmoniousColors = uiState.harmoniousColors,
                                isExporting = uiState.isExportingCollage,
                                renderer = viewModel.collageRenderer,
                                feedback = viewModel.feedback,
                                onBack = { viewModel.navigate(PixDestination.HOME) },
                                onAddPhotos = launchMultiPhoto,
                                onSelectItem = viewModel::selectCollageItem,
                                onTransformItem = viewModel::transformCollageItem,
                                onSetRotation = viewModel::setSelectedRotation,
                                onAdjustPhotoFraming = viewModel::adjustSelectedPhotoFraming,
                                onSetPhotoZoom = viewModel::setSelectedPhotoZoom,
                                onResetPhotoFraming = viewModel::resetSelectedPhotoFraming,
                                onSetFrameStyle = viewModel::setSelectedFrameStyle,
                                onSetBorderColor = viewModel::setSelectedBorderColor,
                                onSetCaption = viewModel::setSelectedCaption,
                                onToggleShadow = viewModel::toggleSelectedShadow,
                                onRemoveSelected = viewModel::removeSelectedCollageItem,
                                onSetBackgroundColor = viewModel::setCollageBackground,
                                onSetAspect = viewModel::setCollageAspect,
                                onSetLayout = viewModel::setCollageLayout,
                                onExport = viewModel::exportCollage,
                                onShare = viewModel::shareCollage,
                                onEditSelectedPhoto = viewModel::openCollageItemForEdit
                            )
                        }
                    }

                    // Global sleek top loading indicator
                    PixTopLoadingBar(
                        label = uiState.loadingLabel,
                        progress = uiState.loadingProgress,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                    )

                    AnimatedVisibility(
                        visible = uiState.statusMessage != null,
                        enter = fadeIn(tween(150)) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(PixColors.Void, RectangleShape)
                                .border(0.75.dp, accent.foreground, RectangleShape)
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = uiState.statusMessage.orEmpty().uppercase(),
                                color = PixColors.TextPrimary,
                                fontFamily = PixUiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }

                // Multi-photo external share choice dialog (from Gallery / Google Photos)
                if (uiState.pendingSharedUris.isNotEmpty()) {
                    val count = uiState.pendingSharedUris.size
                    AlertDialog(
                        onDismissRequest = viewModel::dismissPendingShared,
                        shape = RectangleShape,
                        containerColor = PixColors.CardElevated,
                        title = {
                            Text(
                                text = "$count FOTOS RECEBIDAS",
                                color = PixColors.TextPrimary,
                                fontFamily = PixUiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                letterSpacing = 1.sp
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Como deseja abrir estas fotos no PIX?",
                                    color = PixColors.TextSecondary,
                                    fontFamily = PixUiFont,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(accent.fill, RectangleShape)
                                        .clickable { viewModel.openPendingSharedAsBatch() }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "EDITAR EM LOTE",
                                        color = accent.onFill,
                                        fontFamily = PixUiFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(PixColors.Void, RectangleShape)
                                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                                        .clickable { viewModel.openPendingSharedAsCollage() }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "CRIAR COLAGEM",
                                        color = PixColors.TextPrimary,
                                        fontFamily = PixUiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "CANCELAR",
                                    color = PixColors.TextTertiary,
                                    fontFamily = PixUiFont,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .clickable { viewModel.dismissPendingShared() }
                                        .padding(8.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        val uris = mutableListOf<Uri>()
        when (action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                }
                if (uri != null) uris.add(uri)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                }
                if (list != null) uris.addAll(list)
            }
            Intent.ACTION_EDIT, Intent.ACTION_VIEW -> {
                intent.data?.let { uris.add(it) }
            }
        }
        if (uris.isNotEmpty()) {
            viewModel.handleSharedImages(uris)
        }
    }
}
