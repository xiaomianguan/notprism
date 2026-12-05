package notprism

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.SmoothShape
import notprism.theme.Corners
import notprism.theme.emphasized
import kotlin.math.abs
import kotlin.math.roundToInt

/** A layer above the pages: a dialog, sheet, menu or banner. */
@Stable
class OverlayScope internal constructor(private val host: Overlays, internal val id: Int) {
    /** False once the layer has been asked to leave; it animates out, then [remove]s itself. */
    var visible by mutableStateOf(true)
        internal set

    /** Starts the layer's exit. */
    fun dismiss() { visible = false }

    /** Takes the layer away at once; call when the exit animation ends. */
    fun remove() { host.layers.removeAll { it.scope.id == id } }
}

/** One button of an alert. */
class DialogAction(
    val label: String,
    val kind: ButtonKind = ButtonKind.Tonal,
    val onClick: () -> Unit = {},
)

/** The layers above the pages; reach it with [LocalOverlays]. */
@Stable
class Overlays internal constructor() {
    internal class Layer(val scope: OverlayScope, val content: @Composable OverlayScope.() -> Unit)

    internal val layers = mutableStateListOf<Layer>()
    internal lateinit var coroutines: CoroutineScope
    private var nextId = 0
    internal val banners = mutableStateListOf<Banner>()

    /** Shows [content] in a new layer. It must call [OverlayScope.remove] after it leaves. */
    fun show(content: @Composable OverlayScope.() -> Unit): OverlayScope {
        val scope = OverlayScope(this, nextId++)
        layers += Layer(scope, content)
        return scope
    }

    /** An alert with a [title], an optional [message], and its [actions] side by side. */
    fun alert(title: String, message: String? = null, actions: List<DialogAction>) = show {
        DialogFrame(this) {
            DialogBody(title, message)
            DialogButtons(this@show, actions)
        }
    }

    /** Asks to confirm a destructive action; [onConfirm] runs only if confirmed. */
    fun confirm(title: String, message: String? = null, confirmLabel: String, cancelLabel: String = "Cancel", onConfirm: () -> Unit) =
        alert(title, message, listOf(DialogAction(cancelLabel), DialogAction(confirmLabel, ButtonKind.Destructive, onConfirm)))

    /** Asks for one line of text. */
    fun prompt(
        title: String,
        initial: String = "",
        placeholder: String? = null,
        confirmLabel: String = "OK",
        cancelLabel: String = "Cancel",
        onSubmit: (String) -> Unit,
    ) = show {
        DialogFrame(this) {
            val state = rememberTextFieldState(initial)
            DialogBody(title, null)
            Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                TextField(state, placeholder = placeholder)
            }
            DialogButtons(this@show, listOf(DialogAction(cancelLabel), DialogAction(confirmLabel, ButtonKind.Filled) { onSubmit(state.text.toString()) }))
        }
    }

    /**
     * A sheet from the bottom that rests at [detents] (shares of the screen
     * height, smallest first) and is dragged between them; dragged below the
     * smallest, it closes. Null [detents] fits the sheet to its content.
     */
    fun sheet(detents: List<Float>? = listOf(0.5f, 0.92f), content: @Composable OverlayScope.() -> Unit) = show {
        SheetFrame(this, detents) { content() }
    }

    /** A sheet that slides in from the end edge, full height, for wide screens or side panels. */
    fun sideSheet(content: @Composable OverlayScope.() -> Unit) = show { SideSheetFrame(this) { content() } }

    /** A card in the middle of the screen for a short form, sized to its content. */
    fun formSheet(content: @Composable OverlayScope.() -> Unit) = show { FormSheetFrame(this) { content() } }

    /** A short message that drops in from the top and leaves on its own. */
    fun banner(text: String, kind: BannerKind = BannerKind.Info, icon: ImageVector? = null) {
        val b = Banner(nextId++, text, kind, icon)
        banners += b
        coroutines.launch {
            delay(3200)
            b.visible = false
            delay(400)
            banners.remove(b)
        }
    }
}

val LocalOverlays = staticCompositionLocalOf<Overlays> { error("No NpApp above") }

/** The overlays of the app. */
val overlays: Overlays
    @Composable get() = LocalOverlays.current

@Composable
internal fun OverlayHost(overlays: Overlays) {
    overlays.coroutines = rememberCoroutineScope()
    for (layer in overlays.layers) {
        key(layer.scope.id) { layer.content(layer.scope) }
    }
    BannerHost(overlays)
}

// --- Dialogs -----------------------------------------------------------------

