package notprism.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import notprism.BannerKind
import notprism.Button
import notprism.ButtonKind
import notprism.ButtonSize
import notprism.Card
import notprism.Checkbox
import notprism.Chevron
import notprism.Chip
import notprism.DialogAction
import notprism.Icon
import notprism.IconButton
import notprism.IconButtonKind
import notprism.LazyPage
import notprism.ListGroup
import notprism.ListRow
import notprism.ListSection
import notprism.MenuAnchor
import notprism.MenuItem
import notprism.Page
import notprism.ProgressBar
import notprism.SearchField
import notprism.SectionHeading
import notprism.SegmentedControl
import notprism.SelectionCheck
import notprism.SheetHeader
import notprism.Slider
import notprism.Spinner
import notprism.Text
import notprism.TextField
import notprism.contextMenu
import notprism.tooltip
import notprism.Switch
import notprism.icons.MingCute
import notprism.listMargin
import notprism.overlays
import notprism.pagePadding
import notprism.theme.NpTheme
import kotlin.math.roundToInt

@Composable
private fun Label(text: String, first: Boolean = false) =
    Text(text, Modifier.padding(top = if (first) 0.dp else 16.dp, bottom = 12.dp), style = NpTheme.type.headline)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonsDemo() {
    var taps by remember { mutableIntStateOf(0) }
    Page("Buttons") {
        Label("Kinds", first = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("Filled", { taps++ })
            Button("Tonal", { taps++ }, kind = ButtonKind.Tonal)
            Button("Outlined", { taps++ }, kind = ButtonKind.Outlined)
            Button("Plain", { taps++ }, kind = ButtonKind.Plain)
            Button("Delete", { taps++ }, kind = ButtonKind.Destructive)
            Button("Disabled", null)
        }
        Label("Sizes and icons")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Button("Large", { taps++ }, size = ButtonSize.Large, icon = MingCute.Regular.Add)
            Button("Regular", { taps++ }, icon = MingCute.Regular.Share2)
            Button("Small", { taps++ }, size = ButtonSize.Small, kind = ButtonKind.Tonal)
        }
        Label("Icon buttons")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton(MingCute.Regular.Search, { taps++ })
            IconButton(MingCute.Regular.Add, { taps++ }, kind = IconButtonKind.Filled)
            IconButton(MingCute.Regular.More1, { taps++ }, kind = IconButtonKind.Plain)
            IconButton(MingCute.Regular.Heart, { taps++ }, size = 36.dp)
        }
        Label("Chips")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var chosen by remember { mutableStateOf("All") }
            for (c in listOf("All", "Recent", "Starred", "Shared")) Chip(c, selected = chosen == c, onClick = { chosen = c })
            Chip("Tagged", icon = MingCute.Regular.Bookmark)
        }
        Label("Tapped $taps times")
    }
}

@Composable
fun ControlsDemo() {
    var on by remember { mutableStateOf(true) }
    var off by remember { mutableStateOf(false) }
    var checks by remember { mutableStateOf(setOf(1)) }
    var value by remember { mutableFloatStateOf(0.4f) }
    var stepped by remember { mutableFloatStateOf(3f) }
    var segment by remember { mutableStateOf("Day") }
    Page("Controls") {
        ListSection(atTop = true, title = "Switches") {
            item { ListRow("Wi-Fi", leading = { Icon(MingCute.Regular.Wifi) }, trailing = { Switch(on, { on = it }) }) }
            item { ListRow("Bluetooth", leading = { Icon(MingCute.Regular.Bluetooth) }, trailing = { Switch(off, { off = it }) }) }
            item { ListRow("Disabled", trailing = { Switch(true, null) }) }
        }
        ListSection(title = "Checkboxes") {
            items(listOf(0, 1, 2)) { i ->
                ListRow(
                    "Option ${i + 1}",
                    trailing = { Checkbox(i in checks, { checks = if (it) checks + i else checks - i }) },
                    onClick = { checks = if (i in checks) checks - i else checks + i },
                )
            }
        }
        ListSection(title = "Sliders") {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Slider(value, { value = it }, label = { "${(it * 100).roundToInt()}%" })
                    Slider(stepped, { stepped = it }, range = 0f..8f, steps = 8, label = { it.roundToInt().toString() })
                }
            }
        }
        Label("Segmented")
        SegmentedControl(listOf("Day" to "Day", "Week" to "Week", "Month" to "Month"), segment, { segment = it })
    }
}

