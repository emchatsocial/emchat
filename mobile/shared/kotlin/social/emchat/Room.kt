package social.emchat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A message on its way out. */
class Outgoing(val text: String, val files: List<Picked>, val reply: Message?) {
    val key = ++count
    var failed by mutableStateOf(false)

    private companion object { var count = 0L }
}

/** One open chat: its messages, what is still being sent, and whether it is encrypted. */
class Room(private val app: EmChat, val id: Long) {
    var info by mutableStateOf<ChatInfo?>(null)
    val items = mutableStateListOf<Message>()
    val read = mutableStateMapOf<Long, Read>()
    val waiting = mutableStateListOf<Outgoing>()
    var seen by mutableStateOf(0L)
    var more by mutableStateOf(false)
    var loaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    /** null until known; then who has no key yet. Empty means messages are end-to-end encrypted. */
    var withoutKey by mutableStateOf<List<String>?>(null)

    private var now = 0L
    private var loadingOlder = false
    private val syncing = Mutex()
    private val sending = Mutex()

    val sealed get() = app.me.e2e && withoutKey?.isEmpty() == true

    suspend fun load() {
        error = null
        try {
            info = app.api.get<Answer>("/chats/$id").chat
            app.ensureVault()
            sync()
            checkKeys()
        } catch (e: ApiError) {
            if (!loaded) error = e.message
        }
    }

    private suspend fun checkKeys() {
        val vault = app.vault ?: return
        if (app.me.e2e && app.vaultState != Vault.State.OFFLINE) withoutKey = vault.recipients(id).second
    }

    /** New messages, edits and deletions since the last look. */
    suspend fun sync() = syncing.withLock {
        val last = items.lastOrNull()?.id ?: 0
        val page = app.api.get<MessagePage>("/chats/$id/messages", "after" to if (last > 0) last else null, "rev" to if (last > 0) now else null)
        open(page.items + page.revised)
        val known = items.map { it.id }.toSet()
        items.addAll(page.items.filter { it.id !in known })
        page.revised.forEach { new -> items.indexOfFirst { it.id == new.id }.let { if (it >= 0) items[it] = new } }
        now = page.now - 3 // looks back a little, so an edit made in the same second is never missed
        seen = page.seen
        if (last == 0L) more = page.more
        loaded = true
        page.items.any { it.sender.id != app.me.id }
    }

    suspend fun older() {
        val first = items.firstOrNull()?.id ?: return
        if (loadingOlder || !more) return
        loadingOlder = true
        try {
            val page = app.api.get<MessagePage>("/chats/$id/messages", "before" to first)
            open(page.items)
            val known = items.map { it.id }.toSet()
            items.addAll(0, page.items.filter { it.id !in known })
            more = page.more
        } finally {
            loadingOlder = false
        }
    }

    private suspend fun open(messages: List<Message>) {
        val quotes = messages.mapNotNull { it.reply }
        app.vault?.takeIf { app.vaultState != Vault.State.OFFLINE }?.prepare(messages.map { it.body } + quotes.map { it.body })
        messages.forEach { if (!it.deleted) read[it.id] = app.read(id, it.sender.id, it.body) }
        quotes.forEach { if (!it.deleted) read[it.id] = app.read(id, it.sender, it.body) }
    }

    /** After the keys changed, for example when a backup was restored. */
    suspend fun reopen() {
        open(items.toList())
        checkKeys()
    }

    // ---------------------------------------------------------------- sending

    fun send(text: String, files: List<Picked>, reply: Message?) {
        val out = Outgoing(text.trim(), files, reply)
        waiting.add(out)
        push(out)
    }

    fun push(out: Outgoing) {
        out.failed = false
        app.go(onError = { out.failed = true }) {
            sending.withLock {
                val keys = keys()
                if (keys == null) {
                    app.api.post<Answer>("/chats/$id/messages", "body" to out.text, "reply_to" to out.reply?.id, files = out.files.map { Upload("files[]", it.name, it.mime, it.bytes) })
                } else {
                    val vault = app.vault!!
                    val locked = withContext(Dispatchers.Default) { out.files.map { vault.lockFile(it.name, it.mime, it.bytes, it.w, it.h) } }
                    val body = vault.lock(id, Payload(2, out.text, locked.map { it.first }), keys)
                    app.api.post<Answer>("/chats/$id/messages", "body" to body, "reply_to" to out.reply?.id, files = locked.map { Upload("files[]", "encrypted.bin", "application/octet-stream", it.second) })
                }
                app.device.feel(Feel.TAP)
                sync()
                waiting.remove(out)
            }
        }
    }

    /** The keys to encrypt with, or null when this chat can't be encrypted. Never drops encryption without saying so first. */
    private suspend fun keys(): List<PublicKeyInfo>? {
        if (!app.me.e2e) return null
        app.ensureVault()
        val vault = app.vault
        if (vault == null || app.vaultState != Vault.State.READY) throw ApiError(T("Unlock your encrypted chats first."), 0)
        val before = withoutKey
        val (keys, missing) = vault.recipients(id)
        withoutKey = missing
        if (keys == null && before != null && before.isEmpty()) throw ApiError(T("This chat is no longer end-to-end encrypted. Send again if that's all right."), 0)
        return keys
    }

    suspend fun edit(message: Message, text: String) {
        val old = read[message.id] as? Read.Clear ?: return
        val keys = if (old.sealed) keys() else null
        if (old.sealed && keys == null) throw ApiError(T("This message can't be edited right now."), 0)
        val body = if (keys != null) app.vault!!.lock(id, Payload(2, text.trim(), old.files), keys) else text.trim()
        app.api.post<Answer>("/chats/$id/messages/${message.id}/edit", "body" to body)
        sync()
    }

    suspend fun delete(message: Message, everyone: Boolean) {
        app.api.post<Answer>("/chats/$id/messages/${message.id}/delete", "scope" to if (everyone) "all" else "me")
        if (everyone) sync() else items.removeAll { it.id == message.id }
    }

    /** The bytes of a photo or file, unlocked when it was sent encrypted. */
    suspend fun fetch(file: Attachment, lock: SealedFile?): ByteArray {
        app.blobs[file.url]?.let { return it }
        val raw = app.api.download(file.url)
        val clear = if (lock == null) raw else withContext(Dispatchers.Default) {
            runCatching { app.vault!!.openFile(lock, raw) }.getOrElse { throw ApiError(T("This file couldn't be loaded."), 0) }
        }
        app.blobs.keep(file.url, clear)
        return clear
    }
}

/** Unlocked photos kept in memory only, up to about 60 MB. What was looked at longest ago goes first. */
class Blobs {
    private val map = LinkedHashMap<String, ByteArray>()
    private var size = 0L
    private val guard = Guard()

    operator fun get(name: String): ByteArray? = guard.use { map.remove(name)?.also { map[name] = it } }

    fun keep(name: String, data: ByteArray) = guard.use {
        if (data.size > 20_000_000 || name in map) return@use
        map[name] = data
        size += data.size
        while (size > 60_000_000) size -= map.remove(map.keys.first())!!.size
    }

    fun clear() = guard.use { map.clear(); size = 0 }
}
