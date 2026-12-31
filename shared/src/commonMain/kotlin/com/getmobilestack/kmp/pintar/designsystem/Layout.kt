package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X

/** Tracks whether a [PpHero] is on screen so [PpScreen] can choose status bar icons and the scrim. */
private class HeroTracker {
    var present by androidx.compose.runtime.mutableStateOf(false)
    var visible by androidx.compose.runtime.mutableStateOf(false)
}

private val LocalHeroTracker = androidx.compose.runtime.staticCompositionLocalOf<HeroTracker?> { null }

/**
 * Screen container. Status bar icons are light while a blue [PpHero] is under them and follow the theme otherwise;
 * once the hero scrolls away a scrim backs the status bar. Pass explicit values for screens with custom covers, and
 * [rememberListScrolled] as [statusBarScrim] for screens whose [PpTopBar] scrolls inside a list. The content ends above
 * an open keyboard: the window draws edge to edge, so the system no longer resizes it.
 */
@Composable
fun PpScreen(
    modifier: Modifier = Modifier,
    lightStatusIcons: Boolean? = null,
    statusBarScrim: Boolean? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tracker = androidx.compose.runtime.remember { HeroTracker() }
    val screenStart = androidx.compose.runtime.remember { kotlin.time.TimeSource.Monotonic.markNow() }
    val heroShown = tracker.present && tracker.visible
    SystemBarsEffect(LocalSplashShown.current || (lightStatusIcons ?: (Pp.colors.isDark || heroShown)))
    val scrim = statusBarScrim ?: (tracker.present && !tracker.visible)
    androidx.compose.runtime.CompositionLocalProvider(LocalHeroTracker provides tracker, LocalScreenStart provides screenStart) {
        Box(modifier.fillMaxSize().background(Pp.colors.bg).imePadding()) {
            content()
            // Backs the status bar once scrolled content would otherwise run under the clock and icons.
            androidx.compose.animation.AnimatedVisibility(scrim, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Pp.colors.bg.copy(alpha = 0.94f)))
            }
        }
    }
}

/**
 * Whether [list] has left its top. A [PpTopBar] inside the list then no longer covers the status bar, so its screen
 * needs the scrim. Derived from the list state, so it also holds for a scroll position restored after navigation.
 */
@Composable
fun rememberListScrolled(list: LazyListState): Boolean {
    val scrolled by androidx.compose.runtime.remember(list) {
        androidx.compose.runtime.derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0 }
    }
    return scrolled
}

/** When the current screen was first shown; entrances revealed later by scrolling skip the stagger delay. */
private val LocalScreenStart = androidx.compose.runtime.staticCompositionLocalOf<kotlin.time.TimeSource.Monotonic.ValueTimeMark?> { null }

/** Progress (0 to 1) of a one-time entrance; apply [trigger] to the element that must come into view. */
class OnceInView internal constructor(
    val trigger: Modifier,
    private val animatable: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
) {
    val value: Float get() = animatable.value
}

/**
 * One-time entrance (owner, 2026-11-25): it starts only when the element first shows inside the window, never while
 * it is composed off screen, and the finished state is saved with the screen, so scrolling away and back or
 * returning from another page does not replay it. [delayMillis] applies only while the screen is first revealed.
 */
@Composable
fun rememberOnceInView(
    delayMillis: Long = 0,
    spec: androidx.compose.animation.core.AnimationSpec<Float> =
        androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = androidx.compose.animation.core.Spring.StiffnessLow),
): OnceInView {
    var played by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val progress = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (played) 1f else 0f) }
    var inView by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val screenStart = LocalScreenStart.current
    LaunchedEffect(inView) {
        if (!inView || progress.value >= 1f) return@LaunchedEffect
        played = true
        val revealing = screenStart == null || screenStart.elapsedNow().inWholeMilliseconds < 700
        if (revealing) kotlinx.coroutines.delay(delayMillis)
        progress.animateTo(1f, spec)
    }
    val trigger = if (played || inView) Modifier else Modifier.onGloballyPositioned { coordinates ->
        if (!coordinates.boundsInWindow().isEmpty) inView = true
    }
    return OnceInView(trigger, progress)
}

