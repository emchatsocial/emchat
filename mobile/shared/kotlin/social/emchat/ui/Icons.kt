package social.emchat.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Line icons on a 24-point grid (shapes based on Lucide, ISC licence). */
object Icons {
    private val made = HashMap<String, ImageVector>()

    private fun icon(shape: String, filled: Boolean = false, width: Float = 1.75f): ImageVector = made.getOrPut("$filled$width$shape") {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(shape).toNodes(),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
    }

    private const val HOME = "M4 10.6 L12 4 L20 10.6 V18.5 A2 2 0 0 1 18 20.5 H6 A2 2 0 0 1 4 18.5 Z"
    private const val CHAT = "M20.5 11.6 A8.4 8.4 0 0 1 8.3 19.1 L3.5 20.5 L4.9 15.7 A8.4 8.4 0 1 1 20.5 11.6 Z"
    private const val PERSON = "M12 12 A4.2 4.2 0 1 0 12 3.6 A4.2 4.2 0 0 0 12 12 Z M4.4 20.4 C5 16.9 8.1 14.9 12 14.9 C15.9 14.9 19 16.9 19.6 20.4 Z"
    private const val HEART = "M20.8 5.7 A5.3 5.3 0 0 0 13.1 5.7 L12 6.9 L10.9 5.7 A5.3 5.3 0 0 0 3.2 13 L12 21 L20.8 13 A5.3 5.3 0 0 0 20.8 5.7 Z"
    private const val BELL = "M6 9 A6 6 0 0 1 18 9 C18 15 20.5 16.5 20.5 16.5 H3.5 C3.5 16.5 6 15 6 9 Z M10.2 20.2 A2.1 2.1 0 0 0 13.8 20.2"

