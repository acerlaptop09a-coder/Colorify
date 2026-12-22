package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoCamera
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
    onCopy: (String) -> Unit,
    onNavigateSaved: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val swipeOffset = remember { Animatable(0f) }
    val cardPulse = remember { Animatable(1f) }
    val saveThresholdPx = with(density) { 108.dp.toPx() }
    val maxDragPx = with(density) { 185.dp.toPx() }
    var triggeredHaptic by remember { mutableStateOf(false) }

    // Bounce celebration when a new scanned color arrives
    LaunchedEffect(activeSwatch?.hexCode) {
        if (activeSwatch != null) {
            cardPulse.snapTo(0.88f)
            cardPulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium)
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
            // Top Bar: Centered Colorify Title & Theme Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f))
                BrandPill()
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    ThemeTogglePill(
                        isDarkMode = isDarkMode,
                        onToggle = onToggleTheme
                    )
                }
            }

            // Center-Lower Main Claymorphic Swatch Card (Slide Left or Right to Save)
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
                    // Behind-card save indicator shown while dragging left or right
                    if (activeSwatch != null) {
                        val indicatorAlpha = ((dragFraction - 0.12f) / 0.6f).coerceIn(0f, 1f)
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
                                        elevationDp = 10.dp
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
                        animationSpec = ColorifyMotion.ColorSpring,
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
                                            val resistance = if (activeSwatch == null) 0.32f else 0.85f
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
                                                    dampingRatio = 0.50f,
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
                                elevationDp = 20.dp
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Inner Clay Swatch Canvas
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(256.dp)
                                .claySwatchSurface(
                                    swatchColor = animatedSwatchColor,
                                    cornerRadius = 24.dp,
                                    elevationDp = 10.dp
                                )
                                .padding(16.dp)
                        ) {
                            if (activeSwatch == null) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_blank),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF4D453E)
                                    )
                                    Text(
                                        text = stringResource(R.string.home_blank_hint),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF7F756D)
                                    )
                                }
                            } else {
                                // Saved badge pops in only after swiping left or right
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isSaved,
                                    enter = scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring) + fadeIn(),
                                    exit = scaleOut() + fadeOut(),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clayCardSurface(
                                                cornerRadius = 999.dp,
                                                backgroundColor = MaterialTheme.colorScheme.primary,
                                                isActive = true,
                                                elevationDp = 6.dp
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
                        }

                        // Color Code Readout Section
                        if (activeSwatch == null) {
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Closest color name + active panel profile
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeSwatch.colorName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = activeSwatch.displayProfile,
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                                HomeCodeRow(
                                    label = stringResource(R.string.label_hex),
                                    value = activeSwatch.hexCode,
                                    onCopy = {
                                        copyToClipboard(context, "HEX", activeSwatch.hexCode)
                                        onCopy(activeSwatch.hexCode)
                                    }
                                )
                                HomeCodeRow(
                                    label = stringResource(R.string.label_rgb),
                                    value = activeSwatch.rgbFormatted,
                                    onCopy = {
                                        copyToClipboard(context, "RGB", activeSwatch.rgbCopyValue)
                                        onCopy(activeSwatch.rgbCopyValue)
                                    }
                                )
                                HomeCodeRow(
                                    label = stringResource(R.string.label_hsl),
                                    value = activeSwatch.hslFormatted,
                                    onCopy = {
                                        copyToClipboard(context, "HSL", activeSwatch.hslCopyValue)
                                        onCopy(activeSwatch.hslCopyValue)
                                    }
                                )
                            }
                        }
                    }
                }

                // Subtle directional cue for swipe-to-save when a color is scanned
                AnimatedVisibility(
                    visible = activeSwatch != null,
                    enter = fadeIn() + scaleIn(animationSpec = ColorifyMotion.BounceSpring),
                    exit = fadeOut() + scaleOut()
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

                Spacer(modifier = Modifier.height(22.dp))

                // Primary Scan Color Button
                ClayPrimaryButton(
                    text = stringResource(R.string.action_scan_color),
                    onClick = onScanClick,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    testTag = "home_scan_color_button"
                )
            }

            // Bottom Floating Pill Navigation Dock
            FloatingClayNavDock(
                selectedTab = BottomTab.HOME,
                onSelectTab = { tab ->
                    if (tab == BottomTab.SAVED) onNavigateSaved()
                }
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
                    (scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring) + fadeIn()) togetherWith
                        (scaleOut() + fadeOut())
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
