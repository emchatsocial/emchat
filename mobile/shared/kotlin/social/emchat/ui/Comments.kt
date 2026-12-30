package social.emchat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import social.emchat.Answer
import social.emchat.EmChat
import social.emchat.Feel
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Post
import social.emchat.T
import social.emchat.ago
import social.emchat.clock
import social.emchat.shortDate

/** A post and everything said below it. Opened with the id of a comment, it leads to the post the comment belongs to. */
class Thread(private val app: EmChat, id: Long) {
    /** [under]: the comment this reply is listed below. [answers]: who it is meant for, when that isn't the comment above. */
    class Comment(val id: Long, val under: Long?, val answers: String?)

    /** One line of the list: a comment or, with [more], the way to its other replies. */
    class Item(val comment: Comment, val more: Int = 0)

    private val asked = id
    var root by mutableStateOf(id)
    var parent by mutableStateOf<Long?>(null)
    /** False with a server that only sends the direct replies. */
    var whole by mutableStateOf(false)
    val comments = mutableStateListOf<Comment>()
    val opened = mutableStateListOf<Long>()
    var show by mutableStateOf<Long?>(null)
    var answering by mutableStateOf<Long?>(null)
    var loaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    /** [new]: a comment that was just written, to scroll to. */
    fun load(new: Long? = null) {
        error = null
        app.go(quiet = true, onError = { error = it.message }) {
            val answer = app.api.get<Answer>("/posts/$root", "thread" to 1)
            app.put(listOfNotNull(answer.post, answer.parent) + answer.replies)
            root = answer.post!!.id
            parent = answer.parent?.id
            whole = answer.thread
            comments.clear(); comments.addAll(answer.replies.map { Comment(it.id, it.under, it.answers) })
            val target = new ?: asked.takeIf { !loaded && it != root }
            comments.find { it.id == target }?.let { opened.add(it.under ?: it.id); show = it.id }
            loaded = true
        }
    }

    /** From the fourth reply on, all but two wait behind "View more replies". What answers a deleted comment goes with it. */
    fun items(): List<Item> {
        val seen = hashSetOf(root)
        val there = comments.filter { c -> app.posts[c.id]?.reply_to?.let { it in seen } == true && seen.add(c.id) }
        val replies = there.filter { it.under != null }.groupBy { it.under }
        return buildList {
            there.filter { it.under == null }.forEach { c ->
                add(Item(c))
                val all = replies[c.id].orEmpty()
                val hide = all.size > 3 && c.id !in opened
                (if (hide) all.take(2) else all).forEach { add(Item(it)) }
                val more = if (hide) all.size - 2 else if (whole) 0 else app.posts[c.id]!!.replies
                if (more > 0) add(Item(c, more))
            }
        }
    }
}

/** The open discussions this post or comment is part of. */
private fun EmChat.threads(id: Long) = nav.stack.mapNotNull { it.bag[Thread::class.simpleName!!] as? Thread }.filter { t -> t.root == id || t.comments.any { it.id == id } }

/** Shows a comment that was just written, wherever its post is open. */
fun EmChat.replied(id: Long, to: Long) = threads(to).forEach { it.answering = null; it.load(id) }

/** After a comment was deleted: brings the numbers up to date. */
fun EmChat.dropped(id: Long) = threads(id).forEach { if (it.answering == id) it.answering = null; it.load() }

