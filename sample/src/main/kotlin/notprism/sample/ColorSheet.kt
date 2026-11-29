package notprism.sample

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import notprism.IconButton
import notprism.IconButtonKind
import notprism.Overlays
import notprism.SegmentedControl
import notprism.SheetHeader
import notprism.Surface
import notprism.Text
import notprism.TextField
import notprism.icons.MingCute
import notprism.listMargin
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized
import notprism.theme.hctColor
import notprism.theme.tabular
import kotlin.math.roundToInt

/** Opens a sheet to pick a color, starting from [initial]; [onPicked] gets it as ARGB when confirmed. */
fun showColorSheet(o: Overlays, initial: Color, onPicked: (Int) -> Unit) {
    o.sheet(detents = listOf(0.88f)) {
        var color by remember { mutableStateOf(initial) }
        Column {
            SheetHeader("Pick a color") {
                IconButton(MingCute.Regular.Check, { dismiss(); onPicked(color.toArgb()) }, kind = IconButtonKind.Filled, size = 36.dp, contentDescription = "Done")
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = listMargin).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ColorPreviewRow(color) { color = it }
                ColorPicker(color) { color = it }
            }
        }
    }
}

@Composable
private fun ColorPreviewRow(color: Color, onChange: (Color) -> Unit) {
    val s = LocalSettings.current
    val sys = LocalSystemAccent.current
    Surface(Modifier.fillMaxWidth(), color = NpTheme.raised, shape = Shapes.xl) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            for (dark in listOf(false, true)) {
                Box(Modifier.width(54.dp).aspectRatio(9f / 17.5f).clip(Shapes.md)) {
                    PhonePreview(s.colors(dark, sys, accent = color), s.barStyle)
                }
            }
            Box(Modifier.weight(1f)) { HexField(color, onChange) }
        }
    }
}

/** The six hex digits of [color], which follows typing once six are entered. */
@Composable
private fun HexField(color: Color, onChange: (Color) -> Unit) {
    fun hex(c: Color) = "%06X".format(c.toArgb() and 0xFFFFFF)
    val state = rememberTextFieldState(hex(color))
    val change by rememberUpdatedState(onChange)
    LaunchedEffect(color) {
        if (state.text.toString() != hex(color)) state.setTextAndPlaceCursorAtEnd(hex(color))
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { t ->
            if (t.length == 6) t.toIntOrNull(16)?.let { change(Color(0xFF000000.toInt() or it)) }
        }
    }
    val hexOnly = remember {
        object : InputTransformation {
            override fun TextFieldBuffer.transformInput() {
                val clean = toString().uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                if (clean != toString()) replace(0, length, clean)
            }
        }
    }
    TextField(state, prefix = "#", placeholder = "Hex", inputTransformation = hexOnly, textStyle = NpTheme.type.body.tabular)
}

private enum class PickerMode { Palette, Sliders }

@Composable
private fun ColorPicker(color: Color, onChange: (Color) -> Unit) {
    var mode by remember { mutableStateOf(PickerMode.Palette) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SegmentedControl(listOf(PickerMode.Palette to "Palette", PickerMode.Sliders to "Sliders"), mode, { mode = it })
        when (mode) {
            PickerMode.Palette -> PaletteGrid(color, onChange)
            PickerMode.Sliders -> HsvSliders(color, onChange)
        }
    }
}

private val paletteHues = listOf(250.0, 280.0, 310.0, 345.0, 15.0, 45.0, 75.0, 105.0, 140.0, 180.0, 215.0)
private val paletteTones = listOf(30.0, 40.0, 50.0, 60.0, 70.0, 80.0, 90.0)

/** Columns of hues by rows of tones, with a gray column first. */
private val palette: List<List<Color>> by lazy {
    paletteTones.map { tone -> listOf(hctColor(0.0, 0.0, tone)) + paletteHues.map { hctColor(it, 90.0, tone) } }
}

@Composable
private fun PaletteGrid(color: Color, onChange: (Color) -> Unit) {
    val rows = palette
    val cols = rows.first().size
    val pick by rememberUpdatedState(onChange)
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(cols / rows.size.toFloat())
            .clip(Shapes.md)
            .pickArea { p, size ->
                val c = (p.x / size.width * cols).toInt().coerceIn(0, cols - 1)
                val r = (p.y / size.height * rows.size).toInt().coerceIn(0, rows.size - 1)
                pick(rows[r][c])
            },
    ) {
        val cw = size.width / cols
        val ch = size.height / rows.size
        for (r in rows.indices) for (c in 0 until cols) {
            drawRect(rows[r][c], Offset(c * cw, r * ch), Size(cw + 1, ch + 1))
        }
        for (r in rows.indices) for (c in 0 until cols) {
            if (rows[r][c].toArgb() == color.toArgb()) {
                val inset = 3.dp.toPx()
                drawRoundRect(
                    if (notprism.theme.contentColorFor(color) == Color.White) Color.White else Color.Black,
                    Offset(c * cw + inset, r * ch + inset), Size(cw - inset * 2, ch - inset * 2),
                    CornerRadius(4.dp.toPx()), style = Stroke(2.5.dp.toPx()),
                )
            }
        }
    }
}

