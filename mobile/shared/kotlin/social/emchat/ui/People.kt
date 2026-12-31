package social.emchat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import social.emchat.Clock
import social.emchat.Alert
import social.emchat.AlertPage
import social.emchat.Answer
import social.emchat.EmChat
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Person
import social.emchat.Profile
import social.emchat.T
import social.emchat.Tab
import social.emchat.ago
import social.emchat.monthYear
import social.emchat.sameDay
import social.emchat.short

// ------------------------------------------------------------------ profile

class ProfileState(private val app: EmChat, private val username: String) {
    var user by mutableStateOf<Profile?>(null)
    var error by mutableStateOf<String?>(null)
    var refreshing by mutableStateOf(false)
    var tab by mutableStateOf(0)
    private val lists = HashMap<Int, PostList>()

    fun posts(tab: Int) = lists.getOrPut(tab) {
        PostList(app, "/users/$username/posts", "tab" to listOf("posts", "replies", "media")[tab]).also { it.refresh() }
    }

    fun load(byHand: Boolean = false) {
        error = null
        refreshing = byHand
        app.go(quiet = true, onError = { error = it.message; refreshing = false }) {
            user = app.api.get<Answer>("/users/$username").user
            if (byHand) lists.values.forEach { it.refresh() }
            refreshing = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(username: String, tab: Boolean) {
    val app = LocalApp.current
    val state = keep("profile $username") { ProfileState(app, username).also { it.load() } }
    val user = if (username.equals(app.me.username, true)) app.me.copy(followers = state.user?.followers ?: app.me.followers, following = state.user?.following ?: app.me.following, posts = state.user?.posts ?: app.me.posts) else state.user
    val scroll = rememberLazyListState()
    var menu by remember { mutableStateOf(false) }
    if (tab) {
        LaunchedEffect(app.nav.again) { if (app.nav.again > 0 && app.nav.tab == Tab.ME) scroll.animateScrollToItem(0) }
        LaunchedEffect(app.nav.tab, app.nav.stack.isEmpty()) { if (app.nav.tab == Tab.ME && state.user != null) state.load() }
    }
    Column(Modifier.fillMaxSize()) {
        if (tab) BigTitle(T("Profile")) { Tool(Icons.settings, T("Settings")) { app.nav.open(Page.SettingsPage) } }
        else TopBar("@$username") { if (user != null && !user.self) Tool(Icons.more, T("More")) { menu = true } }
        PullToRefreshBox(state.refreshing, { state.load(true) }, Modifier.weight(1f)) {
            val list = if (user != null && user.lists && !user.blocked) state.posts(state.tab) else null
            if (list != null) LoadMore(scroll, list)
            LazyColumn(Modifier.fillMaxSize(), scroll, if (tab) barRoom() else PaddingValues(bottom = 40.dp)) {
                when {
                    user == null && state.error != null -> item { Failed(state.error) { state.load() } }
                    user == null -> item { BoneRow(84.dp) }
                    else -> {
                        item(key = "head") { Head(user, state) }
                        if (list == null) item {
                            if (user.blocked) Nothing(Icons.block, T("You blocked @{0}", user.username), T("They can't see your posts or message you."))
                            else if (user.blocks_you) Nothing(Icons.block, T("Not available"), T("You can't view this account."))
                            else Nothing(Icons.lock, T("This account is private"), T("Follow @{0} to see their posts.", user.username))
                        } else {
                            item(key = "tabs") { Column { Tabs(listOf(T("Posts"), T("Replies"), T("Photos")), state.tab) { state.tab = it }; if (state.tab != 2) Spacer(Modifier.height(10.dp)) } }
                            if (state.tab == 2 && list.loaded && list.ids.isNotEmpty()) photos(app, list)
                            else posts(app, list, profile = state.tab == 0) {
                                Nothing(
                                    if (state.tab == 2) Icons.image else Icons.edit,
                                    when (state.tab) { 1 -> T("No replies yet"); 2 -> T("No photos yet"); else -> T("No posts yet") },
                                    if (user.self) T("What you share appears here.") else T("Check back later."),
                                ) { if (user.self && state.tab != 1) Quiet(T("New post"), small = true) { app.nav.open(Page.ComposePage()) } }
                            }
                        }
                    }
                }
            }
        }
    }
    if (menu && user != null) PersonMenu(user, { menu = false }) { state.load(true) }
}

private fun androidx.compose.foundation.lazy.LazyListScope.photos(app: EmChat, list: PostList) {
    val all = list.ids.mapNotNull { app.posts[it] }.flatMap { p -> p.media.map { p.id to it } }
    itemsIndexed(all.chunked(3)) { _, row ->
        Row(Modifier.padding(start = 3.dp, end = 3.dp, top = 3.dp), Arrangement.spacedBy(3.dp)) {
            row.forEach { (post, media) ->
                Picture(media.url, media.alt.ifEmpty { T("Photo") }, Modifier.weight(1f).aspectRatio(.82f).press(scale = .97f) { app.nav.open(Page.PostPage(post)) }.clip(RoundedCornerShape(8.dp)).background(look.raised))
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (list.next != null) item { Box(Modifier.fillMaxWidth().height(80.dp), Alignment.Center) { Spin() } }
}

@Composable
private fun Head(user: Profile, state: ProfileState) {
    val app = LocalApp.current
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(user.person, 88.dp, onClick = if (user.avatar.isNotEmpty()) ({ app.nav.open(Page.ViewerPage(listOf(user.avatar))) }) else null)
            Row(Modifier.weight(1f).padding(start = 12.dp), Arrangement.SpaceEvenly) {
                Count(user.posts, T("Posts"))
                Count(user.followers, T("Followers"), if (user.lists) ({ app.nav.open(Page.PeoplePage(T("Followers"), "/users/${user.username}/followers")) }) else null)
                Count(user.following, T("Following|list"), if (user.lists) ({ app.nav.open(Page.PeoplePage(T("Following|list"),"/users/${user.username}/following")) }) else null)
            }
        }
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(user.name, Modifier.weight(1f, false), size = 21, weight = 700, lines = 1)
            if (user.private) Glyph(Icons.lock, T("Private account"), look.soft, 16, Modifier.padding(start = 8.dp).size(16.dp))
        }
        Row(Modifier.padding(top = 1.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("@${user.username}", color = look.soft)
            if (user.follows_you) Txt(T("Follows you"), Modifier.padding(start = 8.dp).clip(RoundedCornerShape(6.dp)).background(look.raised).padding(horizontal = 7.dp, vertical = 2.dp), size = 12, weight = 550, color = look.soft)
        }
        if (user.bio.isNotEmpty()) Txt(rich(user.bio), Modifier.padding(top = 10.dp))
        if (user.location.isNotEmpty() || user.website.isNotEmpty() || user.joined > 0) Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(5.dp)) {
            if (user.location.isNotEmpty()) Fact(Icons.pin, user.location)
            if (user.website.isNotEmpty()) Fact(Icons.link, user.website.replace(Regex("^https?://(www\\.)?"), "").trimEnd('/'), look.accent) { app.device.open(user.website) }
            if (user.joined > 0) Fact(Icons.moon, T("Joined {0}", monthYear(user.joined)))
        }
        Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(10.dp)) {
            if (user.self) {
                Wide(T("Edit profile"), Modifier.weight(1f)) { app.nav.open(Page.EditProfilePage) }
                Wide(T("Share profile"), Modifier.weight(1f)) { app.device.share("${app.device.server}/@${user.username}") }
            } else if (user.blocked) {
                Wide(T("Unblock"), Modifier.weight(1f)) { app.act("unblock", user.person, T("Unblocked @{0}", user.username)) { state.load(true) } }
            } else if (!user.blocks_you) {
                FollowButton(user.person.copy(follow = user.follow), { new -> state.user = state.user?.copy(follow = new, followers = (state.user!!.followers + (if (new == "accepted") 1 else 0) - (if (user.follow == "accepted") 1 else 0)).coerceAtLeast(0)); if (new == "accepted" && !user.lists) state.load() }, Modifier.weight(1f), small = false)
                Wide(T("Message"), Modifier.weight(1f)) { app.go { val id = app.api.post<Answer>("/chats", "username" to user.username).id; app.nav.open(Page.ChatPage(id, user.name, user.avatar, user.person)) } }
            }
        }
    }
}

@Composable
private fun Wide(text: String, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.press(onClick = onClick).clip(RoundedCornerShape(16.dp)).background(look.raised).height(46.dp), Alignment.Center) { Txt(text, weight = 620, lines = 1) }

@Composable
private fun Count(n: Int, name: String, onClick: (() -> Unit)? = null) =
    Column(Modifier.then(if (onClick != null) Modifier.press(scale = .94f, onClick = onClick) else Modifier).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Txt(short(n), size = 19, weight = 700, line = 1.2f)
        Txt(name, size = 13, color = look.soft, lines = 1)
    }

@Composable
private fun Fact(icon: ImageVector, text: String, color: Color = look.soft, onClick: (() -> Unit)? = null) =
    Row(Modifier.then(if (onClick != null) Modifier.press(onClick = onClick) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, null, look.faint, 16)
        Txt(text, Modifier.padding(start = 8.dp), size = 14, color = color, lines = 1)
    }

/** Choices next to each other, the open one underlined. */
@Composable
fun Tabs(names: List<String>, open: Int, onOpen: (Int) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            names.forEachIndexed { i, name ->
                Column(Modifier.weight(1f).press(scale = .95f) { onOpen(i) }.padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(name, weight = if (i == open) 650 else 500, color = if (i == open) look.text else look.soft, lines = 1)
                    Box(Modifier.padding(top = 10.dp).size(34.dp, 3.dp).clip(CircleShape).background(if (i == open) look.text else Color.Transparent))
                }
            }
        }
        Line()
    }
}

