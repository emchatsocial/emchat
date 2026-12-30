package social.emchat.ui

import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import social.emchat.Answer
import social.emchat.EmChat
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Post
import social.emchat.T
import social.emchat.Tab
import social.emchat.ago
import social.emchat.short

/** A list of posts that loads as you scroll. */
class PostList(private val app: EmChat, private val path: String, private vararg val query: Pair<String, Any?>) {
    val ids = mutableStateListOf<Long>()
    var next by mutableStateOf<Long?>(null)
    var loading by mutableStateOf(false)
    var refreshing by mutableStateOf(false)
    var loaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun refresh(byHand: Boolean = false) {
        if (loading) return
        loading = true
        refreshing = byHand
        error = null
        app.go(quiet = loaded.not(), onError = { error = it.message; loading = false; refreshing = false }) {
            val answer = app.api.get<Answer>(path, *query)
            val new = app.put(answer.posts)
            ids.clear(); ids.addAll(new)
            next = answer.next
            loaded = true; loading = false; refreshing = false
        }
    }

    fun more() {
        val from = next ?: return
        if (loading) return
        loading = true
        app.go(quiet = true, onError = { loading = false }) {
            val answer = app.api.get<Answer>(path, *query, "before" to from)
            ids.addAll(app.put(answer.posts).filter { it !in ids })
            next = answer.next
            loading = false
        }
    }
}

/** Room at the end of a tab so the floating bar never covers anything. */
@Composable
fun barRoom() = PaddingValues(bottom = 100.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())

@Composable
fun LoadMore(state: LazyListState, list: PostList) {
    LaunchedEffect(state, list) {
        snapshotFlow { (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= state.layoutInfo.totalItemsCount - 6 }.collect { if (it) list.more() }
    }
}

/** [profile]: the pinned post comes first and says so. */
fun LazyListScope.posts(app: EmChat, list: PostList, profile: Boolean = false, empty: @Composable () -> Unit) {
    when {
        !list.loaded && list.error != null -> item { Failed(list.error) { list.refresh() } }
        !list.loaded -> items(3) { BonePost() }
        list.ids.none { it in app.posts } -> item { empty() }
        else -> {
            val ids = if (profile) list.ids.sortedWith(compareByDescending<Long> { app.posts[it]?.pinned == true }.thenByDescending { it }) else list.ids.toList()
            items(ids, key = { it }) { id -> app.posts[id]?.let { PostCard(it, Modifier.animateItem(), card = true, pin = profile) } }
            if (list.next != null) item { Box(Modifier.fillMaxWidth().height(80.dp), Alignment.Center) { Spin() } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedTab() {
    val app = LocalApp.current
    val list = keep { PostList(app, "/feed").also { it.refresh() } }
    val state = rememberLazyListState()
    val steps = listOf(app.me.avatar.isNotEmpty(), app.me.bio.isNotBlank(), app.me.following > 0, app.me.posts > 0)
    LoadMore(state, list)
    LaunchedEffect(app.nav.again) { if (app.nav.again > 0 && app.nav.tab == Tab.HOME) state.animateScrollToItem(0) }
    LaunchedEffect(app.fresh.size) {
        app.fresh.toList().forEach { if (it !in list.ids) list.ids.add(0, it) }
        if (app.fresh.isNotEmpty()) { state.requestScrollToItem(0); app.fresh.clear(); app.go(quiet = true) { app.refreshMe() } }
    }
    // Coming back from the profile, search or a new post: tick off what was done there
    LaunchedEffect(app.nav.stack.isEmpty()) { if (app.nav.stack.isEmpty() && false in steps) app.go(quiet = true) { app.refreshMe() } }
    val following = keep("following") { intArrayOf(app.me.following) }
    LaunchedEffect(app.me.following) { if (following[0] != app.me.following) { following[0] = app.me.following; list.refresh() } }

    // The top row moves away while reading and comes back with the first swipe the other way
    val clock = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val head = with(LocalDensity.current) { HEAD.toPx() }
    var away by remember { mutableFloatStateOf(0f) }
    val moves = remember(head) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                away = (away + available.y).coerceIn(-head, 0f)
                return Offset.Zero
            }
        }
    }
    val shift = { if (state.firstVisibleItemIndex == 0) maxOf(away, -state.firstVisibleItemScrollOffset.toFloat()) else away }
    val over by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 8 } }

    val none = list.loaded && list.ids.none { it in app.posts }
    Box(Modifier.fillMaxSize().background(look.page)) {
        Middle {
            val pull = rememberPullToRefreshState()
            val top = clock + HEAD
            PullToRefreshBox(list.refreshing, { list.refresh(true) }, Modifier.fillMaxSize().nestedScroll(moves), pull, indicator = { PullToRefreshDefaults.Indicator(pull, list.refreshing, Modifier.align(Alignment.TopCenter).padding(top = top)) }) {
                LazyColumn(Modifier.fillMaxSize(), state, PaddingValues(top = top, bottom = barRoom().calculateBottomPadding())) {
                    if (none) item(key = "welcome") {
                        Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 22.dp)) {
                            Txt(T("Welcome to EMChat"), size = 26, weight = 700, line = 1.2f)
                            Txt(T("Posts from the people you follow appear here, newest first."), Modifier.padding(top = 8.dp), size = 16, color = look.soft)
                        }
                    }
                    if (list.loaded && list.ids.size < 5 && false in steps) item(key = "steps") { Steps(steps) }
                    if (!none) posts(app, list) {}
                    if (list.loaded && list.next == null) item(key = "end") { End(!none) }
                }
            }
            HomeHead(Modifier.padding(top = clock).graphicsLayer { translationY = shift(); alpha = 1 + shift() / head }, over)
        }
        // Posts pass under the clock and battery without getting in their way
        Box(Modifier.fillMaxWidth().height(clock).background(look.page.copy(alpha = .94f)))
    }
}

