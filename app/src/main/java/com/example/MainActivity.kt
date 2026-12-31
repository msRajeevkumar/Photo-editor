package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioDestination
import com.example.ui.screens.CreationsScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ChitraStudioTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch Intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
        )

        setContent {
            ChitraStudioTheme {
                ChitraStudioApp()
            }
        }
    }
}

@Composable
private fun ChitraStudioApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val creations by viewModel.creations.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadPhotoFromUri(uri)
            if (currentRoute != StudioDestination.EDITOR.route) {
                navController.navigate(StudioDestination.EDITOR.route) {
                    launchSingleTop = true
                }
            }
        }
    }

    val openPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val navigateToTab: (StudioDestination) -> Unit = { destination ->
        if (currentRoute != destination.route) {
            navController.navigate(destination.route) {
                popUpTo(StudioDestination.HOME.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp),
            )
        },
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            NavHost(
                navController = navController,
                startDestination = StudioDestination.HOME.route,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(StudioDestination.HOME.route) {
                    HomeScreen(
                        recentCreations = creations,
                        onPickPhoto = openPhotoPicker,
                        onToolSelected = { tool ->
                            viewModel.selectTool(tool)
                            navigateToTab(StudioDestination.EDITOR)
                        },
                        onSampleSelected = { sample ->
                            viewModel.loadSamplePhoto(sample)
                            navigateToTab(StudioDestination.EDITOR)
                        },
                        onCreationClicked = { creation ->
                            viewModel.viewCreation(creation)
                            navigateToTab(StudioDestination.CREATIONS)
                        },
                        onSeeAllCreations = { navigateToTab(StudioDestination.CREATIONS) },
                    )
                }

                composable(StudioDestination.EDITOR.route) {
                    EditorScreen(
                        uiState = uiState,
                        onBack = { navigateToTab(StudioDestination.HOME) },
                        onPickPhoto = openPhotoPicker,
                        onSampleSelected = viewModel::loadSamplePhoto,
                        onSelectTool = viewModel::selectTool,
                        onSelectPreset = viewModel::selectPreset,
                        onCustomPromptChange = viewModel::updateCustomPrompt,
                        onSelectRatio = viewModel::selectAspectRatio,
                        onGenerateEdit = viewModel::generateEdit,
                        onSliderChange = viewModel::updateCompareSlider,
                        onUndo = viewModel::undoLastEdit,
                        onReset = viewModel::resetToOriginal,
                        onLayerEdit = viewModel::commitEditAsNewBase,
                        onSave = viewModel::saveCurrentToGallery,
                        onShare = viewModel::shareCurrentPhoto,
                        onDismissError = viewModel::dismissError,
                    )
                }

                composable(StudioDestination.CREATIONS.route) {
                    CreationsScreen(
                        creations = creations,
                        activeFilter = uiState.creationsFilter,
                        selectedCreation = uiState.selectedCreationForView,
                        onFilterChange = viewModel::setCreationsFilter,
                        onSelectCreation = viewModel::viewCreation,
                        onOpenStudio = { navigateToTab(StudioDestination.HOME) },
                        onEditAgain = { creation ->
                            viewModel.openCreationInEditor(creation)
                            navigateToTab(StudioDestination.EDITOR)
                        },
                        onSaveCreation = viewModel::saveCreationToGallery,
                        onShareCreation = viewModel::shareCreation,
                        onDeleteCreation = viewModel::deleteCreation,
                    )
                }
            }

            StudioBottomBar(
                currentRoute = currentRoute,
                onNavigate = navigateToTab,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
