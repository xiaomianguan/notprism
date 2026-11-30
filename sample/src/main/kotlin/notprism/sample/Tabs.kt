package notprism.sample

import notprism.pageBackdrop
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import notprism.Chevron
import notprism.Icon
import notprism.LazyPage
import notprism.ListGroup
import notprism.ListRow
import notprism.ListSection
import notprism.Page
import notprism.PageBar
import notprism.SearchField
import notprism.Surface
import notprism.Text
import notprism.icons.MingCute
import notprism.listMargin
import notprism.navigator
import notprism.pagePadding
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized

private class Demo(val title: String, val icon: ImageVector, val page: @Composable () -> Unit)

private val demoGroups = listOf(
    "Basics" to listOf(
        Demo("Buttons", MingCute.Regular.ToggleRight) { ButtonsDemo() },
        Demo("Controls", MingCute.Regular.Settings6) { ControlsDemo() },
        Demo("Text fields", MingCute.Regular.Text2) { FieldsDemo() },
        Demo("Progress", MingCute.Regular.Loading) { ProgressDemo() },
    ),
    "Lists" to listOf(
        Demo("Lists & rows", MingCute.Regular.ListCheck) { ListsDemo() },
        Demo("Long list", MingCute.Regular.ListOrdered) { LongListDemo() },
        Demo("Reorder & collapse", MingCute.Regular.SelectorVertical) { ReorderDemo() },
    ),
    "Content" to listOf(
        Demo("Charts", MingCute.Regular.Radar) { ChartsDemo() },
        Demo("Zoom", MingCute.Regular.Grid) { ZoomDemo() },
    ),
    "Overlays" to listOf(
        Demo("Dialogs", MingCute.Regular.Chat1) { DialogsDemo() },
        Demo("Sheets", MingCute.Regular.Layers) { SheetsDemo() },
        Demo("Menus & banners", MingCute.Regular.More1) { MenusDemo() },
    ),
)

@Composable
fun HomeTab() {
    val nav = navigator
    Page("notprism") {
        demoGroups.forEachIndexed { g, (title, demos) ->
            ListSection(atTop = g == 0, title = title) {
                items(demos) { d ->
                    ListRow(d.title, leading = { Icon(d.icon) }, trailing = { Chevron() }, onClick = { nav.push(d.page) })
                }
            }
        }
    }
}

@Composable
fun IconsTab() {
    val query = rememberTextFieldState()
    var filter by remember { mutableStateOf("") }
    val shown = remember(filter) { MingCute.all.filter { it.first.contains(filter.trim(), ignoreCase = true) } }
    val c = NpTheme.colors
    val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val scrolled by remember {
        androidx.compose.runtime.derivedStateOf {
            if (grid.firstVisibleItemIndex > 0) 1f else (grid.firstVisibleItemScrollOffset / 40f).coerceIn(0f, 1f)
        }
    }
    val backdrop = notprism.rememberPageBackdrop()
    androidx.compose.foundation.layout.Box {
        val pad = pagePadding(listMargin)
        LazyVerticalGrid(
            GridCells.Adaptive(84.dp),
            Modifier.pageBackdrop(backdrop),
            state = grid,
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = 12.dp)) {
                    SearchField(query, placeholder = "Search ${MingCute.all.size} icons", onQueryChange = { filter = it })
                }
            }
            items(shown, key = { it.first }) { (name, icon) ->
                Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, size = 28.dp)
                    Text(name, Modifier.padding(top = 6.dp), style = NpTheme.type.caption2, color = c.textSecondary, maxLines = 1)
                }
            }
        }
        PageBar("Icons", null, scrolled = scrolled, backdrop = backdrop)
    }
}

@Composable
fun ColorsTab() {
    val c = NpTheme.colors
    val roles = listOf(
        "Accent" to listOf("accent" to c.accent, "onAccent" to c.onAccent, "accentSoft" to c.accentSoft),
        "Surfaces" to listOf(
            "background" to c.background, "surface" to c.surface, "surfaceRaised" to c.surfaceRaised,
            "surfaceSunken" to c.surfaceSunken, "surfaceFloating" to c.surfaceFloating,
        ),
        "Content" to listOf(
            "text" to c.text, "textSecondary" to c.textSecondary, "textVariant" to c.textVariant, "textTertiary" to c.textTertiary,
            "separator" to c.separator, "outline" to c.outline,
        ),
        "Status" to listOf("danger" to c.danger, "success" to c.success, "warning" to c.warning),
    )
    Page("Colors") {
        roles.forEachIndexed { g, (title, list) ->
            ListSection(atTop = g == 0, title = title) {
                items(list) { (name, color) ->
                    ListRow(
                        name,
                        subtitle = "#%06X".format(color.toArgb() and 0xFFFFFF),
                        leading = { Swatch(color) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Surface(Modifier.size(28.dp), color = color, shape = Shapes.sm) {
        Box(Modifier.size(28.dp))
    }
}

@Composable
fun TypeTab() {
    val t = NpTheme.type
    Page("Type") {
        ListSection(atTop = true, title = "Regular") {
            items(t.all) { (name, style) -> ListRow(name, subtitle = "${style.fontSize.value.toInt()} sp", leading = null, trailing = { Text("Aa", style = style) }) }
        }
        ListSection(title = "Emphasized") {
            items(t.all) { (name, style) -> ListRow(name, trailing = { Text("Aa", style = style.emphasized) }) }
        }
    }
}

@Composable
fun SettingsTab() {
    val nav = navigator
    val s = LocalSettings.current
    val c = NpTheme.colors
    Page("Settings") {
        ListGroup(Modifier.padding(top = 8.dp)) {
            item {
                androidx.compose.foundation.layout.Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(Modifier.size(52.dp), color = c.accent, shape = Shapes.lg, contentColor = c.onAccent) {
                        Box(contentAlignment = Alignment.Center) { Icon(MingCute.Filled.Sparkles, size = 28.dp) }
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text("notprism", style = NpTheme.type.title3.emphasized)
                        Text("A Compose UI kit, MIT licensed", style = NpTheme.type.subheadline, color = c.textSecondary)
                    }
                }
            }
        }
        ListSection(title = "Appearance") {
            item {
                ListRow(
                    "Theme",
                    leading = { Icon(MingCute.Regular.Palette) },
                    trailing = { Text(s.appearance.name); Chevron() },
                    onClick = { nav.push { ThemePage() } },
                )
            }
        }
        ListSection(title = "About") {
            item {
                ListRow("About", leading = { Icon(MingCute.Regular.Information) }, trailing = { Chevron() }, onClick = { nav.push { AboutPage() } })
            }
        }
    }
}

@Composable
fun AboutPage() {
    val rows = listOf(
        "Version" to "0.1.0",
        "License" to "MIT",
        "Icons" to "MingCute (Apache 2.0)",
        "Colors" to "MaterialKolor (Apache 2.0)",
        "Blur" to "Haze (Apache 2.0)",
    )
    Page("About") {
        ListGroup(Modifier.padding(top = 8.dp)) {
            items(rows) { (k, v) -> ListRow(k, trailing = { Text(v) }) }
        }
    }
}