/** Entrance for list items and sections: rise 14dp and fade in, staggered by [index] (design B `.stagger`), once. */
@Composable
fun Modifier.staggerIn(index: Int): Modifier {
    val entrance = rememberOnceInView(delayMillis = (index.coerceAtMost(8) * 50).toLong())
    return this.then(entrance.trigger).graphicsLayer {
        alpha = entrance.value
        translationY = (1f - entrance.value) * 14.dp.toPx()
    }
}

/** Transparent top bar of design B. `onHero` switches to white content and glass buttons. */
@Composable
fun PpTopBar(
    title: String? = null,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backIcon: ImageVector = Lucide.ArrowLeft,
    onHero: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(60.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onBack != null) PpIconButton(backIcon, if (backIcon == Lucide.X) "Tutup" else "Kembali", onBack, glass = onHero)
        leading?.invoke()
        Box(Modifier.weight(1f).padding(start = if (onBack == null && leading == null) 8.dp else 4.dp)) {
            title?.let { PpText(it, Pp.type.h3.copy(fontSize = Pp.type.title.fontSize), if (onHero) Color.White else Pp.colors.text, maxLines = 1, heading = true) }
        }
        actions()
    }
}

/** Blue gradient header with rounded bottom corners (`.hero`). Content is laid out under the status bar. */
@Composable
fun PpHero(
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    image: (@Composable () -> Unit)? = null,
    bottomRadius: Dp = 34.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(bottomStart = bottomRadius, bottomEnd = bottomRadius)
    val tracker = LocalHeroTracker.current
    val statusBarPx = WindowInsets.statusBars.getTop(androidx.compose.ui.platform.LocalDensity.current)
    androidx.compose.runtime.DisposableEffect(tracker) {
        tracker?.present = true
        tracker?.visible = true
        onDispose { tracker?.visible = false }
    }
    Box(
        modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> tracker?.visible = coords.boundsInWindow().bottom > statusBarPx + 8 }
            .clip(shape)
            .background(Pp.colors.hero),
    ) {
        if (image != null || imageUrl != null) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = 0.22f }) {
                image?.invoke() ?: PpRemoteImage(imageUrl, null, Modifier.fillMaxSize())
            }
        }
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Network image with a soft gradient placeholder. [whole] shows the entire image (contain) over a faded, blurred copy
 * of itself, as the web's cover frames do, so a cover uploaded in another ratio is never cut off.
 */
@Composable
fun PpRemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    whole: Boolean = false,
) {
    val c = Pp.colors
    Box(modifier.background(Brush.linearGradient(listOf(c.primarySoft, c.surface2)))) {
        if (!url.isNullOrBlank()) {
            if (whole) {
                // A 24 px decode stretched over the frame reads as a blur on every Android version and costs no
                // render effect while scrolling.
                val backdrop = ImageRequest.Builder(LocalPlatformContext.current).data(url).size(24).build()
                AsyncImage(model = backdrop, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize().graphicsLayer { alpha = 0.55f })
            }
            AsyncImage(
                model = url, contentDescription = contentDescription,
                contentScale = if (whole) ContentScale.Fit else contentScale, modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** Shimmering placeholder block (`.skel`). */
@Composable
fun PpSkeleton(modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp)) {
    val c = Pp.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "x")
    Box(
        modifier.clip(shape).drawWithContent {
            val w = size.width
            drawRect(
                Brush.linearGradient(
                    listOf(c.surface2, c.surface.copy(alpha = if (c.isDark) 0.35f else 0.9f), c.surface2),
                    start = Offset(w * x - w, 0f),
                    end = Offset(w * x, 0f),
                ),
            )
        }.semantics { contentDescription = "Memuat" },
    )
}

/** Circular progress ring with a centred label (`.ring`). */
@Composable
fun PpRing(progress: Float, label: String, modifier: Modifier = Modifier, size: Dp = 54.dp, stroke: Dp = 6.dp) {
    val c = Pp.colors
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800), label = "ring")
    Box(modifier.size(size).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s = stroke.toPx()
            val arc = Size(this.size.width - s, this.size.height - s)
            drawArc(c.surface2, -90f, 360f, false, Offset(s / 2, s / 2), arc, style = Stroke(s))
            drawArc(c.primary, -90f, 360f * p, false, Offset(s / 2, s / 2), arc, style = Stroke(s, cap = StrokeCap.Round))
        }
        Text(label, style = Pp.type.xsStrong, color = c.text)
    }
}

