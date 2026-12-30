package social.emchat

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSRecursiveLock
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

/** Time and dates on the iPhone. All times are in seconds. */
object Clock {
    private val writers = HashMap<String, NSDateFormatter>()
    private val guard = Guard()

    fun now(): Long = NSDate().timeIntervalSince1970.toLong()

    private fun date(at: Long) = NSDate.dateWithTimeIntervalSince1970(at.toDouble())

    /** Days since 1970 where the member is, so two times on the same day give the same number. */
    fun day(at: Long): Long = (at + NSTimeZone.localTimeZone.secondsFromGMTForDate(date(at))).floorDiv(86_400L)
    fun year(at: Long): Int = NSCalendar(NSCalendarIdentifierGregorian).component(NSCalendarUnitYear, date(at)).toInt()

    /** [pattern] as in "d MMM yyyy". */
    fun write(at: Long, pattern: String, language: String): String = writer(language, pattern).stringFromDate(date(at))

    /** The way the member's phone is set: with 24 hours, or with AM and PM. */
    fun time(at: Long, language: String): String = writer(language, null).stringFromDate(date(at))

    private fun writer(language: String, pattern: String?) = guard.use {
        writers.getOrPut("$language $pattern") {
            NSDateFormatter().apply {
                locale = NSLocale(language)
                if (pattern != null) dateFormat = pattern else { dateStyle = NSDateFormatterNoStyle; timeStyle = NSDateFormatterShortStyle }
            }
        }
    }
}

/** Lets one thread at a time in. */
class Guard {
    private val lock = NSRecursiveLock()

    fun <R> use(block: () -> R): R {
        lock.lock()
        try { return block() } finally { lock.unlock() }
    }
}