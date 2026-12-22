package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SavedColorEntity
import com.example.ui.components.BackPillButton
import com.example.ui.components.BottomTab
import com.example.ui.components.BrandPill
import com.example.ui.components.ClayIconButton
import com.example.ui.components.FloatingClayNavDock
import com.example.ui.components.clayCardSurface
import com.example.ui.components.claySwatchSurface
import com.example.ui.theme.MonoSmallStyle

@Composable
fun SavedColorDetailScreen(
    item: SavedColorEntity,
    onBack: () -> Unit,
    onDelete: (SavedColorEntity) -> Unit,
    onCopy: (String) -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateSaved: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val reading = remember(item) { item.toColorReading() }
    val swatchColor = Color(item.red / 255f, item.green / 255f, item.blue / 255f)
    val enterScale = remember { Animatable(0.88f) }

    LaunchedEffect(item.id) {
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
        )
    }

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
            // Top Bar: Back, Centered Colorify Pill, Delete
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BackPillButton(onBack = onBack)
                }
                BrandPill()
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    ClayIconButton(
                        onClick = { onDelete(item) },
                        contentDescription = stringResource(R.string.cd_delete_color, item.hexCode),
                        testTag = "detail_delete_button"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Read-Only Claymorphic Swatch Card matching Home geometry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                    }
                    .clayCardSurface(
                        cornerRadius = 32.dp,
                        backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                        elevationDp = 20.dp
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .claySwatchSurface(
                            swatchColor = swatchColor,
                            cornerRadius = 24.dp,
                            elevationDp = 12.dp
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reading.colorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = reading.displayProfile,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    HomeCodeRow(
                        label = stringResource(R.string.label_hex),
                        value = reading.hexCode,
                        onCopy = {
                            copyToClipboard(context, "HEX", reading.hexCode)
                            onCopy(reading.hexCode)
                        }
                    )
                    HomeCodeRow(
                        label = stringResource(R.string.label_rgb),
                        value = reading.rgbFormatted,
                        onCopy = {
                            copyToClipboard(context, "RGB", reading.rgbCopyValue)
                            onCopy(reading.rgbCopyValue)
                        }
                    )
                    HomeCodeRow(
                        label = stringResource(R.string.label_hsl),
                        value = reading.hslFormatted,
                        onCopy = {
                            copyToClipboard(context, "HSL", reading.hslCopyValue)
                            onCopy(reading.hslCopyValue)
                        }
                    )
                }
            }

            // Bottom Floating Pill Navigation Dock
            FloatingClayNavDock(
                selectedTab = BottomTab.SAVED,
                onSelectTab = { tab ->
                    if (tab == BottomTab.HOME) onNavigateHome() else onNavigateSaved()
                }
            )
        }
    }
}
