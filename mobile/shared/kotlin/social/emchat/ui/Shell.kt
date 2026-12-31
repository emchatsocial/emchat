package social.emchat.ui

import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import social.emchat.Alert
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.crossfade
import kotlinx.coroutines.launch
import social.emchat.EmChat
import social.emchat.Entry
import social.emchat.Feel
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.T
import social.emchat.Tab

/** What a screen has loaded. Tabs keep theirs while the app is open, other screens until they close. */
val LocalBag = staticCompositionLocalOf<HashMap<String, Any>> { HashMap() }

@Composable
inline fun <reified T : Any> keep(name: String = T::class.simpleName!!, make: () -> T): T {
    val bag = LocalBag.current
    return bag.getOrPut(name, make) as T
}

/** The whole app. */
@Composable
fun EmChatApp(app: EmChat) {
    setSingletonImageLoaderFactory { ImageLoader.Builder(it).crossfade(220).build() }
    val dark = when (app.prefs.theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    // Signing in and looking at photos are always dark, whatever the theme
    val night = dark || app.stage != EmChat.Stage.IN || app.nav.stack.lastOrNull()?.page is Page.ViewerPage
    SideEffect { app.device.bars(night) }
    LaunchedEffect(app) { app.start() }
    CompositionLocalProvider(LocalApp provides app) {
        EmTheme(dark, app.device.font, app.prefs.textScale) {
            Box(Modifier.fillMaxSize().background(look.page)) {
                Crossfade(if (app.stage == EmChat.Stage.PIN) EmChat.Stage.SIGNED_OUT else app.stage, animationSpec = tween(350)) {
                    when (it) {
                        EmChat.Stage.STARTING -> Box(Modifier.fillMaxSize(), Alignment.Center) { Spin() }
                        EmChat.Stage.SIGNED_OUT, EmChat.Stage.PIN -> SignIn()
                        // Gone at once when signed out: only an empty page fades away, nothing of the account
                        EmChat.Stage.IN -> if (app.stage == EmChat.Stage.IN) Inside()
                    }
                }
                Note(app.note, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

@Composable
private fun Inside() {
    val app = LocalApp.current
    val nav = app.nav
    val saved = rememberSaveableStateHolder()
    val shown = remember { mutableStateMapOf<Entry, Animatable<Float, *>>() }
    LaunchedEffect(Unit) { app.watch() }
    // The keyboard belongs to the screen it was opened on
    val focus = LocalFocusManager.current
    LaunchedEffect(nav.stack.size, nav.leaving, nav.tab) { focus.clearFocus() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        /** How far the screen above has moved in: 0 hidden, 1 covering everything. */
        fun cover(index: Int): Float {
            val above = nav.stack.getOrNull(index) ?: return 0f
            return if (above.page.side) shown[above]?.let { it.value as Float } ?: 0f else 0f
        }

        Box(Modifier.fillMaxSize().silent(nav.stack.isNotEmpty()).graphicsLayer { translationX = -cover(0) * width * .28f }) { Tabs(saved) }

        nav.stack.forEachIndexed { index, entry ->
            key(entry) {
                val move = remember { Animatable(0f) }
                SideEffect { shown[entry] = move }
                LaunchedEffect(nav.leaving === entry) {
                    if (nav.leaving === entry) {
                        move.animateTo(0f, tween(if (entry.page is Page.ViewerPage) 180 else 260))
                        shown.remove(entry)
                        nav.left(entry)
                    } else {
                        move.animateTo(1f, spring(dampingRatio = 1f, stiffness = 420f))
                    }
                }
                // Only the top two screens are drawn; the ones below keep what they have loaded.
                if (index >= nav.stack.size - 2) {
                    Box(
                        Modifier.fillMaxSize().silent(index < nav.stack.lastIndex).graphicsLayer {
                            val p = move.value
                            when {
                                entry.page is Page.ViewerPage -> alpha = p
                                entry.page.side -> { translationX = (1 - p) * width - cover(index + 1) * width * .28f; shadowElevation = 24f }
                                else -> translationY = (1 - p) * height
                            }
                        }.background(if (entry.page is Page.ViewerPage) Color.Black else look.page),
                    ) {
                        CompositionLocalProvider(LocalBag provides entry.bag) { saved.SaveableStateProvider(entry.hashCode()) { if (entry.page is Page.ViewerPage) Show(entry.page) else Middle { Show(entry.page) } } }
                        if (entry.page.side) EdgeSwipe(width, move, nav::back) { nav.left(entry); shown.remove(entry) }
                    }
                }
            }
        }
        app.device.Back(nav.stack.isNotEmpty() || nav.tab != Tab.HOME) { if (!nav.back()) nav.tab = Tab.HOME }
    }
}

/** On tablets and sideways phones everything stays in a column that is comfortable to read. */
@Composable
fun Middle(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize(), Alignment.TopCenter) { Box(Modifier.widthIn(max = 620.dp).fillMaxSize()) { content() } }

/** Screens underneath are left out of what a screen reader reads aloud. */
private fun Modifier.silent(covered: Boolean) = if (covered) clearAndSetSemantics { testTag = "covered" } else this

private val Page.side get() = this !is Page.ComposePage && this !is Page.ViewerPage

/** Drag from the left edge to go back, following the finger. */
@Composable
private fun EdgeSwipe(width: Float, move: Animatable<Float, *>, onBack: () -> Boolean, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    @Suppress("UNCHECKED_CAST") val m = move as Animatable<Float, androidx.compose.animation.core.AnimationVector1D>
    Box(
        Modifier.fillMaxHeight().width(22.dp).pointerInput(Unit) {
            var speed = 0f
            detectHorizontalDragGestures(
                onDragEnd = { scope.launch { if (m.value < .62f || speed > 14f) { m.animateTo(0f, tween(160)); onDone() } else m.animateTo(1f, spring(stiffness = 500f)) } },
            ) { change, by ->
                change.consume()
                speed = by
                scope.launch { m.snapTo((m.value - by / width).coerceIn(0f, 1f)) }
            }
        },
    )
}

@Composable
private fun Tabs(saved: androidx.compose.runtime.saveable.SaveableStateHolder) {
    val app = LocalApp.current
    val bags = remember(app.me.id) { Tab.entries.associateWith { HashMap<String, Any>() } }
    Box(Modifier.fillMaxSize()) {
        Crossfade(app.nav.tab, animationSpec = tween(160)) { tab ->
            CompositionLocalProvider(LocalBag provides bags.getValue(tab)) {
                saved.SaveableStateProvider(tab) {
                    when (tab) {
                        Tab.HOME -> FeedTab()
                        Tab.SEARCH -> Middle { SearchTab() }
                        Tab.ALERTS -> Middle { AlertsTab() }
                        Tab.ME -> Middle { ProfileScreen(app.me.username, tab = true) }
                    }
                }
            }
        }
        // Lists fade out behind the bar instead of running through it
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(120.dp).background(Brush.verticalGradient(0f to look.page.copy(alpha = 0f), .55f to look.page.copy(alpha = .86f), 1f to look.page)))
        TabBar(Modifier.align(Alignment.BottomCenter))
    }
}

/** The small floating bar: five places close together with the button for a new post in the middle. */
@Composable
private fun TabBar(modifier: Modifier) {
    val app = LocalApp.current
    val shape = RoundedCornerShape(30.dp)
    val up = newsUp()
    val swing = remember { Animatable(0f) }
    LaunchedEffect(up) { if (up) swing.animateTo(0f, keyframes { durationMillis = 1000; 0f at 120; 16f at 220; -14f at 360; 11f at 500; -7f at 650; 4f at 800 }) }

    BoxWithConstraints(modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(start = 10.dp, end = 10.dp, bottom = 14.dp)) {
        val spot = ((maxWidth - 14.dp) / 5).coerceAtMost(56.dp)
        val pill = 52.dp
        val place = when (app.nav.tab) { Tab.HOME -> 0; Tab.SEARCH -> 1; Tab.ALERTS -> 3; Tab.ME -> 4 }
        val glide by animateDpAsState(spot * place + (spot - pill) / 2, spring(dampingRatio = .78f, stiffness = 480f))
        Box(Modifier.dropShadow(shape, Shadow(radius = 18.dp, color = Color.Black.copy(alpha = if (look.dark) .5f else .14f), offset = DpOffset(0.dp, 5.dp))).clip(shape).background(look.bar).border(1.dp, look.line, shape).padding(horizontal = 7.dp)) {
            Box(Modifier.offset(x = glide).size(pill, 60.dp), Alignment.Center) { Box(Modifier.size(pill, 42.dp).clip(RoundedCornerShape(21.dp)).background(look.pressed.copy(alpha = if (look.dark) .75f else 1f))) }
            Row(Modifier.height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                @Composable
                fun Spot(tab: Tab, icon: ImageVector, on: ImageVector, label: String, count: Int = 0, turn: () -> Float = { 0f }) {
                    val here = app.nav.tab == tab
                    Box(Modifier.size(spot, 60.dp).press(scale = .86f) { app.device.feel(Feel.TAP); app.nav.select(tab) }, Alignment.Center) {
                        Box(Modifier.graphicsLayer { rotationZ = turn(); transformOrigin = TransformOrigin(.5f, .08f) }) { Glyph(if (here) on else icon, label, if (here) look.text else look.soft, 26) }
                        Count(count)
                    }
                }
                Spot(Tab.HOME, Icons.home, Icons.homeOn, T("Home"))
                Spot(Tab.SEARCH, Icons.search, Icons.searchOn, T("Search"))
                Box(Modifier.size(spot, 60.dp), Alignment.Center) {
                    Tool(Icons.plus, T("New post"), color = look.onAction, back = look.action, size = 23, box = 46.dp) { app.device.feel(Feel.TAP); app.nav.open(Page.ComposePage()) }
                }
                Spot(Tab.ALERTS, Icons.bell, Icons.bellOn, T("Notifications"), app.news.size) { swing.value }
                Spot(Tab.ME, Icons.person, Icons.personOn, T("Profile"))
            }
        }
        Bubble(up, 7.dp + spot * 3.5f, faces = maxWidth >= 336.dp)
    }
}

/** True for a few seconds when something new has come in under the bell. */
@Composable
private fun newsUp(): Boolean {
    val app = LocalApp.current
    var up by remember { mutableStateOf(false) }
    val newest = app.news.maxOfOrNull { it.at } ?: 0L
    val free = app.nav.stack.isEmpty() && app.nav.tab != Tab.ALERTS
    LaunchedEffect(newest, free) {
        if (!free || newest <= app.announced) { up = false; return@LaunchedEffect }
        delay(700)
        app.announced = newest
        up = true
        delay(6000)
        up = false
    }
    return up
}

/** Pops up over the bell: who it was, and how many likes, replies and followers. [middle] is where the bell is. */
@Composable
private fun Bubble(up: Boolean, middle: Dp, faces: Boolean) {
    val app = LocalApp.current
    val size by animateFloatAsState(if (up) 1f else 0f, if (up) spring(dampingRatio = .6f, stiffness = 420f) else tween(170))
    val kept = remember { arrayOf<List<Alert>>(emptyList()) } // still there while it shrinks away
    if (app.news.isNotEmpty()) kept[0] = app.news
    if (size < .02f) return
    fun count(vararg types: String) = kept[0].count { it.type in types }
    val kinds = listOf(Icons.heartOn to count("like"), Icons.chatOn to count("comment", "mention"), Icons.personOn to count("follow", "follow_request", "accepted"), Icons.bellOn to count("removed")).filter { it.second > 0 }
    val people = kept[0].filter { it.type != "removed" }.map { it.user }.distinctBy { it.id }.take(2)
    Box(
        Modifier.layout { it, _ -> val p = it.measure(Constraints()); layout(0, 0) { p.place(middle.roundToPx() - p.width / 2, -p.height - 5.dp.roundToPx()) } }
            .graphicsLayer { scaleX = size; scaleY = size; alpha = size.coerceIn(0f, 1f); transformOrigin = TransformOrigin(.5f, 1f) }
            .clearAndSetSemantics { }.press { app.device.feel(Feel.TAP); app.nav.select(Tab.ALERTS) },
        Alignment.BottomCenter,
    ) {
        Box(Modifier.padding(bottom = 3.dp).size(13.dp).graphicsLayer { rotationZ = 45f }.clip(RoundedCornerShape(3.dp)).background(look.like))
        Row(Modifier.padding(bottom = 8.dp).height(40.dp).clip(CircleShape).background(look.like).padding(start = 5.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (faces) Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) { people.forEach { Avatar(it, 30.dp, Modifier.background(look.like, CircleShape).padding(2.dp)) } }
            kinds.forEach { (icon, count) ->
                Glyph(icon, null, Color.White, 17, Modifier.padding(start = 9.dp).size(17.dp))
                Txt("$count", Modifier.padding(start = 4.dp), size = 15, weight = 700, color = Color.White, lines = 1, line = 1f)
            }
        }
    }
}

@Composable
private fun Show(page: Page) {
    when (page) {
        is Page.PostPage -> PostScreen(page.id, page.reply)
        is Page.ProfilePage -> ProfileScreen(page.username, tab = false)
        is Page.PeoplePage -> PeopleScreen(page.title, page.path)
        is Page.RequestsPage -> RequestsScreen(page.alerts)
        is Page.ChatPage -> ChatScreen(page)
        Page.ChatsPage -> ChatsScreen()
        Page.NewChatPage -> NewChatScreen()
        is Page.GroupPage -> GroupScreen(page.id)
        Page.SettingsPage -> SettingsScreen()
        Page.EditProfilePage -> EditProfileScreen()
        Page.PrivacyPage -> PrivacyScreen()
        Page.LookPage -> LookScreen()
        Page.EncryptionPage -> EncryptionScreen()
        Page.DevicesPage -> DevicesScreen()
        Page.AccountPage -> AccountScreen()
        is Page.ComposePage -> ComposeScreen(page.replyTo, page.edit)
        is Page.ViewerPage -> ViewerScreen(page)
    }
}
