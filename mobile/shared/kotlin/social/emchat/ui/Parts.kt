package social.emchat.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import social.emchat.EmChat
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.Person
import social.emchat.T

/** A tap that answers at once: the thing gives a little under the finger. */
fun Modifier.press(enabled: Boolean = true, scale: Float = .97f, hold: (() -> Unit)? = null, role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val size by animateFloatAsState(if (pressed) scale else 1f, spring(dampingRatio = .7f, stiffness = 900f))
    graphicsLayer { scaleX = size; scaleY = size }
        .combinedClickable(source, null, enabled, role = role, onLongClick = hold, onClick = onClick)
}

/** A row that lights up while it is pressed. */
fun Modifier.tapRow(hold: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shade by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 40 else 220))
    background(look.raised.copy(alpha = shade * look.raised.alpha)).combinedClickable(source, null, role = Role.Button, onLongClick = hold, onClick = onClick)
}

@Composable
fun Cta(text: String, modifier: Modifier = Modifier, busy: Boolean = false, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    val on = enabled || busy
    val back by animateColorAsState(if (!on) look.raised else if (danger) look.bad else look.action, tween(180))
    val ink by animateColorAsState(if (!on) look.faint else if (danger) Color.White else look.onAction, tween(180))
    Box(
        modifier.press(enabled && !busy, onClick = onClick).clip(RoundedCornerShape(18.dp)).background(back).heightIn(min = 54.dp).padding(horizontal = 22.dp),
        Alignment.Center,
    ) { if (busy) Spin(ink) else Txt(text, size = 16, weight = 650, color = ink, lines = 1) }
}

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, color: Color = look.text, small: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier.press(onClick = onClick).clip(RoundedCornerShape(if (small) 12.dp else 18.dp)).background(look.raised)
            .heightIn(min = if (small) 36.dp else 54.dp).padding(horizontal = if (small) 16.dp else 22.dp),
        Alignment.Center,
    ) { Txt(text, size = if (small) 14 else 16, weight = 600, color = color, lines = 1) }
}

@Composable
fun Tool(icon: ImageVector, label: String, modifier: Modifier = Modifier, color: Color = look.text, back: Color = Color.Transparent, size: Int = 24, box: Dp = 44.dp, enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.size(box).press(enabled, .88f, onClick = onClick).clip(CircleShape).background(back), Alignment.Center) {
        Glyph(icon, label, if (enabled) color else color.copy(alpha = .35f), size)
    }
}

@Composable
fun Spin(color: Color = look.soft, size: Dp = 22.dp) = CircularProgressIndicator(Modifier.size(size), color, 2.2.dp)

@Composable
fun Line(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(1.dp).background(look.line))

@Composable
fun Picture(source: Any?, label: String?, modifier: Modifier = Modifier, fit: ContentScale = ContentScale.Crop) {
    val app = LocalApp.current
    AsyncImage(if (source is String) app.api.link(source) else source, label, modifier, contentScale = fit)
}

private val tones = listOf(
    Color(0xFF4A67B5) to Color(0xFF263868), Color(0xFF3F8C86) to Color(0xFF1C4848), Color(0xFF9A6A4B) to Color(0xFF4D3223),
    Color(0xFF7D5B9B) to Color(0xFF3E2B52), Color(0xFF5D8A54) to Color(0xFF2C4628), Color(0xFFA05568) to Color(0xFF502833),
)

@Composable
fun Avatar(person: Person, size: Dp = 42.dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) = Face(person.avatar, person.name.ifEmpty { person.username }, person.id, size, modifier, onClick)

@Composable
fun Face(photo: String, name: String, id: Long, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val tone = tones[(id % tones.size).toInt()]
    Box(
        modifier.size(size).then(if (onClick != null) Modifier.press(scale = .92f, onClick = onClick) else Modifier).clip(CircleShape)
            .background(Brush.linearGradient(listOf(tone.first, tone.second))),
        Alignment.Center,
    ) {
        val letters = name.trim().split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase()
        Txt(letters, size = (size.value * .36f).toInt().coerceAtLeast(9), weight = 650, color = Color.White.copy(alpha = .92f), lines = 1, line = 1f)
        if (photo.isNotEmpty()) Picture(photo, name, Modifier.fillMaxSize())
    }
}

/** Text with working links, @names and #tags, by the same rules as the website. */
@Composable
fun rich(text: String, accent: Color = look.accent): AnnotatedString {
    val app = LocalApp.current
    return remember(text, accent) { rich(app, text, accent) }
}

private val PIECES = Regex("https?://[^\\s<]+|(?<![a-zA-Z0-9_/])@([a-zA-Z0-9_]{1,30})|(?<=^|\\s)#[a-zA-Z0-9_]{1,40}")