@Composable
fun FieldsDemo() {
    Page("Text fields", spacing = 12.dp) {
        Label("Fields", first = true)
        TextField(rememberTextFieldState(), placeholder = "Name")
        TextField(rememberTextFieldState(), placeholder = "Password", secure = true)
        TextField(rememberTextFieldState("42"), prefix = "$", suffix = "USD", keyboardType = KeyboardType.Number)
        TextField(rememberTextFieldState("not an email"), error = "Enter a valid email address")
        TextField(rememberTextFieldState(), placeholder = "Notes", singleLine = false)
        TextField(rememberTextFieldState("Filled field"), fieldStyle = notprism.FieldStyle.Filled)
        TextField(rememberTextFieldState(), placeholder = "Disabled", enabled = false)
        Label("Search")
        SearchField(placeholder = "Search")
    }
}

@Composable
fun ProgressDemo() {
    var p by remember { mutableFloatStateOf(0.3f) }
    Page("Progress") {
        Label("Determinate", first = true)
        ProgressBar(p)
        Slider(p, { p = it })
        Label("Indeterminate")
        ProgressBar(null)
        Label("Spinner")
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Spinner()
            Spinner(size = 32.dp, color = NpTheme.colors.accent)
        }
        Label("Empty state")
        notprism.EmptyState(
            MingCute.Regular.Search,
            "Nothing here yet",
            message = "Items you add will show up in this list.",
            actionLabel = "Add item",
            onAction = {},
        )
    }
}

@Composable
fun ListsDemo() {
    var chosen by remember { mutableIntStateOf(0) }
    val o = overlays
    Page("Lists & rows") {
        ListSection(atTop = true, title = "Rows", footer = "A footer explains the section above it.") {
            item { ListRow("Plain row") }
            item { ListRow("With a subtitle", subtitle = "Secondary text") }
            item { ListRow("With an icon", leading = { Icon(MingCute.Regular.Star) }, trailing = { Chevron() }, onClick = {}) }
            item { ListRow("With a value", trailing = { Text("On") }) }
            item { ListRow("Disabled", enabled = false) }
        }
        ListSection(title = "Single choice") {
            items(listOf("Small", "Medium", "Large")) { size ->
                val i = listOf("Small", "Medium", "Large").indexOf(size)
                ListRow(size, selected = chosen == i, trailing = { if (chosen == i) SelectionCheck() }, onClick = { chosen = i })
            }
        }
        ListSection(title = "Long press") {
            item {
                ListRow(
                    "Hold for a menu",
                    Modifier.contextMenu({
                        listOf(
                            MenuItem("Copy", MingCute.Regular.Copy) { o.banner("Copied") },
                            MenuItem("Share", MingCute.Regular.Share2),
                            MenuItem("Delete", MingCute.Regular.Delete2, destructive = true, startsGroup = true) { o.banner("Deleted", BannerKind.Error) },
                        )
                    }),
                    leading = { Icon(MingCute.Regular.Pin) },
                )
            }
        }
        SectionHeading("A section heading", Modifier.padding(top = 16.dp), icon = MingCute.Regular.Layers)
        Card {
            Text("Cards hold free-form content on the raised surface.", color = NpTheme.colors.textSecondary)
        }
    }
}

@Composable
fun LongListDemo() {
    LazyPage("Long list") {
        items((1..200).toList()) { i ->
            ListGroup(Modifier.padding(vertical = 4.dp)) {
                item { ListRow("Row $i", subtitle = "Lazily composed", leading = { Icon(MingCute.Regular.File) }) }
            }
        }
    }
}

