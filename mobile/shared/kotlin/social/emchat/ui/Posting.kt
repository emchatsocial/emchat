package social.emchat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import social.emchat.Answer
import social.emchat.EmChat
import social.emchat.Feel
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Person
import social.emchat.Picked
import social.emchat.Post
import social.emchat.T
import social.emchat.Tab
import social.emchat.Upload

// ------------------------------------------------------------------ writing a post

@Composable
fun ComposeScreen(replyTo: Post?, edit: Post?) {
    val app = LocalApp.current
    var text by rememberSaveable { mutableStateOf(edit?.body ?: "") }
    var seenBy by rememberSaveable { mutableStateOf(edit?.visibility ?: replyTo?.visibility ?: "public") }
    val photos = remember { mutableStateListOf<Picked>() }
    var busy by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf(false) }
    var leave by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(300); runCatching { focus.requestFocus() } }

    val changed = if (edit != null) text != edit.body || seenBy != edit.visibility else text.isNotBlank() || photos.isNotEmpty()
    val ready = changed && (text.isNotBlank() || photos.isNotEmpty() || edit?.media?.isNotEmpty() == true)
    val close: () -> Unit = { if (changed && !busy) leave = true else app.nav.back() }
    app.device.Back(true, close)

    val publish: () -> Unit = {
        busy = true
        app.go(onError = { busy = false }) {
            if (edit != null) {
                app.api.post<Answer>("/posts/${edit.id}/edit", "body" to text, "visibility" to seenBy)
                app.put(listOf(app.api.get<Answer>("/posts/${edit.id}").post!!))
            } else {
                val id = app.api.post<Answer>("/posts", "body" to text, "visibility" to seenBy, "reply_to" to replyTo?.id, files = photos.map { Upload("images[]", it.name, it.mime, it.bytes) }).id
                if (replyTo != null) app.replied(id, replyTo.id)
                else {
                    app.put(listOf(app.api.get<Answer>("/posts/$id").post!!))
                    app.fresh.add(id)
                    app.nav.tab = Tab.HOME // the feed shows the new post on top
                }
            }
            app.device.feel(Feel.SUCCESS)
            app.nav.back()
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
        TopBar(if (edit != null) (if (edit.reply_to != null) T("Edit comment") else T("Edit post")) else if (replyTo != null) T("Reply|title") else T("New post"), close = true, onBack = close) {
            Box(Modifier.padding(end = 10.dp).press(ready && !busy, onClick = publish).clip(CircleShape).background(if (ready || busy) look.action else look.raised).heightIn(min = 38.dp).padding(horizontal = 20.dp), Alignment.Center) {
                if (busy) Spin(look.onAction, 18.dp) else Txt(if (edit != null) T("Save") else T("Post"), weight = 650, color = if (ready) look.onAction else look.faint)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (replyTo != null) ParentPost(replyTo)
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                Avatar(app.me.person, 42.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    Txt(app.me.name, weight = 640)
                    BasicTextField(text, { text = it.take(2000) }, Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp).focusRequester(focus), textStyle = type(18, line = 1.42f), cursorBrush = SolidColor(look.accent), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)) { field ->
                        Box {
                            if (text.isEmpty()) Txt(if (replyTo != null) T("Write a reply") else T("Share an update"), size = 18, color = look.faint)
                            field()
                        }
                    }
                }
            }
            if (photos.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 70.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(10.dp)) {
                photos.forEachIndexed { i, photo ->
                    val ratio = if (photo.w > 0 && photo.h > 0) (photo.w.toFloat() / photo.h).coerceIn(.6f, 1.6f) else 1f
                    Box(Modifier.size(210.dp * ratio, 210.dp).clip(RoundedCornerShape(20.dp)).background(look.raised)) {
                        Picture(photo.bytes, T("Photo"), Modifier.fillMaxSize())
                        Tool(Icons.close, T("Remove"), Modifier.align(Alignment.TopEnd).padding(6.dp), Color.White, Color(0x99000000), 16, 32.dp, !busy) { photos.removeAt(i) }
                    }
                }
            }
        }
        Line()
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (edit == null) Tool(Icons.image, T("Add photos"), color = if (photos.size < app.me.limits.post_images) look.text else look.faint, enabled = !busy && photos.size < app.me.limits.post_images) {
                app.go { photos.addAll(app.device.pickPhotos(app.me.limits.post_images - photos.size)) }
            }
            Spacer(Modifier.weight(1f))
            if (text.length > 1700) Txt("${2000 - text.length}", Modifier.padding(end = 12.dp), size = 13, weight = 600, color = if (text.length >= 2000) look.bad else look.soft)
            Row(Modifier.press { choose = true }.clip(CircleShape).background(look.raised).heightIn(min = 38.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                val (icon, name) = audience(seenBy)
                Glyph(icon, null, look.soft, 17)
                Txt(name, Modifier.padding(horizontal = 8.dp), size = 14, weight = 580)
                Glyph(Icons.down, null, look.soft, 14)
            }
        }
    }
    if (choose) Panel({ choose = false }, T("Who can see this")) { shut ->
        listOf("public" to T("Visible to anyone, also outside EMChat."), "followers" to T("Only people who follow you."), "private" to T("Only you can see it.")).forEach { (value, detail) ->
            val (icon, name) = audience(value)
            PanelRow(icon, name, detail = detail, end = { if (seenBy == value) Glyph(Icons.check, T("Selected"), look.accent, 20) }) { shut { seenBy = value } }
        }
    }
    if (leave) Confirm(if (edit != null) T("Discard changes?") else T("Discard this post?"), T("What you've written won't be saved."), T("Discard"), { leave = false }) { app.nav.back() }
}