private fun rich(app: EmChat, text: String, accent: Color) = buildAnnotatedString {
    val style = TextLinkStyles(SpanStyle(accent, fontWeight = FontWeight.Medium))
    var from = 0
    PIECES.findAll(text).take(100).forEach { m -> // each link costs time: thousands of them would freeze the app
        append(text.substring(from, m.range.first))
        when {
            m.value.startsWith("@") -> pushLink(LinkAnnotation.Clickable(m.value, style) { app.nav.open(Page.ProfilePage(m.groupValues[1])) })
            m.value.startsWith("#") -> pushStyle(SpanStyle(accent))
            else -> pushLink(LinkAnnotation.Clickable(m.value, style) { app.device.open(m.value) })
        }
        append(if (m.value.startsWith("http")) m.value.replace(Regex("^https?://(www\\.)?"), "") else m.value)
        pop()
        from = m.range.last + 1
    }
    append(text.substring(from))
}

/** The bar at the top of an opened screen. */
@Composable
fun TopBar(title: String, modifier: Modifier = Modifier, line: Boolean = false, close: Boolean = false, onBack: (() -> Unit)? = null, middle: (@Composable () -> Unit)? = null, tools: @Composable RowScope.() -> Unit = {}) {
    val app = LocalApp.current
    Column(modifier.background(look.page).windowInsetsPadding(WindowInsets.statusBars)) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Tool(if (close) Icons.close else Icons.back, if (close) T("Close") else T("Back"), onClick = { if (onBack != null) onBack() else app.nav.back() })
            Box(Modifier.weight(1f).padding(horizontal = 6.dp)) { if (middle != null) middle() else Txt(title, size = 18, weight = 650, lines = 1) }
            tools()
        }
        if (line) Line()
    }
}

/** The red number on a button. */
@Composable
fun BoxScope.Count(count: Int) {
    if (count > 0) Box(Modifier.align(Alignment.Center).offset(x = 11.dp, y = (-10).dp).height(17.dp).clip(CircleShape).background(look.like).padding(horizontal = 5.dp), Alignment.Center) {
        Txt(if (count > 99) "99+" else "$count", size = 11, weight = 700, color = Color.White, line = 1f)
    }
}

/** The large title of a main tab. */
@Composable
fun BigTitle(text: String, modifier: Modifier = Modifier, tools: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 20.dp, end = 10.dp, top = 10.dp, bottom = 6.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(text, Modifier.weight(1f), size = 28, weight = 700, lines = 1, line = 1.2f)
        tools()
    }
}

@Composable
fun Entry(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    single: Boolean = true,
    limit: Int = 0,
    error: Boolean = false,
    options: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
    show: VisualTransformation = VisualTransformation.None,
    end: @Composable () -> Unit = {},
) {
    Column(modifier) {
        if (label != null) Row(Modifier.padding(start = 4.dp, bottom = 7.dp, end = 4.dp)) {
            Txt(label, Modifier.weight(1f), size = 13, weight = 550, color = look.soft)
            if (limit > 0 && value.length > limit * .8) Txt("${value.length}/$limit", size = 12, color = if (value.length >= limit) look.bad else look.faint)
        }
        BasicTextField(
            value, { onChange(if (limit > 0) it.take(limit) else it) }, Modifier.fillMaxWidth(),
            textStyle = type(16), singleLine = single, minLines = if (single) 1 else 3, cursorBrush = SolidColor(look.accent),
            keyboardOptions = options, keyboardActions = actions, visualTransformation = show,
        ) { field ->
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(look.raised).then(if (error) Modifier.border(1.5.dp, look.bad, RoundedCornerShape(16.dp)) else Modifier)
                    .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = if (single) 0.dp else 14.dp),
                verticalAlignment = if (single) Alignment.CenterVertically else Alignment.Top,
            ) {
                if (icon != null) Glyph(icon, null, look.faint, 20, Modifier.padding(end = 10.dp).size(20.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Txt(hint, size = 16, color = look.faint, lines = if (single) 1 else 3)
                    field()
                }
                end()
            }
        }
    }
}

/** What an empty list says. */
@Composable
fun Nothing(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier, action: @Composable ColumnScope.() -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(horizontal = 44.dp, vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(look.raised), Alignment.Center) { Glyph(icon, null, look.soft, 30) }
        Txt(title, Modifier.padding(top = 20.dp), size = 18, weight = 650, align = TextAlign.Center)
        Txt(text, Modifier.padding(top = 6.dp, bottom = 20.dp), size = 15, color = look.soft, align = TextAlign.Center)
        action()
    }
}

@Composable
fun Failed(text: String?, modifier: Modifier = Modifier, retry: () -> Unit) =
    Nothing(Icons.info, T("Couldn't load this"), text ?: "", modifier) { Quiet(T("Try again"), small = true, onClick = retry) }

/** A soft moving shade where content is about to appear. */
@Composable
fun Bone(modifier: Modifier, shape: Shape = RoundedCornerShape(10.dp)) {
    val glow by rememberInfiniteTransition().animateFloat(.45f, 1f, infiniteRepeatable(tween(850), RepeatMode.Reverse))
    Box(modifier.graphicsLayer { alpha = glow }.clip(shape).background(look.raised))
}

