package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalClayPalette

/**
 * Shared spring & easing specs for smooth A-to-Z Colorify motion.
 */
object ColorifyMotion {
    val BounceSpring = spring<Float>(
        dampingRatio = 0.58f,
        stiffness = Spring.StiffnessMediumLow
    )
    val SnappyBounceSpring = spring<Float>(
        dampingRatio = 0.50f,
        stiffness = Spring.StiffnessMedium
    )
    val GentleSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessLow
    )
    val SmoothSlideDp = spring<Dp>(
        dampingRatio = 0.68f,
        stiffness = 380f
    )
    val ColorTween = tween<Color>(
        durationMillis = 320,
        easing = FastOutSlowInEasing
    )
}

/**
 * Renders true 3-layer Chroma Cream pillowy claymorphism matching the attached reference screens:
 * 1. Diffused warm outer drop shadow below the surface
 * 2. Soft puffy top-left inner highlight cushion
 * 3. Deep warm bottom-right inner bevel shadow
 */
fun Modifier.claySurface(
    cornerRadius: Dp,
    backgroundColor: Color,
    isActive: Boolean = false,
    elevationDp: Dp = 14.dp,
    shadowColorOverride: Color? = null,
    highlightColorOverride: Color? = null,
    innerShadowColorOverride: Color? = null
): Modifier = this.then(
    Modifier
        .drawBehind {
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val shadowPx = elevationDp.toPx()
            val outerColor = shadowColorOverride ?: Color.Black.copy(alpha = 0.14f)
            drawIntoCanvas { canvas ->
                val mainShadow = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.TRANSPARENT
                    setShadowLayer(
                        shadowPx * 1.15f,
                        0f,
                        shadowPx * 0.45f,
                        outerColor.toArgb()
                    )
                }
                canvas.nativeCanvas.drawRoundRect(
                    0f, 0f, size.width, size.height, radiusPx, radiusPx, mainShadow
                )

                val softAmbient = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.TRANSPARENT
                    setShadowLayer(
                        shadowPx * 0.55f,
                        0f,
                        shadowPx * 0.2f,
                        outerColor.copy(alpha = (outerColor.alpha * 0.65f).coerceIn(0f, 1f)).toArgb()
                    )
                }
                canvas.nativeCanvas.drawRoundRect(
                    0f, 0f, size.width, size.height, radiusPx, radiusPx, softAmbient
                )
            }
        }
        .clip(RoundedCornerShape(cornerRadius))
        .background(backgroundColor)
        .drawWithContent {
            drawContent()
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val clip = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                )
            }

            val hi = highlightColorOverride ?: Color.White.copy(alpha = if (isActive) 0.26f else 0.78f)
            val lo = innerShadowColorOverride ?: Color.Black.copy(alpha = if (isActive) 0.34f else 0.16f)

            clipPath(clip) {
                // Wide soft inner top-left specular cushion
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(hi, hi.copy(alpha = hi.alpha * 0.28f), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.58f, size.height * 0.58f)
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 16.dp.toPx())
                )
                // Wide soft inner bottom-right clay bevel
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, lo.copy(alpha = lo.alpha * 0.32f), lo),
                        start = Offset(size.width * 0.42f, size.height * 0.42f),
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 16.dp.toPx())
                )
                // Crisp subtle pillow sheen line along the top-left inner rim
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            hi.copy(alpha = (hi.alpha * 0.9f).coerceIn(0f, 1f)),
                            Color.Transparent
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.65f, size.height * 0.65f)
                    ),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(
                        (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                        (size.height - 2.dp.toPx()).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius((radiusPx - 1.dp.toPx()).coerceAtLeast(0f)),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
)

@Composable
fun Modifier.clayCardSurface(
    cornerRadius: Dp = 32.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    isActive: Boolean = false,
    elevationDp: Dp = 18.dp
): Modifier {
    val clay = LocalClayPalette.current
    return claySurface(
        cornerRadius = cornerRadius,
        backgroundColor = backgroundColor,
        isActive = isActive,
        elevationDp = elevationDp,
        shadowColorOverride = if (isActive) clay.activeShadow else clay.outerShadow,
        highlightColorOverride = if (isActive) clay.activeHighlight else clay.highlight,
        innerShadowColorOverride = if (isActive) clay.activeInnerShadow else clay.innerShadow
    )
}

@Composable
fun Modifier.claySwatchSurface(
    swatchColor: Color,
    cornerRadius: Dp = 24.dp,
    elevationDp: Dp = 12.dp
): Modifier {
    val luminance = 0.299f * swatchColor.red + 0.587f * swatchColor.green + 0.114f * swatchColor.blue
    val hiAlpha = if (luminance > 0.80f) 0.95f else 0.44f
    val loAlpha = if (luminance > 0.80f) 0.24f else 0.30f
    return claySurface(
        cornerRadius = cornerRadius,
        backgroundColor = swatchColor,
        elevationDp = elevationDp,
        shadowColorOverride = if (luminance > 0.85f) {
            Color(0x2B443627)
        } else {
            swatchColor.copy(alpha = 0.34f)
        },
        highlightColorOverride = Color.White.copy(alpha = hiAlpha),
        innerShadowColorOverride = Color(0xFF2B2219).copy(alpha = loAlpha)
    )
}

@Composable
fun Modifier.bounceScaleOnPress(
    pressed: Boolean,
    pressedScale: Float = 0.93f
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = ColorifyMotion.SnappyBounceSpring,
        label = "bounce_press_scale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun BrandPill(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.app_name)
) {
    val bg = MaterialTheme.colorScheme.primary
    val fg = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = modifier
            .clayCardSurface(
                cornerRadius = 999.dp,
                backgroundColor = bg,
                isActive = true,
                elevationDp = 14.dp
            )
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = fg
        )
    }
}

