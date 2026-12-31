package social.emchat.ui

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import social.emchat.Answer
import social.emchat.Chat
import social.emchat.ChatInfo
import social.emchat.ChatList
import social.emchat.EmChat
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Person
import social.emchat.Read
import social.emchat.T
import social.emchat.Tab
import social.emchat.Upload
import social.emchat.Vault
import social.emchat.ago
import social.emchat.line
import social.emchat.read

class ChatsState(private val app: EmChat) {
    var list by mutableStateOf<ChatList?>(null)
    var error by mutableStateOf<String?>(null)
    var refreshing by mutableStateOf(false)
    val lines = mutableStateMapOf<Long, Read>()

    suspend fun load() {
        try {
            val new = app.api.get<ChatList>("/chats")
            val all = new.chats + new.requests
            runCatching {
                app.ensureVault()
                app.vault?.takeIf { app.vaultState != Vault.State.OFFLINE }?.prepare(all.mapNotNull { it.last?.body })
            }
            all.forEach { chat -> chat.last?.let { if (it.kind != "system") lines[chat.id] = app.read(chat.id, it.sender, it.body) } }
            list = new
            error = null
        } catch (e: social.emchat.ApiError) {
            error = e.message
        }
    }
}

val Chat.name get() = if (group) title.ifEmpty { T("Group") } else other?.name.orEmpty()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen() {
    val app = LocalApp.current
    val state = keep { ChatsState(app) }
    var words by rememberSaveable { mutableStateOf("") }
    var requests by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Chat?>(null) }
    val here = app.nav.stack.lastOrNull()?.page == Page.ChatsPage && app.active
    LaunchedEffect(here) { if (here && app.vaultState == Vault.State.LOCKED && !app.hasPin) app.checkVault() }
    LaunchedEffect(here, app.vaultState, app.unlocks) { while (here) { state.load(); delay(6000) } }

    val list = state.list
    Column(Modifier.fillMaxSize()) {
        TopBar(T("Chats")) { Tool(Icons.edit, T("New chat")) { app.nav.open(Page.NewChatPage) } }
        PullToRefreshBox(state.refreshing, { state.refreshing = true; app.go { state.load(); state.refreshing = false } }, Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) {
                if (list == null) {
                    if (state.error != null) item { Failed(state.error) { app.go { state.load() } } } else items(7) { BoneRow(54.dp) }
                    return@LazyColumn
                }
                if (list.chats.size > 6 || words.isNotEmpty()) item(key = "find") {
                    Entry(words, { words = it }, T("Search chats"), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), icon = Icons.search, options = KeyboardOptions(KeyboardCapitalization.None, imeAction = ImeAction.Search))
                }
                if (app.vaultState == Vault.State.LOCKED) item(key = "locked") {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().press(scale = .985f) { app.nav.open(Page.EncryptionPage) }.clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(look.raised).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Glyph(Icons.key, null, look.accent, 22)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Txt(if (app.hasPin) T("Unlock your encrypted chats") else T("Set a PIN for your chats"), weight = 640)
                            Txt(if (app.hasPin) T("Enter your PIN to read earlier messages on this phone.") else T("Choose a PIN to use encrypted chats on this phone."), size = 14, color = look.soft)
                        }
                        Glyph(Icons.forward, null, look.faint, 18)
                    }
                }
                if (list.requests.isNotEmpty()) item(key = "requests") {
                    Row(Modifier.fillMaxWidth().tapRow { requests = !requests }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(T("Message requests"), Modifier.weight(1f), size = 16, weight = 600)
                        Txt("${list.requests.size}", weight = 650, color = look.accent)
                        Glyph(if (requests) Icons.down else Icons.forward, null, look.faint, 18, Modifier.padding(start = 10.dp).size(18.dp))
                    }
                }
                if (requests) items(list.requests, key = { "r${it.id}" }) { ChatRow(it, state, {}) }
                val shown = list.chats.filter { words.isBlank() || it.name.contains(words.trim(), true) || it.other?.username?.contains(words.trim(), true) == true }
                if (shown.isEmpty()) item {
                    if (words.isNotBlank()) Nothing(Icons.search, T("No results"), T("No chat found for “{0}”.", words.trim()))
                    else Nothing(Icons.chat, T("No chats yet"), T("Message someone directly or start a group.")) { Quiet(T("New chat"), small = true) { app.nav.open(Page.NewChatPage) } }
                }
                items(shown, key = { it.id }) { ChatRow(it, state, { menu = it }, Modifier.animateItem()) }
            }
        }
    }
    menu?.let { chat ->
        var sure by remember { mutableStateOf(false) }
        if (!sure) Panel({ menu = null }, chat.name) { close ->
            if (chat.other != null) PanelRow(Icons.person, T("View profile")) { close { app.nav.open(Page.ProfilePage(chat.other.username)) } }
            if (chat.group) PanelRow(Icons.people, T("Group details")) { close { app.nav.open(Page.GroupPage(chat.id)) } }
            PanelRow(Icons.trash, T("Delete chat"), danger = true) { sure = true }
        } else Confirm(T("Delete this chat?"), T("It's removed from your list. Other people in the chat keep their copy."), T("Delete"), { menu = null }) { app.go { app.api.post<Answer>("/chats/${chat.id}/delete"); state.load() } }
    }
}

