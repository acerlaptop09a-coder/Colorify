package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.color.DisplayType
import com.example.ui.AppDestination
import com.example.ui.ColorifyViewModel
import com.example.ui.components.BottomTab
import com.example.ui.components.ColorifySplashOverlay
import com.example.ui.components.FloatingClayNavDock
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.DisplaySetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedColorDetailScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.theme.ColorifyTheme

private val SmoothPageEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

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

    var showSplash by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoEntity != null) "Undo" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoEntity != null) {
                viewModel.undoDelete(event.undoEntity)
            }
        }
    }

    if (destination == AppDestination.SAVED) {
        BackHandler { viewModel.navigateToHome() }
    }

    val showDock = prefs != null && (
        destination == AppDestination.HOME ||
            destination == AppDestination.SAVED ||
            destination == AppDestination.DETAIL
        )
    val selectedTab = if (destination == AppDestination.HOME) BottomTab.HOME else BottomTab.SAVED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val loadedPrefs = prefs
        if (loadedPrefs == null) {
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
                    val pushTween = tween<IntOffset>(durationMillis = 420, easing = SmoothPageEasing)
                    val parallaxTween = tween<IntOffset>(durationMillis = 420, easing = SmoothPageEasing)
                    val fadeInTween = tween<Float>(durationMillis = 320, easing = SmoothPageEasing)
                    val fadeOutTween = tween<Float>(durationMillis = 280, easing = SmoothPageEasing)
                    val depthScaleTween = tween<Float>(durationMillis = 420, easing = SmoothPageEasing)

                    val transition = when {
                        // Home -> Saved: full-width push left
                        initialState == AppDestination.HOME && targetState == AppDestination.SAVED -> {
                            (slideInHorizontally(pushTween) { fullW -> fullW } + fadeIn(fadeInTween)) togetherWith
                                (slideOutHorizontally(parallaxTween) { fullW -> -fullW / 3 } +
                                    scaleOut(targetScale = 0.94f, animationSpec = depthScaleTween) +
                                    fadeOut(fadeOutTween))
                        }
                        // Saved / Detail -> Home: full-width pop right
                        (initialState == AppDestination.SAVED || initialState == AppDestination.DETAIL) &&
                            targetState == AppDestination.HOME -> {
                            (slideInHorizontally(pushTween) { fullW -> -fullW } +
                                scaleIn(initialScale = 0.96f, animationSpec = depthScaleTween) +
                                fadeIn(fadeInTween)) togetherWith
                                (slideOutHorizontally(parallaxTween) { fullW -> fullW / 3 } +
                                    fadeOut(fadeOutTween))
                        }
                        // Saved -> Detail: full-width push from right
                        initialState == AppDestination.SAVED && targetState == AppDestination.DETAIL -> {
                            (slideInHorizontally(pushTween) { fullW -> fullW } + fadeIn(fadeInTween)) togetherWith
                                (slideOutHorizontally(parallaxTween) { fullW -> -fullW / 3 } +
                                    scaleOut(targetScale = 0.94f, animationSpec = depthScaleTween) +
                                    fadeOut(fadeOutTween))
                        }
                        // Detail -> Saved: full-width pop back right
                        initialState == AppDestination.DETAIL && targetState == AppDestination.SAVED -> {
                            (slideInHorizontally(parallaxTween) { fullW -> -fullW / 3 } +
                                scaleIn(initialScale = 0.94f, animationSpec = depthScaleTween) +
                                fadeIn(fadeInTween)) togetherWith
                                (slideOutHorizontally(pushTween) { fullW -> fullW } + fadeOut(fadeOutTween))
                        }
                        // Opening Camera Light Scanner: full-height sheet rises smoothly from bottom
                        targetState == AppDestination.SCANNER -> {
                            (slideInVertically(pushTween) { fullH -> fullH } + fadeIn(fadeInTween)) togetherWith
                                (scaleOut(targetScale = 0.92f, animationSpec = depthScaleTween) + fadeOut(fadeOutTween))
                        }
                        // Closing Camera Light Scanner: glides down smoothly revealing Home
                        initialState == AppDestination.SCANNER -> {
                            (scaleIn(initialScale = 0.92f, animationSpec = depthScaleTween) + fadeIn(fadeInTween)) togetherWith
                                (slideOutVertically(pushTween) { fullH -> fullH } + fadeOut(fadeOutTween))
                        }
                        // Setup -> Home: full-width forward push
                        else -> {
                            (slideInHorizontally(pushTween) { fullW -> fullW } + fadeIn(fadeInTween)) togetherWith
                                (slideOutHorizontally(parallaxTween) { fullW -> -fullW / 2 } +
                                    scaleOut(targetScale = 0.92f, animationSpec = depthScaleTween) +
                                    fadeOut(fadeOutTween))
                        }
                    }

                    // Keep incoming screen rendered on top during push transitions
                    transition.apply {
                        targetContentZIndex = when {
                            targetState == AppDestination.SCANNER -> 3f
                            initialState == AppDestination.SCANNER -> 1f
                            targetState == AppDestination.DETAIL -> 2f
                            initialState == AppDestination.DETAIL -> 1f
                            else -> 2f
                        }
                    }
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
                            onClearSwatch = viewModel::clearActiveSwatch,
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

        // Single persistent floating pill dock so the active clay capsule glides smoothly between tabs
        AnimatedVisibility(
            visible = showDock,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { it }
            ) + fadeIn(tween(240)),
            exit = slideOutVertically(
                animationSpec = tween(260, easing = SmoothPageEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingClayNavDock(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    if (tab == BottomTab.HOME) {
                        viewModel.navigateToHome()
                    } else {
                        viewModel.navigateToSaved()
                    }
                }
            )
        }

        // Tactile clay-styled SnackbarHost floating above the persistent bottom dock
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

        // App-open glide splash: clay icon glides in -> morphs into "Colorify" pill -> glides up to header
        if (showSplash) {
            ColorifySplashOverlay(
                onFinished = { showSplash = false }
            )
        }
    }
}
