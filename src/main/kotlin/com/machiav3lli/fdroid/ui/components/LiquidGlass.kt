package com.machiav3lli.fdroid.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.skydoves.cloudy.Sky
import com.skydoves.cloudy.cloudy

internal object LiquidGlassDefaults {
    val HorizontalMargin = 16.dp
    val BottomMargin = 12.dp
    val BarHeight = 56.dp
    const val BlurRadius = 24
    const val FallbackAlpha = 0.80f
    const val BlurredTintAlpha = 0.58f
}

internal val LocalLiquidGlassSky = compositionLocalOf<Sky?> { null }

@Composable
internal fun Modifier.liquidGlassContainer(
    sky: Sky,
    shape: RoundedCornerShape,
    blurEnabled: Boolean,
    surfaceContainer: Color,
): Modifier = this
    .clip(shape)
    .liquidGlassBackground(
        sky = sky,
        shape = shape,
        blurEnabled = blurEnabled,
        surfaceContainer = surfaceContainer,
    )
    .border(
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.16f),
                ),
            ),
        ),
        shape = shape,
    )

@Composable
internal fun Modifier.liquidGlassBackground(
    sky: Sky,
    shape: RoundedCornerShape,
    blurEnabled: Boolean,
    surfaceContainer: Color,
): Modifier = if (blurEnabled) {
    // Cloudy uses RenderEffect on Android 12/13 and GPU shaders on newer versions.
    // CPU blur is disabled so older versions use the predictable translucent fallback.
    this.cloudy(
        sky = sky,
        radius = LiquidGlassDefaults.BlurRadius,
        tint = surfaceContainer.copy(alpha = LiquidGlassDefaults.BlurredTintAlpha),
        shape = shape,
        cpuBlurEnabled = false,
    )
} else {
    // Keep the same tint while a scroll temporarily pauses GPU backdrop blur.
    val fallbackAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        LiquidGlassDefaults.BlurredTintAlpha
    } else {
        LiquidGlassDefaults.FallbackAlpha
    }
    this.background(
        color = surfaceContainer.copy(alpha = fallbackAlpha),
        shape = shape,
    )
}