/**
 * Tabs: an equal-width segmented control when the labels fit, otherwise a scrollable pill row whose edges fade
 * while more tabs are hidden (prototype revision of 2026-11-24: no cramped or cut labels).
 */
@Composable
fun PpTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Pp.colors
    val fits = items.size <= 3 && items.all { it.length <= 12 }
    if (fits) {
        Row(
            modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.surface2).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEachIndexed { index, label ->
                val on = index == selected
                Box(
                    Modifier
                        .weight(1f)
                        .then(if (on) Modifier.ppShadow(PpShapes.button, c, 8.dp) else Modifier)
                        .clip(PpShapes.button)
                        .background(if (on) c.primary else Color.Transparent)
                        .pressable({ onSelect(index) }, role = Role.Tab, label = label)
                        .semantics { this.selected = on }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = Pp.type.smStrong, color = if (on) Color.White else c.text2, maxLines = 1) }
            }
        }
    } else {
        PpChipRow(modifier) {
            items.forEachIndexed { index, label -> PpChip(label, index == selected, { onSelect(index) }) }
        }
    }
}

/** Horizontally scrolling row (chips, filters) with edge fades that appear only while content is hidden. */
@Composable
fun PpChipRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val scroll = rememberScrollState()
    val fadeStart = scroll.value > 4
    val fadeEnd = scroll.value < scroll.maxValue - 4
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val edge = 40.dp.toPx() / size.width
                if (fadeStart || fadeEnd) {
                    drawRect(
                        Brush.horizontalGradient(
                            0f to if (fadeStart) Color.Transparent else Color.Black,
                            edge to Color.Black,
                            1f - edge to Color.Black,
                            1f to if (fadeEnd) Color.Transparent else Color.Black,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
            .horizontalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Bottom sheet of design B: rounded 28dp, surface colour, drag handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PpSheet(onDismiss: () -> Unit, title: String? = null, dismissible: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    // Not dismissible while a request runs: swipe, tap outside and back all stay in place. The check is remembered
    // because the sheet state is keyed on it.
    val canDismiss by androidx.compose.runtime.rememberUpdatedState(dismissible)
    val confirmChange = androidx.compose.runtime.remember { { value: SheetValue -> value != SheetValue.Hidden || canDismiss } }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirmChange)
    val c = Pp.colors
    ModalBottomSheet(
        onDismissRequest = { if (canDismiss) onDismiss() },
        sheetState = state,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissible),
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(40.dp, 5.dp).clip(RoundedCornerShape(50)).background(c.border)) },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).windowInsetsPadding(WindowInsets.navigationBars), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            title?.let { PpText(it, Pp.type.h3, heading = true) }
            content()
        }
    }
}

private val StickyBarSpace = 96.dp

/**
 * Ends a scrolling form above the [PpStickyBar] while the keyboard is open, so the focused field scrolls into view above
 * the bar and not behind it. With the keyboard closed the content still runs under the floating bar.
 */
@Composable
fun Modifier.clearStickyBarWhileTyping(): Modifier {
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val typing by remember(density, ime) { derivedStateOf { ime.getBottom(density) > 0 } }
    return if (typing) padding(bottom = StickyBarSpace) else this
}

/** Sticky bottom action area (price + buttons) floating above the content. */
@Composable
fun BoxScope.PpStickyBar(content: @Composable RowScope.() -> Unit) {
    val c = Pp.colors
    Row(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 10.dp)
            .ppShadow(PpShapes.card, c, 18.dp)
            .clip(PpShapes.card)
            .background(c.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** Fires once when a list nears its end, for pagination. */
@Composable
fun LoadMoreEffect(shouldLoad: Boolean, onLoadMore: () -> Unit) {
    LaunchedEffect(shouldLoad) { if (shouldLoad) onLoadMore() }
}