@Composable
fun PostScreen(id: Long, reply: Boolean) {
    val app = LocalApp.current
    val thread = keep { Thread(app, id).also { it.load() } }
    val post = app.posts[thread.root]?.takeIf { thread.loaded || it.reply_to == null }
    val items = thread.items()
    val above = app.posts[thread.parent]
    val lost = post?.reply_to != null && above == null
    val state = rememberLazyListState()
    val field = remember { FocusRequester() }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(app.fresh.size) { if (app.fresh.isNotEmpty()) thread.load() }
    LaunchedEffect(thread.loaded) {
        if (thread.loaded && post == null && app.nav.stack.lastOrNull()?.page == Page.PostPage(id, reply)) app.nav.back()
        if (thread.loaded && reply && id != thread.root) thread.answering = id
    }
    LaunchedEffect(thread.show) {
        val i = items.indexOfFirst { it.comment.id == thread.show && it.more == 0 }
        if (i < 0) return@LaunchedEffect
        glow.snapTo(1f)
        state.animateScrollToItem(i + if (above != null || lost) 2 else 1, -state.layoutInfo.viewportSize.height / 3)
        delay(900); glow.animateTo(0f, tween(1100))
        thread.show = null
    }
    // What is being answered stays in sight above the keyboard
    LaunchedEffect(thread.answering) {
        val at = items.indexOfFirst { it.comment.id == thread.answering && it.more == 0 }.takeIf { it >= 0 } ?: return@LaunchedEffect
        delay(420)
        val index = at + if (above != null || lost) 2 else 1
        val row = state.layoutInfo.visibleItemsInfo.find { it.index == index }
        val under = row?.let { it.offset + it.size - state.layoutInfo.viewportEndOffset + state.layoutInfo.afterContentPadding }
        if (under == null) state.animateScrollToItem(index, -state.layoutInfo.viewportSize.height / 3) else if (under > 0) state.animateScrollBy(under.toFloat())
    }
    val answer: (Long?) -> Unit = { thread.answering = it; runCatching { field.requestFocus() } }
    Column(Modifier.fillMaxSize()) {
        TopBar(T("Post|title"))
        LazyColumn(Modifier.weight(1f), state, PaddingValues(bottom = 24.dp)) {
            when {
                post == null && thread.error != null -> item { Failed(thread.error) { thread.load() } }
                post == null -> item { BonePost() }
                else -> {
                    if (above != null) item(key = "parent") { ParentPost(above) }
                    else if (lost) item(key = "parent") { Txt(T("This is a reply to a post that isn't available."), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), size = 14, color = look.soft) }
                    item(key = "post") {
                        Column {
                            PostCard(post, full = true) { answer(null) }
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Txt("${clock(post.at)} · ${shortDate(post.at)}", size = 13, color = look.soft)
                                Spacer(Modifier.weight(1f))
                                if (post.likes > 0) Txt(if (post.likes == 1) T("1 like") else T("{0} likes", post.likes), Modifier.press { app.nav.open(Page.PeoplePage(T("Likes"), "/posts/${post.id}/likes")) }.padding(4.dp), size = 13, weight = 600, color = look.soft)
                            }
                        }
                    }
                    if (!thread.loaded) item { Box(Modifier.fillMaxWidth().padding(30.dp), Alignment.Center) { Spin() } }
                    else if (items.isEmpty()) item { Txt(T("No comments yet."), Modifier.padding(horizontal = 16.dp, vertical = 10.dp), color = look.faint) }
                    items(items, key = { if (it.more > 0) "more ${it.comment.id}" else it.comment.id }) { item ->
                        val c = item.comment
                        if (item.more > 0) More(item.more, Modifier.animateItem()) { if (thread.whole) thread.opened.add(c.id) else app.nav.open(Page.PostPage(c.id)) }
                        else app.posts[c.id]?.let { CommentRow(it, c, Modifier.animateItem(), { if (thread.show == c.id) glow.value else 0f }) { answer(c.id) } }
                    }
                }
            }
        }
        if (post != null) CommentField(post, app.posts[thread.answering], field, reply) { thread.answering = null }
    }
}

/** The post above, with a server that doesn't send the whole discussion; also on top while writing a reply with photos. */
@Composable
fun ParentPost(post: Post) {
    val app = LocalApp.current
    Row(Modifier.fillMaxWidth().tapRow { app.nav.open(Page.PostPage(post.id)) }.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp)) {
        Avatar(post.user, 30.dp)
        Column(Modifier.padding(start = 12.dp)) {
            Txt(post.user.name, size = 14, weight = 620, color = look.soft, lines = 1)
            Txt(post.body.ifEmpty { T("Photo") }, size = 14, color = look.soft, lines = 3)
        }
    }
}

