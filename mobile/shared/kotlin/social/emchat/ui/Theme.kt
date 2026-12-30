package social.emchat.ui

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** The app's own colours. Each name says what it is for, not what it looks like. */
@Immutable
class Look(
    val dark: Boolean,
    val page: Color,
    val card: Color,
    val raised: Color,
    val pressed: Color,
    /** The floating bar at the bottom. */
    val bar: Color,
    /** The sky behind the top of Home; it fades into [page]. */
    val top: Color,
    val line: Color,
    val text: Color,
    val soft: Color,
    val faint: Color,
    val accent: Color,
    val action: Color,
    val onAction: Color,
    val mine: Color,
    val onMine: Color,
    val like: Color,
    val good: Color,
    val bad: Color,
)

val Night = Look(
    dark = true,
    page = Color(0xFF080C1A), card = Color(0xFF10172E), raised = Color(0xFF19223F), pressed = Color(0xFF253056), bar = Color(0xFF141C37), top = Color(0xFF0B143D),
    line = Color(0x1CA0B9FF), text = Color(0xFFF2F5FC), soft = Color(0xFF9CA9C9), faint = Color(0xFF7583A6),
    accent = Color(0xFF8DB0FF), action = Color(0xFFF2F4F9), onAction = Color(0xFF080C1A),
    mine = Color(0xFF3558C8), onMine = Color(0xFFFFFFFF),
    like = Color(0xFFFF5D7A), good = Color(0xFF5FD3A5), bad = Color(0xFFFF7272),
)

val Day = Look(
    dark = false,
    page = Color(0xFFEDF1F7), card = Color(0xFFFFFFFF), raised = Color(0xFFDFE5EF), pressed = Color(0xFFCFD8E6), bar = Color(0xFFFFFFFF), top = Color(0xFFCFE1F1),
    line = Color(0x14000A20), text = Color(0xFF0B0E16), soft = Color(0xFF525B70), faint = Color(0xFF717B91),
    accent = Color(0xFF2F5BD8), action = Color(0xFF0B0E16), onAction = Color(0xFFFFFFFF),
    mine = Color(0xFF2F5BD8), onMine = Color(0xFFFFFFFF),
    like = Color(0xFFE8345A), good = Color(0xFF16875C), bad = Color(0xFFD03636),
)

val LocalLook = staticCompositionLocalOf { Night }
val LocalFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

val look: Look @Composable get() = LocalLook.current

@Composable
fun EmTheme(dark: Boolean, font: FontFamily, textScale: Float, content: @Composable () -> Unit) {
    val colors = if (dark) Night else Day
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val density = LocalDensity.current
    MaterialTheme(
        colorScheme = scheme.copy(
            primary = colors.accent, background = colors.page, surface = colors.page, onSurface = colors.text, onBackground = colors.text,
            surfaceContainerHigh = colors.raised, surfaceContainer = colors.raised, surfaceContainerLow = colors.card,
        ),
    ) {
        CompositionLocalProvider(
            LocalLook provides colors,
            LocalFont provides font,
            LocalDensity provides Density(density.density, density.fontScale * textScale),
            LocalTextSelectionColors provides TextSelectionColors(colors.accent, colors.accent.copy(alpha = .3f)),
            content = content,
        )
    }
}

@Composable
fun type(size: Int = 15, weight: Int = 400, color: Color = look.text, line: Float = 1.38f, spacing: TextUnit = 0.sp) = TextStyle(
    fontFamily = LocalFont.current,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    lineHeight = (size * line).sp,
    letterSpacing = if (spacing != 0.sp) spacing else if (size >= 22) (-.02 * size).sp else 0.sp,
    color = color,
)

@Composable
fun Txt(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 15,
    weight: Int = 400,
    color: Color = look.text,
    lines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    line: Float = 1.38f,
) = Txt(AnnotatedString(text), modifier, size, weight, color, lines, align, line)

@Composable
fun Txt(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    size: Int = 15,
    weight: Int = 400,
    color: Color = look.text,
    lines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    line: Float = 1.38f,
) = Text(text, modifier, style = type(size, weight, color, line), maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = align)
