package notprism

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import notprism.icons.MingCute
import notprism.theme.NpTheme
import notprism.theme.Shapes

/** How a [TextField] draws its box. */
enum class FieldStyle {
    /** A thin outline around a rounded rectangle. */
    Outlined,

    /** A fill one step above the surface, fully rounded. */
    Filled,

    /** A gray fill, as for search. */
    Sunken,
}

/**
 * A text field, outlined by default. [prefix] and [suffix] are fixed text
 * either side of the input; [error] shows below it in red.
 */
@Composable
fun TextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    leadingIcon: ImageVector? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    secure: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    inputTransformation: InputTransformation? = null,
    textStyle: TextStyle = NpTheme.type.body,
    height: Dp = 52.dp,
    fieldStyle: FieldStyle = FieldStyle.Outlined,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = NpTheme.colors
    val style = textStyle.copy(color = if (enabled) c.text else c.textTertiary)
    val shape = when {
        fieldStyle == FieldStyle.Outlined -> notprism.theme.SmoothShape(16.dp)
        singleLine -> Shapes.pill
        else -> Shapes.lg
    }
    val fill = when (fieldStyle) {
        FieldStyle.Outlined -> Color.Transparent
        FieldStyle.Filled -> NpTheme.raised
        FieldStyle.Sunken -> c.surfaceSunken
    }
    val border = when {
        fieldStyle != FieldStyle.Outlined -> null
        error != null -> c.danger
        !enabled -> c.outline
        else -> c.textTertiary
    }
    // The platform only scrolls the line of text into view; bring the whole
    // field (and its error) clear of the keyboard, with a little room below.
    val keepVisible = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(focused) {
        if (!focused) return@LaunchedEffect
        snapshotFlow { ime.getBottom(density) }.collectLatest {
            delay(60) // once the keyboard settles
            val room = with(density) { 16.dp.toPx() }
            keepVisible.bringIntoView(Rect(0f, -room, fieldSize.width.toFloat(), fieldSize.height + room))
        }
    }
    androidx.compose.foundation.layout.Column(
        modifier
            .bringIntoViewRequester(keepVisible)
            .onSizeChanged { fieldSize = it }
            .onFocusChanged { focused = it.hasFocus },
    ) {
        Surface(
            Modifier.fillMaxWidth().then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier),
            color = fill,
            shape = shape,
        ) {
            Row(
                Modifier.then(if (singleLine) Modifier.height(height) else Modifier).padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (leadingIcon != null) Icon(leadingIcon, size = 20.dp, tint = c.textSecondary)
                if (prefix != null) Text(prefix, style = style, color = c.textSecondary)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    // The placeholder is the field's decoration: as the field's child, it names it for TalkBack.
                    val decorator = TextFieldDecorator { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (state.text.isEmpty() && placeholder != null) Text(placeholder, style = style, color = c.textTertiary, maxLines = 1)
                            field()
                        }
                    }
                    if (secure) {
                        BasicSecureTextField(
                            state,
                            Modifier.fillMaxWidth(),
                            enabled = enabled,
                            textStyle = style,
                            cursorBrush = SolidColor(c.accent),
                            textObfuscationMode = TextObfuscationMode.RevealLastTyped,
                            inputTransformation = inputTransformation,
                            decorator = decorator,
                        )
                    } else {
                        BasicTextField(
                            state,
                            Modifier.fillMaxWidth(),
                            enabled = enabled,
                            textStyle = style,
                            cursorBrush = SolidColor(c.accent),
                            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(3, 8),
                            inputTransformation = inputTransformation,
                            decorator = decorator,
                        )
                    }
                }
                if (suffix != null) Text(suffix, style = style, color = c.textSecondary)
                trailing?.invoke()
            }
        }
        if (error != null) {
            Text(error, Modifier.padding(start = 20.dp, top = 6.dp), style = NpTheme.type.footnote, color = c.danger)
        }
    }
}

/** A search box: a magnifier, the query, and a clear button once there is one. */
@Composable
fun SearchField(
    state: TextFieldState = rememberTextFieldState(),
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    onQueryChange: ((String) -> Unit)? = null,
) {
    val c = NpTheme.colors
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { onQueryChange?.invoke(it) }
    }
    TextField(
        state,
        modifier,
        placeholder = placeholder,
        leadingIcon = MingCute.Regular.Search,
        height = 44.dp,
        fieldStyle = FieldStyle.Sunken,
        trailing = {
            AnimatedVisibility(state.text.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                Icon(
                    MingCute.Filled.CloseCircle,
                    Modifier.pressable({ state.clearText() }, PressStyle.Shrink),
                    size = 20.dp,
                    tint = c.textTertiary,
                    contentDescription = "Clear",
                )
            }
        },
    )
}
