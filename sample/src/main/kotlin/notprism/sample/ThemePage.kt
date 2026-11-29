package notprism.sample

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import notprism.Card
import notprism.Chevron
import notprism.Icon
import notprism.IconButton
import notprism.LazyPage
import notprism.ListGroup
import notprism.ListRow
import notprism.MenuAnchor
import notprism.MenuItem
import notprism.Page
import notprism.ProvideContent
import notprism.SectionHeading
import notprism.SegmentedControl
import notprism.SelectionCheck
import notprism.Slider
import notprism.Surface
import notprism.Text
import notprism.contextMenu
import notprism.icons.MingCute
import notprism.navigator
import notprism.overlays
import notprism.pressable
import notprism.PressStyle
import notprism.theme.ColorStyle
import notprism.theme.Glass
import notprism.theme.NpColors
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.contentColorFor
import notprism.theme.emphasized
import notprism.theme.tabular
import notprism.listMargin
import kotlin.math.floor
import kotlin.math.roundToInt

/** Every appearance option, each with a sketch of what it does. */
@Composable
fun ThemePage() {
    Page("Theme", horizontalPadding = 0.dp, spacing = 20.dp) {
        LivePreview()
        AppearanceChoice()
        PureBlackChoice()
        AccentSection()
        BarChoice()
        MotionChoice()
        GlassChoice()
        FontSection()
        TextSizeSection()
    }
}

@Composable
private fun shownDark(s: Settings) = when (s.appearance) {
    Appearance.Auto -> isSystemInDarkTheme()
    Appearance.Light -> false
    Appearance.Dark -> true
}

/** The app as these settings draw it; tap its bar to try the tab motion. */
@Composable
private fun LivePreview() {
    val s = LocalSettings.current
    val c = NpTheme.colors
    var page by remember { mutableIntStateOf(0) }
    var previous by remember { mutableStateOf<Int?>(null) }
    val progress = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    fun select(i: Int) {
        if (i == page) return
        previous = page
        page = i
        scope.launch {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(if (s.tabMotion == TabMotion.Fade) 220 else 320, easing = FastOutSlowInEasing))
            if (page == i) previous = null
        }
    }
    // Picking a motion plays it.
    var lastMotion by remember { mutableStateOf(s.tabMotion) }
    LaunchedEffect(s.tabMotion) {
        if (lastMotion != s.tabMotion) { lastMotion = s.tabMotion; select((page + 1) % PREVIEW_TABS) }
    }
    Surface(Modifier.padding(horizontal = listMargin).fillMaxWidth(), color = NpTheme.raised, shape = Shapes.xxl) {
        Box(Modifier.padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(168.dp).aspectRatio(9f / 17f).clip(Shapes.xl)) {
                Crossfade(s.barStyle to s.glass, animationSpec = tween(250), label = "bar") { (bar, glass) ->
                    PhonePreview(c, bar, glass = glass, page = page, previous = previous, progress = progress.value, motion = s.tabMotion, onSelect = ::select)
                }
            }
        }
    }
}

private class Choice<T>(val value: T, val label: String, val thumb: @Composable () -> Unit)

/** A heading over a group of choices, each led by a sketch of itself. */
@Composable
private fun <T> ChoiceGroup(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, choices: List<Choice<T>>, value: T, onChange: (T) -> Unit) {
    Column {
        SectionHeading(title, icon = icon)
        ListGroup(Modifier.padding(horizontal = listMargin)) {
            items(choices) { ch ->
                val on = ch.value == value
                ListRow(
                    ch.label,
                    leading = { ch.thumb() },
                    trailing = { if (on) SelectionCheck() },
                    onClick = { onChange(ch.value) },
                )
            }
        }
    }
}