/** Hue, saturation and brightness, each on a track painted with what it would give. */
@Composable
private fun HsvSliders(color: Color, onChange: (Color) -> Unit) {
    // Kept apart from the color, so a gray keeps the hue it was dragged to.
    var hsv by remember { mutableStateOf(hsvOf(color)) }
    if (hsvColor(hsv).toArgb() != color.toArgb()) hsv = hsvOf(color)
    fun set(h: FloatArray) { hsv = h; onChange(hsvColor(h)) }
    val c = NpTheme.colors
    Surface(Modifier.fillMaxWidth(), color = NpTheme.raised, shape = Shapes.xl) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            val hues = (0..6).map { hsvColor(floatArrayOf(it * 60f % 360f, 1f, 1f)) }
            GradientTrack("Hue", "${hsv[0].roundToInt()}°", hsv[0] / 360f, hues, hsvColor(floatArrayOf(hsv[0], 1f, 1f))) {
                set(floatArrayOf(it * 360f, hsv[1], hsv[2]))
            }
            GradientTrack("Saturation", "${(hsv[1] * 100).roundToInt()}%", hsv[1], listOf(hsvColor(floatArrayOf(hsv[0], 0f, hsv[2])), hsvColor(floatArrayOf(hsv[0], 1f, hsv[2]))), color) {
                set(floatArrayOf(hsv[0], it, hsv[2]))
            }
            GradientTrack("Brightness", "${(hsv[2] * 100).roundToInt()}%", hsv[2], listOf(Color.Black, hsvColor(floatArrayOf(hsv[0], hsv[1], 1f))), color) {
                set(floatArrayOf(hsv[0], hsv[1], it))
            }
        }
    }
}

@Composable
private fun GradientTrack(label: String, value: String, fraction: Float, colors: List<Color>, thumb: Color, onChange: (Float) -> Unit) {
    val c = NpTheme.colors
    val change by rememberUpdatedState(onChange)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Text(label, Modifier.weight(1f), style = NpTheme.type.subheadline.emphasized, color = c.textSecondary)
            Text(value, style = NpTheme.type.subheadline.tabular, color = c.textSecondary)
        }
        Canvas(
            Modifier.fillMaxWidth().height(28.dp).pickArea { p, size ->
                val r = size.height / 2
                change(((p.x - r) / (size.width - 2 * r)).coerceIn(0f, 1f))
            },
        ) {
            val r = size.height / 2
            val track = 18.dp.toPx()
            val top = (size.height - track) / 2
            drawRoundRect(Brush.horizontalGradient(colors, startX = r, endX = size.width - r), Offset(0f, top), Size(size.width, track), CornerRadius(track / 2))
            drawRoundRect(c.outline.copy(alpha = 0.5f), Offset(0f, top), Size(size.width, track), CornerRadius(track / 2), style = Stroke(1.dp.toPx()))
            drawThumb(Offset(r + (size.width - 2 * r) * fraction, size.height / 2), r, thumb)
        }
    }
}

private fun DrawScope.drawThumb(at: Offset, radius: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.2f), radius, at + Offset(0f, 1.dp.toPx()))
    drawCircle(Color.White, radius, at)
    drawCircle(color, radius - 3.dp.toPx(), at)
}

/** Reports every point pressed or dragged over, and keeps the drag from scrolling anything else. */
private fun Modifier.pickArea(onPick: (Offset, Size) -> Unit): Modifier = pointerInput(Unit) {
    val size = Size(size.width.toFloat(), size.height.toFloat())
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onPick(down.position, size)
        while (true) {
            val e = awaitPointerEvent()
            val ch = e.changes.firstOrNull { it.id == down.id } ?: break
            if (!ch.pressed) break
            ch.consume()
            onPick(ch.position, size)
        }
    }
}

private fun hsvOf(c: Color): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) }
private fun hsvColor(h: FloatArray): Color = Color(android.graphics.Color.HSVToColor(h))