private val HEAD = 54.dp

/** The top of Home: where you are, and the way to the chats. [over]: posts are passing underneath. */
@Composable
private fun HomeHead(modifier: Modifier, over: Boolean) {
    val app = LocalApp.current
    Row(modifier.fillMaxWidth().height(HEAD).background(if (over) look.page.copy(alpha = .985f) else Color.Transparent).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(T("Home"), Modifier.weight(1f), size = 25, weight = 700, lines = 1, line = 1.2f)
        Box {
            Tool(Icons.chat, T("Chats"), size = 26, box = 48.dp) { app.nav.open(Page.ChatsPage) }
            Count(app.pulse.messages + app.pulse.requests)
        }
    }
}

/** What is left to do in a new account. Finished steps go away. */
@Composable
private fun Steps(done: List<Boolean>) {
    val app = LocalApp.current
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).clip(RoundedCornerShape(20.dp)).background(look.card).border(1.dp, look.line, RoundedCornerShape(20.dp)).padding(top = 14.dp, bottom = 6.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(T("Set up your account"), size = 16, weight = 650, lines = 1)
            Box(Modifier.padding(horizontal = 14.dp).weight(1f).height(4.dp).clip(CircleShape).background(look.pressed)) {
                Box(Modifier.fillMaxWidth(done.count { it } / done.size.toFloat()).height(4.dp).clip(CircleShape).background(look.accent))
            }
            Txt("${done.count { it }}/${done.size}", size = 14, weight = 600, color = look.soft)
        }
        @Composable
        fun Step(i: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
            if (!done[i]) Row(Modifier.fillMaxWidth().tapRow(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(icon, null, look.accent, 21)
                Txt(text, Modifier.weight(1f).padding(start = 14.dp), size = 15, weight = 550, lines = 1)
                Glyph(Icons.forward, null, look.faint, 16)
            }
        }
        Step(0, Icons.camera, T("Add a profile photo")) { app.nav.open(Page.EditProfilePage) }
        Step(1, Icons.edit, T("Write a short bio")) { app.nav.open(Page.EditProfilePage) }
        Step(2, Icons.search, T("Find people you know")) { app.nav.select(Tab.SEARCH) }
        Step(3, Icons.image, T("Share your first post")) { app.nav.open(Page.ComposePage()) }
    }
}