@Composable
private fun DialogFrame(scope: OverlayScope, content: @Composable () -> Unit) {
    val c = NpTheme.colors
    val shown = remember { Animatable(0f) }
    LaunchedEffect(scope.visible) {
        if (scope.visible) shown.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 500f))
        else { shown.animateTo(0f, tween(160)); scope.remove() }
    }
    BackHandler(scope.visible) { scope.dismiss() }
    val t = shown.value
    Box(
        Modifier
            .fillMaxSize()
            .background(c.scrim.copy(alpha = c.scrim.alpha * t.coerceIn(0f, 1f)))
            .pointerInput(Unit) { detectTapGestures { } }
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            Modifier
                .padding(horizontal = 40.dp)
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = if (scope.visible) 1.1f - 0.1f * t else 0.95f + 0.05f * t
                    scaleX = s; scaleY = s; alpha = t.coerceIn(0f, 1f)
                },
            color = if (c.isDark) c.surfaceRaised else c.surfaceFloating,
            shape = Shapes.dialog,
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun DialogBody(title: String, message: String?) {
    val c = NpTheme.colors
    Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = NpTheme.type.headline)
        if (message != null) Text(message, style = NpTheme.type.subheadline, color = c.textSecondary)
    }
}

@Composable
private fun DialogButtons(scope: OverlayScope, actions: List<DialogAction>) {
    val buttons: @Composable (Modifier, DialogAction) -> Unit = { m, a ->
        Button(a.label, { scope.dismiss(); a.onClick() }, m, kind = a.kind, size = ButtonSize.Large)
    }
    if (actions.size <= 2) {
        Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (a in actions) buttons(Modifier.weight(1f), a)
        }
    } else {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (a in actions.reversed()) buttons(Modifier.fillMaxWidth(), a)
        }
    }
}

// --- Sheets ------------------------------------------------------------------

@Composable
private fun SheetFrame(scope: OverlayScope, detents: List<Float>?, content: @Composable () -> Unit) {
    val c = NpTheme.colors
    val co = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = constraints.maxHeight.toFloat()
        var contentHeight by remember { mutableFloatStateOf(0f) }
        // Heights the sheet rests at, in px.
        val rests = detents?.map { it * screen } ?: listOf(contentHeight)
        val lowest = rests.minOrNull() ?: 0f
        val highest = rests.maxOrNull() ?: 0f
        val height = remember { Animatable(0f) }
        var opened by remember { mutableStateOf(false) }
        LaunchedEffect(scope.visible, lowest > 0f) {
            if (!scope.visible) {
                height.animateTo(0f, spring(dampingRatio = 1f, stiffness = 500f))
                scope.remove()
            } else if (lowest > 0f && !opened) {
                opened = true
                height.animateTo(lowest, spring(dampingRatio = 0.9f, stiffness = 380f))
            }
        }
        fun settle(velocity: Float) {
            val h = height.value
            // A fast flick goes on to the next rest in its direction; else the nearest.
            val target = when {
                velocity > 1800f && h < lowest * 0.9f -> null
                velocity > 1800f -> rests.filter { it < h - 1 }.maxOrNull() ?: if (h < lowest + 1) null else lowest
                velocity < -1800f -> rests.filter { it > h + 1 }.minOrNull() ?: highest
                h < lowest * 0.6f -> null
                else -> rests.minBy { abs(it - h) }
            }
            if (target == null) scope.dismiss()
            else co.launch { height.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 420f), -velocity) }
        }
        fun dragBy(dy: Float) {
            val next = (height.value - dy)
            // Past the top it gives a little, then stops.
            val over = next - highest
            val value = if (over > 0) highest + over * 0.25f else next
            co.launch { height.snapTo(value.coerceAtLeast(0f)) }
        }
        val nested = remember(rests) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // Scrolling up grows the sheet before its content scrolls.
                    if (available.y < 0 && height.value < highest - 1) { dragBy(available.y); return available }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    // Pulling down at the top of the content moves the sheet.
                    if (available.y > 0 && source == NestedScrollSource.UserInput) { dragBy(available.y); return available }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val h = height.value
                    if (rests.none { abs(it - h) < 1f }) { settle(available.y); return available }
                    return Velocity.Zero
                }
            }
        }
        BackHandler(scope.visible) { scope.dismiss() }
        val t = if (lowest > 0f) (height.value / lowest).coerceIn(0f, 1f) else 0f
        Box(
            Modifier
                .fillMaxSize()
                .background(c.scrim.copy(alpha = c.scrim.alpha * t))
                .pointerInput(Unit) { detectTapGestures { scope.dismiss() } },
        )
        // The sheet floats just inside the screen, its foot rounded like the display's corners.
        val shape = SmoothShape(Corners.xxl, Corners.xxl, 36.dp, 36.dp)
        val density = LocalDensity.current
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                .fillMaxWidth()
                .then(if (detents == null) Modifier.wrapContentHeight() else Modifier.height(with(density) { highest.toDp() }))
                .graphicsLayer {
                    val shownHeight = height.value
                    val full = if (detents == null) contentHeight else highest
                    // Fully hidden at 0, the gap below and the shadow included.
                    val hidden = if (lowest > 0f) 1f - (shownHeight / lowest).coerceIn(0f, 1f) else 1f
                    translationY = full - shownHeight + hidden * 32.dp.toPx()
                }
                .shadow(16.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                .clip(shape)
                .background(if (c.isDark) c.surfaceRaised else c.background)
                .pointerInput(Unit) { detectTapGestures { } }
                .nestedScroll(nested),
        ) {
            Column(
                Modifier
                    .then(if (detents == null) Modifier.wrapContentHeight() else Modifier.fillMaxSize())
                    .onSizeChanged { if (detents == null) contentHeight = it.height.toFloat() },
            ) {
                // The handle, which drags the sheet.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .pointerInput(rests) {
                            detectVerticalDragGestures(
                                onDragEnd = { settle(0f) },
                                onDragCancel = { settle(0f) },
                            ) { ch, dy -> ch.consume(); dragBy(dy) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(36.dp, 4.dp).background(c.textVariant.copy(alpha = 0.8f), Shapes.pill))
                }
                androidx.compose.runtime.CompositionLocalProvider(notprism.theme.LocalSurfaceColor provides (if (c.isDark) c.surfaceRaised else c.background)) {
                    Box(Modifier.then(if (detents == null) Modifier else Modifier.weight(1f))) { content() }
                }
            }
        }
    }
}

