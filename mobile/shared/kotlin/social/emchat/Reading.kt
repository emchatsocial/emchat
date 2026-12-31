package social.emchat

/** A message as this device can show it. */
sealed interface Read {
    data class Clear(val text: String, val files: List<SealedFile> = emptyList(), val sealed: Boolean = false) : Read
    data class Closed(val why: Unreadable) : Read
}

/** Unlocks what needs unlocking. Throws only when there is no connection. */
suspend fun EmChat.read(chat: Long, sender: Long, body: String): Read {
    val vault = vault
    if (!body.startsWith("e2e1:") && !body.startsWith("e2e2:")) return Read.Clear(readable(body))
    if (vault == null || vaultState == Vault.State.OFFLINE) return Read.Closed(Unreadable.LOCKED)
    val name = "$chat:$sender:$body"
    opened[name]?.let { return Read.Clear(it.t, it.a, true) }
    return try {
        val payload = vault.open(chat, sender, body).let { it.copy(t = readable(it.t)) }
        if (opened.size > 800) opened.clear()
        opened[name] = payload
        Read.Clear(payload.t, payload.a, true)
    } catch (e: SealException) {
        Read.Closed(e.why)
    }
}

fun Unreadable.say() = when (this) {
    Unreadable.LOCKED -> T("Locked on this device")
    Unreadable.LOST -> T("Sent before this device could read it")
    Unreadable.NOT_FOR_YOU -> T("Sent before you joined")
    Unreadable.DAMAGED -> T("This message can't be opened")
}

/** One line that stands for a message in lists and quotes. */
fun Read?.line(): String = when (this) {
    null -> "…"
    is Read.Closed -> why.say()
    is Read.Clear -> text.cut(300).ifEmpty { if (files.isNotEmpty() && files.all { it.m.startsWith("image/") }) T("Photo") else T("Attachment") }
}
