package com.machiav3lli.fdroid.ui.navigation

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.machiav3lli.fdroid.data.content.Preferences
import com.machiav3lli.fdroid.ui.components.LiquidGlassDefaults
import com.machiav3lli.fdroid.ui.components.LocalLiquidGlassSky
import com.machiav3lli.fdroid.ui.components.WideSearchField
import com.machiav3lli.fdroid.ui.components.liquidGlassContainer
import com.skydoves.cloudy.Sky
import com.skydoves.cloudy.rememberSky
import com.skydoves.cloudy.sky
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    searchActive: Boolean = false,
    onSearchModeChange: ((Boolean) -> Unit)? = null,
    onSearchSubmit: ((String) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val localSky = rememberSky()
    val providedSky = LocalLiquidGlassSky.current
    val sky = providedSky ?: localSky
    val blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val shouldTrackScroll = blurEnabled && !hideNavigation
    val shouldCaptureBackdrop = shouldTrackScroll && providedSky == null
    val searchEnabled = onSearchModeChange != null && onSearchSubmit != null
    val queryState = rememberTextFieldState()
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var isScrolling by remember { mutableStateOf(false) }

    val scrollConnection = remember {
        object : NestedScrollConnection {
            private var resetJob: Job? = null

            private fun onScrollActivity() {
                isScrolling = true
                resetJob?.cancel()
                resetJob = scope.launch {
                    delay(120)
                    isScrolling = false
                    // Refresh once after motion, not once per scroll frame.
                    sky.invalidate()
                }
            }

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.x != 0f || available.y != 0f) onScrollActivity()
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                onScrollActivity()
                return Velocity.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                onScrollActivity()
                return Velocity.Zero
            }
        }
    }

    val blurActive = blurEnabled && !isScrolling

    val closeSearch = {
        focusManager.clearFocus()
        queryState.clearText()
        if (onSearchModeChange != null) onSearchModeChange.invoke(false)
    }

    BackHandler(enabled = searchActive && searchEnabled && !hideNavigation) {
        closeSearch()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (shouldTrackScroll) {
                        Modifier.nestedScroll(scrollConnection).then(
                            if (shouldCaptureBackdrop) Modifier.sky(sky) else Modifier
                        )
                    } else Modifier
                )
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            content()
        }

        if (!hideNavigation) {
            if (searchActive && searchEnabled) {
                LiquidGlassSearchBar(
                    queryState = queryState,
                    sky = sky,
                    blurEnabled = blurActive,
                    onClose = closeSearch,
                    onSubmit = { query ->
                        closeSearch()
                        onSearchSubmit.invoke(query)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            } else {
                LiquidGlassNavigationBar(
                    pages = pages,
                    selectedPage = selectedPage,
                    onItemClick = onItemClick,
                    itemColors = itemColors,
                    sky = sky,
                    blurEnabled = blurActive,
                    onSearchClick = if (searchEnabled) {
                        { onSearchModeChange.invoke(true) }
                    } else null,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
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
    onSearchClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    val items = buildList<NavItem> {
        addAll(pages)
        if (onSearchClick != null) add(NavItem.Search)
    }

    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = LiquidGlassDefaults.HorizontalMargin)
            .padding(bottom = LiquidGlassDefaults.BottomMargin)
            .height(LiquidGlassDefaults.BarHeight)
            .liquidGlassContainer(
                sky = sky,
                shape = shape,
                blurEnabled = blurEnabled,
                surfaceContainer = surfaceContainer,
            ),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        items.forEachIndexed { index, item ->
            val isSearch = onSearchClick != null && index == pages.size
            val selected = !isSearch && index == selectedPage.value
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (index == pages.size && onSearchClick != null) {
                        onSearchClick.invoke()
                    } else {
                        onItemClick(index)
                    }
                },
                modifier = Modifier
                    .height(LiquidGlassDefaults.BarHeight)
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
private fun LiquidGlassSearchBar(
    queryState: TextFieldState,
    sky: Sky,
    blurEnabled: Boolean,
    onClose: () -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = LiquidGlassDefaults.HorizontalMargin)
            .padding(bottom = LiquidGlassDefaults.BottomMargin)
            .heightIn(min = LiquidGlassDefaults.BarHeight)
            .liquidGlassContainer(
                sky = sky,
                shape = shape,
                blurEnabled = blurEnabled,
                surfaceContainer = surfaceContainer,
            ),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shape = shape,
    ) {
        WideSearchField(
            queryState = queryState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            showCloseButton = true,
            onClose = onClose,
            onDone = { onSubmit(queryState.text.toString()) },
        )
    }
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
