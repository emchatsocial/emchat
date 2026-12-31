package social.emchat.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import social.emchat.Clock
import social.emchat.Answer
import social.emchat.Attachment
import social.emchat.Feel
import social.emchat.LocalApp
import social.emchat.Message
import social.emchat.Outgoing
import social.emchat.Page
import social.emchat.Person
import social.emchat.Picked
import social.emchat.Read
import social.emchat.Room
import social.emchat.SealedFile
import social.emchat.T
import social.emchat.Vault
import social.emchat.cleanName
import social.emchat.clock
import social.emchat.dayName
import social.emchat.fileSize
import social.emchat.isPicture
import social.emchat.line
import social.emchat.sameDay
import social.emchat.say
import kotlin.math.roundToInt

@Composable
fun ChatScreen(page: Page.ChatPage) {
    val app = LocalApp.current
    val room = keep { Room(app, page.id) }
    val info = room.info
    val scroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var reply by remember { mutableStateOf<Message?>(null) }
    var edit by remember { mutableStateOf<Message?>(null) }
    var menu by remember { mutableStateOf<Message?>(null) }

    LaunchedEffect(room) {
        room.load()
        while (true) {
            delay(2500)
            if (app.active) runCatching { if (!room.loaded) room.load() else if (room.sync()) app.device.feel(Feel.TAP) }
        }
    }
    LaunchedEffect(app.vaultState, app.unlocks) { if (room.loaded) runCatching { room.reopen() } }
    LaunchedEffect(scroll) {
        snapshotFlow { (scroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= scroll.layoutInfo.totalItemsCount - 8 }.collect { if (it && room.loaded) runCatching { room.older() } }
    }
    LaunchedEffect(room.waiting.size, room.items.lastOrNull()?.id) { if (scroll.firstVisibleItemIndex < 4) scroll.animateScrollToItem(0) }

    val other = info?.other ?: page.person
    val title = if (info?.group == true) info.title.ifEmpty { T("Group") } else other?.name ?: page.title
    Column(Modifier.fillMaxSize()) {
        TopBar("", line = true, middle = {
            Row(Modifier.press(scale = .98f) { if (info?.group == true) app.nav.open(Page.GroupPage(page.id)) else other?.let { app.nav.open(Page.ProfilePage(it.username)) } }, verticalAlignment = Alignment.CenterVertically) {
                if (other != null) Avatar(other, 38.dp) else Face(info?.photo ?: page.photo, title, page.id, 38.dp)
                Column(Modifier.padding(start = 11.dp)) {
                    Txt(title, size = 16, weight = 650, lines = 1, line = 1.25f)
                    val below = when {
                        info?.group == true && room.sealed -> T("{0} members", info.members.size) + " · " + T("Encrypted")
                        info?.group == true -> T("{0} members", info.members.size)
                        room.sealed -> T("End-to-end encrypted")
                        else -> other?.let { "@" + it.username } ?: ""
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (room.sealed) Glyph(Icons.lock, null, look.good, 12, Modifier.padding(end = 4.dp).size(12.dp))
                        Txt(below, size = 12, color = look.soft, lines = 1, line = 1.3f)
                    }
                }
            }
        })
        if (app.vaultState == Vault.State.LOCKED) Banner(Icons.key, T("Encrypted messages are locked on this phone."), T("Unlock")) { app.nav.open(Page.EncryptionPage) }

        Box(Modifier.weight(1f)) {
            if (!room.loaded) Box(Modifier.fillMaxSize(), Alignment.Center) { if (room.error != null) Failed(room.error) { app.go { room.load() } } else Spin() }
            val list = room.items.toList().asReversed()
            val lastMine = list.firstOrNull { it.sender.id == app.me.id && it.kind != "system" && !it.deleted }
            LazyColumn(Modifier.fillMaxSize(), scroll, PaddingValues(horizontal = 12.dp, vertical = 12.dp), reverseLayout = true, verticalArrangement = Arrangement.Bottom) {
                items(room.waiting.toList().asReversed(), key = { "w${it.key}" }) { WaitingBubble(room, it) }
                itemsIndexed(list, key = { _, m -> m.id }) { i, message ->
                    val above = list.getOrNull(i + 1)
                    val below = list.getOrNull(i - 1)
                    Column(Modifier.animateItem(fadeInSpec = null)) {
                        if (above == null && !room.more || above != null && (!sameDay(above.at, message.at) || message.at - above.at > 3600)) {
                            Txt(if (above == null || !sameDay(above.at, message.at)) dayName(message.at) + ", " + clock(message.at) else clock(message.at), Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), size = 12, weight = 550, color = look.faint, align = TextAlign.Center)
                        }
                        if (message.kind == "system") Txt(message.sender.name + " " + message.body, Modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 6.dp), size = 13, color = look.faint, align = TextAlign.Center)
                        else Bubble(
                            room, message, info?.group == true,
                            first = !joins(above, message), last = !joins(message, below),
                            onReply = { edit = null; reply = message }, onHold = { app.device.feel(Feel.TAP); menu = message },
                        ) { id -> list.indexOfFirst { it.id == id }.let { if (it >= 0) scope.launch { scroll.animateScrollToItem(it + room.waiting.size) } } }
                        if (message === lastMine && room.waiting.isEmpty() && below == null) Txt(
                            if (room.seen >= message.at) T("Seen") else T("Sent"), Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp), size = 12, color = look.faint, align = TextAlign.End,
                        )
                    }
                }
                if (room.more) item { Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { Spin() } }
                else if (room.loaded) item { Start(title, other, info?.photo.orEmpty(), page.id, room) }
            }
            val far by remember { derivedStateOf { scroll.firstVisibleItemIndex > 8 } }
            this@Column.AnimatedVisibility(far, Modifier.align(Alignment.BottomEnd).padding(14.dp)) {
                Tool(Icons.down, T("Newest messages"), back = look.raised, size = 20) { scope.launch { scroll.scrollToItem(3); scroll.animateScrollToItem(0) } }
            }
        }

        val block = info?.block.orEmpty()
        when {
            info?.request == true -> RequestBar(title, info.group, { app.go { app.api.post<Answer>("/chats/${page.id}/accept"); room.load() } }) { app.go { app.api.post<Answer>("/chats/${page.id}/decline"); app.nav.back() } }
            block == "you" -> Closed(T("You blocked this account."), T("Unblock")) { other?.let { app.act("unblock", it, T("Unblocked @{0}", it.username)) { app.go { room.load() } } } }
            block == "them" -> Closed(T("You can't send messages to this account."), null) {}
            else -> Writer(room, reply, edit, { reply = null; edit = null })
        }
    }
    menu?.let { MessageMenu(room, it, { menu = null }, { reply = it; edit = null }) { edit = it; reply = null } }
}

