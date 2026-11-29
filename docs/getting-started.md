# Getting started

## The app root

`NpApp` goes at the top of your content. It provides:

- the theme, whose colours ease to new values when `colors` changes
- a `Navigator` whose first page is `home`
- the overlay layer for alerts, sheets, menus and banners
- the blurred backdrop that glass chrome reads
- status and navigation bar icons that suit the theme

```kotlin
NpApp(
    colors = NpColors.fromSeed(seed = Color(0xFF0A84FF), dark = isSystemInDarkTheme()),
    typography = NpTypography(fontFamily = null),
    glass = Glass.Off,          // Off, Standard (frosted) or Ultra (clear)
    textScale = null,           // null follows the system font size
) { HomePage() }
```

Call `enableEdgeToEdge()` in your activity: pages draw under the system bars
and pad their content themselves.

## Pages

`Page` is a scrolling page with a bar on top. The bar has:

- a round back button, on any page but the first
- the title
- your `actions`

Content scrolls under the bar, which fades in a backdrop once scrolled. Use
`LazyPage` for long lists.

```kotlin
@Composable
fun SettingsPage() {
    Page("Settings", actions = { IconButton(MingCute.Regular.Search, onClick = {}) }) {
        ListSection(title = "Account") {
            item { ListRow("Signed in", subtitle = "you@example.com") }
        }
    }
}
```

`Page` pads its content horizontally by `listMargin` (16dp on phones, 20dp on
tablets). It also clears the status bar, the bar and whatever covers the foot
of the screen (`LocalBottomInset`). Building your own scrolling layout? Use
`pagePadding()` to get the same padding.

## Lists

```kotlin
ListSection(title = "Recent", footer = "Kept for 30 days") {
    items(files) { f ->
        ListRow(
            f.name,
            subtitle = f.size,
            leading = { Icon(MingCute.Regular.File) },
            trailing = { Chevron() },
            onClick = { open(f) },
        )
    }
}
```

- `ListGroup` is the same without the title and footer.
- Rows are separated by hairlines that start where the title text does.
- `ListRow` takes `selected`, `enabled` and `onLongClick` too.

## Text and icons

- `Text` follows the current style and content colour. Pick a style from
  `NpTheme.type`, such as `NpTheme.type.headline` or
  `NpTheme.type.footnote.emphasized`.
- `Icon` draws a vector tinted with the content colour. The MingCute icons are
  bundled as `MingCute.Regular.*` and `MingCute.Filled.*`; see [Icons](icons.md).

## Next

- [Theming](theming.md)
- [Components](components.md)
- [Navigation and overlays](navigation.md)