@Composable
private fun SideSheetFrame(scope: OverlayScope, content: @Composable () -> Unit) {
    val c = NpTheme.colors
    val co = rememberCoroutineScope()
    val shown = remember { Animatable(0f) }
    LaunchedEffect(scope.visible) {
        if (scope.visible) shown.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 380f))
        else { shown.animateTo(0f, spring(dampingRatio = 1f, stiffness = 500f)); scope.remove() }
    }
    BackHandler(scope.visible) { scope.dismiss() }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = minOf(maxWidth * 0.86f, 380.dp)
        val widthPx = with(LocalDensity.current) { width.toPx() }
        val t = shown.value
        Box(Modifier.fillMaxSize().background(c.scrim.copy(alpha = c.scrim.alpha * t.coerceIn(0f, 1f))).pointerInput(Unit) { detectTapGestures { scope.dismiss() } })
        val shape = SmoothShape(Corners.xxl, 0.dp, 0.dp, Corners.xxl)
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(width)
                .fillMaxSize()
                .graphicsLayer { translationX = (1 - t) * (widthPx + 24.dp.toPx()) * (if (rtl) -1 else 1) }
                .shadow(16.dp, shape)
                .clip(shape)
                .background(if (c.isDark) c.surfaceRaised else c.background)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { if (shown.value < 0.7f) scope.dismiss() else co.launch { shown.animateTo(1f) } },
                    ) { ch, dx -> ch.consume(); co.launch { shown.snapTo((shown.value - (if (rtl) -dx else dx) / widthPx).coerceIn(0f, 1f)) } }
                }
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(notprism.theme.LocalSurfaceColor provides (if (c.isDark) c.surfaceRaised else c.background)) { content() }
        }
    }
}

@Composable
private fun FormSheetFrame(scope: OverlayScope, content: @Composable () -> Unit) {
    val c = NpTheme.colors
    val shown = remember { Animatable(0f) }
    LaunchedEffect(scope.visible) {
        if (scope.visible) shown.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 420f))
        else { shown.animateTo(0f, tween(160)); scope.remove() }
    }
    BackHandler(scope.visible) { scope.dismiss() }
    val t = shown.value
    Box(
        Modifier.fillMaxSize().background(c.scrim.copy(alpha = c.scrim.alpha * t.coerceIn(0f, 1f))).pointerInput(Unit) { detectTapGestures { scope.dismiss() } }.imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            Modifier
                .padding(20.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .graphicsLayer { translationY = (1 - t) * 60.dp.toPx(); alpha = t.coerceIn(0f, 1f) }
                .pointerInput(Unit) { detectTapGestures { } },
            color = if (c.isDark) c.surfaceRaised else c.background,
            shape = Shapes.xxl,
        ) { Column { content() } }
    }
}