    val home get() = icon(HOME)
    val homeOn get() = icon(HOME, true)
    val search get() = icon("M11 18.5 A7.5 7.5 0 1 0 11 3.5 A7.5 7.5 0 0 0 11 18.5 Z M20.5 20.5 L16.4 16.4")
    val searchOn get() = icon("M11 18.5 A7.5 7.5 0 1 0 11 3.5 A7.5 7.5 0 0 0 11 18.5 Z M20.5 20.5 L16.4 16.4", width = 2.6f)
    val plus get() = icon("M12 5 V19 M5 12 H19", width = 2.1f)
    val chat get() = icon(CHAT)
    val chatOn get() = icon(CHAT, true)
    val person get() = icon(PERSON)
    val personOn get() = icon(PERSON, true)
    val bell get() = icon(BELL)
    val bellOn get() = icon(BELL, true)
    val bellOff get() = icon("M8.6 4.1 A6 6 0 0 1 18 9 C18 11.2 18.3 12.8 18.8 14 M16.5 16.5 H3.5 C3.5 16.5 6 15 6 9 C6 8.3 6.1 7.6 6.3 7 M10.2 20.2 A2.1 2.1 0 0 0 13.8 20.2 M3 3 L21 21")
    val heart get() = icon(HEART)
    val heartOn get() = icon(HEART, true)
    val reply get() = icon("M9 14 L4 9 L9 4 M4 9 H14.5 A5.5 5.5 0 0 1 20 14.5 V20")
    val send get() = icon("M12 19.5 V4.5 M5.5 11 L12 4.5 L18.5 11", width = 2.2f)
    val share get() = icon("M12 15 V3.5 M7.5 7.5 L12 3.5 L16.5 7.5 M4.5 13 V18.5 A2 2 0 0 0 6.5 20.5 H17.5 A2 2 0 0 0 19.5 18.5 V13")
    val more get() = icon("M5 12 H5.01 M12 12 H12.01 M19 12 H19.01", width = 2.6f)
    val back get() = icon("M15 5 L8 12 L15 19", width = 2f)
    val forward get() = icon("M9.5 6 L15.5 12 L9.5 18")
    val down get() = icon("M6 9.5 L12 15.5 L18 9.5")
    val close get() = icon("M6 6 L18 18 M18 6 L6 18", width = 2f)
    val check get() = icon("M5 12.5 L10 17.5 L19.5 7", width = 2.1f)
    val seen get() = icon("M2.5 12.5 L7 17 L16 7.5 M11.5 16.5 L12 17 L21.5 7.5", width = 2f)
    val image get() = icon("M5.5 4 H18.5 A2 2 0 0 1 20.5 6 V18 A2 2 0 0 1 18.5 20 H5.5 A2 2 0 0 1 3.5 18 V6 A2 2 0 0 1 5.5 4 Z M8.6 10.6 A1.5 1.5 0 1 0 8.6 7.6 A1.5 1.5 0 0 0 8.6 10.6 Z M20.5 15.2 L16 10.8 L6.5 20")
    val clip get() = icon("M20 11.2 L11.9 19.3 A5.2 5.2 0 0 1 4.5 11.9 L12.4 4 A3.5 3.5 0 0 1 17.4 9 L9.6 16.8 A1.75 1.75 0 0 1 7.1 14.3 L14.3 7.1")
    val file get() = icon("M13.5 3.5 H6.5 A2 2 0 0 0 4.5 5.5 V18.5 A2 2 0 0 0 6.5 20.5 H17.5 A2 2 0 0 0 19.5 18.5 V9.5 Z M13.5 3.5 V9.5 H19.5")
    val save get() = icon("M12 4 V15 M7.5 10.8 L12 15.2 L16.5 10.8 M4.5 19.5 H19.5")
    val lock get() = icon("M6.5 10.8 H17.5 A2 2 0 0 1 19.5 12.8 V18.5 A2 2 0 0 1 17.5 20.5 H6.5 A2 2 0 0 1 4.5 18.5 V12.8 A2 2 0 0 1 6.5 10.8 Z M8 10.8 V7.5 A4 4 0 0 1 16 7.5 V10.8")
    val unlock get() = icon("M6.5 10.8 H17.5 A2 2 0 0 1 19.5 12.8 V18.5 A2 2 0 0 1 17.5 20.5 H6.5 A2 2 0 0 1 4.5 18.5 V12.8 A2 2 0 0 1 6.5 10.8 Z M8 10.8 V7.5 A4 4 0 0 1 15.7 6")
    val key get() = icon("M8 19.5 A4.5 4.5 0 1 0 8 10.5 A4.5 4.5 0 0 0 8 19.5 Z M11.2 11.8 L20 3.5 M16 7.3 L18.6 9.8")
    val phone get() = icon("M9.1 2.5 H14.9 A2.6 2.6 0 0 1 17.5 5.1 V18.9 A2.6 2.6 0 0 1 14.9 21.5 H9.1 A2.6 2.6 0 0 1 6.5 18.9 V5.1 A2.6 2.6 0 0 1 9.1 2.5 Z M10.8 18.4 H13.2")
    val laptop get() = icon("M6.5 4.5 H17.5 A2 2 0 0 1 19.5 6.5 V13.5 A2 2 0 0 1 17.5 15.5 H6.5 A2 2 0 0 1 4.5 13.5 V6.5 A2 2 0 0 1 6.5 4.5 Z M2.5 19.5 H21.5")
    val globe get() = icon("M12 21 A9 9 0 1 0 12 3 A9 9 0 0 0 12 21 Z M3 12 H21 M12 3 C14.5 5.6 15.8 8.7 15.8 12 C15.8 15.3 14.5 18.4 12 21 C9.5 18.4 8.2 15.3 8.2 12 C8.2 8.7 9.5 5.6 12 3 Z")
    val people get() = icon("M9.2 11.4 A3.7 3.7 0 1 0 9.2 4 A3.7 3.7 0 0 0 9.2 11.4 Z M2.8 19.5 C3.3 16.4 5.9 14.6 9.2 14.6 C12.5 14.6 15.1 16.4 15.6 19.5 M15.6 4.3 A3.7 3.7 0 0 1 15.6 11.1 M18 15.1 C19.8 15.9 20.9 17.4 21.2 19.5")
    val settings get() = icon("M4 7.5 H13 M17.5 7.5 H20 M4 16.5 H6.5 M11 16.5 H20 M15.2 9.8 A2.3 2.3 0 1 0 15.2 5.2 A2.3 2.3 0 0 0 15.2 9.8 Z M8.8 18.8 A2.3 2.3 0 1 0 8.8 14.2 A2.3 2.3 0 0 0 8.8 18.8 Z")
    val edit get() = icon("M4 20 L4.9 15.9 L16 4.8 A1.9 1.9 0 0 1 18.7 4.8 L19.2 5.3 A1.9 1.9 0 0 1 19.2 8 L8.1 19.1 Z M14.2 6.6 L17.4 9.8")
    val trash get() = icon("M4.5 6.5 H19.5 M9 6.5 V5 A1.5 1.5 0 0 1 10.5 3.5 H13.5 A1.5 1.5 0 0 1 15 5 V6.5 M6.5 6.5 L7.3 18.6 A2 2 0 0 0 9.3 20.5 H14.7 A2 2 0 0 0 16.7 18.6 L17.5 6.5")
    val flag get() = icon("M5 21 V4.5 C8 2.8 11 6 14 5 C16 4.4 17.5 4 19 4.5 V13.5 C17.5 13 16 13.4 14 14 C11 15 8 11.8 5 13.5")
    val block get() = icon("M12 21 A9 9 0 1 0 12 3 A9 9 0 0 0 12 21 Z M5.7 5.7 L18.3 18.3")
    val copy get() = icon("M10 8.5 H18.5 A2 2 0 0 1 20.5 10.5 V18.5 A2 2 0 0 1 18.5 20.5 H10 A2 2 0 0 1 8 18.5 V10.5 A2 2 0 0 1 10 8.5 Z M5 15.5 A1.5 1.5 0 0 1 3.5 14 V5.5 A2 2 0 0 1 5.5 3.5 H14 A1.5 1.5 0 0 1 15.5 5")
    val leave get() = icon("M10 4 H6.5 A2 2 0 0 0 4.5 6 V18 A2 2 0 0 0 6.5 20 H10 M15 16 L19.5 12 L15 8 M19.5 12 H9.5")
    val moon get() = icon("M20 14.2 A8.2 8.2 0 1 1 9.8 4 A6.6 6.6 0 0 0 20 14.2 Z")
    val pushpin get() = icon("M12 17 V22 M9 10.76 A2 2 0 0 1 7.89 12.55 L6.11 13.45 A2 2 0 0 0 5 15.24 V16 A1 1 0 0 0 6 17 H18 A1 1 0 0 0 19 16 V15.24 A2 2 0 0 0 17.89 13.45 L16.11 12.55 A2 2 0 0 1 15 10.76 V7 A1 1 0 0 1 16 6 A2 2 0 0 0 16 2 H8 A2 2 0 0 0 8 6 A1 1 0 0 1 9 7 Z")
    val camera get() = icon("M14.5 4.5 H9.5 L7.2 7.3 H4.5 A2 2 0 0 0 2.5 9.3 V17.5 A2 2 0 0 0 4.5 19.5 H19.5 A2 2 0 0 0 21.5 17.5 V9.3 A2 2 0 0 0 19.5 7.3 H16.8 Z M12 16.3 A3.3 3.3 0 1 0 12 9.7 A3.3 3.3 0 0 0 12 16.3 Z")
    val pin get() = icon("M12 21 C15.8 17.4 18.8 14 18.8 10.4 A6.8 6.8 0 0 0 5.2 10.4 C5.2 14 8.2 17.4 12 21 Z M12 12.8 A2.5 2.5 0 1 0 12 7.8 A2.5 2.5 0 0 0 12 12.8 Z")
    val link get() = icon("M10 13.8 A4.2 4.2 0 0 0 16 14.2 L18.9 11.3 A4.2 4.2 0 0 0 12.9 5.3 L11.6 6.6 M14 10.2 A4.2 4.2 0 0 0 8 9.8 L5.1 12.7 A4.2 4.2 0 0 0 11.1 18.7 L12.4 17.4")
    val info get() = icon("M12 21 A9 9 0 1 0 12 3 A9 9 0 0 0 12 21 Z M12 16.5 V11.5 M12 8 H12.01")
    val mail get() = icon("M5.5 5 H18.5 A2 2 0 0 1 20.5 7 V17 A2 2 0 0 1 18.5 19 H5.5 A2 2 0 0 1 3.5 17 V7 A2 2 0 0 1 5.5 5 Z M4 7 L12 12.8 L20 7")
    val shield get() = icon("M12 21 C16.8 19.2 19.5 16 19.5 11 V5.8 L12 3 L4.5 5.8 V11 C4.5 16 7.2 19.2 12 21 Z")
    val addPerson get() = icon("M9.5 11.4 A3.7 3.7 0 1 0 9.5 4 A3.7 3.7 0 0 0 9.5 11.4 Z M3 19.5 C3.5 16.4 6.1 14.6 9.5 14.6 C12.9 14.6 15.5 16.4 16 19.5 M18.5 8 V13 M16 10.5 H21")
}

@Composable
fun Glyph(icon: ImageVector, label: String?, color: Color = look.text, size: Int = 24, modifier: Modifier = Modifier) =
    Icon(icon, label, modifier.size(size.dp), color)
