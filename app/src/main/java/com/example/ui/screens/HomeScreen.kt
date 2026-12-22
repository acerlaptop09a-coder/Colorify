package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.color.ColorReading
import com.example.ui.components.BackPillButton
import com.example.ui.components.BottomTab
import com.example.ui.components.BrandPill
import com.example.ui.components.ClayPrimaryButton
import com.example.ui.components.ColorifyMotion
import com.example.ui.components.FloatingClayNavDock
import com.example.ui.components.ThemeTogglePill
import com.example.ui.components.bounceScaleOnPress
import com.example.ui.components.clayCardSurface
import com.example.ui.components.claySwatchSurface
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    activeSwatch: ColorReading?,
    isSaved: Boolean,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onScanClick: () -> Unit,
    onSwipeSave: () -> Boolean,
    onClearSwatch: () -> Unit,
    onCopy: (String) -> Unit,
    onNavigateSaved: () -> Unit
) {
    if (activeSwatch != null) {
        BackHandler { onClearSwatch() }
    }

    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val swipeOffset = remember { Animatable(0f) }
    val cardPulse = remember { Animatable(1f) }
    val saveThresholdPx = with(density) { 108.dp.toPx() }
    val maxDragPx = with(density) { 185.dp.toPx() }
    var triggeredHaptic by remember { mutableStateOf(false) }

    // Smooth spring bounce when a scanned color lands on Home
    LaunchedEffect(activeSwatch?.hexCode) {
        if (activeSwatch != null) {
            cardPulse.snapTo(0.88f)
            cardPulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    val dragFraction = (abs(swipeOffset.value) / saveThresholdPx).coerceIn(0f, 1.15f)
    val isReadyToSave = activeSwatch != null && !isSaved && abs(swipeOffset.value) >= saveThresholdPx

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Back (when a scanned swatch is open) | Colorify | Theme Toggle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSwatch != null,
                    enter = fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.78f,
                        animationSpec = ColorifyMotion.SnappyBounceSpring
                    ),
                    exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.78f),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    BackPillButton(
                        onBack = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onClearSwatch()
                        },
                        modifier = Modifier.testTag("home_palette_back_button")
                    )
                }
                BrandPill(modifier = Modifier.align(Alignment.Center))
                ThemeTogglePill(
                    isDarkMode = isDarkMode,
                    onToggle = onToggleTheme,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            // Center Claymorphic Swatch Card + Scan color pill matching exact reference proportions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    // Behind-card save indicator shown while sliding left or right
                    if (activeSwatch != null) {
                        val indicatorAlpha = ((dragFraction - 0.12f) / 0.55f).coerceIn(0f, 1f)
                        val indicatorScale by animateFloatAsState(
                            targetValue = if (isReadyToSave) 1.08f else 0.90f,
                            animationSpec = ColorifyMotion.SnappyBounceSpring,
                            label = "save_indicator_scale"
                        )
                        val alignSide = if (swipeOffset.value >= 0f) {
                            Alignment.CenterStart
                        } else {
                            Alignment.CenterEnd
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            contentAlignment = alignSide
                        ) {
                            Column(
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = indicatorAlpha
                                        scaleX = indicatorScale
                                        scaleY = indicatorScale
                                    }
                                    .clayCardSurface(
                                        cornerRadius = 24.dp,
                                        backgroundColor = if (isReadyToSave || isSaved) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        isActive = isReadyToSave || isSaved,
                                        elevationDp = 12.dp
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isReadyToSave || isSaved) {
                                        Icons.Rounded.BookmarkAdded
                                    } else {
                                        Icons.Rounded.BookmarkBorder
                                    },
                                    contentDescription = null,
                                    tint = if (isReadyToSave || isSaved) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = when {
                                        isSaved -> "Saved"
                                        isReadyToSave -> "Release"
                                        else -> "Save"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isReadyToSave || isSaved) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    // Swipeable Clay Swatch Card
                    val animatedSwatchColor by animateColorAsState(
                        targetValue = activeSwatch?.composeColor ?: Color.White,
                        animationSpec = ColorifyMotion.ColorTween,
                        label = "home_swatch_color"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_swatch_card")
                            .offset { IntOffset(swipeOffset.value.roundToInt(), 0) }
                            .graphicsLayer {
                                scaleX = cardPulse.value
                                scaleY = cardPulse.value
                                rotationZ = (swipeOffset.value / maxDragPx) * 7f
                            }
                            .pointerInput(activeSwatch?.hexCode, isSaved) {
                                detectHorizontalDragGestures(
                                    onDragStart = { triggeredHaptic = false },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            val resistance = if (activeSwatch == null) 0.30f else 0.85f
                                            val next = (swipeOffset.value + dragAmount * resistance)
                                                .coerceIn(-maxDragPx, maxDragPx)
                                            swipeOffset.snapTo(next)
                                            if (activeSwatch != null && !isSaved &&
                                                abs(next) >= saveThresholdPx && !triggeredHaptic
                                            ) {
                                                triggeredHaptic = true
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        scope.launch {
                                            val crossedThreshold = abs(swipeOffset.value) >= saveThresholdPx
                                            if (activeSwatch != null && crossedThreshold) {
                                                val savedNow = onSwipeSave()
                                                if (savedNow) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                                }
                                                cardPulse.snapTo(1.05f)
                                                launch {
                                                    cardPulse.animateTo(
                                                        1f,
                                                        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                                                    )
                                                }
                                            }
                                            swipeOffset.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.52f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            swipeOffset.animateTo(
                                                targetValue = 0f,
                                                animationSpec = ColorifyMotion.BounceSpring
                                            )
                                        }
                                    }
                                )
                            }
                            .clayCardSurface(
                                cornerRadius = 32.dp,
                                backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                                elevationDp = 24.dp
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Inner Clay Swatch Canvas — exact serene "blank" state from reference screenshots
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(264.dp)
                                .claySwatchSurface(
                                    swatchColor = animatedSwatchColor,
                                    cornerRadius = 24.dp,
                                    elevationDp = 14.dp
                                )
                                .padding(16.dp)
                        ) {
                            AnimatedContent(
                                targetState = activeSwatch == null,
                                transitionSpec = {
                                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                },
                                modifier = Modifier.align(Alignment.Center),
                                label = "blank_label_anim"
                            ) { isBlank ->
                                if (isBlank) {
                                    Text(
                                        text = stringResource(R.string.home_blank),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF4D453E)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(1.dp))
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = activeSwatch != null && isSaved,
                                enter = scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring) + fadeIn(tween(180)),
                                exit = scaleOut() + fadeOut(tween(140)),
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clayCardSurface(
                                            cornerRadius = 999.dp,
                                            backgroundColor = MaterialTheme.colorScheme.primary,
                                            isActive = true,
                                            elevationDp = 8.dp
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdded,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.action_saved_swatch),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        // Color Code Readout Section — exact minimal HEX row when blank
                        AnimatedContent(
                            targetState = activeSwatch,
                            transitionSpec = {
                                (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f)) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f))
                            },
                            label = "home_code_anim"
                        ) { swatch ->
                            if (swatch == null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_hex),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "#FFFFFF",
                                        style = MonoMediumStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = swatch.colorName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = swatch.displayProfile,
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f))

                                    HomeCodeRow(
                                        label = stringResource(R.string.label_hex),
                                        value = swatch.hexCode,
                                        onCopy = {
                                            copyToClipboard(context, "HEX", swatch.hexCode)
                                            onCopy(swatch.hexCode)
                                        }
                                    )
                                    HomeCodeRow(
                                        label = stringResource(R.string.label_rgb),
                                        value = swatch.rgbFormatted,
                                        onCopy = {
                                            copyToClipboard(context, "RGB", swatch.rgbCopyValue)
                                            onCopy(swatch.rgbCopyValue)
                                        }
                                    )
                                    HomeCodeRow(
                                        label = stringResource(R.string.label_hsl),
                                        value = swatch.hslFormatted,
                                        onCopy = {
                                            copyToClipboard(context, "HSL", swatch.hslCopyValue)
                                            onCopy(swatch.hslCopyValue)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle directional cue for swipe-to-save when a color is scanned
                AnimatedVisibility(
                    visible = activeSwatch != null,
                    enter = fadeIn(tween(240)) + scaleIn(animationSpec = ColorifyMotion.BounceSpring),
                    exit = fadeOut(tween(160)) + scaleOut()
                ) {
                    Row(
                        modifier = Modifier.padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSaved) {
                                "Saved locally"
                            } else {
                                "Slide left or right to save · otherwise discarded"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Compact centered Scan color clay pill button matching reference screenshots
                ClayPrimaryButton(
                    text = stringResource(R.string.action_scan_color),
                    onClick = onScanClick,
                    horizontalPadding = 24.dp,
                    verticalPadding = 12.dp,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    testTag = "home_scan_color_button"
                )
            }

            // Space reserved for shared floating pill navigation dock
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(82.dp)
            )
        }
    }
}

@Composable
internal fun HomeCodeRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    val view = LocalView.current
    var copied by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
            .bounceScaleOnPress(pressed = pressed, pressedScale = 0.97f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                copied = true
                onCopy()
            }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = value,
                style = MonoMediumStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            AnimatedContent(
                targetState = copied,
                transitionSpec = {
                    (scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring) + fadeIn(tween(150))) togetherWith
                        (scaleOut() + fadeOut(tween(120)))
                },
                label = "copy_icon_anim"
            ) { isCopied ->
                Icon(
                    imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_format, label),
                    tint = if (isCopied) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

internal fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    manager?.setPrimaryClip(ClipData.newPlainText(label, text))
}