/** A sheet's title row: a title, and optional actions at the end. */
@Composable
fun SheetHeader(title: String, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = NpTheme.type.pageTitle)
        actions()
    }
}

// --- Menus -------------------------------------------------------------------

/** An item of a [MenuAnchor]'s or [Modifier.contextMenu]'s menu. */
class MenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val checked: Boolean? = null,
    val destructive: Boolean = false,
    /** Starts a new group, set off by a line. */
    val startsGroup: Boolean = false,
    /** Opening the item shows these in its place, with a way back. */
    val subItems: List<MenuItem> = emptyList(),
    /** A short value after the label, such as a count. */
    val detail: String? = null,
    val onClick: () -> Unit = {},
)

/**
 * Gives [content] an `open` function that shows a menu of [items] by it.
 */
@Composable
fun MenuAnchor(items: () -> List<MenuItem>, modifier: Modifier = Modifier, content: @Composable (open: () -> Unit) -> Unit) {
    val o = overlays
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Box(modifier.onGloballyPositioned { bounds = it.boundsInRoot() }) {
        content { o.show { MenuLayer(this, bounds, items()) } }
    }
}

/** Opens a menu of [items] at this on a long press. */
fun Modifier.contextMenu(items: () -> List<MenuItem>, onClick: (() -> Unit)? = null): Modifier = this.then(
    Modifier.composedContextMenu(items, onClick),
)

private fun Modifier.composedContextMenu(items: () -> List<MenuItem>, onClick: (() -> Unit)?): Modifier = composed {
    val o = overlays
    var bounds by remember { mutableStateOf(Rect.Zero) }
    this
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .pressable(onClick, PressStyle.Highlight, onLongClick = { o.show { MenuLayer(this, bounds, items()) } })
}

@Composable
private fun MenuLayer(scope: OverlayScope, anchor: Rect, items: List<MenuItem>) {
    val c = NpTheme.colors
    val shown = remember { Animatable(0f) }
    LaunchedEffect(scope.visible) {
        if (scope.visible) shown.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
        else { shown.animateTo(0f, tween(140)); scope.remove() }
    }
    BackHandler(scope.visible) { scope.dismiss() }
    val density = LocalDensity.current
    val insetTop = WindowInsets.statusBars.getTop(density)
    val screenWidth = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
    // Opens over the anchor from the side it sits nearer.
    val fromEnd = anchor.center.x > screenWidth / 2
    // Submenus open in place of their menu; the last entry shows.
    var stack by remember { mutableStateOf(listOf<Pair<String?, List<MenuItem>>>(null to items)) }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { scope.dismiss() } })
    Layout(
        content = {
            val t = shown.value
            Surface(
                Modifier
                    .widthIn(min = 160.dp, max = 280.dp)
                    .width(androidx.compose.foundation.layout.IntrinsicSize.Max)
                    .graphicsLayer {
                        val s = 0.7f + 0.3f * t
                        scaleX = s; scaleY = s; alpha = t.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(if (fromEnd) 1f else 0f, 0f)
                    }
                    .shadow(28.dp, Shapes.xl, ambientColor = Color.Black.copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = 0.22f)),
                color = if (c.isDark) c.surfaceRaised else c.surface,
                shape = Shapes.xl,
            ) {
                androidx.compose.animation.AnimatedContent(
                    stack,
                    transitionSpec = {
                        val deeper = targetState.size > initialState.size
                        (androidx.compose.animation.fadeIn(tween(160)) + androidx.compose.animation.slideInHorizontally(tween(200)) { if (deeper) it / 4 else -it / 4 }) togetherWith
                            (androidx.compose.animation.fadeOut(tween(120)) + androidx.compose.animation.slideOutHorizontally(tween(200)) { if (deeper) -it / 4 else it / 4 }) using
                            androidx.compose.animation.SizeTransform(clip = true)
                    },
                    label = "submenu",
                ) { levels ->
                val (heading, shownItems) = levels.last()
                val hasIcons = shownItems.any { it.icon != null || it.checked != null }
                Column(Modifier.padding(vertical = 8.dp)) {
                    if (heading != null) {
                        Row(
                            Modifier.fillMaxWidth().pressable({ stack = levels.dropLast(1) }).heightIn(min = 44.dp).padding(start = 14.dp, end = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(notprism.icons.MingCute.Regular.Left, size = 20.dp, tint = c.textVariant)
                            Text(heading, Modifier.padding(start = 10.dp), style = NpTheme.type.callout.emphasized)
                        }
                        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).height(1.dp).background(c.separator))
                    }
                    shownItems.forEachIndexed { i, item ->
                        if (item.startsGroup && i > 0) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).height(1.dp).background(c.separator))
                        }
                        val ink = if (item.destructive) c.danger else c.text
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .pressable({
                                    if (item.subItems.isNotEmpty()) stack = levels + (item.label to item.subItems)
                                    else { scope.dismiss(); item.onClick() }
                                })
                                .heightIn(min = 44.dp)
                                .padding(start = 18.dp, end = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasIcons) {
                                Box(Modifier.width(32.dp)) {
                                    val icon = if (item.checked == true) notprism.icons.MingCute.Regular.Check else item.icon
                                    if (icon != null) Icon(icon, size = 20.dp, tint = if (item.destructive) c.danger else c.textVariant)
                                }
                            }
                            Text(item.label, color = ink, style = NpTheme.type.callout, maxLines = 1)
                            if (item.detail != null) Text(item.detail, Modifier.padding(start = 8.dp), color = c.textSecondary, style = NpTheme.type.callout)
                            if (item.subItems.isNotEmpty()) {
                                Box(Modifier.weight(1f, fill = false).padding(start = 16.dp))
                                Spacer(Modifier.weight(1f))
                                Icon(notprism.icons.MingCute.Regular.Right, size = 18.dp, tint = c.textVariant)
                            }
                        }
                    }
                }
                }
            }
        },
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) { measurables, constraints ->
        val p = measurables.first().measure(Constraints(maxWidth = constraints.maxWidth))
        val margin = with(density) { 12.dp.roundToPx() }
        val area = constraints.maxHeight
        val top = anchor.top - insetTop
        var x = if (fromEnd) (anchor.right - p.width).roundToInt() else anchor.left.roundToInt()
        x = x.coerceIn(margin, (constraints.maxWidth - p.width - margin).coerceAtLeast(margin))
        // Over the anchor, its top on the anchor's top; lifted when it would run off the foot.
        var y = (top - with(density) { 10.dp.toPx() }).roundToInt()
        if (y + p.height > area - margin) y = area - margin - p.height
        y = y.coerceAtLeast(margin)
        layout(constraints.maxWidth, constraints.maxHeight) { p.place(x, y) }
    }
}

