package social.emchat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** Kept on this device only. */
@Serializable
data class Prefs(val theme: String = "system", val textScale: Float = 1f, val language: String = "")

/** Everything that is shared between screens: who is signed in, what is loaded, what is open. */
class EmChat(val device: Device) {
    /** PIN: signed up, but the last step is still open. */
    enum class Stage { STARTING, SIGNED_OUT, PIN, IN }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val api = Api(device.server, { Words.language }, ::putOut)
    val nav = Nav()

    var stage by mutableStateOf(Stage.STARTING)
        private set
    var me by mutableStateOf(Profile())
        private set
    var vault by mutableStateOf<Vault?>(null)
        private set
    var vaultState by mutableStateOf(Vault.State.OFFLINE)
        private set

    /** The server has a copy of this member's keys that their PIN opens. */
    var hasPin by mutableStateOf(false)
        private set

    /** Goes up when more messages can be read than before. */
    var unlocks by mutableStateOf(0)
        private set
    var pulse by mutableStateOf(Pulse())
    var note by mutableStateOf<String?>(null)
        private set
    var prefs by mutableStateOf(device.load("prefs")?.let { runCatching { json.decodeFromString<Prefs>(it.decodeToString()) }.getOrNull() } ?: Prefs())
        private set

    /** One copy of every post, so a like shows everywhere at once. */
    val posts = mutableStateMapOf<Long, Post>()

    /** The newest post made on this device, so the feed can put it on top. */
    val fresh = mutableStateListOf<Long>()

    /** Decrypted text by message, so nothing is opened twice. Kept in memory only. */
    val opened = HashMap<String, Payload>()
    val blobs = Blobs()

    /** False while the app is in the background: nothing is fetched and nothing counts as read. */
    var active by mutableStateOf(true)

    init {
        Words.language = prefs.language.ifEmpty { Words.match(device.language) }
    }

    fun change(new: Prefs) {
        prefs = new
        Words.language = new.language.ifEmpty { Words.match(device.language) }
        device.save("prefs", json.encodeToString(new).encodeToByteArray())
    }

    fun start() {
        api.token = device.load("token")?.decodeToString().orEmpty()
        if (api.token.isEmpty()) stage = Stage.SIGNED_OUT else {
            device.load("me")?.let { saved -> runCatching { me = json.decodeFromString<Profile>(saved.decodeToString()); stage = inside() } }
            go(quiet = stage != Stage.STARTING) { enter() }
        }
    }

    suspend fun signedIn(token: String) {
        device.save("token", token.encodeToByteArray())
        api.token = token
        enter()
    }

    private suspend fun enter() {
        refreshMe()
        stage = inside()
        startVault()
    }

    private fun inside() = if (me.needs_pin) Stage.PIN else Stage.IN

    /** The last step of signing up: locks a backup of this member's keys with [pin], then lets them in. */
    suspend fun choosePin(pin: String) {
        refreshMe()
        if (me.needs_pin) { // otherwise it was already done in a browser
            ensureVault()
            val keys = vault?.takeIf { it.state == Vault.State.READY || it.state == Vault.State.LOCKED } ?: throw ApiError(T("No connection. Check your internet and try again."), 0)
            if (keys.state == Vault.State.LOCKED) keys.startFresh() // a key from another device that was never backed up
            keys.backUp(pin, replace = false)
            vaultChanged()
            refreshMe()
        }
        stage = inside()
    }

    private suspend fun startVault() {
        if (!me.e2e) return
        val new = vault ?: Vault(api, device, me.id).also { vault = it }
        runCatching { new.start() }
        vaultChanged()
    }

    /** Tries again when the first try had no connection. */
    suspend fun ensureVault() {
        if (vaultState == Vault.State.OFFLINE || vaultState == Vault.State.NONE) startVault()
    }

    /** Asks the server again: the PIN may have been set in a browser while this app was open. */
    suspend fun checkVault() {
        if (vault == null) ensureVault() else runCatching { vault!!.start() }
        vaultChanged()
    }