@Composable
fun BoneRow(face: Dp = 46.dp) = Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
    Bone(Modifier.size(face), CircleShape)
    Column(Modifier.padding(start = 14.dp), Arrangement.spacedBy(8.dp)) {
        Bone(Modifier.width(140.dp).height(13.dp))
        Bone(Modifier.width(210.dp).height(12.dp))
    }
}

/** A panel that slides up from the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Panel(onClose: () -> Unit, title: String? = null, content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    // Also runs when the panel is already on its way out, so a tap is never lost
    val close: (() -> Unit) -> Unit = { then -> if (!closing) { closing = true; scope.launch { try { state.hide() } finally { onClose(); then() } } } }
    ModalBottomSheet(
        onClose, sheetState = state, containerColor = look.card, contentColor = look.text, scrimColor = Color.Black.copy(alpha = .55f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 8.dp).size(38.dp, 4.dp).clip(CircleShape).background(look.pressed)) },
    ) {
        if (title != null) Txt(title, Modifier.padding(horizontal = 24.dp, vertical = 10.dp), size = 19, weight = 650)
        content(close)
        Spacer(Modifier.height(14.dp).windowInsetsPadding(WindowInsets.navigationBars))
    }
}

@Composable
fun PanelRow(icon: ImageVector, text: String, danger: Boolean = false, detail: String? = null, end: @Composable () -> Unit = {}, onClick: () -> Unit) {
    val color = if (danger) look.bad else look.text
    Row(Modifier.fillMaxWidth().tapRow(onClick = onClick).padding(horizontal = 24.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, null, color, 22)
        Column(Modifier.weight(1f).padding(start = 18.dp)) {
            Txt(text, size = 16, weight = 500, color = color)
            if (detail != null) Txt(detail, size = 13, color = look.soft)
        }
        end()
    }
}

/** Asks before something that can't be undone. */
@Composable
fun Confirm(title: String, text: String, action: String, onClose: () -> Unit, danger: Boolean = true, onYes: () -> Unit) = Panel(onClose) { close ->
    Column(Modifier.padding(horizontal = 24.dp)) {
        Txt(title, Modifier.padding(top = 10.dp), size = 20, weight = 680)
        Txt(text, Modifier.padding(top = 8.dp, bottom = 22.dp), color = look.soft)
        Cta(action, Modifier.fillMaxWidth(), danger = danger) { close(onYes) }
        Quiet(T("Cancel"), Modifier.fillMaxWidth().padding(top = 10.dp)) { close {} }
    }
}

/** The short message that appears above everything for a moment. */
@Composable
fun Note(text: String?, modifier: Modifier = Modifier) {
    val last = remember { arrayOf("") }
    if (text != null) last[0] = text
    AnimatedVisibility(text != null, modifier, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
        Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 20.dp, vertical = 12.dp).clip(RoundedCornerShape(16.dp)).background(look.action).padding(horizontal = 18.dp, vertical = 13.dp)) {
            Txt(last[0], size = 14, weight = 550, color = look.onAction)
        }
    }
}

@Composable
fun FollowButton(person: Person, onChange: (String) -> Unit, modifier: Modifier = Modifier, small: Boolean = true, back: Boolean = false) {
    val app = LocalApp.current
    if (person.self || person.id == app.me.id) return
    val on = person.follow != "none"
    val text = when (person.follow) { "accepted" -> T("Following"); "pending" -> T("Requested"); else -> if (back) T("Follow back") else T("Follow") }
    val tap: () -> Unit = {
        app.device.feel(social.emchat.Feel.TAP)
        val before = person.follow
        onChange(if (on) "none" else "accepted")
        app.go(onError = { onChange(before) }) { onChange(app.api.post<social.emchat.Answer>("/users/${person.username}/" + if (on) "unfollow" else "follow").status) }
    }
    Box(
        modifier.press(onClick = tap).clip(RoundedCornerShape(if (small) 12.dp else 16.dp)).background(if (on) look.raised else look.action)
            .heightIn(min = if (small) 36.dp else 46.dp).padding(horizontal = if (small) 16.dp else 20.dp),
        Alignment.Center,
    ) { Txt(text, size = if (small) 14 else 15, weight = 620, color = if (on) look.text else look.onAction, lines = 1) }
}

@Composable
fun PersonRow(person: Person, detail: String = "@" + person.username, padding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 9.dp), onClick: () -> Unit, end: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().tapRow(onClick = onClick).padding(padding), verticalAlignment = Alignment.CenterVertically) {
        Avatar(person, 48.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Txt(person.name, weight = 600, size = 16, lines = 1)
            Txt(detail, size = 14, color = look.soft, lines = 1)
        }
        end()
    }
}
