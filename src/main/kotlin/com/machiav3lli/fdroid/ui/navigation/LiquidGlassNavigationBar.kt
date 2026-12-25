package com.machiav3lli.fdroid.ui.navigation

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.machiav3lli.fdroid.data.content.Preferences
import com.skydoves.cloudy.Sky
import com.skydoves.cloudy.cloudy
import com.skydoves.cloudy.rememberSky
import com.skydoves.cloudy.sky
import kotlinx.collections.immutable.ImmutableList

internal object LiquidGlassNavigationDefaults {
    val HorizontalMargin = 16.dp
    val BottomMargin = 12.dp
    val BarHeight = 56.dp
    const val BlurRadius = 24
    const val FallbackAlpha = 0.80f
    const val BlurredTintAlpha = 0.58f
}

/**
 * Full-size content with a floating bottom navigation bar layered on top of it.
 *
 * The bar deliberately does not participate in the scaffold layout: the pager remains
 * edge-to-edge and the glass surface samples the content behind it.
 */
@Composable
internal fun LiquidGlassNavigationScaffold(
    pages: ImmutableList<NavItem>,
    selectedPage: State<Int>,
    onItemClick: (Int) -> Unit,
    hideNavigation: Boolean,
    itemColors: NavigationBarItemColors,
    content: @Composable () -> Unit,
) {
    val sky = rememberSky()
    val blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val shouldCaptureBackdrop = blurEnabled && !hideNavigation

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (shouldCaptureBackdrop) Modifier.sky(sky) else Modifier)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            content()
        }

        if (!hideNavigation) {
            LiquidGlassNavigationBar(
                pages = pages,
                selectedPage = selectedPage,
                onItemClick = onItemClick,
                itemColors = itemColors,
                sky = sky,
                blurEnabled = blurEnabled,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun LiquidGlassNavigationBar(
    pages: List<NavItem>,
    selectedPage: State<Int>,
    onItemClick: (Int) -> Unit,
    itemColors: NavigationBarItemColors,
    sky: Sky,
    blurEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer

    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = LiquidGlassNavigationDefaults.HorizontalMargin)
            .padding(bottom = LiquidGlassNavigationDefaults.BottomMargin)
            .height(LiquidGlassNavigationDefaults.BarHeight)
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
            ),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        pages.forEachIndexed { index, item ->
            val selected = index == selectedPage.value
            NavigationBarItem(
                selected = selected,
                onClick = { onItemClick(index) },
                modifier = Modifier
                    .height(LiquidGlassNavigationDefaults.BarHeight)
                    .weight(1f),
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(id = item.title),
                    )
                },
                // The floating bottom bar is intentionally icon-only. Rail labels stay unchanged.
                label = null,
                colors = itemColors,
            )
        }
    }
}

@Composable
private fun Modifier.liquidGlassBackground(
    sky: Sky,
    shape: RoundedCornerShape,
    blurEnabled: Boolean,
    surfaceContainer: Color,
): Modifier = if (blurEnabled) {
    // Cloudy uses RenderEffect on Android 12/13 and GPU shaders on newer versions.
    // CPU blur is disabled so older versions use the predictable translucent fallback.
    this.cloudy(
        sky = sky,
        radius = LiquidGlassNavigationDefaults.BlurRadius,
        tint = surfaceContainer.copy(alpha = LiquidGlassNavigationDefaults.BlurredTintAlpha),
        shape = shape,
        cpuBlurEnabled = false,
    )
} else {
    this.background(
        color = surfaceContainer.copy(alpha = LiquidGlassNavigationDefaults.FallbackAlpha),
        shape = shape,
    )
}

@Composable
internal fun NeoNavigationItemLabel(
    item: NavItem,
    selected: Boolean,
) {
    AnimatedVisibility(
        visible = !selected || Preferences[Preferences.Key.AltNavBarItem],
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        Text(
            text = stringResource(id = item.title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
