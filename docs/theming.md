# Theming

## Colours

`NpColors.fromSeed` builds every colour role from one accent:

```kotlin
val colors = NpColors.fromSeed(
    seed = Color(0xFF0A84FF),
    dark = false,
    style = ColorStyle.Vivid,
    pureBlack = false,   // a black page background in dark mode
)
```

| Style | Look |
| --- | --- |
| `Vivid` | The seed as the accent, over nearly neutral surfaces. |
| `Tinted` | The seed as the accent, with surfaces that lean toward it. |
| `Soft` | A calmer, less saturated accent. |
| `Monochrome` | Grays only. |

### Roles

| Group | Roles |
| --- | --- |
| Accent | `accent`, `onAccent`, `accentSoft` (a faint wash, for selection) |
| Surfaces | `background`, `surface`, `surfaceRaised`, `surfaceSunken`, `surfaceFloating` |
| Text | `text`, `textSecondary`, `textTertiary` |
| Lines | `separator`, `outline` |
| Status | `danger`, `success`, `warning` |
| Other | `scrim`, `shadow` |

You can also build an `NpColors` by hand.

### Surface depth

Surfaces stack: a card on the page, then a field on the card. `Surface` records
its fill, and `NpTheme.raised` gives the fill one step above whatever surface
you're on. Controls like text fields and segmented controls use that, so they
stand out both on the page and inside a card.

### HCT helpers

`hctColor(hue, chroma, tone)` gives a colour in the HCT colour space, for
palettes of even lightness. `contentColorFor(color)` picks black or white text
for a fill.

## Typography

`NpTypography` follows the sizes of Apple's Dynamic Type scale:

- `largeTitle` and `title1`
- `pageTitle` (the bar title), `title2` and `title3`
- `headline` and `body`
- `callout` and `subheadline`
- `footnote`, `caption1` and `caption2`

Pass a `fontFamily` to change the family everywhere.

- `.emphasized` gives a style's bold cut.
- `.tabular` gives equal-width digits.

## Shapes

`SmoothShape` draws continuous ("squircle") corners: the curve eases out of
the straight edge instead of meeting a quarter circle abruptly. The tokens are:

- `Shapes.xs`, `sm`, `md`, `lg`, `xl` and `xxl`
- `Shapes.group` for list groups
- `Shapes.dialog` for alerts
- `Shapes.pill` and `Shapes.circle`

`SmoothShape(radius, smoothing = 0.6f)` makes any other size. A smoothing of 0
gives plain rounded corners.

## Glass

`NpApp(glass = …)` sets how floating chrome draws:

| Value | Effect |
| --- | --- |
| `Glass.Off` | Solid fills. |
| `Glass.Standard` | A frosted blur of what's behind. |
| `Glass.Ultra` | Clear glass. On API 33+, chrome over the pages bends what's behind it toward its edges, with a slight blur, a tint and a lit rim. Earlier versions get a clearer blur instead. |

`Modifier.chrome(shape, color)` gives your own floating chrome the same
treatment. `Modifier.liquidGlass(shape, tint)` asks for clear glass directly.