/** Small on purpose: a discussion is read, not looked at. Replies are never indented more than once. */
@Composable
private fun CommentRow(post: Post, comment: Thread.Comment, modifier: Modifier, glow: () -> Float, onReply: () -> Unit) {
    val app = LocalApp.current
    var menu by remember { mutableStateOf(false) }
    val profile = { app.nav.open(Page.ProfilePage(post.user.username)) }
    val inside = comment.under != null
    val light = look.accent
    val to = comment.answers?.takeIf { !post.body.trimStart().startsWith("@$it", ignoreCase = true) }
    Row(
        modifier.fillMaxWidth().drawBehind { glow().let { if (it > 0f) drawRect(light, alpha = .16f * it) } }
            .pointerInput(post.id) { detectTapGestures(onDoubleTap = { if (app.posts[post.id]?.liked == false) app.like(post.id) }, onLongPress = { menu = true }) }
            .padding(start = if (inside) 60.dp else 16.dp, end = 6.dp, top = if (inside) 6.dp else 10.dp),
    ) {
        Avatar(post.user, if (inside) 26.dp else 34.dp, Modifier.padding(top = 2.dp), onClick = profile)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            val soft = SpanStyle(look.soft, fontWeight = FontWeight.Normal)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(buildAnnotatedString { append(post.user.name); withStyle(soft) { append(" @${post.user.username}") } }, Modifier.weight(1f, fill = false).press(scale = 1f, onClick = profile), size = 14, weight = 640, lines = 1)
                Txt(ago(post.at) + if (post.edited) " · " + T("edited") else "", Modifier.padding(start = 6.dp), size = 13, color = look.soft, lines = 1)
                if (post.visibility != "public") Glyph(if (post.visibility == "private") Icons.lock else Icons.people, if (post.visibility == "private") T("Only me") else T("Followers"), look.soft, 13, Modifier.padding(start = 6.dp).size(13.dp))
            }
            val text = listOfNotNull(to?.let { "@$it" }, post.body.ifEmpty { null }).joinToString(" ")
            if (text.isNotEmpty()) Txt(rich(text), size = 15, line = 1.4f)
            if (post.media.isNotEmpty()) Row(Modifier.padding(top = 7.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                post.media.forEachIndexed { i, photo ->
                    val shape = if (photo.w > 0 && photo.h > 0) (photo.w.toFloat() / photo.h).coerceIn(.7f, 1.6f) else 1f
                    Picture(photo.url, photo.alt.ifEmpty { T("Photo") }, Modifier.press { app.nav.open(Page.ViewerPage(post.media.map { it.url }, i)) }.size(150.dp * shape, 150.dp).clip(RoundedCornerShape(14.dp)).background(look.raised))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(T("Reply"), Modifier.press(onClick = onReply).padding(top = 7.dp, bottom = 7.dp, end = 10.dp), size = 13, weight = 600, color = look.soft)
                Tool(Icons.more, T("More"), color = look.soft, size = 16, box = 32.dp) { menu = true }
            }
        }
        LikeButton(post, small = true)
    }
    if (menu) PostMenu(post) { menu = false }
}

@Composable
private fun More(count: Int, modifier: Modifier, onClick: () -> Unit) = Row(modifier.padding(start = 60.dp).press(onClick = onClick).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.width(24.dp).height(1.dp).background(look.pressed))
    Txt(T("View more replies ({0})", count), Modifier.padding(start = 10.dp), size = 13, weight = 600, color = look.soft, lines = 1)
}

/** The one field for comments, at the bottom. [to]: the comment being answered. */
@Composable
private fun CommentField(post: Post, to: Post?, focus: FocusRequester, open: Boolean, onClear: () -> Unit) {
    val app = LocalApp.current
    val target = to ?: post
    var text by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val keyboard = LocalFocusManager.current
    LaunchedEffect(Unit) { if (open) { delay(350); runCatching { focus.requestFocus() } } }
    Column(Modifier.background(look.page).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
        Line()
        if (to != null) Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(T("Replying to {0}", to.user.name), Modifier.weight(1f), size = 13, color = look.soft, lines = 1)
            Tool(Icons.close, T("Cancel"), color = look.soft, size = 15, box = 34.dp, onClick = onClear)
        }
        Row(Modifier.padding(start = 12.dp, end = 12.dp, top = if (to != null) 0.dp else 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Avatar(app.me.person, 34.dp, Modifier.padding(bottom = 3.dp))
            Row(Modifier.weight(1f).padding(start = 10.dp).clip(RoundedCornerShape(20.dp)).background(look.raised), verticalAlignment = Alignment.Bottom) {
                BasicTextField(text, { text = it.take(2000) }, Modifier.weight(1f).focusRequester(focus), textStyle = type(16), maxLines = 5, cursorBrush = SolidColor(look.accent), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)) { input ->
                    Box(Modifier.heightIn(min = 40.dp).padding(start = 15.dp, end = 4.dp, top = 9.dp, bottom = 9.dp), Alignment.CenterStart) {
                        if (text.isEmpty()) Txt(T("Add a comment"), size = 16, color = look.faint, lines = 1)
                        input()
                    }
                }
                Box(Modifier.size(40.dp), Alignment.Center) {
                    if (busy) Spin(size = 18.dp)
                    else if (text.isBlank()) Tool(Icons.image, T("Add photos"), color = look.soft, size = 21, box = 40.dp) { app.nav.open(Page.ComposePage(replyTo = target)) }
                    else Tool(Icons.send, T("Post comment"), color = look.onAction, back = look.action, size = 17, box = 34.dp) {
                        busy = true
                        app.go(onError = { busy = false }) {
                            val id = app.api.post<Answer>("/posts", "body" to text, "visibility" to target.visibility, "reply_to" to target.id).id
                            app.device.feel(Feel.SUCCESS)
                            text = ""; busy = false
                            keyboard.clearFocus()
                            app.replied(id, target.id)
                        }
                    }
                }
            }
        }
    }
}