/** Messages close together from the same person look like one group. */
private fun joins(a: Message?, b: Message?) = a != null && b != null && a.kind != "system" && b.kind != "system" && a.sender.id == b.sender.id && b.at - a.at < 300

@Composable
private fun Start(title: String, other: Person?, photo: String, id: Long, room: Room) {
    val app = LocalApp.current
    Column(Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (other != null) Avatar(other, 84.dp) { app.nav.open(Page.ProfilePage(other.username)) } else Face(photo, title, id, 84.dp)
        Txt(title, Modifier.padding(top = 14.dp), size = 20, weight = 680, align = TextAlign.Center)
        val missing = room.withoutKey
        val text = when {
            !app.me.e2e || missing == null -> ""
            missing.isEmpty() -> T("Messages and photos here are end-to-end encrypted. Only the people in this chat can read them.")
            else -> T("Not end-to-end encrypted yet: {0} hasn't opened EMChat since encryption was added.", missing.joinToString { "@$it" })
        }
        if (text.isNotEmpty()) Txt(text, Modifier.padding(top = 8.dp), size = 14, color = look.soft, align = TextAlign.Center)
    }
}

@Composable
private fun Banner(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(look.card).padding(start = 18.dp, end = 12.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, null, look.soft, 20)
        Txt(text, Modifier.weight(1f).padding(horizontal = 12.dp), size = 14)
        Quiet(action, small = true, onClick = onClick)
    }
}