@Composable
private fun AppearanceChoice() {
    val s = LocalSettings.current
    val sys = LocalSystemAccent.current
    val light = s.colors(false, sys)
    val dark = s.colors(true, sys)
    val thumb: @Composable (NpColors) -> Unit = { PreviewThumb { PhonePreview(it, s.barStyle, glass = s.glass) } }
    ChoiceGroup(
        "Appearance", MingCute.Regular.Sun,
        listOf(
            Choice(Appearance.Auto, "Automatic") {
                PreviewThumb {
                    // The light sketch's left half beside the dark one's right half.
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxSize().clipToBounds()) {
                            Box(Modifier.halfOf(alignEnd = false)) { PhonePreview(light, s.barStyle) }
                        }
                        Box(Modifier.weight(1f).fillMaxSize().clipToBounds()) {
                            Box(Modifier.halfOf(alignEnd = true)) { PhonePreview(dark, s.barStyle) }
                        }
                    }
                }
            },
            Choice(Appearance.Light, "Light") { thumb(light) },
            Choice(Appearance.Dark, "Dark") { thumb(dark) },
        ),
        s.appearance,
    ) { s.appearance = it }
}

/** Lays this out twice as wide as its slot, showing its start or end half. */
private fun Modifier.halfOf(alignEnd: Boolean): Modifier = layout { m, cons ->
    val w = cons.maxWidth * 2
    val p = m.measure(cons.copy(minWidth = w, maxWidth = w))
    layout(cons.maxWidth, p.height) { p.place(if (alignEnd) -cons.maxWidth else 0, 0) }
}

@Composable
private fun PureBlackChoice() {
    val s = LocalSettings.current
    val sys = LocalSystemAccent.current
    val thumb: @Composable (Boolean) -> Unit = { pure -> PreviewThumb { PhonePreview(s.colors(true, sys, pureBlack = pure), s.barStyle, glass = s.glass) } }
    ChoiceGroup(
        "Dark background", MingCute.Regular.Moon,
        listOf(Choice(false, "Dim") { thumb(false) }, Choice(true, "Black") { thumb(true) }),
        s.pureBlack,
    ) { s.pureBlack = it }
}

@Composable
private fun BarChoice() {
    val s = LocalSettings.current
    val c = NpTheme.colors
    ChoiceGroup(
        "Navigation bar", MingCute.Regular.Layout4,
        listOf(
            Choice(BarStyle.Floating, "Floating") { PreviewThumb { PhonePreview(c, BarStyle.Floating, glass = s.glass) } },
            Choice(BarStyle.Docked, "Docked") { PreviewThumb { PhonePreview(c, BarStyle.Docked) } },
        ),
        s.barStyle,
    ) { s.barStyle = it }
}

@Composable
private fun MotionChoice() {
    val s = LocalSettings.current
    val c = NpTheme.colors
    val thumb: @Composable (TabMotion) -> Unit = { m ->
        PreviewThumb { PhonePreview(c, s.barStyle, glass = s.glass, page = 1, previous = 0, progress = 0.5f, motion = m) }
    }
    ChoiceGroup(
        "Tab motion", MingCute.Regular.Transfer,
        listOf(Choice(TabMotion.Slide, "Slide") { thumb(TabMotion.Slide) }, Choice(TabMotion.Fade, "Fade") { thumb(TabMotion.Fade) }),
        s.tabMotion,
    ) { s.tabMotion = it }
}

@Composable
private fun GlassChoice() {
    val s = LocalSettings.current
    val c = NpTheme.colors
    val thumb: @Composable (Glass) -> Unit = { g -> PreviewThumb { PhonePreview(c, BarStyle.Floating, glass = g, page = 1) } }
    ChoiceGroup(
        "Glass", MingCute.Regular.Drop,
        listOf(
            Choice(Glass.Off, "Off") { thumb(Glass.Off) },
            Choice(Glass.Standard, "Frosted") { thumb(Glass.Standard) },
            Choice(Glass.Ultra, "Clear") { thumb(Glass.Ultra) },
        ),
        s.glass,
    ) { s.glass = it }
}

