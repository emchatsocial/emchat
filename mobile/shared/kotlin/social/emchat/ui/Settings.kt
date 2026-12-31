package social.emchat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import social.emchat.Answer
import social.emchat.ApiError
import social.emchat.Feel
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Person
import social.emchat.Picked
import social.emchat.Seal
import social.emchat.SignedIn
import social.emchat.T
import social.emchat.Upload
import social.emchat.Vault
import social.emchat.Words

const val VERSION = "1.0"

@Composable
fun Toggle(on: Boolean) {
    val at by animateDpAsState(if (on) 22.dp else 2.dp, spring(dampingRatio = .7f, stiffness = 700f))
    val back by animateColorAsState(if (on) look.mine else look.pressed)
    Box(Modifier.size(50.dp, 30.dp).clip(CircleShape).background(back)) { Box(Modifier.offset(x = at, y = 2.dp).size(26.dp).clip(CircleShape).background(Color.White)) }
}

@Composable
private fun Sheet(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize()) {
    TopBar(title)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)).padding(horizontal = 16.dp, vertical = 8.dp), content = { content(); Spacer(Modifier.height(24.dp)) })
}

/** Rows that belong together, on one rounded surface. */
@Composable
private fun Block(title: String? = null, note: String? = null, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) Txt(title, Modifier.padding(start = 6.dp, top = 20.dp, bottom = 8.dp), size = 14, weight = 600, color = look.soft)
    Column(Modifier.fillMaxWidth().padding(top = if (title == null) 10.dp else 0.dp).clip(RoundedCornerShape(22.dp)).background(look.card), content = content)
    if (note != null) Txt(note, Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp), size = 13, color = look.faint)
}

@Composable
private fun Item(icon: ImageVector?, name: String, detail: String? = null, value: String? = null, danger: Boolean = false, end: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().tapRow(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Glyph(icon, null, if (danger) look.bad else look.text, 21, Modifier.padding(end = 15.dp).size(21.dp))
        Column(Modifier.weight(1f)) {
            Txt(name, size = 16, weight = 520, color = if (danger) look.bad else look.text)
            if (detail != null) Txt(detail, size = 13, color = look.soft)
        }
        if (value != null) Txt(value, Modifier.padding(start = 10.dp), size = 14, color = look.soft, lines = 1)
        if (end != null) Box(Modifier.padding(start = 12.dp)) { end() } else if (!danger) Glyph(Icons.forward, null, look.faint, 17, Modifier.padding(start = 8.dp).size(17.dp))
    }
}

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    var out by remember { mutableStateOf(false) }
    Sheet(T("Settings")) {
        Row(Modifier.fillMaxWidth().press(scale = .985f) { app.nav.open(Page.EditProfilePage) }.clip(RoundedCornerShape(22.dp)).background(look.card).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(app.me.person, 58.dp)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Txt(app.me.name, size = 18, weight = 660, lines = 1)
                Txt("@${app.me.username}", color = look.soft, lines = 1)
            }
            Glyph(Icons.forward, null, look.faint, 17)
        }
        Block {
            Item(Icons.moon, T("Appearance"), value = when (app.prefs.theme) { "dark" -> T("Dark"); "light" -> T("Light"); else -> T("Device") }) { app.nav.open(Page.LookPage) }
            Item(Icons.globe, T("Language"), value = if (app.prefs.language.isEmpty()) T("Device") else Words.names[app.prefs.language]) { app.nav.open(Page.LookPage) }
        }
        Block {
            Item(Icons.shield, T("Privacy and safety")) { app.nav.open(Page.PrivacyPage) }
            if (app.me.e2e) Item(Icons.lock, T("Encryption"), value = when (app.vaultState) { Vault.State.READY -> T("On"); Vault.State.LOCKED -> T("Locked"); else -> null }) { app.nav.open(Page.EncryptionPage) }
            Item(Icons.phone, T("Devices")) { app.nav.open(Page.DevicesPage) }
            Item(Icons.person, T("Account")) { app.nav.open(Page.AccountPage) }
        }
        Block {
            Item(Icons.mail, T("Contact us")) { app.device.open(app.device.server + "/contact") }
            Item(Icons.file, T("Terms")) { app.device.open(app.device.server + "/terms") }
            Item(Icons.file, T("Privacy policy")) { app.device.open(app.device.server + "/privacy") }
        }
        Block { Item(Icons.leave, T("Sign out"), danger = true) { out = true } }
        Txt(T("EMChat {0} · Built in North Macedonia", VERSION), Modifier.fillMaxWidth().padding(top = 26.dp), size = 13, color = look.faint, align = androidx.compose.ui.text.style.TextAlign.Center)
    }
    if (out) Confirm(T("Sign out?"), T("Your encryption key stays on this phone, so your chats open again when you sign back in."), T("Sign out"), { out = false }) { app.signOut() }
}