// ------------------------------------------------------------------ one message

@Composable
private fun Bubble(room: Room, message: Message, group: Boolean, first: Boolean, last: Boolean, onReply: () -> Unit, onHold: () -> Unit, onQuote: (Long) -> Unit) {
    val app = LocalApp.current
    val mine = message.sender.id == app.me.id
    val scope = rememberCoroutineScope()
    val pull = remember { Animatable(0f) }
    val read = room.read[message.id]
    val clear = read as? Read.Clear
    Box(
        Modifier.fillMaxWidth().padding(top = if (first) 9.dp else 2.dp).pointerInput(message.id) {
            var told = false
            detectHorizontalDragGestures(
                onDragStart = { told = false },
                onDragCancel = { scope.launch { pull.animateTo(0f) } },
                onDragEnd = { if (pull.value > 52.dp.toPx()) onReply(); scope.launch { pull.animateTo(0f, spring(dampingRatio = .75f, stiffness = 500f)) } },
            ) { change, by ->
                change.consume()
                scope.launch { pull.snapTo((pull.value + by * .7f).coerceIn(0f, 76.dp.toPx())) }
                if (!told && pull.value > 52.dp.toPx()) { told = true; app.device.feel(Feel.TAP) }
            }
        },
    ) {
        Glyph(Icons.reply, null, look.soft, 20, Modifier.align(Alignment.CenterStart).padding(start = 8.dp).graphicsLayer { alpha = (pull.value / 52.dp.toPx()).coerceIn(0f, 1f) }.size(20.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().offset { IntOffset(pull.value.roundToInt(), 0) }) {
            val widest = maxWidth * .78f
            Row(Modifier.align(if (mine) Alignment.CenterEnd else Alignment.CenterStart), verticalAlignment = Alignment.Bottom) {
                if (group && !mine) Box(Modifier.width(38.dp)) { if (last) Avatar(message.sender, 30.dp) { app.nav.open(Page.ProfilePage(message.sender.username)) } }
                Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                    if (group && !mine && first) Txt(message.sender.name, Modifier.padding(start = 13.dp, bottom = 3.dp), size = 12, weight = 600, color = look.soft, lines = 1)
                    val text = when {
                        message.deleted -> T("Message deleted")
                        clear != null -> clear.text
                        read is Read.Closed -> read.why.say()
                        else -> "…"
                    }
                    val dim = message.deleted || clear == null
                    val ink = if (mine) look.onMine else look.text
                    if (!message.deleted) message.reply?.let { Quoted(room, it, mine, widest) { onQuote(it.id) } }
                    if (!message.deleted && clear != null) message.files.forEachIndexed { i, file -> FileView(room, message, file, clear.files.getOrNull(i), widest, onHold) }
                    if (text.isNotEmpty()) {
                        if (!dim && isEmoji(text)) Txt(text, Modifier.press(hold = onHold) {}.padding(vertical = 2.dp, horizontal = 4.dp), size = 44, line = 1.15f)
                        else Box(
                            Modifier.widthIn(max = widest).press(scale = .985f, hold = onHold) { if (read is Read.Closed && app.vaultState == Vault.State.LOCKED) app.nav.open(Page.EncryptionPage) }
                                .clip(bubble(mine, first, last)).background(if (dim) look.card else if (mine) look.mine else look.raised).padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            if (dim) Txt(text, size = 15, color = look.faint) else Txt(rich(text, if (mine) Color.White else look.accent), size = 16, color = ink, line = 1.34f)
                        }
                    }
                    if (message.edited && !message.deleted) Txt(T("Edited"), Modifier.padding(horizontal = 10.dp, vertical = 2.dp), size = 11, color = look.faint)
                }
            }
        }
    }
}