@Composable
private fun ChatRow(chat: Chat, state: ChatsState, onHold: () -> Unit, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val bold = chat.unread > 0
    Row(modifier.fillMaxWidth().tapRow(onHold) { app.nav.open(Page.ChatPage(chat.id, chat.name, chat.photo, chat.other)) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (chat.other != null) Avatar(chat.other, 56.dp) else Face(chat.photo, chat.name, chat.id, 56.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(chat.name, Modifier.weight(1f), size = 16, weight = if (bold) 700 else 580, lines = 1)
                if (chat.at > 0) Txt(ago(chat.at), Modifier.padding(start = 10.dp), size = 13, color = if (bold) look.accent else look.faint, lines = 1)
            }
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                val last = chat.last
                val text = when {
                    last == null -> T("No messages yet")
                    last.kind == "system" -> last.name + " " + last.body
                    last.sender == app.me.id -> T("You: {0}", state.lines[chat.id].line())
                    chat.group -> last.name.substringBefore(' ') + ": " + state.lines[chat.id].line()
                    else -> state.lines[chat.id].line()
                }
                Txt(text, Modifier.weight(1f), size = 15, weight = if (bold) 560 else 400, color = if (bold) look.text else look.soft, lines = 1)
                if (bold) Box(Modifier.padding(start = 10.dp).height(20.dp).clip(CircleShape).background(look.mine).padding(horizontal = 7.dp), Alignment.Center) { Txt("${chat.unread}", size = 12, weight = 680, color = look.onMine, line = 1f) }
            }
        }
    }
}

// ------------------------------------------------------------------ new chat or group

class PickState(private val app: EmChat) {
    val people = mutableStateListOf<Person>()
    val chosen = mutableStateListOf<Person>()
    var loaded by mutableStateOf(false)
    var group by mutableStateOf(false)

    suspend fun find(q: String) {
        val found = app.api.get<Answer>("/recipients", "q" to q.ifEmpty { null }).people
        people.clear(); people.addAll(found)
        loaded = true
    }
}

@Composable
fun NewChatScreen() {
    val app = LocalApp.current
    val state = keep { PickState(app) }
    var words by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(words) { if (words.isNotEmpty()) delay(250); app.go { state.find(words.trim()) } }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
        TopBar(if (state.group) T("New group") else T("New chat"), onBack = { if (state.group) { state.group = false; state.chosen.clear() } else app.nav.back() })
        if (state.group) Entry(name, { name = it }, T("Group name"), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), limit = 80, options = KeyboardOptions(KeyboardCapitalization.Sentences))
        Entry(words, { words = it }, T("Search people"), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), icon = Icons.search, options = KeyboardOptions(KeyboardCapitalization.None, false, imeAction = ImeAction.Search))
        Chosen(state)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) {
            if (!state.group && words.isBlank()) item(key = "group") {
                Row(Modifier.fillMaxWidth().tapRow { state.group = true }.padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(look.raised), Alignment.Center) { Glyph(Icons.people, null, look.text, 22) }
                    Txt(T("New group"), Modifier.padding(start = 14.dp), size = 16, weight = 600)
                }
            }
            choices(state) { person ->
                if (!busy) { busy = true; app.go(onError = { busy = false }) { val id = app.api.post<Answer>("/chats", "username" to person.username).id; app.nav.replace(Page.ChatPage(id, person.name, person.avatar, person)) } }
            }
        }
        if (state.group) Cta(T("Create group"), Modifier.fillMaxWidth().padding(16.dp), busy, state.chosen.isNotEmpty() && name.isNotBlank()) {
            busy = true
            app.go(onError = { busy = false }) {
                val id = app.api.send("/groups", emptyList(), listOf<Pair<String, Any?>>("title" to name.trim()) + state.chosen.map { "members[]" to it.id }, emptyList()).let { social.emchat.json.decodeFromString<Answer>(it).id }
                app.nav.replace(Page.ChatPage(id, name.trim()))
            }
        }
    }
}

