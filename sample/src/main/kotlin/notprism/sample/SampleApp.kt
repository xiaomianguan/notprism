package notprism.sample

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import notprism.NpApp
import notprism.theme.ColorStyle
import notprism.theme.Glass
import notprism.theme.NpColors
import notprism.theme.NpTypography
import java.io.File
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = Settings(getSharedPreferences("settings", Context.MODE_PRIVATE))
        setContent { SampleApp(settings) }
    }
}

enum class Appearance { Auto, Light, Dark }
enum class BarStyle { Floating, Docked }
enum class TabMotion { Slide, Fade }

/** The accents offered before any are added. */
val presetAccents = listOf(
    0xFF0A84FF, 0xFF5E5CE6, 0xFFBF5AF2, 0xFFFF375F, 0xFFFF453A, 0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF64D2FF, 0xFF8E8E93,
).map { it.toInt() }

const val DEFAULT_ACCENT = 0xFF0A84FF.toInt()
const val MIN_TEXT_SCALE = 0.8f
const val MAX_TEXT_SCALE = 1.4f

/** Every option of the sample, saved as it changes; reading one in composition tracks it. */
@Stable
class Settings(private val prefs: SharedPreferences) {
    var appearance by enumPref("appearance", Appearance.Auto)
    var pureBlack by boolPref("pureBlack", false)

    /** Null follows the system's accent. */
    var accent by pref<Int?>("accent", DEFAULT_ACCENT, { it.toIntOrNull() }, { it?.toString() ?: "" })
    var accents by pref("accents", presetAccents, { s -> s.split(',').mapNotNull { it.toIntOrNull() } }, { it.joinToString(",") })
    var colorStyle by enumPref("colorStyle", ColorStyle.Vivid)
    var barStyle by enumPref("barStyle", BarStyle.Floating)
    var tabMotion by enumPref("tabMotion", TabMotion.Slide)
    var glass by enumPref("glass", Glass.Off)

    /** A system font family by name; null is the platform default. */
    var fontFamily by pref<String?>("fontFamily", null, { it.ifEmpty { null } }, { it ?: "" })
    var customTextScale by boolPref("customTextScale", false)
    var textScale by pref("textScale", 1f, { it.toFloatOrNull() }, { it.toString() })

    val colorsAreDefault: Boolean
        get() = accent == DEFAULT_ACCENT && accents == presetAccents && colorStyle == ColorStyle.Vivid

    fun resetColors() {
        accents = presetAccents
        accent = DEFAULT_ACCENT
        colorStyle = ColorStyle.Vivid
    }

    private inline fun <reified E : Enum<E>> enumPref(key: String, default: E) =
        pref(key, default, { s -> enumValues<E>().firstOrNull { it.name == s } }, { it.name })

    private fun boolPref(key: String, default: Boolean) = pref(key, default, { it.toBooleanStrictOrNull() }, { it.toString() })

    private fun <T> pref(key: String, default: T, parse: (String) -> T?, format: (T) -> String): ReadWriteProperty<Any?, T> {
        val state = mutableStateOf(prefs.getString(key, null)?.let(parse) ?: default)
        return object : ReadWriteProperty<Any?, T> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): T = state.value
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
                state.value = value
                prefs.edit().putString(key, format(value)).apply()
            }
        }
    }
}

val LocalSettings = compositionLocalOf<Settings> { error("No settings") }

/** The accent the system's wallpaper colors give (Android 12+), else the default. */
fun systemAccent(context: Context): Color =
    if (Build.VERSION.SDK_INT >= 31) Color(context.getColor(android.R.color.system_accent1_500)) else Color(DEFAULT_ACCENT)

/** The colors [settings] call for, in [dark] or light, seeded with [accent] when given. */
fun Settings.colors(dark: Boolean, system: Color, accent: Color? = null, pureBlack: Boolean = this.pureBlack): NpColors =
    NpColors.fromSeed(accent ?: this.accent?.let { Color(it) } ?: system, dark, colorStyle, pureBlack)

/** A system font family by its name in /system/etc/fonts.xml. */
fun fontFamilyOf(name: String?): FontFamily? = name?.let { FontFamily(Typeface.create(it, Typeface.NORMAL)) }

/** The named font families the system offers. */
fun systemFontFamilies(): List<String> = runCatching {
    Regex("""<family\s[^>]*?\bname="([^"]+)"""").findAll(File("/system/etc/fonts.xml").readText())
        .map { it.groupValues[1] }.distinct().sorted().toList()
}.getOrDefault(emptyList())

@Composable
fun SampleApp(settings: Settings) {
    val context = LocalContext.current
    val system = remember { systemAccent(context) }
    val dark = when (settings.appearance) {
        Appearance.Auto -> isSystemInDarkTheme()
        Appearance.Light -> false
        Appearance.Dark -> true
    }
    val font = remember(settings.fontFamily) { fontFamilyOf(settings.fontFamily) }
    val type = remember(font) { NpTypography(font) }
    CompositionLocalProvider(LocalSettings provides settings, LocalSystemAccent provides system) {
        NpApp(
            colors = settings.colors(dark, system),
            typography = type,
            glass = settings.glass,
            textScale = if (settings.customTextScale) settings.textScale else null,
        ) { MainScreen() }
    }
}

val LocalSystemAccent = compositionLocalOf { Color(DEFAULT_ACCENT) }

internal fun Color.argb() = toArgb()