// --- Banners -----------------------------------------------------------------

enum class BannerKind { Info, Success, Warning, Error }

@Stable
internal class Banner(val id: Int, val text: String, val kind: BannerKind, val icon: ImageVector?) {
    var visible by mutableStateOf(true)
}

@Composable
private fun BannerHost(overlays: Overlays) {
    val c = NpTheme.colors
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (b in overlays.banners) key(b.id) {
            val shown = remember { Animatable(0f) }
            LaunchedEffect(b.visible) { shown.animateTo(if (b.visible) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 400f)) }
            val tint = when (b.kind) {
                BannerKind.Info -> c.accent
                BannerKind.Success -> c.success
                BannerKind.Warning -> c.warning
                BannerKind.Error -> c.danger
            }
            // A one-line banner is a pill; a longer message wraps (never cut off) in a rounded card.
            var lines by remember { mutableIntStateOf(1) }
            val shape = if (lines <= 1) Shapes.pill else Shapes.xl
            val icon = b.icon ?: when (b.kind) {
                BannerKind.Info -> notprism.icons.MingCute.Filled.Information
                BannerKind.Success -> notprism.icons.MingCute.Filled.CheckCircle
                BannerKind.Warning -> notprism.icons.MingCute.Filled.Alert
                BannerKind.Error -> notprism.icons.MingCute.Filled.CloseCircle
            }
            Surface(
                Modifier
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 480.dp)
                    .graphicsLayer {
                        translationY = -(1 - shown.value) * 80.dp.toPx()
                        alpha = shown.value.coerceIn(0f, 1f)
                    }
                    .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                    .pressable({ b.visible = false }),
                color = if (c.isDark) c.surfaceRaised else c.surfaceFloating,
                shape = shape,
            ) {
                Row(
                    Modifier.padding(start = 14.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(icon, size = 22.dp, tint = tint)
                    Text(b.text, style = NpTheme.type.subheadline.emphasized, onTextLayout = { lines = it.lineCount })
                }
            }
        }
    }
}

/** An empty spacer that fills the remaining space of a row or column. */
@Composable
fun androidx.compose.foundation.layout.RowScope.Fill() = Spacer(Modifier.weight(1f))