@Composable
fun DialogsDemo() {
    val o = overlays
    Page("Dialogs", spacing = 12.dp) {
        Label("Alerts", first = true)
        Button("Alert", {
            o.alert("Allow notifications?", "You can change this later in Settings.", listOf(DialogAction("Not now"), DialogAction("Allow", ButtonKind.Filled)))
        }, Modifier.fillMaxWidth())
        Button("Destructive", {
            o.confirm("Delete this file?", "This cannot be undone.", "Delete") { o.banner("Deleted", BannerKind.Error) }
        }, Modifier.fillMaxWidth(), kind = ButtonKind.Tonal)
        Button("Three actions", {
            o.alert("Save changes?", "Your edits will be lost otherwise.", listOf(DialogAction("Cancel"), DialogAction("Discard"), DialogAction("Save", ButtonKind.Filled)))
        }, Modifier.fillMaxWidth(), kind = ButtonKind.Tonal)
        Button("Prompt", {
            o.prompt("Rename", "Document", placeholder = "Name") { o.banner("Renamed to $it", BannerKind.Success) }
        }, Modifier.fillMaxWidth(), kind = ButtonKind.Tonal)
    }
}

@Composable
fun SheetsDemo() {
    val o = overlays
    Page("Sheets", spacing = 12.dp) {
        Label("Bottom sheets", first = true)
        Button("Fit to content", {
            o.sheet(detents = null) {
                Column(Modifier.padding(bottom = 16.dp)) {
                    SheetHeader("Share")
                    Box {
                        ListGroup {
                            items(listOf("Copy link" to MingCute.Regular.Link, "Send by mail" to MingCute.Regular.Mail, "Save to files" to MingCute.Regular.Folder)) { (t, i) ->
                                ListRow(t, leading = { Icon(i) }, onClick = { dismiss() })
                            }
                        }
                    }
                }
            }
        }, Modifier.fillMaxWidth())
        Button("Half and full height", {
            o.sheet {
                Column {
                    SheetHeader("Library") { notprism.IconButton(MingCute.Regular.Close, { dismiss() }, size = 36.dp) }
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                        ListGroup { items((1..30).toList()) { ListRow("Item $it") } }
                    }
                }
            }
        }, Modifier.fillMaxWidth(), kind = ButtonKind.Tonal)
        Label("Other sheets")
        Button("Side sheet", {
            o.sideSheet {
                Column {
                    SheetHeader("Filters") { IconButton(MingCute.Regular.Close, { dismiss() }, size = 36.dp) }
                    ListGroup { items(listOf("Unread", "Starred", "Has attachments")) { ListRow(it, trailing = { Switch(it == "Unread", {}) }) } }
                }
            }
        }, Modifier.fillMaxWidth(), kind = ButtonKind.Tonal)
        Button("Form sheet", {
            o.formSheet {
                SheetHeader("New list") { IconButton(MingCute.Regular.Check, { dismiss() }, kind = IconButtonKind.Filled, size = 36.dp) }
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextField(rememberTextFieldState(), placeholder = "Name")
                    TextField(rememberTextFieldState(), placeholder = "Notes", singleLine = false)
                }
            }
        }, Modifier.fillMaxWidth(), kind = ButtonKind.Tonal)
    }
}

