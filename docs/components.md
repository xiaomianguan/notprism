# Components

The sample's Home tab demos all of these. Its `Demos.kt` is the quickest
usage reference.

## Buttons and controls

| Component | Notes |
| --- | --- |
| `Button(text, onClick, kind, size, icon)` | A pill button. Kinds: `Filled`, `Tonal`, `Outlined`, `Plain`, `Destructive`. Sizes: `Large`, `Regular`, `Small`. A null `onClick` disables it. |
| `IconButton(icon, onClick, kind, size)` | A round icon button. `Tonal` is the bar style, plus `Filled` and `Plain`. |
| `Switch(checked, onCheckedChange)` | An on/off switch. Off, a small gray thumb; on, a larger white one. The thumb swells while held. |
| `Checkbox(checked, onCheckedChange)` | A round checkbox. |
| `SelectionCheck()` | The accent check that marks a chosen row. |
| `Slider(value, onValueChange, range, steps, label)` | A thick track split by an upright handle. It shows dots at each step and a value bubble while dragged. |
| `SegmentedControl(options, selected, onSelect)` | Equal segments under a sliding accent thumb. |
| `Chip(text, selected, icon, onClick)` | A small rounded label. |

## Text input

| Component | Notes |
| --- | --- |
| `TextField(state, …)` | A text field: outlined by default, or `FieldStyle.Filled` or `Sunken`. It has placeholder, prefix, suffix, leading icon, error text, secure entry, multi-line and input transformations. Selecting text shows the library's own copy/paste pill. |
| `SearchField(state, placeholder, onQueryChange)` | A search box with a clear button. |

## Lists and content

| Component | Notes |
| --- | --- |
| `ListGroup { … }`, `ListSection(title, footer, atTop) { … }` | Rows in a rounded card. `atTop` sets the first section of a page closer to its title. |
| `CollapsibleSection(title) { … }` | A section whose header folds it open and shut. |
| `ReorderableGroup(items, key, onMove) { item, handle -> … }` | Rows dragged into a new order, by a `DragHandle(handle)` or a long press anywhere on the row. |
| `ListRow(title, subtitle, leading, trailing, selected, onClick, onLongClick)` | A standard row. |
| `Chevron()` | The arrow at the end of a row that opens a page. |
| `ListHeader`, `ListFooter` | A section's title and its small print. |
| `SectionHeading(text, icon, actions)` | A heading for a block of content. |
| `Card(onClick) { … }` | A rounded card on the raised surface. |
| `Surface(color, shape)` | A filled shape that sets the content colour and surface depth. |
| `Divider()`, `Gap(height)` | Spacing helpers. |
| `EmptyState(icon, title, message, actionLabel, onAction)` | What a screen shows when it has nothing to list. |
| `LineChart(values)`, `ProportionBar(parts)` | Charts. |
| `Modifier.tooltip(text)` | A bubble shown on a long press. |
| `ZoomContainer(page) { open -> … }` | A tile that grows into a page and shrinks back into it. |

## Progress

| Component | Notes |
| --- | --- |
| `ProgressBar(progress)` | A thin bar. A null `progress` sweeps back and forth. |
| `Spinner()` | Fading spokes. |

## Pages and navigation chrome

| Component | Notes |
| --- | --- |
| `Page`, `LazyPage`, `PageBar` | Pages with a title bar. A top-level page (one with no back button) gets a large title. `PageBar` takes a `header` (a search field, say) under its title row, and a `navigationIcon`/`navigationLabel` for its back button. As content scrolls under the bar, a blur fades in behind it, strongest at the top. |
| `rememberPageBackdrop()`, `Modifier.pageBackdrop(b)` | For a hand-built page (a grid, say): mark its content as what its `PageBar(backdrop = b)` blurs. |
| `FloatingDock(items, selected, onSelect)` | A floating pill of destinations with a sliding indicator. Pad content by `dockInset` through `LocalBottomInset`. |
| `ChromeOver(chrome) { content }` | Lays floating chrome over content, with frosted glass blurring that content. |
| `BottomBar(items, selected, onSelect)` | A docked bar. |
| `Sidebar(items, selected, onSelect)` | A sidebar for wide windows. |

## Overlays

See [Navigation and overlays](navigation.md):

- alerts, confirmations and prompts
- bottom sheets
- `MenuAnchor` and `Modifier.contextMenu`
- banners

## Interaction

`Modifier.pressable(onClick, style)` gives anything the library's press
feedback instead of a ripple:

- `Highlight`: a darkening wash, as on rows
- `Shrink`: a springy shrink, as on buttons
- `Both`