@Composable
private fun PersonMenu(user: Profile, onClose: () -> Unit, onChange: () -> Unit) {
    val app = LocalApp.current
    var next by remember { mutableStateOf("") }
    if (next.isEmpty()) Panel(onClose) { close ->
        PanelRow(Icons.share, T("Share profile")) { close { app.device.share("${app.device.server}/@${user.username}") } }
        if (user.muted) PanelRow(Icons.bell, T("Unmute @{0}", user.username)) { close { app.act("unmute", user.person, T("Unmuted @{0}", user.username), onChange) } }
        else PanelRow(Icons.bellOff, T("Mute @{0}", user.username), detail = T("Their posts won't show in your feed.")) { close { app.act("mute", user.person, T("Muted @{0}", user.username), onChange) } }
        if (user.blocked) PanelRow(Icons.unlock, T("Unblock @{0}", user.username)) { close { app.act("unblock", user.person, T("Unblocked @{0}", user.username), onChange) } }
        else PanelRow(Icons.block, T("Block @{0}", user.username), danger = true) { next = "block" }
        PanelRow(Icons.flag, T("Report account"), danger = true) { next = "report" }
    }
    if (next == "block") Confirm(T("Block @{0}?", user.username), T("They won't be able to see your posts, follow you or message you. We don't tell them."), T("Block"), onClose) { app.act("block", user.person, T("Blocked @{0}", user.username), onChange) }
    if (next == "report") Report("/users/${user.username}/report", onClose)
}