/** The end of the feed. */
@Composable
private fun End(posts: Boolean) {
    val app = LocalApp.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (posts) 26.dp else 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (posts) {
            Glyph(Icons.check, null, look.accent, 22)
            Txt(T("You're all caught up"), Modifier.padding(top = 8.dp), weight = 640, align = TextAlign.Center)
            Txt(T("No more posts from the people you follow."), Modifier.padding(top = 3.dp, bottom = 18.dp), size = 14, color = look.soft, align = TextAlign.Center)
        }
        Row(Modifier.press { app.device.share("${app.device.server}/@${app.me.username}") }.clip(CircleShape).background(look.raised).height(42.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(Icons.addPerson, null, look.text, 18)
            Txt(T("Invite friends"), Modifier.padding(start = 9.dp), size = 14, weight = 600, lines = 1)
        }
    }
}

@Composable
fun BonePost() = Column(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(look.card).padding(bottom = 12.dp)) {
    BoneRow(42.dp)
    Bone(Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(1.3f), RoundedCornerShape(16.dp))
}

/** [card]: on its own rounded card, as in Home and on profiles. Without it: part of a conversation. */
@Composable
fun PostCard(post: Post, modifier: Modifier = Modifier, full: Boolean = false, card: Boolean = false, pin: Boolean = false, onReply: () -> Unit = {}) {
    val app = LocalApp.current
    var menu by remember { mutableStateOf(false) }
    val open = { if (!full) app.nav.open(Page.PostPage(post.id)) }
    val profile = { app.nav.open(Page.ProfilePage(post.user.username)) }
    val shape = RoundedCornerShape(20.dp)
    val back = if (card) Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp).clip(shape).background(look.card).border(1.dp, look.line, shape) else Modifier
    Column(modifier.fillMaxWidth().then(back).pointerInput(post.id, full) { detectTapGestures(onDoubleTap = { if (app.posts[post.id]?.liked == false) app.like(post.id) }, onLongPress = { menu = true }) { open() } }.padding(top = 12.dp)) {
        if (pin && post.pinned == true) Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(Icons.pushpin, null, look.soft, 14)
            Txt(T("Pinned"), Modifier.padding(start = 6.dp), size = 13, weight = 600, color = look.soft, lines = 1)
        }
        Row(Modifier.padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(post.user, 42.dp, onClick = profile)
            Column(Modifier.weight(1f).padding(start = 12.dp).press(scale = 1f, onClick = profile)) {
                Txt(post.user.name, weight = 640, size = 15, lines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt("@${post.user.username} · ${ago(post.at)}" + if (post.edited) " · " + T("edited") else "", size = 13, color = look.soft, lines = 1)
                    if (post.visibility != "public") Glyph(if (post.visibility == "private") Icons.lock else Icons.people, if (post.visibility == "private") T("Only me") else T("Followers"), look.soft, 14, Modifier.padding(start = 6.dp).size(14.dp))
                }
            }
            Tool(Icons.more, T("More"), color = look.soft, size = 20) { menu = true }
        }
        if (post.body.isNotEmpty()) {
            val large = post.media.isEmpty() && post.body.length < 90
            Txt(rich(post.body), Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), size = if (full && large) 24 else if (large) 20 else 16, weight = if (large) 480 else 400, lines = if (full) Int.MAX_VALUE else 9, line = if (large) 1.32f else 1.42f)
        }
        if (post.media.isNotEmpty()) Gallery(post, card)
        Row(Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            LikeButton(post)
            Act(Icons.chat, T("Reply"), post.replies) { if (full) onReply() else app.nav.open(Page.PostPage(post.id, reply = post.replies == 0)) }
            Spacer(Modifier.weight(1f))
            if (post.visibility == "public") Tool(Icons.share, T("Share"), color = look.soft, size = 21) { app.device.share("${app.device.server}/p/${post.id}") }
        }
        Spacer(Modifier.height(if (card) 5.dp else 8.dp))
        if (!card) Line(Modifier.padding(horizontal = 16.dp))
    }
    if (menu) PostMenu(post) { menu = false }
}