    /** Opens this member's chats with the PIN they set on the website or on another device. */
    suspend fun unlock(pin: String) {
        val keys = vault ?: throw ApiError(T("No connection. Check your internet and try again."), 0)
        keys.start()
        vaultChanged()
        if (keys.state == Vault.State.READY) return
        if (!keys.hasBackup) throw ApiError(T("There is no PIN for your account yet."), 0)
        keys.restore(pin)
        vaultChanged()
        unlocks++
        // a newer key was made in a browser after the PIN was set, so the PIN doesn't cover it
        if (keys.state != Vault.State.READY) throw ApiError(T("The PIN is right, but it only opens older messages. On the device where you read your newest messages, go to Settings, Encryption, and change the PIN. Then enter the new one here."), 0)
    }

    /** The first PIN of a member who never had one, on a phone without their key: makes a new key and locks a backup of it. */
    suspend fun firstPin(pin: String) {
        val keys = vault ?: throw ApiError(T("No connection. Check your internet and try again."), 0)
        keys.start()
        vaultChanged()
        if (keys.hasBackup) return unlock(pin) // set in a browser in the meantime
        if (keys.state == Vault.State.LOCKED) keys.startFresh() // not a second time when only saving the PIN had failed
        keys.backUp(pin, replace = false)
        vaultChanged()
        unlocks++
    }

    fun vaultChanged() {
        vaultState = vault?.state ?: Vault.State.OFFLINE
        hasPin = vault?.hasBackup == true
    }

    suspend fun refreshMe() {
        me = api.get<Answer>("/me").user!!
        device.save("me", json.encodeToString(me).encodeToByteArray())
    }

    fun signOut() {
        val old = api.token
        scope.launch {
            runCatching { api.token = old; api.post<Answer>("/auth/logout") }
            forget()
        }
    }

    /** The server no longer knows this device: it was signed out from another one, or not used for a long time. */
    private fun putOut() {
        if (api.token.isEmpty()) return
        forget()
        say(T("You've been signed out on this device. Please sign in again."))
    }

    /** Encryption keys stay on the device, so older messages open again after signing back in. */
    fun forget() {
        scope.launch {
            api.token = ""
            listOf("token", "me").forEach { device.save(it, null) }
            vault = null
            vaultChanged()
            posts.clear(); fresh.clear(); opened.clear(); blobs.clear()
            pulse = Pulse(); seen(); announced = 0
            nav.reset()
            me = Profile()
            stage = Stage.SIGNED_OUT
        }
    }

    // ---------------------------------------------------------------- helpers

    fun put(list: List<Post>): List<Long> {
        list.forEach { posts[it.id] = it }
        return list.map { it.id }
    }