// ------------------------------------------------------------------ lists of people

class PeopleState(private val app: EmChat, private val path: String) {
    val people = mutableStateListOf<Person>()
    var loaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var words = ""

    suspend fun find(q: String) {
        try {
            val answer = app.api.get<Answer>(path, "q" to q.ifEmpty { null })
            people.clear(); people.addAll(answer.people)
            error = null; words = q; loaded = true
        } catch (e: social.emchat.ApiError) { error = e.message }
    }

    fun clear() { people.clear(); error = null; words = ""; loaded = true }

    fun set(person: Person, follow: String) {
        val i = people.indexOfFirst { it.id == person.id }
        if (i >= 0) people[i] = people[i].copy(follow = follow)
    }
}

@Composable
private fun PersonLine(person: Person, state: PeopleState) {
    val app = LocalApp.current
    PersonRow(person, "@${person.username}", onClick = { app.nav.open(Page.ProfilePage(person.username)) }) { FollowButton(person, { state.set(person, it) }) }
}

@Composable
fun PeopleScreen(title: String, path: String) {
    val app = LocalApp.current
    val state = keep { PeopleState(app, path) }
    LaunchedEffect(Unit) { if (!state.loaded) state.find("") }
    Column(Modifier.fillMaxSize()) {
        TopBar(title)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) {
            if (!state.loaded && state.error != null) item { Failed(state.error) { app.go { state.find("") } } }
            else if (!state.loaded) items(6) { BoneRow() }
            else if (state.people.isEmpty()) item { Nothing(Icons.people, T("Nobody here yet"), "") }
            items(state.people, key = { it.id }) { PersonLine(it, state) }
        }
    }
}

