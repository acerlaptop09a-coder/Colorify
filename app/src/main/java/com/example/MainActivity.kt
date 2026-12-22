package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.color.DisplayType
import com.example.ui.AppDestination
import com.example.ui.ColorifyViewModel
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.DisplaySetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedColorDetailScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.theme.ColorifyTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ColorifyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val isDarkMode = prefs?.isDarkMode ?: false

            ColorifyTheme(darkTheme = isDarkMode) {
                ColorifyApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ColorifyApp(viewModel: ColorifyViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val savedColors by viewModel.savedColors.collectAsStateWithLifecycle()
    val activeSwatch by viewModel.activeSwatch.collectAsStateWithLifecycle()
    val isActiveSaved by viewModel.isActiveSwatchSaved.collectAsStateWithLifecycle()
    val selectedDetailId by viewModel.selectedDetailId.collectAsStateWithLifecycle()
    val pendingDisplayType by viewModel.pendingSetupDisplayType.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoEntity != null) "Undo" else null,
                duration = if (event.undoEntity != null) SnackbarDuration.Short else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoEntity != null) {
                viewModel.undoDelete(event.undoEntity)
            }
        }
    }

    // Handle back navigation on Saved tab cleanly
    if (destination == AppDestination.SAVED) {
        BackHandler { viewModel.navigateToHome() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val loadedPrefs = prefs
        if (loadedPrefs == null) {
            // Brief blank cream canvas while DataStore loads initial setup flag
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            )
        } else {
            val currentDisplayType: DisplayType = loadedPrefs.displayType
            val isDarkMode = loadedPrefs.isDarkMode

            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    (fadeIn() + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(
                            dampingRatio = 0.65f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )) togetherWith (fadeOut() + scaleOut(targetScale = 0.96f))
                },
                label = "screen_transition"
            ) { screen ->
                when (screen) {
                    AppDestination.SETUP -> {
                        DisplaySetupScreen(
                            selectedType = pendingDisplayType,
                            isDarkMode = isDarkMode,
                            onSelectType = viewModel::selectSetupDisplayType,
                            onToggleTheme = viewModel::toggleDarkMode,
                            onSkip = viewModel::skipSetup,
                            onContinue = { viewModel.completeSetup(pendingDisplayType) }
                        )
                    }

                    AppDestination.HOME -> {
                        HomeScreen(
                            activeSwatch = activeSwatch,
                            isSaved = isActiveSaved,
                            isDarkMode = isDarkMode,
                            onToggleTheme = viewModel::toggleDarkMode,
                            onScanClick = viewModel::navigateToScanner,
                            onSwipeSave = viewModel::saveActiveSwatchBySwipe,
                            onCopy = viewModel::notifyCopied,
                            onNavigateSaved = viewModel::navigateToSaved
                        )
                    }

                    AppDestination.SCANNER -> {
                        CameraScannerScreen(
                            displayType = currentDisplayType,
                            onBack = viewModel::navigateBack,
                            onCapture = viewModel::onColorCaptured
                        )
                    }

                    AppDestination.SAVED -> {
                        SavedScreen(
                            savedColors = savedColors,
                            onSelectColor = viewModel::navigateToDetail,
                            onDeleteColor = viewModel::deleteSavedColor,
                            onCopyHex = viewModel::notifyCopied,
                            onScanFirstColor = viewModel::navigateToScanner,
                            onNavigateHome = viewModel::navigateToHome
                        )
                    }

                    AppDestination.DETAIL -> {
                        val item = savedColors.firstOrNull { it.id == selectedDetailId }
                        if (item != null) {
                            SavedColorDetailScreen(
                                item = item,
                                onBack = viewModel::navigateBack,
                                onDelete = viewModel::deleteSavedColor,
                                onCopy = viewModel::notifyCopied,
                                onNavigateHome = viewModel::navigateToHome,
                                onNavigateSaved = viewModel::navigateToSaved
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.navigateToSaved() }
                        }
                    }
                }
            }
        }

        // Tactile clay-styled SnackbarHost floating above the bottom pill dock
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 92.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(999.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary
            )
        }
    }
}
