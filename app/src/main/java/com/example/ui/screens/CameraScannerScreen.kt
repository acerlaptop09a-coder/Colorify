package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.color.ColorMath
import com.example.color.ColorReading
import com.example.color.DisplayType
import com.example.color.LightFlashPhase
import com.example.color.RgbSample
import com.example.color.SpectralColorSolver
import com.example.color.SpectralScanResult
import com.example.ui.components.BackPillButton
import com.example.ui.components.ClayIconButton
import com.example.ui.components.ClayPrimaryButton
import com.example.ui.components.ColorifyMotion
import com.example.ui.components.clayCardSurface
import com.example.ui.components.claySwatchSurface
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private enum class ScanStage {
    READY,
    FLASHING,
    SOLVED
}

@Composable
fun CameraScannerScreen(
    displayType: DisplayType,
    onBack: () -> Unit,
    onCapture: (ColorReading) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionScreen(
            showSettingsHint = permissionRequested,
            onBack = onBack,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            }
        )
        return
    }

    AutoLightScannerContent(
        displayType = displayType,
        onBack = onBack,
        onColorSolved = onCapture
    )
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun AutoLightScannerContent(
    displayType: DisplayType,
    onBack: () -> Unit,
    onColorSolved: (ColorReading) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    // Always start on the front camera so the display's own light flashes onto the item
    var useFrontCamera by remember { mutableStateOf(true) }
    var stage by remember { mutableStateOf(ScanStage.READY) }
    var activePhaseIndex by remember { mutableIntStateOf(0) }
    var activePhase by remember { mutableStateOf(LightFlashPhase.AMBIENT_PRE) }
    var solvedResult by remember { mutableStateOf<SpectralScanResult?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lensFlipDegrees by remember { mutableFloatStateOf(0f) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    // Remember original window brightness so it is always restored after flashing
    val originalBrightness = remember {
        activity?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    val isCollecting = remember { AtomicBoolean(false) }
    val phaseBuffer = remember { Collections.synchronizedList(ArrayList<RgbSample>(16)) }
    val latestSampleRef = remember { AtomicReference<RgbSample?>(null) }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val errorFallbackMsg = stringResource(R.string.msg_camera_error)

    fun setWindowBrightness(brightness: Float) {
        val window = activity?.window ?: return
        val params = window.attributes
        params.screenBrightness = brightness
        window.attributes = params
    }

    fun setAeAwbLock(camera: Camera?, lock: Boolean): Boolean {
        val cam = camera ?: return false
        return try {
            val options = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, lock)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, lock)
                .build()
            Camera2CameraControl.from(cam.cameraControl).setCaptureRequestOptions(options)
            true
        } catch (_: Exception) {
            false
        }
    }

    val isDisposed = remember { AtomicBoolean(false) }

    // Restore brightness, unlock AE/AWB, & release camera cleanly on exit
    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            isCollecting.set(false)
            setAeAwbLock(boundCamera, false)
            setWindowBrightness(originalBrightness)
            runCatching {
                val providerFuture = ProcessCameraProvider.getInstance(context)
                if (providerFuture.isDone) {
                    providerFuture.get().unbindAll()
                }
            }
            analyzerExecutor.shutdown()
        }
    }

    LaunchedEffect(useFrontCamera, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (isDisposed.get()) return@addListener
            try {
                val cameraProvider = providerFuture.get()
                cameraProvider.unbindAll()

                val desiredSelector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val activeSelector = when {
                    cameraProvider.hasCamera(desiredSelector) -> desiredSelector
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> null
                }

                if (activeSelector == null) {
                    cameraError = errorFallbackMsg
                    return@addListener
                }

                cameraError = null

                val preview = Preview.Builder()
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                var reusableBuffer = ByteArray(0)

                imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                    try {
                        val plane = imageProxy.planes.firstOrNull() ?: return@setAnalyzer
                        val buffer = plane.buffer
                        val needed = buffer.remaining()
                        if (reusableBuffer.size != needed) {
                            reusableBuffer = ByteArray(needed)
                        }
                        buffer.rewind()
                        buffer.get(reusableBuffer, 0, needed)

                        val meanRgb = ColorMath.sampleCenterTrimmedMean(
                            rgbaBytes = reusableBuffer,
                            width = imageProxy.width,
                            height = imageProxy.height,
                            rowStride = plane.rowStride,
                            pixelStride = plane.pixelStride,
                            sampleFraction = 0.12f
                        ) ?: return@setAnalyzer

                        val sample = RgbSample(
                            r = meanRgb.first.toFloat(),
                            g = meanRgb.second.toFloat(),
                            b = meanRgb.third.toFloat()
                        )
                        latestSampleRef.set(sample)

                        if (isCollecting.get()) {
                            phaseBuffer.add(sample)
                        }
                    } finally {
                        imageProxy.close()
                    }
                }

                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    activeSelector,
                    preview,
                    imageAnalysis
                )
            } catch (_: Exception) {
                cameraError = errorFallbackMsg
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Automatic multi-light spectral flash sequence with true AE/AWB lock after white reference
    LaunchedEffect(stage) {
        if (stage != ScanStage.FLASHING) return@LaunchedEffect

        val phaseResults = mutableMapOf<LightFlashPhase, RgbSample>()
        var aeAwbLocked = false
        try {
            // Ensure auto-exposure/AWB are unlocked initially so WHITE settles cleanly
            setAeAwbLock(boundCamera, false)
            // Temporarily drive screen to peak luminance so the display illuminates the object
            setWindowBrightness(1.0f)
            val phases = LightFlashPhase.entries

            for (index in phases.indices) {
                val phase = phases[index]
                activePhaseIndex = index
                activePhase = phase
                isCollecting.set(false)
                phaseBuffer.clear()

                // Wait for display flash to light up the item & camera sensor to adapt
                delay(phase.settleMs)

                phaseBuffer.clear()
                isCollecting.set(true)

                val startWaitMs = System.currentTimeMillis()
                while (phaseBuffer.size < phase.requiredFrames &&
                    System.currentTimeMillis() - startWaitMs < 720L
                ) {
                    delay(35L)
                }

                isCollecting.set(false)
                val snapshot = synchronized(phaseBuffer) { phaseBuffer.toList() }
                val avg = SpectralColorSolver.averageSamples(snapshot)
                    ?: latestSampleRef.get()
                    ?: RgbSample(255f, 255f, 255f)
                phaseResults[phase] = avg

                // Lock exposure and white balance right after WHITE so RGB/Warm/Cool/Post share identical gain
                if (phase == LightFlashPhase.WHITE) {
                    aeAwbLocked = setAeAwbLock(boundCamera, true)
                }
            }

            // Automatically solve the real intrinsic color in linear light
            val result = SpectralColorSolver.solve(phaseResults, displayType, aeAwbLocked)
            solvedResult = result
            stage = ScanStage.SOLVED
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } finally {
            isCollecting.set(false)
            setAeAwbLock(boundCamera, false)
            setWindowBrightness(originalBrightness)
        }

        // Readable reveal showing Raw vs Calibrated comparison before smoothly returning to Home
        delay(1200L)
        solvedResult?.let { onColorSolved(it.reading) }
    }

    val switchRotation by animateFloatAsState(
        targetValue = lensFlipDegrees,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "lens_switch_rotation"
    )

    val solvedScale = remember { Animatable(0.75f) }
    LaunchedEffect(stage) {
        if (stage == ScanStage.SOLVED) {
            solvedScale.snapTo(0.72f)
            solvedScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Keep CameraX Preview mounted at all times so ImageAnalysis keeps streaming frames during flashes
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen calibrated spectral light flash layer
        if (stage == ScanStage.FLASHING) {
            val useDarkInk = activePhase.isDarkOverlay
            val inkColor = if (useDarkInk) Color(0xFF1D1B1A) else Color(0xFFFFFFFF)
            val badgeBg = if (useDarkInk) {
                Color.Black.copy(alpha = 0.14f)
            } else {
                Color.White.copy(alpha = 0.22f)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(activePhase.flashColor)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                // Minimal unobtrusive cancel pill so 95%+ of the screen acts as pure studio light
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("scanner_cancel_flash_button")
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeBg)
                        .clickable(role = Role.Button) {
                            scope.launch {
                                isCollecting.set(false)
                                setAeAwbLock(boundCamera, false)
                                setWindowBrightness(originalBrightness)
                                stage = ScanStage.READY
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = inkColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.scanner_cancel_flash),
                        style = MaterialTheme.typography.labelSmall,
                        color = inkColor
                    )
                }

                // Compact phase indicator pill at the bottom edge so upper screen shines brightly on the item
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeBg)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${activePhaseIndex + 1} / ${LightFlashPhase.entries.size} · ${activePhase.label}",
                        style = MonoSmallStyle,
                        color = inkColor
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LightFlashPhase.entries.forEachIndexed { idx, phase ->
                            val isCurrent = idx == activePhaseIndex
                            val isDone = idx < activePhaseIndex
                            val dotScale by animateFloatAsState(
                                targetValue = if (isCurrent) 1.35f else 1f,
                                animationSpec = ColorifyMotion.SnappyBounceSpring,
                                label = "flash_dot_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 11.dp else 8.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isDone -> inkColor
                                            isCurrent -> phase.flashColor
                                            else -> inkColor.copy(alpha = 0.28f)
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = inkColor.copy(alpha = if (isCurrent) 0.9f else 0.45f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Brief auto-resolved reveal overlay before bouncing directly back to Home
        AnimatedVisibility(
            visible = stage == ScanStage.SOLVED && solvedResult != null,
            enter = fadeIn() + scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring),
            exit = fadeOut() + scaleOut()
        ) {
            val res = solvedResult
            if (res != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = solvedScale.value
                                scaleY = solvedScale.value
                            }
                            .clayCardSurface(
                                cornerRadius = 32.dp,
                                backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                                elevationDp = 22.dp
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Side-by-side Raw vs Calibrated comparison so real calibration is clearly visible
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .claySwatchSurface(
                                            swatchColor = res.rawReading.composeColor,
                                            cornerRadius = 22.dp,
                                            elevationDp = 8.dp
                                        )
                                )
                                Text(
                                    text = stringResource(R.string.scanner_raw_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = res.rawReading.hexCode,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(112.dp)
                                        .claySwatchSurface(
                                            swatchColor = res.reading.composeColor,
                                            cornerRadius = 26.dp,
                                            elevationDp = 14.dp
                                        )
                                )
                                Text(
                                    text = stringResource(R.string.scanner_calibrated_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = res.reading.hexCode,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = res.reading.colorName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (res.aeAwbLocked) {
                                Text(
                                    text = stringResource(R.string.scanner_ae_awb_locked),
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (res.driftCorrected) {
                                Text(
                                    text = stringResource(R.string.scanner_drift_corrected),
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Light lock ${res.lightLockPercent}%",
                            style = MonoMediumStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // READY positioning state (no manual color picking — single auto-flash start trigger)
        if (stage == ScanStage.READY) {
            // Clean error overlay if camera couldn't bind
            if (cameraError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .clayCardSurface(
                                cornerRadius = 32.dp,
                                backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                                elevationDp = 16.dp
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = cameraError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        ClayPrimaryButton(
                            text = stringResource(R.string.action_switch_camera),
                            onClick = {
                                lensFlipDegrees += 180f
                                useFrontCamera = !useFrontCamera
                            },
                            testTag = "scanner_error_switch_button"
                        )
                    }
                }
            }

            // Center alignment ring guiding item placement before flashes fire
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(120.dp)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.44f
                val innerR = size.minDimension * 0.22f
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = outerR + 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = outerR,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.75f),
                    radius = innerR,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Overlay HUD Controls
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: Back, Active Lens Indicator, Switch Camera
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BackPillButton(
                        onBack = onBack,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )

                    Box(
                        modifier = Modifier
                            .clayCardSurface(
                                cornerRadius = 999.dp,
                                backgroundColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                                elevationDp = 10.dp
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (useFrontCamera) {
                                stringResource(R.string.scanner_front_lens)
                            } else {
                                stringResource(R.string.scanner_rear_lens)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    ClayIconButton(
                        onClick = {
                            lensFlipDegrees += 180f
                            useFrontCamera = !useFrontCamera
                        },
                        contentDescription = stringResource(R.string.action_switch_camera),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        testTag = "scanner_switch_camera_button"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = switchRotation }
                        )
                    }
                }

                // Bottom Automatic Multi-Light Trigger Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .navigationBarsPadding()
                        .clayCardSurface(
                            cornerRadius = 32.dp,
                            backgroundColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                            elevationDp = 22.dp
                        )
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mini spectrum preview showing the calibrated lights that will flash automatically
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LightFlashPhase.entries.forEach { phase ->
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(phase.flashColor)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.scanner_hint),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(R.string.scanner_auto_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = displayType.summaryLabel,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    ClayPrimaryButton(
                        text = stringResource(R.string.scanner_start_flash),
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            activePhaseIndex = 0
                            activePhase = LightFlashPhase.AMBIENT_PRE
                            stage = ScanStage.FLASHING
                        },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Flare,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        testTag = "scanner_start_flash_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionScreen(
    showSettingsHint: Boolean,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        BackPillButton(
            onBack = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 8.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clayCardSurface(
                    cornerRadius = 32.dp,
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                    elevationDp = 18.dp
                )
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = stringResource(R.string.scanner_permission_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.scanner_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            ClayPrimaryButton(
                text = stringResource(
                    if (showSettingsHint) R.string.action_open_settings else R.string.action_grant_camera
                ),
                onClick = if (showSettingsHint) onOpenSettings else onRequestPermission,
                modifier = Modifier.fillMaxWidth(),
                testTag = "camera_permission_button"
            )
        }
    }
}