@Composable
fun SearchTab() {
    val app = LocalApp.current
    val state = keep { PeopleState(app, "/discover") }
    var words by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    LaunchedEffect(words) {
        if (words.isBlank()) { state.clear(); return@LaunchedEffect } // members are never listed without a search
        if (state.loaded && state.words == words.trim()) return@LaunchedEffect
        delay(260)
        state.find(words.trim())
    }
    Column(Modifier.fillMaxSize()) {
        BigTitle(T("Search"))
        Entry(
            words, { words = it }, T("Search people"), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), icon = Icons.search,
            options = KeyboardOptions(KeyboardCapitalization.None, false, imeAction = ImeAction.Search),
        ) { if (words.isNotEmpty()) Tool(Icons.close, T("Clear"), color = look.soft, size = 18, box = 34.dp) { words = "" } }
        LazyColumn(Modifier.weight(1f), contentPadding = barRoom()) {
            when {
                words.isBlank() -> item { Nothing(Icons.search, T("Find people you know"), T("Search by name or username.")) }
                !state.loaded && state.error != null -> item { Failed(state.error) { app.go { state.find(words.trim()) } } }
                !state.loaded -> items(6) { BoneRow() }
                state.people.isEmpty() -> item { Nothing(Icons.search, T("No results"), T("Nobody found for “{0}”.", words.trim())) }
            }
            if (words.isNotBlank()) items(state.people, key = { it.id }) { PersonLine(it, state) }
        }
    }
}

// ------------------------------------------------------------------ notifications

class AlertState(private val app: EmChat) {
    val scroll = LazyListState()
    var page by mutableStateOf<AlertPage?>(null)
    var error by mutableStateOf<String?>(null)
    var refreshing by mutableStateOf(false)

    fun load(byHand: Boolean = false) {
        error = null
        refreshing = byHand
        app.go(quiet = true, onError = { error = it.message; refreshing = false }) {
            page = app.api.get<AlertPage>("/notifications", "read" to 1)
            (answers.keys - sending).forEach(answers::remove)
            app.seen()
            refreshing = false
        }
    }

    fun follow(id: Long, follow: String) {
        page = page?.let { p ->
            p.copy(
                requests = p.requests.map { if (it.id == id) it.copy(follow = follow) else it },
                items = p.items.map { if (it.user.id == id && it.follow != null) it.copy(follow = follow) else it },
            )
        }
    }

    /** Follow requests answered since they were loaded: "approve" or "deny". */
    private val answers = mutableStateMapOf<Long, String>()
    private val sending = HashSet<Long>()

    /** The rows: who is waiting, and who was just let in and can be followed back. */
    val requests get() = page?.requests.orEmpty().filter { answers[it.id] != "deny" }

    /** How many are waiting. The server sends the newest 200, but counts all of them. */
    val waiting get() = page?.let { p -> maxOf(p.requests_total, p.requests.size) - p.requests.count { it.id in answers } } ?: 0

    fun waits(person: Person) = person.id !in answers