@Composable
fun MenusDemo() {
    val o = overlays
    var sort by remember { mutableStateOf("Name") }
    Page("Menus & banners", spacing = 12.dp) {
        Label("Menus", first = true)
        MenuAnchor({
            listOf("Name", "Date", "Size").map { s -> MenuItem(s, checked = sort == s) { sort = s } }
        }) { open -> Button("Sort by $sort", open, kind = ButtonKind.Tonal, icon = MingCute.Regular.SortDescending) }
        MenuAnchor({
            listOf(
                MenuItem("Edit", MingCute.Regular.Edit),
                MenuItem("Duplicate", MingCute.Regular.Copy),
                MenuItem("Pin", MingCute.Regular.Pin, detail = "3"),
                MenuItem("Sort by", MingCute.Regular.SortDescending, subItems = listOf("Name", "Date", "Size").map { s -> MenuItem(s, checked = sort == s) { sort = s } }),
                MenuItem("Delete", MingCute.Regular.Delete2, destructive = true, startsGroup = true),
            )
        }) { open -> IconButton(MingCute.Regular.More1, open) }
        Label("Tooltips")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton(MingCute.Regular.Share2, {}, Modifier.tooltip("Share"))
            IconButton(MingCute.Regular.Bookmark, {}, Modifier.tooltip("Save for later"))
            IconButton(MingCute.Regular.Delete2, {}, Modifier.tooltip("Delete"))
        }
        Label("Banners")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button("Info", { o.banner("Sync finished") }, size = ButtonSize.Small, kind = ButtonKind.Tonal)
            Button("Success", { o.banner("Saved", BannerKind.Success) }, size = ButtonSize.Small, kind = ButtonKind.Tonal)
            Button("Warning", { o.banner("Low storage", BannerKind.Warning) }, size = ButtonSize.Small, kind = ButtonKind.Tonal)
            Button("Error", { o.banner("Upload failed", BannerKind.Error) }, size = ButtonSize.Small, kind = ButtonKind.Tonal)
        }
    }
}

@Composable
fun ReorderDemo() {
    var tasks by remember { mutableStateOf(listOf("Write the report", "Call the bank", "Buy groceries", "Book flights", "Water the plants")) }
    Page("Reorder & collapse") {
        notprism.ListHeader("Drag to reorder", atTop = true)
        notprism.ReorderableGroup(tasks, key = { it }, onMove = { from, to ->
            tasks = tasks.toMutableList().apply { add(to, removeAt(from)) }
        }) { task, handle ->
            ListRow(task, trailing = { notprism.DragHandle(handle) })
        }
        notprism.ListFooter("Drag a handle, or hold a row and drag it.")
        notprism.CollapsibleSection("Favorites") {
            items(listOf("Home", "Work", "Gym")) { ListRow(it, leading = { Icon(MingCute.Regular.Star) }) }
        }
        notprism.CollapsibleSection("Archived", initiallyExpanded = false) {
            items(listOf("Old notes", "2023 photos")) { ListRow(it, leading = { Icon(MingCute.Regular.Folder) }) }
        }
    }
}

@Composable
fun ChartsDemo() {
    val c = NpTheme.colors
    val week = remember { listOf(12f, 18f, 9f, 22f, 17f, 28f, 24f, 31f, 26f, 35f) }
    Page("Charts") {
        Label("Line", first = true)
        notprism.Card { notprism.LineChart(week) }
        Label("Proportion")
        notprism.Card {
            notprism.ProportionBar(
                listOf(
                    notprism.Proportion("Apps", 46f, c.accent),
                    notprism.Proportion("Photos", 28f, c.warning),
                    notprism.Proportion("Other", 14f, c.success),
                ),
            )
        }
    }
}

@Composable
fun ZoomDemo() {
    val c = NpTheme.colors
    Page("Zoom") {
        Label("Tiles that open into pages", first = true)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((title, icon) in listOf("Photos" to MingCute.Regular.Pic, "Music" to MingCute.Regular.Music)) {
                notprism.ZoomContainer(page = {
                    Page(title) {
                        notprism.EmptyState(icon, "No $title yet", message = "This page grew out of its tile; go back to shrink it again.")
                    }
                }, modifier = Modifier.weight(1f)) { open ->
                    notprism.Card(Modifier.fillMaxWidth(), onClick = open) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(icon, size = 28.dp, tint = c.accent)
                            Text(title, style = NpTheme.type.headline)
                            Text("Tap to open", style = NpTheme.type.footnote, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
