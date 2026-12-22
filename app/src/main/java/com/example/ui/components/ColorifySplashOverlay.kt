package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val GlideEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

/**
 * Silky-smooth app-open glide splash screen:
 * 1. The Colorify clay icon glides softly onto the center cream/espresso canvas.
 * 2. The icon smoothly morphs/turns into the sculpted "Colorify" name pill.
 * 3. The "Colorify" pill glides smoothly up to the top-center header position while
 *    the splash backdrop melts away to reveal the live screen underneath.
 */
@Composable
fun ColorifySplashOverlay(
    onFinished: () -> Unit
) {
    val iconScale = remember { Animatable(0.45f) }
    val iconAlpha = remember { Animatable(0f) }
    val iconSlideY = remember { Animatable(48f) }

    val pillWidth = remember { Animatable(92f) }
    val pillHeight = remember { Animatable(92f) }
    val pillAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textSlideX = remember { Animatable(26f) }

    // 0f = screen center, 1f = top header position
    val glideToHeader = remember { Animatable(0f) }
    val bgAlpha = remember { Animatable(1f) }
    val finalPillFade = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Stage 1: Icon glides smoothly into center with soft spring settle
        launch { iconAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch {
            iconScale.animateTo(
                1f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch { iconSlideY.animateTo(0f, tween(480, easing = GlideEasing)) }

        delay(560L)

        // Stage 2: Icon glides & morphs directly into the sculpted "Colorify" name pill
        launch { pillAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
        launch { iconAlpha.animateTo(0f, tween(300, easing = FastOutSlowInEasing)) }
        launch { iconScale.animateTo(0.60f, tween(320, easing = GlideEasing)) }
        launch { pillWidth.animateTo(126f, tween(440, easing = GlideEasing)) }
        launch { pillHeight.animateTo(44f, tween(440, easing = GlideEasing)) }

        delay(140L)
        launch { textAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
        launch { textSlideX.animateTo(0f, tween(360, easing = GlideEasing)) }

        delay(420L)

        // Stage 3: Glide the "Colorify" name pill upward into the header while revealing the app
        launch { glideToHeader.animateTo(1f, tween(560, easing = GlideEasing)) }
        launch {
            delay(140L)
            bgAlpha.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }

        delay(560L)

        // Stage 4: Seamlessly hand off to the real header BrandPill underneath
        finalPillFade.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        // Approximate distance from center to the top header BrandPill position
        val totalHeightPx = with(density) { maxHeight.toPx() }
        val topHeaderTargetOffsetPx = -(totalHeightPx * 0.43f)

        // Cream / espresso backdrop that fades away as the pill glides up
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = bgAlpha.value }
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        )

        // Morphing & gliding centerpiece (Icon -> "Colorify" name pill -> top header)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset {
                    IntOffset(
                        x = 0,
                        y = (iconSlideY.value * density.density +
                            topHeaderTargetOffsetPx * glideToHeader.value).roundToInt()
                    )
                }
                .graphicsLayer { alpha = finalPillFade.value },
            contentAlignment = Alignment.Center
        ) {
            // Clay pill container that expands from square icon shape into the Colorify brand pill
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = pillAlpha.value
                    }
                    .size(width = pillWidth.value.dp, height = pillHeight.value.dp)
                    .clayCardSurface(
                        cornerRadius = 999.dp,
                        backgroundColor = MaterialTheme.colorScheme.primary,
                        isActive = true,
                        elevationDp = 16.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = textAlpha.value
                            translationX = textSlideX.value * density.density
                        }
                )
            }

            // User's glossy clay Colorify icon gliding in and turning into the name pill
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_user),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                        alpha = iconAlpha.value
                    }
                    .clip(RoundedCornerShape(26.dp))
            )
        }
    }
}