    fun answer(person: Person, what: String) {
        if (!waits(person)) return
        answers[person.id] = what
        sending += person.id
        app.go(onError = { answers.remove(person.id); sending -= person.id }) {
            app.api.post<Answer>("/users/${person.username}/$what")
            sending -= person.id
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsTab() {
    val app = LocalApp.current
    val state = keep { AlertState(app) }
    val page = state.page
    val open = app.nav.stack.isEmpty()
    LaunchedEffect(Unit) { state.load() }
    LaunchedEffect(app.news, open) { if (app.news.isNotEmpty() && open && page != null) state.load() } // something new while looking
    LaunchedEffect(app.nav.again) { if (app.nav.again > 0 && app.nav.tab == Tab.ALERTS) state.scroll.animateScrollToItem(0) }
    Column(Modifier.fillMaxSize()) {
        BigTitle(T("Notifications"))
        PullToRefreshBox(state.refreshing, { state.load(true) }, Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), state.scroll, barRoom()) {
                if (page == null) {
                    if (state.error != null) item { Failed(state.error) { state.load() } } else items(7) { BoneRow() }
                    return@LazyColumn
                }
                val requests = state.requests
                if (requests.size > FEW) { if (state.waiting > 0) item(key = "requests") { RequestsLine(requests.filter(state::waits), state.waiting) { app.nav.open(Page.RequestsPage(state)) } } }
                else if (requests.isNotEmpty()) {
                    item(key = "requests") { Group(T("Follow requests")) }
                    items(requests, key = { "r${it.id}" }) { Box(Modifier.animateItem()) { RequestRow(it, state) } }
                }
                val items = page.items.filter { it.type != "message" && it.type != "follow_request" } // requests are shown above
                if (items.isEmpty() && requests.isEmpty()) item { Nothing(Icons.bell, T("Nothing new"), T("Likes, replies and new followers appear here.")) }
                val now = Clock.now()
                items.groupBy { if (it.unread) 0 else if (sameDay(it.at, now)) 1 else if (now - it.at < 604800) 2 else 3 }.toList().sortedBy { it.first }.forEach { (group, list) ->
                    item(key = "g$group") { Group(listOf(T("New"), T("Today"), T("This week"), T("Earlier"))[group]) }
                    items(bundle(list), key = { it.first().id }) { AlertRow(it, state::follow) }
                }
            }
        }
    }
}

/** Up to this many follow requests are shown one by one above the list; more become a single line. */
private const val FEW = 3

@Composable
private fun RequestsLine(people: List<Person>, waiting: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().tapRow(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(52.dp)) { if (people.size > 1) Two(people[0], people[1]) else people.firstOrNull()?.let { Avatar(it, 46.dp) } }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Txt(T("Follow requests"), size = 16, weight = 640, lines = 1)
            Txt(people.firstOrNull()?.name.orEmpty().let { if (waiting > 1) T("{0} and {1} others", it, waiting - 1) else it }, size = 14, color = look.soft, lines = 2)
        }
        Glyph(Icons.forward, null, look.faint, 18)
    }
}

/** One follow request. Once approved, the row offers to follow back. [quiet]: a softer button, for a page with dozens of them. */
@Composable
private fun RequestRow(person: Person, state: AlertState, quiet: Boolean = false) {
    val app = LocalApp.current
    PersonRow(person, onClick = { app.nav.open(Page.ProfilePage(person.username)) }) {
        if (!state.waits(person)) FollowButton(person, { state.follow(person.id, it) }, back = true)
        else {
            Box(Modifier.press { state.answer(person, "approve") }.clip(RoundedCornerShape(12.dp)).background(if (quiet) look.accent.copy(alpha = .13f) else look.action).height(36.dp).padding(horizontal = 14.dp), Alignment.Center) { Txt(T("Approve"), size = 14, weight = 620, color = if (quiet) look.accent else look.onAction) }
            Tool(Icons.close, T("Decline"), color = look.soft, size = 18, box = 40.dp) { state.answer(person, "deny") }
        }
    }
}

