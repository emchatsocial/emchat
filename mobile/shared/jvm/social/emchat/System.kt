package social.emchat

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Time and dates on Android and on computers. The iPhone has its own version with the same name. All times are in seconds. */
object Clock {
    fun now(): Long = System.currentTimeMillis() / 1000

    private fun date(at: Long): LocalDate = Instant.ofEpochSecond(at).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Days since 1970 where the member is, so two times on the same day give the same number. */
    fun day(at: Long): Long = date(at).toEpochDay()
    fun year(at: Long): Int = date(at).year

    /** [pattern] as in "d MMM yyyy". */
    fun write(at: Long, pattern: String, language: String): String = date(at).format(DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag(language)))

    fun time(at: Long, language: String): String =
        Instant.ofEpochSecond(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.forLanguageTag(language)))
}

/** Lets one thread at a time in. */
class Guard {
    fun <R> use(block: () -> R): R = synchronized(this, block)
}