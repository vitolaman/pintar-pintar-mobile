package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

data class NavItem(val key: String, val icon: ImageVector, val label: String)

/** Space screens leave at the bottom so content can scroll above the floating bar. */
val FloatingNavSpace = 104.dp

/** Side margin of the floating bar. */
val FloatingNavMargin = 14.dp
private val FloatingNavBottomGap = 12.dp
private val FloatingNavHeight = 64.dp

/** Distance from the bottom system inset to the top edge of the floating bar, for menus that open above it. */
val FloatingNavTop = FloatingNavBottomGap + FloatingNavHeight

/**
 * Floating glass tab bar of design B, icons only (owner revision 2026-11-24). The selected item is a blue pill
 * that springs in; labels stay as accessibility names.
 */
@Composable
fun PpFloatingNavBar(items: List<NavItem>, selectedKey: String, onSelect: (NavItem) -> Unit, hazeState: HazeState, modifier: Modifier = Modifier) {
    val c = Pp.colors
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = FloatingNavMargin, end = FloatingNavMargin, bottom = FloatingNavBottomGap)
            .ppShadow(shape, c, 18.dp)
            .clip(shape)
            .hazeChild(hazeState, style = HazeStyle(backgroundColor = c.surface, tint = HazeTint(c.navBg), blurRadius = 24.dp))
            .border(1.dp, c.navLine, shape)
            .height(FloatingNavHeight)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val on = item.key == selectedKey
            val bg by animateColorAsState(if (on) c.primary else Color.Transparent, label = "navBg")
            val fg by animateColorAsState(if (on) Color.White else c.text2, label = "navFg")
            val scale by animateFloatAsState(if (on) 1f else 0.92f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "navScale")
            Box(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .pressable({ onSelect(item) }, role = Role.Tab, label = item.label)
                    .semantics { contentDescription = item.label; selected = on },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .then(if (on) Modifier.ppShadow(RoundedCornerShape(22.dp), c, 10.dp) else Modifier)
                        .size(width = 56.dp, height = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center,
                ) { Icon(item.icon, null, tint = fg, modifier = Modifier.size(22.dp)) }
            }
        }
    }
}

/* ---------------- Shared element plumbing ---------------- */

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Container transform between a card cover and the detail cover (design B "Card → detail").
 * No-op when there is no shared transition scope (previews, sheets).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(key: String): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val animated = LocalNavAnimatedScope.current ?: return this
    return with(shared) {
        this@sharedCover.sharedBounds(
            rememberSharedContentState("cover-$key"),
            animatedVisibilityScope = animated,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
        )
    }
}