@Composable
private fun Chosen(state: PickState) {
    if (state.chosen.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
        state.chosen.forEach { person ->
            Row(Modifier.press { state.chosen.remove(person) }.clip(CircleShape).background(look.raised).padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(person, 26.dp)
                Txt(person.name, Modifier.padding(horizontal = 8.dp), size = 14, weight = 550)
                Glyph(Icons.close, T("Remove"), look.soft, 13)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.choices(state: PickState, without: Set<Long> = emptySet(), onPick: (Person) -> Unit) {
    if (!state.loaded) items(6) { BoneRow() }
    else if (state.people.isEmpty()) item { Nothing(Icons.people, T("Nobody found"), T("Try another name or username.")) }
    items(state.people.filter { it.id !in without }, key = { it.id }) { person ->
        val on = state.chosen.any { it.id == person.id }
        PersonRow(person, onClick = { if (!state.group) onPick(person) else if (on) state.chosen.removeAll { it.id == person.id } else state.chosen.add(person) }) {
            if (state.group) Box(Modifier.size(26.dp).clip(CircleShape).background(if (on) look.mine else look.raised), Alignment.Center) { if (on) Glyph(Icons.check, T("Selected"), look.onMine, 15) }
        }
    }
}

// ------------------------------------------------------------------ group details

@Composable
fun GroupScreen(id: Long) {
    val app = LocalApp.current
    var info by remember { mutableStateOf<ChatInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var what by remember { mutableStateOf("") }
    var member by remember { mutableStateOf<Person?>(null) }
    var name by remember { mutableStateOf("") }
    val load: () -> Unit = { error = null; app.go(quiet = true, onError = { error = it.message }) { info = app.api.get<Answer>("/chats/$id").chat } }
    fun change(path: String, vararg form: Pair<String, Any?>, files: List<Upload> = emptyList()) = app.go { val done = app.api.post<Answer>("/chats/$id$path", *form, files = files); if (done.message.isNotEmpty()) app.say(done.message); load() }
    LaunchedEffect(id) { load() }

    val group = info
    Column(Modifier.fillMaxSize()) {
        TopBar(T("Group details"))
        if (group == null) { if (error != null) Failed(error, retry = load) else BoneRow(); return@Column }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Face(group.photo, group.title.ifEmpty { T("Group") }, id, 96.dp, onClick = if (group.admin) ({ app.go { app.device.pickPhotos(1).firstOrNull()?.let { change("/photo", files = listOf(Upload("photo", it.name, it.mime, it.bytes))) } } }) else null)
                    Txt(group.title.ifEmpty { T("Group") }, Modifier.padding(top = 14.dp), size = 22, weight = 700)
                    Txt(T("{0} members", group.members.size), color = look.soft)
                    if (group.admin) Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(10.dp)) {
                        Quiet(T("Rename"), small = true) { name = group.title; what = "rename" }
                        Quiet(T("Add people"), small = true) { what = "add" }
                    }
                }
            }
            items(group.members, key = { it.id }) { person ->
                PersonRow(person, onClick = { if (group.admin && person.id != app.me.id) member = person else app.nav.open(Page.ProfilePage(person.username)) }) { if (person.admin) Txt(T("Admin"), size = 13, color = look.soft) }
            }
            item { Line(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)); PanelRow(Icons.leave, T("Leave group"), danger = true) { what = "leave" } }
        }
    }
    when (what) {
        "leave" -> Confirm(T("Leave this group?"), T("You won't receive new messages. An admin can add you again."), T("Leave group"), { what = "" }) { app.go { app.api.post<Answer>("/chats/$id/leave"); app.nav.reset(); app.nav.open(Page.ChatsPage) } }
        "rename" -> Panel({ what = "" }, T("Group name")) { close ->
            Column(Modifier.padding(horizontal = 24.dp).windowInsetsPadding(WindowInsets.ime)) {
                Entry(name, { name = it }, T("Group name"), limit = 80)
                Cta(T("Save"), Modifier.fillMaxWidth().padding(top = 14.dp), enabled = name.isNotBlank()) { close { change("/rename", "title" to name.trim()) } }
            }
        }
        "add" -> {
            val state = remember { PickState(app).also { it.group = true } }
            var words by remember { mutableStateOf("") }
            LaunchedEffect(words) { if (words.isNotEmpty()) delay(250); app.go { state.find(words.trim()) } }
            Panel({ what = "" }, T("Add people")) { close ->
                Entry(words, { words = it }, T("Search people"), Modifier.padding(horizontal = 20.dp), icon = Icons.search)
                Chosen(state)
                LazyColumn(Modifier.height(360.dp)) { choices(state, group?.members.orEmpty().map { it.id }.toSet()) {} }
                Cta(T("Add"), Modifier.fillMaxWidth().padding(horizontal = 20.dp), enabled = state.chosen.isNotEmpty()) { close { change("/members", *state.chosen.map { "members[]" to it.id }.toTypedArray()) } }
            }
        }
    }
    member?.let { person ->
        Panel({ member = null }, person.name) { close ->
            PanelRow(Icons.person, T("View profile")) { close { app.nav.open(Page.ProfilePage(person.username)) } }
            PanelRow(Icons.shield, if (person.admin) T("Remove as admin") else T("Make admin")) { close { change("/members/${person.id}/role", "role" to if (person.admin) "member" else "admin") } }
            PanelRow(Icons.block, T("Remove from group"), danger = true) { close { change("/members/${person.id}/remove") } }
        }
    }
}
