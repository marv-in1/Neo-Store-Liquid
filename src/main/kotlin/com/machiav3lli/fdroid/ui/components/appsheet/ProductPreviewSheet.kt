package com.machiav3lli.fdroid.ui.components.appsheet

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.machiav3lli.fdroid.R
import com.machiav3lli.fdroid.data.entity.ProductPreview
import com.machiav3lli.fdroid.manager.network.createIconUri
import com.machiav3lli.fdroid.ui.components.LiquidGlassDefaults
import com.machiav3lli.fdroid.ui.components.NetworkImage
import com.machiav3lli.fdroid.ui.components.liquidGlassContainer
import com.skydoves.cloudy.Sky
import kotlin.math.roundToInt

@Composable
fun ProductPreviewSheet(
    preview: ProductPreview?,
    sky: Sky,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    BackHandler(enabled = preview != null, onBack = onDismiss)

    AnimatedContent(
        targetState = preview,
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
        transitionSpec = {
            slideInVertically { it } + fadeIn() togetherWith
                    slideOutVertically { it } + fadeOut()
        },
        label = "productPreviewSheet",
    ) { currentPreview ->
        if (currentPreview != null) {
            ProductPreviewOverlay(
                preview = currentPreview,
                sky = sky,
                onDismiss = onDismiss,
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun ProductPreviewOverlay(
    preview: ProductPreview,
    sky: Sky,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    val iconData: Pair<String?, String?> = remember(
        preview.icon,
        preview.metadataIcon,
        preview.repository,
    ) {
        val icon = preview.icon.ifBlank { preview.metadataIcon }
        if (icon.isBlank()) {
            null to null
        } else {
            preview.repository?.let { repository ->
                createIconUri(
                    icon = icon,
                    address = repository.address,
                    auth = repository.authentication,
                )
            } ?: (icon to icon)
        }
    }
    val description = preview.summary.ifBlank { preview.description }
    var dragOffset by remember(preview.packageName) { mutableFloatStateOf(0f) }
    var isDragging by remember(preview.packageName) { mutableStateOf(false) }
    val sheetOffset by animateFloatAsState(
        targetValue = if (isDragging) dragOffset else 0f,
        animationSpec = if (isDragging) snap() else tween(durationMillis = 200),
        label = "productPreviewSheetOffset",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(onClick = onDismiss),
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = LiquidGlassDefaults.HorizontalMargin)
                .padding(bottom = LiquidGlassDefaults.BottomMargin)
                .heightIn(min = 360.dp)
                .offset { IntOffset(0, sheetOffset.roundToInt()) }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        isDragging = true
                        dragOffset = (dragOffset + delta).coerceAtLeast(0f)
                    },
                    onDragStopped = {
                        isDragging = false
                        if (dragOffset > 120f) onDismiss()
                    },
                )
                .liquidGlassContainer(
                    sky = sky,
                    shape = shape,
                    blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    surfaceContainer = surfaceContainer,
                ),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shape = shape,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NetworkImage(
                        modifier = Modifier.size(56.dp),
                        data = iconData.first,
                        fallbackData = iconData.second,
                        shape = RoundedCornerShape(12.dp),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                    ) {
                        Text(
                            text = preview.name.ifBlank { preview.packageName },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (preview.developer.isNotBlank()) {
                            Text(
                                text = preview.developer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (preview.version.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.version_FORMAT, preview.version),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (preview.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else if (description.isNotBlank()) {
                    Text(
                        text = description,
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    onClick = { onOpen(preview.packageName) },
                ) {
                    Text(text = stringResource(R.string.show_more))
                }
            }
        }
    }
}