@Composable
fun ClayIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    isActive: Boolean = false,
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .bounceScaleOnPress(pressed = pressed, pressedScale = 0.88f)
            .clayCardSurface(
                cornerRadius = 999.dp,
                backgroundColor = containerColor,
                isActive = isActive,
                elevationDp = 12.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                role = Role.Button,
                onClickLabel = contentDescription
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun ThemeTogglePill(
    isDarkMode: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cd = stringResource(if (isDarkMode) R.string.cd_theme_light else R.string.cd_theme_dark)
    ClayIconButton(
        onClick = onToggle,
        contentDescription = cd,
        modifier = modifier,
        testTag = "theme_toggle_button"
    ) {
        AnimatedContent(
            targetState = isDarkMode,
            transitionSpec = {
                (scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring, initialScale = 0.45f) + fadeIn(tween(180))) togetherWith
                    (scaleOut(targetScale = 0.45f) + fadeOut(tween(140)))
            },
            label = "theme_icon_anim"
        ) { dark ->
            Icon(
                imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BackPillButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    ClayIconButton(
        onClick = onBack,
        contentDescription = stringResource(R.string.cd_back),
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier,
        testTag = "back_button"
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ClayPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    horizontalPadding: Dp = 26.dp,
    verticalPadding: Dp = 14.dp,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.5f,
        animationSpec = tween(220),
        label = "btn_alpha"
    )

    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minHeight = 50.dp)
            .graphicsLayer { this.alpha = alpha }
            .bounceScaleOnPress(pressed = pressed && enabled, pressedScale = 0.93f)
            .clayCardSurface(
                cornerRadius = 999.dp,
                backgroundColor = containerColor,
                isActive = true,
                elevationDp = 14.dp
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                role = Role.Button
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onClick()
            }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingIcon()
        }
    }
}

enum class BottomTab {
    HOME, SAVED
}

/**
 * Floating claymorphic pill navigation dock with a single sliding active capsule that glides
 * smoothly left and right between Home and Saved tabs.
 */
@Composable
fun FloatingClayNavDock(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val homeSelected = selectedTab == BottomTab.HOME

    // Shared active pill glides seamlessly across the dock track
    val activePillWidth by animateDpAsState(
        targetValue = if (homeSelected) 118.dp else 118.dp,
        animationSpec = ColorifyMotion.SmoothSlideDp,
        label = "dock_pill_w"
    )
    val activePillOffsetX by animateDpAsState(
        targetValue = if (homeSelected) 0.dp else 52.dp,
        animationSpec = ColorifyMotion.SmoothSlideDp,
        label = "dock_pill_x"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clayCardSurface(
                    cornerRadius = 999.dp,
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    isActive = false,
                    elevationDp = 16.dp
                )
                .padding(6.dp)
        ) {
            // Sliding puffy active clay pill underneath the tab icons/labels
            Box(
                modifier = Modifier
                    .offset(x = activePillOffsetX)
                    .width(activePillWidth)
                    .height(48.dp)
                    .clayCardSurface(
                        cornerRadius = 999.dp,
                        backgroundColor = MaterialTheme.colorScheme.primary,
                        isActive = true,
                        elevationDp = 12.dp
                    )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                DockTabSlot(
                    label = stringResource(R.string.nav_home),
                    isSelected = homeSelected,
                    selectedIcon = Icons.Rounded.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    widthDp = if (homeSelected) 118.dp else 52.dp,
                    testTag = "nav_home_tab",
                    onClick = {
                        if (!homeSelected) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectTab(BottomTab.HOME)
                        }
                    }
                )
                DockTabSlot(
                    label = stringResource(R.string.nav_saved),
                    isSelected = !homeSelected,
                    selectedIcon = Icons.Rounded.Bookmark,
                    unselectedIcon = Icons.Outlined.BookmarkBorder,
                    widthDp = if (!homeSelected) 118.dp else 52.dp,
                    testTag = "nav_saved_tab",
                    onClick = {
                        if (homeSelected) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectTab(BottomTab.SAVED)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DockTabSlot(
    label: String,
    isSelected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    widthDp: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animatedWidth by animateDpAsState(
        targetValue = widthDp,
        animationSpec = ColorifyMotion.SmoothSlideDp,
        label = "dock_slot_width"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ColorifyMotion.ColorTween,
        label = "dock_slot_fg"
    )

    Row(
        modifier = Modifier
            .testTag(testTag)
            .width(animatedWidth)
            .height(48.dp)
            .bounceScaleOnPress(pressed = pressed, pressedScale = 0.90f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                this.selected = isSelected
                this.contentDescription = label
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        AnimatedContent(
            targetState = isSelected,
            transitionSpec = {
                (scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring, initialScale = 0.7f) + fadeIn(tween(150))) togetherWith
                    (scaleOut(targetScale = 0.7f) + fadeOut(tween(120)))
            },
            label = "dock_icon_morph"
        ) { active ->
            Icon(
                imageVector = if (active) selectedIcon else unselectedIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedContent(
            targetState = isSelected,
            transitionSpec = {
                (slideInHorizontally(tween(220)) { it / 2 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(140)) { it / 2 } + fadeOut(tween(120)))
            },
            label = "dock_label_slide"
        ) { active ->
            if (active) {
                Row {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