@Composable
private fun Act(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, count: Int, onClick: () -> Unit) {
    Row(Modifier.press(scale = .9f, onClick = onClick).height(44.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, label, look.soft, 22)
        if (count > 0) Txt(short(count), Modifier.padding(start = 7.dp), size = 14, weight = 550, color = look.soft)
    }
}

/** [small]: next to a comment, with the number below the heart. */
@Composable
fun LikeButton(post: Post, small: Boolean = false) {
    val app = LocalApp.current
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val press = Modifier.press(scale = .9f) {
        if (!post.liked) scope.launch { pop.snapTo(.6f); pop.animateTo(1f, spring(dampingRatio = .38f, stiffness = 520f)) }
        app.like(post.id)
    }
    val size = if (small) 18 else 23
    val heart = @Composable { Glyph(if (post.liked) Icons.heartOn else Icons.heart, if (post.liked) T("Unlike") else T("Like"), if (post.liked) look.like else look.soft, size, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.size(size.dp)) }
    if (small) Column(press.width(44.dp).padding(top = 7.dp, bottom = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        heart()
        if (post.likes > 0) Txt(short(post.likes), Modifier.padding(top = 2.dp), size = 12, weight = 550, color = if (post.liked) look.like else look.soft)
    } else Row(press.height(44.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        heart()
        if (post.likes > 0) Txt(short(post.likes), Modifier.padding(start = 7.dp), size = 14, weight = 550, color = if (post.liked) look.like else look.soft)
    }
}

/** Swipeable photos. Tap to open, double tap to like. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Gallery(post: Post, card: Boolean) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val burst = remember { Animatable(0f) }
    val first = post.media.first()
    val shape = (if (first.w > 0 && first.h > 0) first.w.toFloat() / first.h else 1f).coerceIn(.78f, 1.85f)
    val pager = rememberPagerState { post.media.size }
    Column {
        Box(Modifier.padding(start = if (card) 8.dp else 12.dp, end = if (card) 8.dp else 12.dp, top = 10.dp).fillMaxWidth().aspectRatio(shape).clip(RoundedCornerShape(if (card) 15.dp else 24.dp)).background(look.raised)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                Picture(
                    post.media[page].url, post.media[page].alt.ifEmpty { T("Photo") },
                    Modifier.fillMaxSize().pointerInput(post.id, page) {
                        detectTapGestures(onDoubleTap = {
                            if (app.posts[post.id]?.liked == false) app.like(post.id)
                            scope.launch { burst.snapTo(0f); burst.animateTo(1f, spring(dampingRatio = .5f, stiffness = 380f)); burst.animateTo(2f, tween(260, 260)) }
                        }) { app.nav.open(Page.ViewerPage(post.media.map { it.url }, page)) }
                    },
                )
            }
            Glyph(
                Icons.heartOn, null, Color.White, 96,
                Modifier.align(Alignment.Center).graphicsLayer { val b = burst.value; val s = if (b <= 1f) b else 1f + (b - 1) * .25f; scaleX = s; scaleY = s; alpha = if (b <= 0f) 0f else if (b <= 1f) .95f else (2 - b).coerceIn(0f, 1f) * .95f }.size(96.dp),
            )
            if (post.media.size > 1) Box(Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                Txt("${pager.currentPage + 1}/${post.media.size}", size = 12, weight = 600, color = Color.White, line = 1.2f)
            }
        }
        if (post.media.size > 1) Row(Modifier.fillMaxWidth().padding(top = 9.dp), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
            repeat(post.media.size) { i ->
                val on by animateFloatAsState(if (pager.currentPage == i) 1f else 0f)
                Box(Modifier.height(6.dp).width(6.dp + 12.dp * on).clip(CircleShape).background(if (pager.currentPage == i) look.text else look.pressed))
            }
        }
    }
}