@Composable
private fun audience(value: String) = when (value) {
    "followers" -> Icons.people to T("Followers")
    "private" -> Icons.lock to T("Only me")
    else -> Icons.globe to T("Everyone")
}

// ------------------------------------------------------------------ things to do with a post

@Composable
fun PostMenu(post: Post, onClose: () -> Unit) {
    val app = LocalApp.current
    val mine = post.user.id == app.me.id
    val comment = post.reply_to != null
    var next by remember { mutableStateOf("") }
    if (next.isEmpty()) Panel(onClose) { close ->
        if (post.visibility == "public") {
            PanelRow(Icons.link, T("Copy link")) { close { app.device.copy("${app.device.server}/p/${post.id}"); app.say(T("Link copied")) } }
        }
        if (post.body.isNotEmpty()) PanelRow(Icons.copy, T("Copy text")) { close { app.device.copy(post.body); app.say(T("Text copied")) } }
        if (mine) {
            if (post.pinned != null && post.reply_to == null) PanelRow(Icons.pushpin, if (post.pinned) T("Unpin from profile") else T("Pin to profile")) { close { app.pin(post.id, !post.pinned) } }
            PanelRow(Icons.edit, if (comment) T("Edit") else T("Edit post")) { close { app.nav.open(Page.ComposePage(edit = post)) } }
            PanelRow(Icons.trash, if (comment) T("Delete") else T("Delete post"), danger = true) { next = "delete" }
        } else {
            PanelRow(Icons.bellOff, T("Mute @{0}", post.user.username), detail = T("Their posts won't show in your feed.")) { close { app.act("mute", post.user, T("Muted @{0}", post.user.username)) } }
            PanelRow(Icons.flag, if (comment) T("Report") else T("Report post"), danger = true) { next = "report" }
        }
    }
    if (next == "delete") Confirm(if (comment) T("Delete this comment?") else T("Delete this post?"), if (comment) T("The comment is deleted for everyone. Replies to it no longer show here.") else T("The post, its photos and its likes are removed for everyone."), T("Delete"), onClose) {
        app.go {
            app.api.post<Answer>("/posts/${post.id}/delete")
            app.posts.remove(post.id)
            if (comment) app.dropped(post.id)
            app.say(if (comment) T("Comment deleted") else T("Post deleted"))
        }
    }
    if (next == "report") Report("/posts/${post.id}/report", onClose)
}

@Composable
fun Report(path: String, onClose: () -> Unit, evidence: String = "") {
    val app = LocalApp.current
    Panel(onClose, T("What's wrong?")) { close ->
        if (evidence.isNotEmpty()) Txt(T("The text of this message is shared with our moderators."), Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp), size = 14, color = look.soft)
        listOf("spam" to T("Spam or scam"), "abuse" to T("Harassment or hate"), "nsfw" to T("Sensitive or explicit content"), "violence" to T("Violence or threats"), "impersonation" to T("Impersonation"), "other" to T("Something else")).forEach { (reason, name) ->
            Row(Modifier.fillMaxWidth().tapRow { close { app.go { app.api.post<Answer>(path, "reason" to reason, "evidence" to evidence.ifEmpty { null }); app.say(T("Thank you. We'll review it.")) } } }.padding(horizontal = 24.dp, vertical = 15.dp)) {
                Txt(name, Modifier.weight(1f), size = 16, weight = 500)
                Glyph(Icons.forward, null, look.faint, 18)
            }
        }
    }
}

/** Mute, block and the like: one call, one short message. */
fun EmChat.act(what: String, person: Person, done: String, then: () -> Unit = {}) {
    go { api.post<Answer>("/users/${person.username}/$what"); say(done); then() }
}