private fun bubble(mine: Boolean, first: Boolean, last: Boolean): RoundedCornerShape {
    val big = 20.dp
    val small = 6.dp
    return if (mine) RoundedCornerShape(big, if (first) big else small, if (last) big else small, big) else RoundedCornerShape(if (first) big else small, big, big, if (last) big else small)
}

private fun isEmoji(text: String): Boolean {
    if (text.length > 24) return false
    var signs = 0
    var i = 0
    while (i < text.length) {
        // Most emoji are two characters that only mean something together
        val pair = text[i].isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()
        val c = if (pair) 0x10000 + ((text[i].code - 0xD800) shl 10) + (text[i + 1].code - 0xDC00) else text[i].code
        i += if (pair) 2 else 1
        when {
            c == 0x200D || c == 0xFE0F || c in 0x1F3FB..0x1F3FF -> {}
            c >= 0x1F000 || c in 0x2600..0x27BF || c in 0x2B00..0x2BFF -> signs++
            c == 0x20 -> {}
            else -> return false
        }
    }
    return signs in 1..6
}

@Composable
private fun Quoted(room: Room, quote: social.emchat.Quote, mine: Boolean, widest: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val app = LocalApp.current
    Row(Modifier.padding(bottom = 2.dp).widthIn(max = widest).press(onClick = onClick).clip(RoundedCornerShape(16.dp)).background(look.card).padding(10.dp)) {
        Box(Modifier.padding(end = 9.dp).size(3.dp, 32.dp).clip(CircleShape).background(if (mine) look.mine else look.pressed))
        Column {
            Txt(if (quote.sender == app.me.id) T("You") else quote.name, size = 12, weight = 640, color = look.soft, lines = 1)
            Txt(if (quote.deleted) T("Message deleted") else room.read[quote.id].line(), size = 13, color = look.soft, lines = 1)
        }
    }
}

@Composable
private fun FileView(room: Room, message: Message, file: Attachment, lock: SealedFile?, widest: androidx.compose.ui.unit.Dp, onHold: () -> Unit) {
    val app = LocalApp.current
    val mime = lock?.m ?: file.mime
    val name = cleanName(lock?.n ?: file.name).ifEmpty { T("File") }
    val photo = mime.startsWith("image/") && mime != "image/svg+xml"
    val w = lock?.w ?: file.w
    val h = lock?.h ?: file.h
    val bytes by produceState(if (photo) app.blobs[file.url] else null, file.url) { if (photo && value == null) runCatching { value = room.fetch(file, lock) } }
    // What only claims to be a photo, or is far too large to be shown, stays a file that can be saved
    if (photo && remember(bytes) { bytes?.let(::isPicture) != false }) {
        val ratio = if (w > 0 && h > 0) (w.toFloat() / h).coerceIn(.62f, 1.9f) else 1f
        Box(
            Modifier.padding(bottom = 3.dp).width(if (ratio < .9f) widest * .72f else widest * .9f).aspectRatio(ratio).press(scale = .98f, hold = onHold) { bytes?.let { app.nav.open(Page.ViewerPage(listOf(it), 0, listOf(name))) } }
                .clip(RoundedCornerShape(20.dp)).background(look.raised),
            Alignment.Center,
        ) { if (bytes == null) Spin() else Picture(bytes, name, Modifier.fillMaxSize()) }
    } else {
        var busy by remember { mutableStateOf(false) }
        Row(
            Modifier.padding(bottom = 3.dp).widthIn(max = widest).press(hold = onHold) {
                if (!busy) { busy = true; app.go(onError = { busy = false }) { val data = room.fetch(file, lock); if (app.device.keep(name, mime.ifEmpty { "application/octet-stream" }, data)) app.say(app.device.savedFile); busy = false } }
            }.clip(RoundedCornerShape(20.dp)).background(look.raised).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(look.pressed), Alignment.Center) { if (busy) Spin() else Glyph(Icons.file, null, look.text, 21) }
            Column(Modifier.padding(start = 12.dp, end = 6.dp)) {
                Txt(name, weight = 580, lines = 1)
                Txt(fileSize(if (lock != null && lock.s > 0) lock.s else file.size), size = 13, color = look.soft)
            }
        }
    }
}