@Composable
fun LookScreen() {
    val app = LocalApp.current
    val prefs = app.prefs
    Sheet(T("Appearance and language")) {
        Block(T("Theme")) {
            listOf("system" to T("Same as device"), "dark" to T("Dark"), "light" to T("Light")).forEach { (value, name) -> Choice(name, prefs.theme == value) { app.change(prefs.copy(theme = value)) } }
        }
        Block(T("Text size")) {
            listOf(.9f to T("Small"), 1f to T("Standard"), 1.12f to T("Large"), 1.25f to T("Extra large")).forEach { (value, name) -> Choice(name, prefs.textScale == value) { app.change(prefs.copy(textScale = value)) } }
        }
        Block(T("Language")) {
            Choice(T("Same as device"), prefs.language.isEmpty()) { app.change(prefs.copy(language = "")) }
            Words.names.forEach { (code, name) -> Choice(name, prefs.language == code) { app.change(prefs.copy(language = code)) } }
        }
    }
}

@Composable
private fun Choice(name: String, on: Boolean, onClick: () -> Unit) = Item(null, name, end = { if (on) Glyph(Icons.check, T("Selected"), look.accent, 20) else Spacer(Modifier.size(20.dp)) }, onClick = onClick)

// ------------------------------------------------------------------ profile

@Composable
fun EditProfileScreen() {
    val app = LocalApp.current
    val me = app.me
    var name by remember { mutableStateOf(me.name) }
    var username by remember { mutableStateOf(me.username) }
    var bio by remember { mutableStateOf(me.bio) }
    var location by remember { mutableStateOf(me.location) }
    var website by remember { mutableStateOf(me.website) }
    var photo by remember { mutableStateOf<Picked?>(null) }
    var busy by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf(false) }
    val pick: () -> Unit = { app.go { app.device.pickPhotos(1).firstOrNull()?.let { photo = it } } }

    Sheet(T("Edit profile")) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(104.dp).press { if (me.avatar.isNotEmpty() || photo != null) choose = true else pick() }) {
                if (photo != null) Picture(photo!!.bytes, T("Photo"), Modifier.fillMaxSize().clip(CircleShape)) else Avatar(me.person, 104.dp)
                Box(Modifier.align(Alignment.BottomEnd).size(34.dp).clip(CircleShape).background(look.page).padding(3.dp).clip(CircleShape).background(look.action), Alignment.Center) { Glyph(Icons.edit, T("Change photo"), look.onAction, 15) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Entry(name, { name = it }, T("Your name"), label = T("Name"), limit = 60, options = KeyboardOptions(KeyboardCapitalization.Words))
            Entry(username, { new -> username = new.filter { it.isLetterOrDigit() && it.code < 128 || it == '_' }.take(30) }, "username", label = T("Username"), options = KeyboardOptions(KeyboardCapitalization.None, false))
            Entry(bio, { bio = it }, T("A few words about you"), label = T("Bio"), single = false, limit = 280, options = KeyboardOptions(KeyboardCapitalization.Sentences))
            Entry(location, { location = it }, T("City or country"), label = T("Location"), limit = 80, options = KeyboardOptions(KeyboardCapitalization.Words))
            Entry(website, { website = it }, "example.com", label = T("Website"), limit = 190, options = KeyboardOptions(KeyboardCapitalization.None, false, KeyboardType.Uri))
        }
        val changed = photo != null || name != me.name || username != me.username || bio != me.bio || location != me.location || website != me.website
        Cta(T("Save"), Modifier.fillMaxWidth().padding(top = 22.dp), busy, changed && username.length >= 3) {
            busy = true
            app.go(onError = { busy = false }) {
                app.api.post<Answer>("/profile", "display_name" to name.trim(), "username" to username, "bio" to bio.trim(), "location" to location.trim(), "website" to website.trim(), files = listOfNotNull(photo?.let { Upload("avatar", it.name, it.mime, it.bytes) }))
                app.refreshMe()
                app.say(T("Profile saved"))
                app.nav.back()
            }
        }
    }
    if (choose) Panel({ choose = false }) { close ->
        PanelRow(Icons.image, T("Choose a photo")) { close(pick) }
        PanelRow(Icons.trash, T("Remove photo"), danger = true) { close { if (photo != null) photo = null else app.go { app.api.post<Answer>("/profile/remove-photo"); app.refreshMe() } } }
    }
}

