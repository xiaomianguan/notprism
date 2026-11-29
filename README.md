# notprism

A Jetpack Compose UI kit with an iOS-flavoured look. It has:

- grouped lists with continuous corners
- large-title pages that slide in over each other
- pill buttons, a floating navigation dock and bottom sheets
- popup menus, alerts and banners
- colour schemes seeded from one accent, with optional frosted glass

It's MIT licensed and doesn't depend on Material 3.

## Modules

| Module | What it is |
| --- | --- |
| [`notprism`](notprism) | The library (package `notprism`). |
| [`sample`](sample) | A sample app: component demos, icon, colour and type galleries, and a theme settings page. |

## Requirements

- minSdk 26, compileSdk 37, Java 17
- Kotlin 2.4 with the Compose compiler plugin
- Frosted glass uses Haze's backdrop blur (API 31+). Older devices fall back
  to a translucent fill.

## Quick start

Add the module to your build:

```kotlin
// settings.gradle.kts
include(":notprism")

// app/build.gradle.kts
dependencies { implementation(project(":notprism")) }
```

Wrap your app in `NpApp`, which provides the theme, the page navigator and the
overlay layer:

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isSystemInDarkTheme()
            NpApp(colors = NpColors.fromSeed(Color(0xFF0A84FF), dark)) { HomePage() }
        }
    }
}

@Composable
fun HomePage() {
    val nav = navigator
    Page("Home") {
        ListSection(title = "General") {
            item { ListRow("Profile", leading = { Icon(MingCute.Regular.User3) }, trailing = { Chevron() }, onClick = { nav.push { ProfilePage() } }) }
            item { ListRow("Notifications", trailing = { Switch(true, {}) }) }
        }
    }
}
```

## Documentation

- [Getting started](docs/getting-started.md)
- [Theming](docs/theming.md)
- [Components](docs/components.md)
- [Navigation and overlays](docs/navigation.md)
- [Icons](docs/icons.md)

## Sample app

`sample` is laid out like the [miuix](https://github.com/compose-miuix-ui/miuix)
example. It has five tabs (Home, Icons, Colors, Type and Settings), switched by
a floating dock or a docked bar, with a sidebar on wide screens. Settings →
Theme covers every appearance option, each with a sketch of what it does:

- appearance (automatic, light or dark) and a dim or black dark background
- accent colour, with presets, the system accent, and custom colours from a
  palette, HSB sliders or hex
- colour style
- floating or docked navigation bar
- slide or fade tab motion
- glass (off, frosted or clear)
- font family
- text size

```sh
./gradlew :sample:installDebug
```

## License

MIT, see [LICENSE](LICENSE). Third-party work (MingCute icons, MaterialKolor,
Haze) is listed in [NOTICE](NOTICE). All three are Apache 2.0.