@Composable
private fun WaitingBubble(room: Room, out: Outgoing) {
    var ask by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalAlignment = Alignment.End) {
        out.files.forEach { file ->
            if (file.isPhoto) Picture(file.bytes, file.name, Modifier.padding(bottom = 3.dp).width(210.dp).aspectRatio(if (file.w > 0 && file.h > 0) (file.w.toFloat() / file.h).coerceIn(.62f, 1.9f) else 1f).graphicsLayer { alpha = .6f }.clip(RoundedCornerShape(20.dp)))
            else Txt(file.name, Modifier.padding(bottom = 3.dp).clip(RoundedCornerShape(20.dp)).background(look.raised).padding(14.dp), color = look.soft, lines = 1)
        }
        if (out.text.isNotEmpty()) Box(Modifier.widthIn(max = 290.dp).press { if (out.failed) ask = true }.graphicsLayer { alpha = .62f }.clip(RoundedCornerShape(20.dp)).background(look.mine).padding(horizontal = 14.dp, vertical = 9.dp)) { Txt(out.text, size = 16, color = look.onMine, line = 1.34f) }
        Txt(if (out.failed) T("Not sent. Tap for options.") else T("Sending"), Modifier.press { if (out.failed) ask = true }.padding(top = 4.dp, end = 6.dp), size = 12, color = if (out.failed) look.bad else look.faint)
    }
    if (ask) Panel({ ask = false }) { close ->
        PanelRow(Icons.send, T("Send again")) { close { room.push(out) } }
        PanelRow(Icons.trash, T("Remove"), danger = true) { close { room.waiting.remove(out) } }
    }
}

@Composable
private fun MessageMenu(room: Room, message: Message, onClose: () -> Unit, onReply: () -> Unit, onEdit: () -> Unit) {
    val app = LocalApp.current
    val mine = message.sender.id == app.me.id
    val clear = room.read[message.id] as? Read.Clear
    var next by remember { mutableStateOf("") }
    if (next.isEmpty()) Panel(onClose) { close ->
        Txt(dayName(message.at) + ", " + clock(message.at), Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp), size = 13, color = look.faint)
        if (!message.deleted && clear != null) {
            PanelRow(Icons.reply, T("Reply")) { close(onReply) }
            if (clear.text.isNotEmpty()) PanelRow(Icons.copy, T("Copy text")) { close { app.device.copy(clear.text); app.say(T("Text copied")) } }
            if (mine && Clock.now() - message.at < app.me.limits.edit_seconds && clear.text.isNotEmpty()) PanelRow(Icons.edit, T("Edit")) { close(onEdit) }
        }
        PanelRow(Icons.trash, T("Delete for me"), danger = true) { close { app.go { room.delete(message, false) } } }
        if (mine && !message.deleted) PanelRow(Icons.trash, T("Delete for everyone"), danger = true) { close { app.go { room.delete(message, true) } } }
        if (!mine && !message.deleted) PanelRow(Icons.flag, T("Report message"), danger = true) { next = "report" }
    }
    if (next == "report") Report("/chats/${room.id}/messages/${message.id}/report", onClose, if (clear?.sealed == true) clear.text else "")
}

// ------------------------------------------------------------------ writing

