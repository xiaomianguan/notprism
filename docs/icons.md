# Icons

notprism bundles a set of [MingCute](https://www.mingcute.com) icons (Apache
2.0) as Compose `ImageVector`s, in regular and filled forms:

```kotlin
Icon(MingCute.Regular.Settings3)
Icon(MingCute.Filled.Heart, size = 20.dp, tint = NpTheme.colors.danger)
```

`MingCute.all` lists every bundled regular icon by name. The sample's Icons tab
is a searchable gallery of them.

## Adding icons

`notprism/src/main/kotlin/notprism/icons/MingCute.kt` is generated. To add an
icon:

1. Find its name on mingcute.com, or as an SVG file name in the MingCute repo.
2. Add the name to `ICONS` in `scripts/mingcute.py`.
3. Regenerate:

```sh
git clone --depth 1 https://github.com/mingcute-design/mingcute-icons /tmp/mingcute
python3 scripts/mingcute.py /tmp/mingcute
```

Each name gets a regular and a filled entry where MingCute has both. Names are
CamelCased, so `settings_3` becomes `MingCute.Regular.Settings3`.

Any other `ImageVector` works with `Icon` too.