/** Everybody who asked to follow this member. */
@Composable
fun RequestsScreen(state: AlertState) {
    val rows = state.requests
    val waiting = state.waiting
    val done = rows.none(state::waits)
    LaunchedEffect(done) { if (done && waiting > 0) state.load() } // more than the server sends at once
    DisposableEffect(Unit) { onDispose { state.load() } }
    Column(Modifier.fillMaxSize()) {
        TopBar(T("Follow requests"), middle = {
            Row {
                Txt(T("Follow requests"), Modifier.weight(1f, false), size = 18, weight = 650, lines = 1)
                if (waiting > 0) Txt("$waiting", Modifier.padding(start = 8.dp), size = 18, weight = 550, color = look.soft, lines = 1)
            }
        })
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) {
            if (rows.isEmpty()) item { Nothing(Icons.check, T("You're all caught up"), T("No follow requests right now.")) }
            items(rows, key = { it.id }) { Box(Modifier.animateItem()) { RequestRow(it, state, quiet = true) } }
        }
    }
}

/** Two people in the place of one picture. */
@Composable
private fun Two(front: Person, behind: Person) = Box(Modifier.size(48.dp)) {
    Avatar(behind, 33.dp)
    Avatar(front, 33.dp, Modifier.align(Alignment.BottomEnd).background(look.page, CircleShape).padding(2.dp))
}

@Composable
private fun Group(text: String) = Txt(text, Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp), size = 17, weight = 660)

/** Likes for the same post become one row, with the newest name first. */
private fun bundle(list: List<Alert>) = list.groupBy { if (it.type == "like") "like ${it.subject}" else "${it.id}" }.values.map { same -> same.distinctBy { it.user.id } }

@Composable
private fun AlertRow(same: List<Alert>, onFollow: (Long, String) -> Unit) {
    val app = LocalApp.current
    val alert = same.first()
    val (icon, tint, words) = when (alert.type) {
        "like" -> Triple(Icons.heartOn, look.like, T("liked your post"))
        "comment" -> Triple(Icons.chatOn, look.accent, T("replied to your post"))
        "mention" -> Triple(Icons.edit, look.accent, T("mentioned you"))
        "accepted" -> Triple(Icons.addPerson, look.good, T("accepted your follow request"))
        "follow" -> Triple(Icons.addPerson, look.good, T("followed you"))
        "removed" -> Triple(Icons.bell, look.like, T("Your post was removed because it looked like crypto promotion. If that's a mistake, contact us on emchat.social."))
        else -> Triple(Icons.bell, look.soft, "")
    }
    Row(
        Modifier.fillMaxWidth().tapRow { app.nav.open(if (alert.subject != null && alert.type in listOf("like", "comment", "mention")) Page.PostPage(alert.subject) else Page.ProfilePage(alert.user.username)) }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(52.dp)) {
            if (same.size > 1) Two(alert.user, same[1].user) else Avatar(alert.user, 46.dp)
            Box(Modifier.align(Alignment.BottomEnd).offset(1.dp, 3.dp).size(22.dp).clip(CircleShape).background(look.page), Alignment.Center) { Glyph(icon, null, tint, 14) }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Txt(buildAnnotatedString {
                val first = alert.user.name
                val second = same.getOrNull(1)?.user?.name.orEmpty()
                val text = when {
                    alert.type == "removed" -> words
                    same.size == 2 -> T("{0} and {1} liked your post", first, second)
                    same.size > 2 -> T("{0} and {1} others liked your post", first, same.size - 1)
                    else -> "$first $words"
                }
                append(text)
                val bold = SpanStyle(fontWeight = FontWeight(640))
                val at = if (alert.type == "removed") -1 else text.indexOf(first)
                if (at >= 0) addStyle(bold, at, at + first.length)
                val then = if (same.size == 2 && at >= 0) text.indexOf(second, at + first.length) else -1
                if (then >= 0) addStyle(bold, then, then + second.length)
                withStyle(SpanStyle(color = look.faint)) { append("  " + ago(alert.at)) }
            }, line = 1.32f)
            if (alert.text.isNotEmpty()) Txt(alert.text, Modifier.padding(top = 2.dp), size = 14, color = look.soft, lines = 1)
        }
        if (alert.follow != null) FollowButton(alert.user.copy(follow = alert.follow), { onFollow(alert.user.id, it) }, Modifier.padding(start = 10.dp), back = true)
        else if (alert.photo.isNotEmpty()) Picture(alert.photo, null, Modifier.padding(start = 12.dp).size(46.dp).clip(RoundedCornerShape(11.dp)))
    }
}
