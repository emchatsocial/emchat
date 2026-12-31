package social.emchat

// Texts, file names and pictures in chats come from other people, and they arrive locked: the server can't check them.
// So this device looks at them itself before it shows or saves anything.

/** The longest message EMChat lets people write is 4000 letters. An emoji counts as two here. */
private const val LONGEST = 8000
private const val MOST_LINES = 400

/** A picture this large needs about 200 MB of memory to be shown. */
private const val MOST_DOTS = 50_000_000L

private const val BREAKS = "\n\r\u000B\u000C\u0085\u2028\u2029"

/** Signs nobody sees. They can turn a name around, so that "gpj.apk" looks like "kpa.jpg". */
private const val UNSEEN = "\u061C\u200B\u200E\u200F\u2028\u2029\u202A\u202B\u202C\u202D\u202E\u2060\u2066\u2067\u2068\u2069\uFEFF"

/** The first [most] characters, never ending in the middle of an emoji. */
fun String.cut(most: Int): String = if (length <= most) this else take(most).let { if (it.isNotEmpty() && it.last().isHighSurrogate()) it.dropLast(1) else it }

/** Puts a sign in place of half letters, which parts of a phone can't handle. */
fun String.whole(): String {
    if (none { it.isSurrogate() }) return this
    val text = this
    return buildString(text.length) {
        var i = 0
        while (i < text.length) {
            val pair = text[i].isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()
            if (pair) append(text[i]).append(text[i + 1]) else append(if (text[i].isSurrogate()) '\uFFFD' else text[i])
            i += if (pair) 2 else 1
        }
    }
}

/** A message without what was only added to freeze somebody's phone. Ordinary messages stay as they are. */
fun readable(text: String): String {
    var end = minOf(text.length, LONGEST)
    var lines = 0
    for (i in 0 until end) if (text[i] in BREAKS && ++lines == MOST_LINES) { end = i; break }
    return if (end == text.length) text.whole() else text.cut(end).whole().trimEnd() + "…"
}

/** A file name that can't leave its folder, hide its ending or take up the whole screen. Empty when nothing is left of it. */
fun cleanName(name: String): String {
    val clean = name.cut(4000).whole().substringAfterLast('/').substringAfterLast('\\')
        .filterNot { it.isISOControl() || it in UNSEEN }.map { if (it in ":*?\"<>|") '_' else it }.joinToString("").trim(' ', '.')
    if (clean.length <= 100) return clean
    val ending = clean.substringAfterLast('.', "")
    return if (ending.length in 1..10) clean.cut(99 - ending.length) + "." + ending else clean.cut(100)
}

/** Whether these bytes really are a photo this device can show without running out of memory. */
fun isPicture(data: ByteArray): Boolean = pictureSize(data)?.let { (w, h) -> w > 0 && h > 0 && w.toLong() * h <= MOST_DOTS } ?: false

/** Width and height as written at the start of a JPEG, PNG, GIF or WebP file, or null for anything else. */
fun pictureSize(data: ByteArray): Pair<Int, Int>? {
    fun at(i: Int) = if (i in data.indices) data[i].toInt() and 255 else 0
    fun big(i: Int, bytes: Int) = (0 until bytes).fold(0) { sum, k -> (sum shl 8) or at(i + k) }
    fun small(i: Int, bytes: Int) = (bytes - 1 downTo 0).fold(0) { sum, k -> (sum shl 8) or at(i + k) }
    fun says(i: Int, word: String) = word.indices.all { at(i + it) == word[it].code }
    if (data.size < 24) return null
    return when {
        at(0) == 0x89 && says(1, "PNG\r\n") && says(12, "IHDR") -> big(16, 4) to big(20, 4)
        says(0, "GIF87a") || says(0, "GIF89a") -> small(6, 2) to small(8, 2)
        says(0, "RIFF") && says(8, "WEBP") -> when {
            says(12, "VP8X") -> small(24, 3) + 1 to small(27, 3) + 1
            says(12, "VP8L") -> small(21, 4).let { (it and 0x3FFF) + 1 to ((it ushr 14) and 0x3FFF) + 1 }
            says(12, "VP8 ") -> (small(26, 2) and 0x3FFF) to (small(28, 2) and 0x3FFF)
            else -> null
        }
        at(0) == 0xFF && at(1) == 0xD8 -> {
            // A JPEG is a chain of parts, and one of them carries the size
            var i = 2
            var found: Pair<Int, Int>? = null
            while (found == null && i + 9 < data.size && at(i) == 0xFF) {
                val kind = at(i + 1)
                when {
                    kind == 0xFF -> i++
                    kind in 0xC0..0xCF && kind != 0xC4 && kind != 0xC8 && kind != 0xCC -> found = big(i + 7, 2) to big(i + 5, 2)
                    kind == 0xD9 || kind == 0xDA -> i = data.size
                    kind == 0x01 || kind in 0xD0..0xD8 -> i += 2
                    else -> i += 2 + big(i + 2, 2).coerceAtLeast(2)
                }
            }
            found
        }
        else -> null
    }
}