// ------------------------------------------------------------------ privacy

@Composable
fun PrivacyScreen() {
    val app = LocalApp.current
    var state by remember { mutableStateOf<Answer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val load: () -> Unit = { error = null; app.go(quiet = true, onError = { error = it.message }) { state = app.api.get("/privacy") } }
    LaunchedEffect(Unit) { load() }
    fun save(new: Answer) {
        val old = state
        state = new
        app.device.feel(Feel.TAP)
        app.go(onError = { state = old }) { app.api.post<Answer>("/privacy", "is_private" to if (new.is_private) 1 else 0, "discoverable" to if (new.discoverable) 1 else 0); app.refreshMe() }
    }
    Sheet(T("Privacy and safety")) {
        val s = state
        if (s == null) { if (error != null) Failed(error, retry = load) else repeat(3) { BoneRow() }; return@Sheet }
        Block {
            Item(Icons.lock, T("Private account"), T("You approve who can follow you. Only followers see your posts."), end = { Toggle(s.is_private) }) { save(s.copy(is_private = !s.is_private)) }
            Item(Icons.search, T("Show me in search"), T("People can find you by name or username."), end = { Toggle(s.discoverable) }) { save(s.copy(discoverable = !s.discoverable)) }
        }
        @Composable
        fun People(title: String, people: List<Person>, none: String, action: String, what: String) = Block(title) {
            if (people.isEmpty()) Txt(none, Modifier.padding(16.dp), color = look.soft)
            people.forEach { person ->
                PersonRow(person, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 9.dp), onClick = { app.nav.open(Page.ProfilePage(person.username)) }) {
                    Quiet(action, small = true) { app.go { app.api.post<Answer>("/users/${person.username}/$what"); load() } }
                }
            }
        }
        People(T("Blocked accounts"), s.blocked, T("You haven't blocked anyone."), T("Unblock"), "unblock")
        People(T("Muted accounts"), s.muted, T("You haven't muted anyone."), T("Unmute"), "unmute")
    }
}

// ------------------------------------------------------------------ devices

/** Every browser and phone that is signed in to this account, and a way to sign them out. */
@Composable
fun DevicesScreen() {
    val app = LocalApp.current
    var list by remember { mutableStateOf<List<SignedIn>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var all by remember { mutableStateOf(false) }
    val load: () -> Unit = { error = null; app.go(quiet = true, onError = { error = it.message }) { list = app.api.get<Answer>("/devices").devices } }
    LaunchedEffect(app.active) { if (app.active) load() }

    Sheet(T("Devices")) {
        Txt(T("These browsers and phones are signed in to your account. Sign out any that you no longer use or don't recognise."), Modifier.padding(horizontal = 6.dp, vertical = 4.dp), size = 15, color = look.soft)
        val devices = list
        if (devices == null) { if (error != null) Failed(error, retry = load) else repeat(3) { BoneRow(34.dp) }; return@Sheet }
        Block(T("This device")) { devices.filter { it.here }.forEach { DeviceRow(it) } }
        val others = devices.filter { !it.here }
        Block(T("Other devices")) {
            if (others.isEmpty()) Txt(T("No other devices are listed."), Modifier.padding(16.dp), color = look.soft)
            others.forEach { one ->
                DeviceRow(one) {
                    Quiet(T("Sign out"), small = true) {
                        app.device.feel(Feel.TAP)
                        app.go(onError = { load() }) {
                            app.api.post<Answer>("/devices/${one.id}/logout")
                            list = list?.filter { it.id != one.id }
                            app.say(T("That device is signed out."))
                        }
                    }
                }
            }
        }
        // Also when nothing is listed: a browser that hasn't been used since this list exists is not on it yet
        Block { Item(Icons.leave, T("Sign out all other devices"), danger = true) { all = true } }
        Block(T("Lost a phone?"), T("Sign it out here. If your email is open on that phone, change your email password too, because that's where sign-in links and codes arrive.")) {}
    }
    if (all) Confirm(T("Sign out all other devices?"), T("This phone stays signed in."), T("Sign out"), { all = false }) {
        app.go(onError = { load() }) { app.api.post<Answer>("/devices/logout-others"); load(); app.say(T("All other devices are signed out.")) }
    }
}

@Composable
private fun DeviceRow(device: SignedIn, end: (@Composable () -> Unit)? = null) = Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Glyph(if (device.phone) Icons.phone else Icons.laptop, null, look.text, 22, Modifier.padding(end = 15.dp).size(22.dp))
    Column(Modifier.weight(1f)) {
        Txt(device.name, size = 16, weight = 520)
        Txt(device.last, Modifier.padding(top = 2.dp), size = 13, color = look.soft)
        if (device.login.isNotEmpty()) Txt(device.login, size = 13, color = look.soft)
    }
    if (end != null) Box(Modifier.padding(start = 12.dp)) { end() }
}

