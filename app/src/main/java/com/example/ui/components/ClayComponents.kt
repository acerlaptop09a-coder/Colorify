package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
 * Shared spring bounce specifications for Colorify tactile motion.
 */
object ColorifyMotion {
    val BounceSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val SnappyBounceSpring = spring<Float>(
        dampingRatio = 0.52f,
        stiffness = Spring.StiffnessMedium
    )
    val GentleSpring = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessLow
    )
    val ColorSpring = spring<Color>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Applies Chroma Cream claymorphism: soft diffused outer shadow + top-left inner highlight + bottom-right inner shadow.
 */
fun Modifier.claySurface(
    cornerRadius: Dp,
    backgroundColor: Color,
    isActive: Boolean = false,
    elevationDp: Dp = 14.dp,
    highlightAlphaScale: Float = 1f,
    shadowColorOverride: Color? = null,
    highlightColorOverride: Color? = null,
    innerShadowColorOverride: Color? = null
): Modifier = this.then(
    Modifier
        .drawBehind {
            val radiusPx = cornerRadius.toPx()
            val shadowPx = elevationDp.toPx()
            val outerColor = shadowColorOverride ?: Color.Black.copy(alpha = 0.14f)
            drawIntoCanvas { canvas ->
                val paint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.TRANSPARENT
                    setShadowLayer(
                        shadowPx,
                        0f,
                        shadowPx * 0.42f,
                        outerColor.toArgb()
                    )
                }
                canvas.nativeCanvas.drawRoundRect(
                    0f,
                    0f,
                    size.width,
                    size.height,
                    radiusPx,
                    radiusPx,
                    paint
                )
            }
        }
        .clip(RoundedCornerShape(cornerRadius))
        .background(backgroundColor)
        .drawWithContent {
            drawContent()
            val radiusPx = cornerRadius.toPx()
            val path = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                )
            }
            val hi = (highlightColorOverride ?: Color.White.copy(alpha = if (isActive) 0.25f else 0.72f))
                .let { it.copy(alpha = (it.alpha * highlightAlphaScale).coerceIn(0f, 1f)) }
            val lo = innerShadowColorOverride ?: Color.Black.copy(alpha = if (isActive) 0.30f else 0.12f)

            clipPath(path) {
                // Soft diagonal top-left specular bevel
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(hi, Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.45f, size.height * 0.45f)
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                // Soft underside bottom-right clay bevel
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, lo),
                        start = Offset(size.width * 0.52f, size.height * 0.52f),
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                // Crisp subtle inner rim
                drawRoundRect(
                    color = hi.copy(alpha = hi.alpha * 0.45f),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius((radiusPx - 1.dp.toPx()).coerceAtLeast(0f)),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
)

@Composable
fun Modifier.clayCardSurface(
    cornerRadius: Dp = 32.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    isActive: Boolean = false,
    elevationDp: Dp = 16.dp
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
    elevationDp: Dp = 10.dp
): Modifier {
    val luminance = 0.299f * swatchColor.red + 0.587f * swatchColor.green + 0.114f * swatchColor.blue
    val hiAlpha = if (luminance > 0.78f) 0.90f else 0.40f
    val loAlpha = if (luminance > 0.78f) 0.22f else 0.28f
    return claySurface(
        cornerRadius = cornerRadius,
        backgroundColor = swatchColor,
        elevationDp = elevationDp,
        shadowColorOverride = swatchColor.copy(alpha = if (luminance > 0.85f) 0.18f else 0.32f),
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
                elevationDp = 12.dp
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
                elevationDp = 10.dp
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
                (scaleIn(animationSpec = ColorifyMotion.BounceSpring, initialScale = 0.5f) + fadeIn()) togetherWith
                    (scaleOut(targetScale = 0.5f) + fadeOut())
            },
            label = "theme_icon_anim"
        ) { dark ->
            Icon(
                imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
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
    enabled: Boolean = true,
    testTag: String? = null
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.5f,
        label = "btn_alpha"
    )

    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minHeight = 52.dp)
            .graphicsLayer { this.alpha = alpha }
            .bounceScaleOnPress(pressed = pressed && enabled, pressedScale = 0.94f)
            .clayCardSurface(
                cornerRadius = 999.dp,
                backgroundColor = containerColor,
                isActive = true,
                elevationDp = 12.dp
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
            .padding(horizontal = 24.dp, vertical = 14.dp),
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

@Composable
fun FloatingClayNavDock(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clayCardSurface(
                    cornerRadius = 999.dp,
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    isActive = false,
                    elevationDp = 14.dp
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavDockItem(
                label = stringResource(R.string.nav_home),
                isSelected = selectedTab == BottomTab.HOME,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home_tab",
                onClick = {
                    if (selectedTab != BottomTab.HOME) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectTab(BottomTab.HOME)
                    }
                }
            )
            NavDockItem(
                label = stringResource(R.string.nav_saved),
                isSelected = selectedTab == BottomTab.SAVED,
                selectedIcon = Icons.Rounded.Bookmark,
                unselectedIcon = Icons.Outlined.BookmarkBorder,
                testTag = "nav_saved_tab",
                onClick = {
                    if (selectedTab != BottomTab.SAVED) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectTab(BottomTab.SAVED)
                    }
                }
            )
        }
    }
}

@Composable
private fun NavDockItem(
    label: String,
    isSelected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = ColorifyMotion.ColorSpring,
        label = "tab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = ColorifyMotion.ColorSpring,
        label = "tab_fg"
    )
    val horizPadding by animateDpAsState(
        targetValue = if (isSelected) 22.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "tab_pad"
    )

    Row(
        modifier = Modifier
            .testTag(testTag)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .bounceScaleOnPress(pressed = pressed, pressedScale = 0.90f)
            .then(
                if (isSelected) {
                    Modifier.clayCardSurface(
                        cornerRadius = 999.dp,
                        backgroundColor = containerColor,
                        isActive = true,
                        elevationDp = 10.dp
                    )
                } else {
                    Modifier.clip(CircleShape)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                this.selected = isSelected
                this.contentDescription = label
            }
            .padding(horizontal = horizPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isSelected) selectedIcon else unselectedIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        androidx.compose.animation.AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn() + scaleIn(animationSpec = ColorifyMotion.BounceSpring, initialScale = 0.7f),
            exit = fadeOut() + scaleOut(targetScale = 0.7f)
        ) {
            Row {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
            }
        }
    }
}
