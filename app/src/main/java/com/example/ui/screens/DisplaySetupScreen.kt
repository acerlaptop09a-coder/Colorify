package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.color.DisplayType
import com.example.ui.components.BrandPill
import com.example.ui.components.ClayPrimaryButton
import com.example.ui.components.ColorifyMotion
import com.example.ui.components.ThemeTogglePill
import com.example.ui.components.bounceScaleOnPress
import com.example.ui.components.clayCardSurface
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.delay

@Composable
fun DisplaySetupScreen(
    selectedType: DisplayType,
    isDarkMode: Boolean,
    onSelectType: (DisplayType) -> Unit,
    onToggleTheme: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar matching reference screenshot: 1 / 1 | Colorify | Skip + Theme Toggle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clayCardSurface(
                            cornerRadius = 999.dp,
                            backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            elevationDp = 10.dp
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.setup_step_indicator),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BrandPill(modifier = Modifier.align(Alignment.Center))

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val skipInteraction = remember { MutableInteractionSource() }
                    val skipPressed by skipInteraction.collectIsPressedAsState()
                    Box(
                        modifier = Modifier
                            .testTag("setup_skip_button")
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bounceScaleOnPress(pressed = skipPressed, pressedScale = 0.90f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = skipInteraction,
                                indication = ripple(bounded = true),
                                role = Role.Button,
                                onClick = onSkip
                            )
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_skip),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ThemeTogglePill(
                        isDarkMode = isDarkMode,
                        onToggle = onToggleTheme
                    )
                }
            }

            // Main Onboarding Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(280)) + slideInVertically(
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                        initialOffsetY = { it / 4 }
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.setup_question),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.setup_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Outer Puffy Clay Options Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCardSurface(
                            cornerRadius = 32.dp,
                            backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                            elevationDp = 22.dp
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val types = DisplayType.entries
                    for (rowIndex in types.indices step 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            types.subList(rowIndex, minOf(rowIndex + 2, types.size))
                                .forEachIndexed { colIndex, displayType ->
                                    DisplayOptionTile(
                                        displayType = displayType,
                                        isSelected = selectedType == displayType,
                                        staggerDelayMs = (rowIndex + colIndex) * 45L,
                                        onClick = { onSelectType(displayType) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                        }
                    }

                    // Profile Summary Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.setup_profile_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedContent(
                            targetState = selectedType.summaryLabel,
                            transitionSpec = {
                                (scaleIn(
                                    animationSpec = ColorifyMotion.SnappyBounceSpring,
                                    initialScale = 0.82f
                                ) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(targetScale = 0.86f) + fadeOut(tween(120)))
                            },
                            label = "profile_summary_anim"
                        ) { summary ->
                            Text(
                                text = summary,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Bottom Full-Width Primary CTA Pill
            ClayPrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                verticalPadding = 16.dp,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                testTag = "setup_continue_button"
            )
        }
    }
}

@Composable
private fun DisplayOptionTile(
    displayType: DisplayType,
    isSelected: Boolean,
    staggerDelayMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(staggerDelayMs)
        appeared = true
    }

    val enterScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.76f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
        label = "tile_enter_scale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(260),
        label = "tile_enter_alpha"
    )
    val selectedPop by animateFloatAsState(
        targetValue = if (isSelected) 1.02f else 1f,
        animationSpec = ColorifyMotion.SnappyBounceSpring,
        label = "tile_selected_pop"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = ColorifyMotion.ColorTween,
        label = "tile_bg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ColorifyMotion.ColorTween,
        label = "tile_fg"
    )
    val subColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ColorifyMotion.ColorTween,
        label = "tile_sub_fg"
    )

    Column(
        modifier = modifier
            .testTag("display_option_${displayType.name.lowercase()}")
            .defaultMinSize(minHeight = 82.dp)
            .graphicsLayer {
                scaleX = enterScale * selectedPop
                scaleY = enterScale * selectedPop
                alpha = enterAlpha
            }
            .bounceScaleOnPress(pressed = pressed, pressedScale = 0.92f)
            .clayCardSurface(
                cornerRadius = 24.dp,
                backgroundColor = bgColor,
                isActive = isSelected,
                elevationDp = if (isSelected) 14.dp else 10.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = titleColor),
                role = Role.RadioButton
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .semantics { selected = isSelected }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayType.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = titleColor,
                maxLines = 1
            )
            AnimatedVisibility(
                visible = isSelected,
                enter = scaleIn(animationSpec = ColorifyMotion.SnappyBounceSpring) + fadeIn(tween(150)),
                exit = scaleOut() + fadeOut(tween(120))
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = displayType.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = subColor,
            maxLines = 1
        )
    }
}
