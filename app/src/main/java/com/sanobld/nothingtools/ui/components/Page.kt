package com.sanobld.nothingtools.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.ui.theme.NTheme
import androidx.compose.ui.res.stringResource

/** The plain back arrow of Nothing apps (no circle behind it). */
@Composable
fun BackArrow(onBack: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.back), onClick = onBack),
        contentAlignment = Alignment.Center,
    ) { NIcon(Icons.AutoMirrored.Outlined.ArrowBack, size = 24.dp) }
}

/**
 * A list page as Nothing Settings: a fixed bar (back arrow, actions) and a big NType 82 title that
 * folds into the bar when the page scrolls, so nothing ever slides under the status bar.
 */
@Composable
fun NListPage(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val folded by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 120 } }
    val small by animateFloatAsState(if (folded) 1f else 0f, tween(200), label = "fold")
    PageSurface {
        LazyColumn(Modifier.fillMaxSize(), state = state) {
            item {
                Column(Modifier.statusBarsPadding().padding(top = 70.dp, start = 16.dp, end = 16.dp)) {
                    NText(title, NTheme.type.pageTitle, Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp).alpha(1f - small))
                }
            }
            content()
            item { Spacer(Modifier.height(24.dp).fillMaxWidth()); Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
        // Fixed bar over the list, the colour of the page
        Column(Modifier.fillMaxWidth().background(NTheme.colors.page)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) BackArrow(onBack) else Spacer(Modifier.width(8.dp))
                NText(title, NTheme.type.barTitle, Modifier.weight(1f).padding(start = 4.dp).alpha(small), maxLines = 1)
                actions()
            }
            Box(Modifier.fillMaxWidth().height(1.dp).alpha(small).background(NTheme.colors.line))
        }
    }
}

/** Page-coloured band behind the status bar, for screens that scroll under it. */
@Composable
fun StatusBarScrim() {
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(NTheme.colors.page))
}

/**
 * A tool page as the Nothing Recorder: back arrow, title in the middle of a small bar, actions on the
 * right, and the tool below (not scrolling by default).
 */
@Composable
fun NToolPage(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    background: androidx.compose.ui.graphics.Color = NTheme.colors.page,
    contentColor: androidx.compose.ui.graphics.Color = NTheme.colors.ink,
    content: @Composable () -> Unit,
) {
    PageSurface(background, contentColor) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp)) {
                Box(Modifier.align(Alignment.CenterStart)) { BackArrow(onBack) }
                NText(title, NTheme.type.barTitle, Modifier.align(Alignment.Center), maxLines = 1)
                Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

/** The page background, with the content colour for its children. */
@Composable
fun PageSurface(
    background: androidx.compose.ui.graphics.Color = NTheme.colors.page,
    contentColor: androidx.compose.ui.graphics.Color = NTheme.colors.ink,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(background)) {
        CompositionLocalProvider(LocalContent provides contentColor) { content() }
    }
}