@Composable
private fun Writer(room: Room, reply: Message?, edit: Message?, onDone: () -> Unit) {
    val app = LocalApp.current
    var text by rememberSaveable { mutableStateOf("") }
    val files = remember { mutableStateListOf<Picked>() }
    var attach by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(edit) { if (edit != null) { text = (room.read[edit.id] as? Read.Clear)?.text.orEmpty(); runCatching { focus.requestFocus() } } }
    LaunchedEffect(reply) { if (reply != null) runCatching { focus.requestFocus() } }
    val ready = text.isNotBlank() || files.isNotEmpty()

    Column(Modifier.background(look.page).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)).padding(horizontal = 8.dp, vertical = 8.dp)) {
        val about = edit ?: reply
        if (about != null) Row(Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(if (edit != null) Icons.edit else Icons.reply, null, look.accent, 18)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Txt(if (edit != null) T("Edit message") else if (about.sender.id == app.me.id) T("Reply to yourself") else T("Reply to {0}", about.sender.name), size = 13, weight = 620, lines = 1)
                Txt(room.read[about.id].line(), size = 13, color = look.soft, lines = 1)
            }
            Tool(Icons.close, T("Cancel"), color = look.soft, size = 18, box = 36.dp) { if (edit != null) text = ""; onDone() }
        }
        if (files.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 6.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
            files.forEachIndexed { i, file ->
                Box(Modifier.size(84.dp).clip(RoundedCornerShape(16.dp)).background(look.raised), Alignment.Center) {
                    if (file.isPhoto) Picture(file.bytes, file.name, Modifier.fillMaxSize()) else Txt(file.name, Modifier.padding(8.dp), size = 11, lines = 3, align = TextAlign.Center)
                    Tool(Icons.close, T("Remove"), Modifier.align(Alignment.TopEnd).padding(4.dp), Color.White, Color(0x99000000), 12, 24.dp) { files.removeAt(i) }
                }
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            if (edit == null) Tool(Icons.plus, T("Attach"), color = look.text, back = look.raised, size = 20) { attach = true }
            BasicTextField(text, { text = it.take(4000) }, Modifier.weight(1f).padding(horizontal = 8.dp).focusRequester(focus), textStyle = type(16), maxLines = 6, cursorBrush = SolidColor(look.accent), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)) { field ->
                Box(Modifier.clip(RoundedCornerShape(22.dp)).background(look.raised).heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 10.dp), Alignment.CenterStart) {
                    if (text.isEmpty()) Txt(T("Message"), size = 16, color = look.faint, lines = 1)
                    field()
                }
            }
            Tool(if (edit != null) Icons.check else Icons.send, T("Send"), color = if (ready) look.onMine else look.faint, back = if (ready) look.mine else look.raised, size = 20, enabled = ready) {
                if (edit != null) {
                    val new = text
                    text = ""; onDone()
                    app.go(onError = { text = new }) { room.edit(edit, new) }
                } else {
                    room.send(text, files.toList(), reply)
                    text = ""; files.clear(); onDone()
                }
            }
        }
    }
    if (attach) Panel({ attach = false }) { close ->
        val room = app.me.limits.message_files - files.size
        PanelRow(Icons.image, T("Photos")) { close { app.go { if (room > 0) files.addAll(app.device.pickPhotos(room)) } } }
        PanelRow(Icons.file, T("File")) { close { app.go { if (room > 0) app.device.pickFile()?.let { if (it.bytes.size > 40_000_000) app.say(T("That file is too large. The limit is 40 MB.")) else files.add(it) } } } }
    }
}

@Composable
private fun RequestBar(name: String, group: Boolean, onAccept: () -> Unit, onDecline: () -> Unit) {
    Column(Modifier.background(look.card).windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp)) {
        Txt(if (group) T("You've been added to {0}", name) else T("{0} wants to message you", name), size = 17, weight = 650)
        Txt(if (group) T("Accept to join the conversation.") else T("They won't know you've read this until you accept."), Modifier.padding(top = 4.dp, bottom = 16.dp), size = 14, color = look.soft)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Quiet(T("Delete"), Modifier.weight(1f), look.bad, onClick = onDecline)
            Cta(T("Accept"), Modifier.weight(1f), onClick = onAccept)
        }
    }
}

@Composable
private fun Closed(text: String, action: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(look.card).windowInsetsPadding(WindowInsets.navigationBars).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Txt(text, color = look.soft, align = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(10.dp)); Quiet(action, small = true, onClick = onClick) }
    }
}
