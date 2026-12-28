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
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.ui.screens.CollageScreen
import com.pix.studio.ui.screens.EditorScreen
import com.pix.studio.ui.screens.SettingsScreen
import com.pix.studio.ui.screens.StudioHomeScreen
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PixViewModel by viewModels()
    internal val pixViewModel: PixViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )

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
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "pixScreenNav"
                    ) { dest ->
                        when (dest) {
                            PixDestination.HOME -> StudioHomeScreen(
                                recipes = uiState.recipes,
                                hasActivePhoto = uiState.sourceBitmap != null,
                                hasCollageItems = uiState.collageState.items.isNotEmpty(),
                                onOpenSettings = { viewModel.navigate(PixDestination.SETTINGS) },
                                onPickPhoto = launchSinglePhoto,
                                onResumeEditor = { viewModel.navigate(PixDestination.EDITOR) },
                                onPickCollagePhotos = launchMultiPhoto,
                                onResumeCollage = { viewModel.navigate(PixDestination.COLLAGE) },
                                onRecipeClick = { recipe ->
                                    viewModel.selectRecipeFromHome(recipe)
                                    launchSinglePhoto()
                                }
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
                                onSendToCollage = viewModel::sendEditedPhotoToCollage,
                                onUpdateEdit = viewModel::updateEditState,
                                onCommitEdit = viewModel::commitCurrentEdit,
                                onAutoEnhance = viewModel::applyAutoEnhance,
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
                                onExport = viewModel::exportCollage
                            )
                        }
                    }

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
                                fontFamily = MichromaFont,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
