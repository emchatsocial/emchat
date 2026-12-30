package social.emchat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToLong

/** The app's own text in the member's language. Posts and messages are never touched. */
object Words {
    val names = linkedMapOf("en" to "English", "de" to "Deutsch", "it" to "Italiano", "mk" to "Македонски", "sq" to "Shqip")

    var language by mutableStateOf("en")

    fun match(device: String): String = device.lowercase().substringBefore('-').substringBefore('_').takeIf { it in names } ?: "en"

    /** "Post|title" is the word "Post" used as a title, where other languages need a different word than on the button. */
    fun find(text: String): String = (if (language == "en") null else Translations.all[text]?.getOrNull(Translations.order.indexOf(language))) ?: text.substringBefore('|')
}

fun T(text: String, vararg values: Any): String {
    var out = Words.find(text)
    values.forEachIndexed { i, v -> out = out.replace("{$i}", v.toString()) }
    return out
}

/** "now", "5m", "3h", "2d", then the date. */
fun ago(at: Long): String {
    val s = Clock.now() - at
    return when {
        s < 45 -> T("now")
        s < 3600 -> T("{0}m", maxOf(1, s / 60))
        s < 86400 -> T("{0}h", s / 3600)
        s < 604800 -> T("{0}d", s / 86400)
        else -> shortDate(at)
    }
}

fun shortDate(at: Long): String {
    val english = Words.language == "en"
    val pattern = if (Clock.year(at) == Clock.year(Clock.now())) (if (english) "MMM d" else "d MMM") else (if (english) "MMM d, yyyy" else "d MMM yyyy")
    return Clock.write(at, pattern, Words.language)
}

fun monthYear(at: Long): String = Clock.write(at, "LLLL yyyy", Words.language)

fun clock(at: Long): String = Clock.time(at, Words.language)

/** The divider between days in a chat. */
fun dayName(at: Long): String {
    val day = Clock.day(at)
    val today = Clock.day(Clock.now())
    return when {
        day == today -> T("Today")
        day == today - 1 -> T("Yesterday")
        day > today - 7 -> Clock.write(at, "EEEE", Words.language).replaceFirstChar { it.titlecase() }
        else -> shortDate(at)
    }
}

fun sameDay(a: Long, b: Long) = Clock.day(a) == Clock.day(b)

fun short(n: Int): String = when {
    n < 1000 -> n.toString()
    n < 10_000 -> tenths(n / 1000.0).removeSuffix(".0") + "K"
    n < 1_000_000 -> "${n / 1000}K"
    else -> tenths(n / 1_000_000.0).removeSuffix(".0") + "M"
}

fun fileSize(n: Long): String = when {
    n < 1024 -> "$n B"
    n < 1_048_576 -> "${n / 1024} KB"
    else -> tenths(n / 1_048_576.0) + " MB"
}

/** With one digit after the point. */
private fun tenths(n: Double) = (n * 10).roundToLong().let { "${it / 10}.${it % 10}" }