// ------------------------------------------------------------------ encryption

@Composable
fun EncryptionScreen() {
    val app = LocalApp.current
    val vault = app.vault
    var pin by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sure by remember { mutableStateOf("") }
    val backup = app.hasPin
    // While no PIN is known, a PIN set in the browser in the meantime is noticed by itself
    LaunchedEffect(app.active) { while (app.active) { app.checkVault(); if (app.hasPin || app.vaultState != Vault.State.LOCKED) break; delay(5000) } }
    LaunchedEffect(app.hasPin) { if (app.hasPin && error == T("There is no PIN for your account yet.")) error = null }

    fun run(done: String, block: suspend (Vault) -> Unit) {
        val v = app.vault ?: return
        if (busy) return
        busy = true; error = null
        app.go(quiet = true, onError = { error = (it as? ApiError)?.message ?: T("Something went wrong. Please try again."); busy = false }) {
            block(v)
            app.vaultChanged()
            pin = ""; again = ""; busy = false
            app.device.feel(Feel.SUCCESS)
            app.say(done)
        }
    }

    @Composable
    fun PinField(value: String, onChange: (String) -> Unit, label: String) = Entry(
        value, onChange, T("At least 6 characters"), label = label, error = error != null, show = if (show) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
        options = KeyboardOptions(KeyboardCapitalization.None, false, KeyboardType.Password),
    ) { Txt(if (show) T("Hide") else T("Show"), Modifier.press { show = !show }.padding(8.dp), size = 14, weight = 600, color = look.accent) }

    Sheet(T("Encryption")) {
        when (app.vaultState) {
            Vault.State.LOCKED -> {
                Column(Modifier.clip(RoundedCornerShape(22.dp)).background(look.card).padding(20.dp)) {
                    Glyph(Icons.key, null, look.accent, 28)
                    if (backup) {
                        Txt(T("Unlock your encrypted chats"), Modifier.padding(top = 14.dp), size = 20, weight = 680)
                        Txt(T("Enter the PIN you set on the website or on your other device. Your earlier messages then open on this phone too."), Modifier.padding(top = 6.dp, bottom = 18.dp), color = look.soft)
                        PinField(pin, { pin = it; error = null }, T("Your PIN"))
                        if (error != null) Txt(error!!, Modifier.padding(start = 4.dp, top = 8.dp), size = 14, color = look.bad)
                        Cta(T("Unlock"), Modifier.fillMaxWidth().padding(top = 14.dp), busy, pin.length >= 6) { run(T("Your chats are unlocked")) { app.unlock(pin) } }
                    } else { // no PIN anywhere yet: choose it right here
                        Txt(T("Set a PIN for your chats"), Modifier.padding(top = 14.dp), size = 20, weight = 680)
                        Txt(T("Your chats are end-to-end encrypted, and this phone doesn't have your key. Choose a PIN to keep chatting here. The same PIN then opens your chats on your other devices."), Modifier.padding(top = 6.dp, bottom = 18.dp), color = look.soft)
                        PinField(pin, { pin = it; error = null }, T("New PIN"))
                        Box(Modifier.height(14.dp))
                        PinField(again, { again = it; error = null }, T("Repeat PIN"))
                        if (error != null) Txt(error!!, Modifier.padding(start = 4.dp, top = 8.dp), size = 14, color = look.bad)
                        Cta(T("Set a PIN"), Modifier.fillMaxWidth().padding(top = 18.dp), busy, pin.length >= 6 && again.isNotEmpty()) {
                            if (pin != again) error = T("The two PINs don't match.") else run(T("Backup saved")) { app.firstPin(pin) }
                        }
                        Txt(T("I already have a PIN"), Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).press { app.go { app.checkVault(); if (!app.hasPin) error = T("There is no PIN for your account yet.") } }.padding(horizontal = 14.dp, vertical = 9.dp), weight = 600, color = look.accent)
                    }
                }
                if (backup) Block(note = T("Use this only if you no longer have the PIN or the other device.")) { Item(Icons.lock, T("Start with a new key"), T("Earlier encrypted messages stay unreadable here."), danger = true) { sure = "fresh" } }
                else Txt(T("Earlier messages can't be opened here. If you can still read them on another device, set the PIN there first under Settings → Encryption, then enter it here."), Modifier.padding(horizontal = 20.dp, vertical = 14.dp), size = 14, color = look.soft)
            }
            Vault.State.READY -> {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(look.card).padding(20.dp)) {
                    Glyph(Icons.lock, null, look.good, 28)
                    Txt(T("Your chats are end-to-end encrypted"), Modifier.padding(top = 14.dp), size = 20, weight = 680)
                    Txt(T("Messages, photos and files are locked on this phone before they're sent. EMChat can't read them."), Modifier.padding(top = 6.dp), color = look.soft)
                    Txt(T("Your security code"), Modifier.padding(top = 20.dp), size = 13, weight = 600, color = look.soft)
                    Txt(remember(vault?.publicKey) { vault?.publicKey?.takeIf { it.isNotEmpty() }?.let(Seal::fingerprint).orEmpty() }, Modifier.padding(top = 4.dp), size = 17, weight = 600)
                }
                Block(if (backup) T("Change backup PIN") else T("Set a backup PIN"), T("The PIN locks a copy of your key so you can read your chats on a new phone or in a browser. We can't reset it for you.")) {
                    Column(Modifier.padding(16.dp), Arrangement.spacedBy(14.dp)) {
                        PinField(pin, { pin = it; error = null }, T("New PIN"))
                        PinField(again, { again = it; error = null }, T("Repeat PIN"))
                        if (error != null) Txt(error!!, size = 14, color = look.bad)
                        Cta(if (backup) T("Change PIN") else T("Save backup"), Modifier.fillMaxWidth(), busy, pin.length >= 6 && again.isNotEmpty()) {
                            if (pin != again) error = T("The two PINs don't match.") else run(T("Backup saved")) { it.backUp(pin, replace = backup) }
                        }
                    }
                }
                if (backup && !app.me.pin_required) Block { Item(Icons.trash, T("Delete backup"), danger = true) { sure = "delete" } }
            }
            else -> Failed(T("No connection. Check your internet and try again.")) { app.go { app.ensureVault() } }
        }
    }
    if (sure == "fresh") Confirm(T("Start with a new key?"), T("You won't be able to read earlier encrypted messages on this phone, and your other devices will ask for a PIN."), T("Start with a new key"), { sure = "" }) { run(T("New key created")) { it.startFresh() } }
    if (sure == "delete") Confirm(T("Delete the backup?"), T("If you lose this phone, your encrypted messages can't be recovered."), T("Delete backup"), { sure = "" }) { run(T("Backup deleted")) { it.removeBackups() } }
}