@Composable
private fun ResetButton(onClick: () -> Unit) = IconButton(MingCute.Regular.Refresh2, onClick, size = 36.dp, contentDescription = "Reset")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentSection() {
    val s = LocalSettings.current
    val sys = LocalSystemAccent.current
    val o = overlays
    val nav = navigator
    val c = NpTheme.colors

    fun add() = showColorSheet(o, s.accent?.let { Color(it) } ?: sys) { picked ->
        if (picked !in s.accents) s.accents = s.accents + picked
        s.accent = picked
    }
    fun edit(color: Int) = showColorSheet(o, Color(color)) { picked ->
        val list = s.accents.toMutableList()
        val i = list.indexOf(color)
        if (i < 0 || picked == color) return@showColorSheet
        if (picked in list) list.removeAt(i) else list[i] = picked
        s.accents = list
        if (s.accent == color) s.accent = picked
    }
    fun delete(color: Int) = o.confirm("Remove this color?", null, "Remove") {
        s.accents = s.accents - color
        if (s.accent == color) s.accent = DEFAULT_ACCENT.takeIf { it in s.accents }
    }

    Column {
        SectionHeading("Accent color", icon = MingCute.Regular.Palette) {
            if (!s.colorsAreDefault) ResetButton { o.confirm("Reset colors?", "Your added colors will be removed.", "Reset") { s.resetColors() } }
        }
        Column(Modifier.padding(horizontal = listMargin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(Modifier.fillMaxWidth(), color = NpTheme.raised, shape = Shapes.xl) {
                BoxWithConstraints(Modifier.padding(10.dp)) {
                    val cell = 44.dp
                    val columns = floor((maxWidth.value + 4) / (cell.value + 4)).toInt().coerceAtLeast(1)
                    val gap = if (columns > 1) ((maxWidth - cell * columns) / (columns - 1)) else 0.dp
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentSwatch(sys, s.accent == null, system = true) { s.accent = null }
                        for (color in s.accents) {
                            AccentSwatch(
                                Color(color), s.accent == color,
                                modifier = Modifier.contextMenu({
                                    listOf(
                                        MenuItem("Edit", MingCute.Regular.Edit) { edit(color) },
                                        MenuItem("Remove", MingCute.Regular.Delete2, destructive = true) { delete(color) },
                                    )
                                }, onClick = { s.accent = color }),
                            ) { s.accent = color }
                        }
                        Box(Modifier.size(cell).pressable(::add, PressStyle.Shrink), contentAlignment = Alignment.Center) {
                            Surface(Modifier.size(32.dp), color = c.raisedOver(NpTheme.surface), shape = Shapes.circle) {
                                Box(contentAlignment = Alignment.Center) { Icon(MingCute.Regular.Add, size = 18.dp, tint = c.textSecondary) }
                            }
                        }
                    }
                }
            }
            ListGroup {
                item {
                    MenuAnchor({ ColorStyle.entries.map { st -> MenuItem(st.name, checked = s.colorStyle == st) { s.colorStyle = st } } }) { open ->
                        ListRow("Color style", trailing = { Text(s.colorStyle.name); Icon(MingCute.Regular.SelectorVertical, size = 18.dp) }, onClick = open)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentSwatch(color: Color, selected: Boolean, modifier: Modifier = Modifier, system: Boolean = false, onClick: () -> Unit) {
    val ring by animateFloatAsState(if (selected) 1f else 0f, tween(180), label = "ring")
    val check by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "check")
    val surface = NpTheme.surface
    Box(
        modifier.size(44.dp).then(if (modifier == Modifier) Modifier.pressable(onClick, PressStyle.Shrink) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(44.dp)) {
            if (ring > 0f) drawCircle(color.copy(alpha = ring), size.minDimension / 2 - 1.25.dp.toPx(), style = Stroke(2.5.dp.toPx()))
            drawCircle(color, 16.dp.toPx())
        }
        if (system) {
            Box(Modifier.align(Alignment.BottomEnd).size(18.dp)) {
                Surface(Modifier.fillMaxSize(), color = surface, shape = Shapes.circle) {
                    Box(contentAlignment = Alignment.Center) { Icon(MingCute.Regular.Magic2, size = 12.dp, tint = NpTheme.colors.textSecondary) }
                }
            }
        }
        if (check > 0.01f) Icon(MingCute.Filled.Check, Modifier.scale(check), size = 18.dp, tint = contentColorFor(color))
    }
}

@Composable
private fun FontSection() {
    val s = LocalSettings.current
    val nav = navigator
    val c = NpTheme.colors
    val family = remember(s.fontFamily) { fontFamilyOf(s.fontFamily) }
    Column {
        SectionHeading("Font", icon = MingCute.Regular.Font)
        ListGroup(Modifier.padding(horizontal = listMargin)) {
            item {
                ListRow(
                    s.fontFamily ?: "System default",
                    leading = { Text("Aa", style = NpTheme.type.headline.copy(fontFamily = family ?: NpTheme.type.headline.fontFamily), color = c.text) },
                    trailing = { Chevron() },
                    onClick = { nav.push { FontPage() } },
                )
            }
        }
    }
}

@Composable
fun FontPage() {
    val s = LocalSettings.current
    val families = remember { listOf<String?>(null) + systemFontFamilies() }
    LazyPage("Font") {
        item {
            ListGroup {
                items(families) { name ->
                    val f = remember(name) { fontFamilyOf(name) }
                    val on = s.fontFamily == name
                    ListRow(
                        name ?: "System default",
                        selected = on,
                        trailing = { if (on) SelectionCheck() },
                        onClick = { s.fontFamily = name },
                        titleColor = Color.Unspecified,
                    )
                }
            }
        }
    }
}

@Composable
private fun TextSizeSection() {
    val s = LocalSettings.current
    val c = NpTheme.colors
    val system = LocalConfiguration.current.fontScale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE)
    var draft by remember { mutableStateOf<Float?>(null) }
    val scale = draft ?: if (s.customTextScale) s.textScale else system
    val percent = "${(scale * 100).roundToInt()}%"
    val density = LocalDensity.current
    Column {
        SectionHeading("Text size", icon = MingCute.Regular.FontSize) {
            if (s.customTextScale && s.textScale != 1f) ResetButton { draft = null; s.textScale = 1f }
        }
        Column(Modifier.padding(horizontal = listMargin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SegmentedControl(listOf(false to "Follow system", true to "Custom"), s.customTextScale, { draft = null; s.customTextScale = it })
            Surface(Modifier.fillMaxWidth(), color = NpTheme.raised, shape = Shapes.xl) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.weight(1f).animateContentSize()) {
                            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Aa", style = NpTheme.type.title3.emphasized)
                                    Text("This is how text will look.", style = NpTheme.type.subheadline, color = c.textSecondary)
                                }
                            }
                        }
                        Surface(color = c.raisedOver(NpTheme.surface), shape = Shapes.pill) {
                            Text(percent, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = NpTheme.type.subheadline.emphasized.tabular, color = c.textSecondary)
                        }
                    }
                    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("A", style = NpTheme.type.footnote, color = c.textSecondary)
                            Box(Modifier.weight(1f)) {
                                Slider(
                                    scale,
                                    if (s.customTextScale) ({ draft = it }) else null,
                                    range = MIN_TEXT_SCALE..MAX_TEXT_SCALE,
                                    steps = ((MAX_TEXT_SCALE - MIN_TEXT_SCALE) / 0.05f).roundToInt(),
                                    onValueChangeFinished = { draft?.let { s.textScale = it }; draft = null },
                                    label = { "${(it * 100).roundToInt()}%" },
                                )
                            }
                            Text("A", style = NpTheme.type.title2, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
