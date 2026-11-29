# Navigation and overlays

## Pages

`NpApp` holds a `Navigator`. Read it with `navigator`:

```kotlin
val nav = navigator
nav.push { DetailPage(item) }   // slides a page in
nav.pop()                       // slides it away
nav.popToRoot()
nav.canPop
```

- **Push:** the new page slides in from the side over the current one, which
  shifts back and dims.
- **Corners:** a moving page's corners round as it leaves its place and square
  as it returns, matching the display's own corners.
- **Back:** the system back gesture drags the page with your finger
  (predictive back). Let go past the threshold and it pops.

Pages keep their saved state (`rememberSaveable`, scroll positions) while
other pages cover them.

To enable predictive back, set `android:enableOnBackInvokedCallback="true"`
on your `<application>`. Without it, back still pops, just without the drag.

## Overlays

Read the overlay layer with `overlays`:

```kotlin
val o = overlays

// An alert: buttons side by side, or stacked when there are more than two.
o.alert("Allow notifications?", "You can change this later.", listOf(
    DialogAction("Not now"),
    DialogAction("Allow", ButtonKind.Filled) { allow() },
))

// A destructive confirmation.
o.confirm("Delete this file?", "This cannot be undone.", "Delete") { delete() }

// One line of text.
o.prompt("Rename", initial = "Document") { newName -> rename(newName) }

// A bottom sheet resting at half and full height. Its content is an OverlayScope.
o.sheet(detents = listOf(0.5f, 0.92f)) {
    Column {
        SheetHeader("Library") { IconButton(MingCute.Regular.Close, { dismiss() }) }
        // …
    }
}

// A sheet sized to its content.
o.sheet(detents = null) { /* … */ }

// A sheet from the side, and a centered form card.
o.sideSheet { /* … */ }
o.formSheet { /* … */ }

// A banner that drops in from the top and leaves on its own.
o.banner("Saved", BannerKind.Success)
```

### Sheet behaviour

- Drag a sheet by its handle.
- Its scrolling content hands over: scrolling up grows the sheet first, and
  pulling down at the top of the content moves the sheet.
- A flick moves to the next detent.
- Dragging below the lowest detent closes the sheet.

### Menus

Hand an `open` function to whatever should open the menu:

```kotlin
MenuAnchor({
    listOf(
        MenuItem("Name", checked = sort == "Name") { sort = "Name" },
        MenuItem("Date", checked = sort == "Date") { sort = "Date" },
        MenuItem("Delete", MingCute.Regular.Delete2, destructive = true, startsGroup = true) { delete() },
    )
}) { open -> Button("Sort", open, kind = ButtonKind.Tonal) }
```

For a long-press menu, add `Modifier.contextMenu(items, onClick)` to a row or
tile.

Menu items can show a `detail` (such as a count). An item with `subItems`
opens a submenu in place of the menu, with a row to go back.

## Zoom

`ZoomContainer` grows a page out of a tile, and going back shrinks it into
the tile again:

```kotlin
ZoomContainer(page = { PhotoPage(photo) }) { open ->
    Card(onClick = open) { Thumbnail(photo) }
}
```

`nav.push(origin, originCorner) { … }` does the same from any bounds.

### Custom overlays

`o.show { … }` adds your own layer. Inside, `visible` turns false when the
layer is dismissed. Animate out, then call `remove()`.

## Tabbed home screens

The sample's `MainScreen.kt` shows the usual setup:

1. Keep the tab pages in a `HorizontalPager`.
2. Lay a `FloatingDock` over the bottom.
3. Provide `LocalBottomInset` with `dockInset`, so every `Page` scrolls clear
   of the dock.

With frosted glass on, wrap the pages and the dock in `ChromeOver` so the
dock has something to blur. Glass can't blur anything it is itself part of:

```kotlin
ChromeOver(chrome = { FloatingDock(items, selected, ::go, Modifier.align(Alignment.BottomCenter)) }) {
    CompositionLocalProvider(LocalBottomInset provides dockInset) { Pages() }
}
```

For a docked bar, put a `BottomBar` in a column under the pages and provide
`0.dp`, since the bar takes the system bar's inset itself. Use `Sidebar` on
wide windows.
