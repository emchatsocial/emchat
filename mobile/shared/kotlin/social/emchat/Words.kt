package social.emchat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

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

private val zone: ZoneId get() = ZoneId.systemDefault()
private val locale: Locale get() = Locale.forLanguageTag(Words.language)
private fun day(at: Long): LocalDate = Instant.ofEpochSecond(at).atZone(zone).toLocalDate()

/** "now", "5m", "3h", "2d", then the date. */
fun ago(at: Long): String {
    val s = System.currentTimeMillis() / 1000 - at
    return when {
        s < 45 -> T("now")
        s < 3600 -> T("{0}m", maxOf(1, s / 60))
        s < 86400 -> T("{0}h", s / 3600)
        s < 604800 -> T("{0}d", s / 86400)
        else -> shortDate(at)
    }
}

fun shortDate(at: Long): String {
    val d = day(at)
    val pattern = if (d.year == LocalDate.now().year) (if (Words.language == "en") "MMM d" else "d MMM") else (if (Words.language == "en") "MMM d, yyyy" else "d MMM yyyy")
    return d.format(DateTimeFormatter.ofPattern(pattern, locale))
}

fun monthYear(at: Long): String = day(at).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))

fun clock(at: Long): String = Instant.ofEpochSecond(at).atZone(zone).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))

/** The divider between days in a chat. */
fun dayName(at: Long): String {
    val d = day(at)
    val today = LocalDate.now()
    return when (d) {
        today -> T("Today")
        today.minusDays(1) -> T("Yesterday")
        else -> if (d.isAfter(today.minusDays(7))) d.format(DateTimeFormatter.ofPattern("EEEE", locale)).replaceFirstChar { it.titlecase(locale) } else shortDate(at)
    }
}

fun sameDay(a: Long, b: Long) = day(a) == day(b)

fun short(n: Int): String = when {
    n < 1000 -> n.toString()
    n < 10_000 -> "%.1fK".format(Locale.ROOT, n / 1000.0).replace(".0K", "K")
    n < 1_000_000 -> "${n / 1000}K"
    else -> "%.1fM".format(Locale.ROOT, n / 1_000_000.0).replace(".0M", "M")
}

fun fileSize(n: Long): String = when {
    n < 1024 -> "$n B"
    n < 1_048_576 -> "${n / 1024} KB"
    else -> "%.1f MB".format(Locale.ROOT, n / 1_048_576.0)
}
