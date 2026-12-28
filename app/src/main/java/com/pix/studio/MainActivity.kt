package com.pix.studio

import android.graphics.Color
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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.ui.screens.CollageScreen
import com.pix.studio.ui.screens.EditorScreen
import com.pix.studio.ui.screens.StudioHomeScreen
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PixViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            PixTheme {
                val uiState by viewModel.uiState.collectAsState()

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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PixColors.Void)
                ) {
                    AnimatedContent(
                        targetState = uiState.destination,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "pixScreenNav"
                    ) { dest ->
                        when (dest) {
                            PixDestination.HOME -> StudioHomeScreen(
                                soundEnabled = uiState.soundEnabled,
                                recipes = uiState.recipes,
                                hasActivePhoto = uiState.sourceBitmap != null,
                                hasCollageItems = uiState.collageState.items.isNotEmpty(),
                                onToggleSound = viewModel::toggleSound,
                                onPickPhoto = launchSinglePhoto,
                                onResumeEditor = { viewModel.navigate(PixDestination.EDITOR) },
                                onPickCollagePhotos = launchMultiPhoto,
                                onResumeCollage = { viewModel.navigate(PixDestination.COLLAGE) },
                                onRecipeClick = { recipe ->
                                    viewModel.selectRecipeFromHome(recipe)
                                    launchSinglePhoto()
                                }
                            )

                            PixDestination.EDITOR -> EditorScreen(
                                uiState = uiState,
                                feedback = viewModel.feedback,
                                onBack = { viewModel.navigate(PixDestination.HOME) },
                                onUndo = viewModel::undo,
                                onRedo = viewModel::redo,
                                onReset = viewModel::resetEdits,
                                onToggleSound = viewModel::toggleSound,
                                onExport = viewModel::exportEditedPhoto,
                                onSendToCollage = viewModel::sendEditedPhotoToCollage,
                                onUpdateEdit = viewModel::updateEditState,
                                onCommitEdit = viewModel::commitCurrentEdit,
                                onRunAi = viewModel::runOfflineAiAnalysis,
                                onAutoEnhance = viewModel::applyAiAutoEnhance,
                                onApplyAiSuggestion = viewModel::applyAiSuggestedFilter,
                                onFocusObject = viewModel::focusOnDetectedObject,
                                onToggleAiOverlay = viewModel::toggleAiOverlay,
                                onSaveRecipe = viewModel::saveRecipe,
                                onApplyRecipe = viewModel::applyRecipe,
                                onDeleteRecipe = viewModel::deleteRecipe,
                                onImportRecipeCode = viewModel::importRecipeCode
                            )

                            PixDestination.COLLAGE -> CollageScreen(
                                collageState = uiState.collageState,
                                extractedColors = uiState.extractedColors,
                                isExporting = uiState.isExportingCollage,
                                renderer = viewModel.collageRenderer,
                                feedback = viewModel.feedback,
                                onBack = { viewModel.navigate(PixDestination.HOME) },
                                onAddPhotos = launchMultiPhoto,
                                onSelectItem = viewModel::selectCollageItem,
                                onTransformItem = viewModel::transformCollageItem,
                                onSetFrameStyle = viewModel::setSelectedFrameStyle,
                                onSetBorderColor = viewModel::setSelectedBorderColor,
                                onSetCaption = viewModel::setSelectedCaption,
                                onToggleShadow = viewModel::toggleSelectedShadow,
                                onRemoveSelected = viewModel::removeSelectedCollageItem,
                                onSetBackgroundColor = viewModel::setCollageBackground,
                                onSetAspect = viewModel::setCollageAspect,
                                onSetLayout = viewModel::setCollageLayout,
                                onExport = viewModel::exportCollage
                            )
                        }
                    }

                    // Subtle One UI 9 floating feedback toast pill
                    AnimatedVisibility(
                        visible = uiState.statusMessage != null,
                        enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(200)) + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 92.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PixColors.CardElevated.copy(alpha = 0.96f))
                                .border(0.75.dp, PixColors.Champagne.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = uiState.statusMessage.orEmpty(),
                                color = PixColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