// ------------------------------------------------------------------ account

@Composable
fun AccountScreen() {
    val app = LocalApp.current
    var delete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    Sheet(T("Account")) {
        Block(T("Email address"), T("Sign-in codes are sent here.")) { Txt(app.me.email, Modifier.padding(16.dp), size = 16, weight = 520) }
        Block(T("Your data")) {
            Item(Icons.save, T("Download your data"), T("Posts, likes, follows and messages in one file."), end = { if (busy) Spin() }) {
                if (!busy) { busy = true; app.go(onError = { busy = false }) { val text = app.api.send("/account/export", emptyList(), emptyList(), emptyList()); if (app.device.keep("emchat-${app.me.username}.json", "application/json", text.encodeToByteArray())) app.say(app.device.savedFile); busy = false } }
            }
        }
        Block { Item(Icons.trash, T("Delete account"), danger = true) { delete = true } }
    }
    if (delete) DeleteAccount { delete = false }
}

/** Asks for the username before deleting everything. */
@Composable
fun DeleteAccount(onClose: () -> Unit) {
    val app = LocalApp.current
    var typed by remember { mutableStateOf("") }
    Panel(onClose, T("Delete your account?")) { close ->
        Column(Modifier.padding(horizontal = 24.dp).windowInsetsPadding(WindowInsets.ime)) {
            Txt(T("Your profile, posts, photos and messages are permanently deleted. This can't be undone."), Modifier.padding(bottom = 16.dp), color = look.soft)
            Entry(typed, { typed = it }, app.me.username, label = T("Type your username to confirm"), options = KeyboardOptions(KeyboardCapitalization.None, false))
            Cta(T("Delete account"), Modifier.fillMaxWidth().padding(top = 16.dp), enabled = typed == app.me.username, danger = true) {
                val confirm = typed
                close { app.go { app.api.post<Answer>("/account/delete", "confirm" to confirm); app.forget() } }
            }
        }
    }
}