    /** Runs something in the background and shows a short message when it fails. */
    fun go(quiet: Boolean = false, onError: (Exception) -> Unit = {}, block: suspend () -> Unit): Job = scope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!quiet) say(e)
            onError(e)
        }
    }

    fun say(text: String) {
        note = text
        scope.launch {
            delay(3200)
            if (note === text) note = null
        }
    }

    fun say(e: Exception) = say(if (e is ApiError) e.message!! else T("Something went wrong. Please try again."))

    fun like(id: Long) {
        val post = posts[id] ?: return
        device.feel(if (post.liked) Feel.TAP else Feel.LIKE)
        posts[id] = post.copy(liked = !post.liked, likes = (post.likes + if (post.liked) -1 else 1).coerceAtLeast(0))
        go(onError = { posts[id] = post }) {
            val answer = api.post<Answer>("/posts/$id/like")
            posts[id]?.let { posts[id] = it.copy(liked = answer.liked, likes = answer.count) }
        }
    }

    /** Keeps a post at the top of this member's profile. Only one can be there, so any other gives up its place. */
    fun pin(id: Long, on: Boolean) = go {
        api.post<Answer>("/posts/$id/" + if (on) "pin" else "unpin")
        posts.values.filter { it.user.id == me.id && it.pinned == true && it.id != id }.forEach { posts[it.id] = it.copy(pinned = false) }
        posts[id]?.let { posts[id] = it.copy(pinned = on) }
        say(if (on) T("Pinned to your profile") else T("Unpinned from your profile"))
    }

    /** What is new under the bell. Messages are left out, they have their own number on Chats. */
    var news by mutableStateOf<List<Alert>>(emptyList())

    /** The bubble over the bell has already told about everything up to this time. */
    var announced = 0L
    private var counted = 0

    /** Checks for news while the app is open. */
    suspend fun watch() {
        while (true) {
            if (stage == Stage.IN && active) runCatching { look() }
            delay(12_000)
        }
    }

    suspend fun look() {
        val now: Pulse = api.get("/pulse")
        if (now.notifications == 0) news = emptyList()
        else if (now.notifications != counted) news = api.get<AlertPage>("/notifications").items.filter { it.unread && it.type != "message" }
        counted = now.notifications
        pulse = now
    }

    /** The notifications were opened: nothing under the bell is new any more. */
    fun seen() {
        pulse = pulse.copy(notifications = 0)
        news = emptyList()
        counted = 0
    }
}

val LocalApp = staticCompositionLocalOf<EmChat> { error("no app") }

// -------------------------------------------------------------------- moving between screens

sealed interface Page {
    data class PostPage(val id: Long, val reply: Boolean = false) : Page
    data class ProfilePage(val username: String) : Page
    data class PeoplePage(val title: String, val path: String) : Page
    data class RequestsPage(val alerts: social.emchat.ui.AlertState) : Page
    data class ChatPage(val id: Long, val title: String = "", val photo: String = "", val person: Person? = null) : Page
    data object ChatsPage : Page
    data object NewChatPage : Page
    data class GroupPage(val id: Long) : Page
    data object SettingsPage : Page
    data object EditProfilePage : Page
    data object PrivacyPage : Page
    data object LookPage : Page
    data object EncryptionPage : Page
    data object DevicesPage : Page
    data object AccountPage : Page

    /** Comes up from the bottom instead of from the side. */
    data class ComposePage(val replyTo: Post? = null, val edit: Post? = null) : Page

    /** Fades in over the page. */
    class ViewerPage(val images: List<Any>, val start: Int = 0, val names: List<String> = emptyList()) : Page
}

enum class Tab { HOME, SEARCH, ALERTS, ME }

/** [bag]: what this screen has loaded; it goes away together with the screen. */
class Entry(val page: Page, val bag: HashMap<String, Any> = HashMap())

class Nav {
    var tab by mutableStateOf(Tab.HOME)
    val stack = mutableStateListOf<Entry>()

    /** The list of chats is kept, so it is there at once when it is opened again. */
    private val chats = HashMap<String, Any>()

    /** Set while a screen is on its way out, so its closing movement can finish. */
    var leaving by mutableStateOf<Entry?>(null)

    /** Counts taps on the tab that is already open: the list goes back to the top. */
    var again by mutableStateOf(0)

    fun open(page: Page) {
        leaving = null
        if (stack.lastOrNull()?.page == page) return
        stack.add(if (page == Page.ChatsPage) Entry(page, chats) else Entry(page))
    }

    fun back(): Boolean {
        val top = stack.lastOrNull() ?: return false
        if (leaving === top) return true
        leaving = top
        return true
    }

    fun left(entry: Entry) {
        stack.remove(entry)
        if (leaving === entry) leaving = null
    }

    fun replace(page: Page) {
        val old = stack.lastOrNull()
        stack.add(Entry(page))
        if (old != null) stack.remove(old)
    }

    fun select(new: Tab) {
        if (tab == new) again++ else tab = new
    }

    fun reset() {
        stack.clear()
        chats.clear()
        leaving = null
        tab = Tab.HOME
    }
}
