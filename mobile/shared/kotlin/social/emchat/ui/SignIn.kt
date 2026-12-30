package social.emchat.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import social.emchat.Answer
import social.emchat.ApiError
import social.emchat.EmChat
import social.emchat.LocalApp
import social.emchat.T

private const val WELCOME = 0
private const val EMAIL = 1
private const val CODE = 2
private const val NAME = 3
private const val PIN = 4

/** What EMChat is, then email, the code from the email, and a name and a PIN for new members. Always at night. */
@Composable
fun SignIn() = CompositionLocalProvider(LocalLook provides Night) {
    val app = LocalApp.current
    var step by rememberSaveable { mutableStateOf(WELCOME) }
    var fresh by rememberSaveable { mutableStateOf(true) }
    var email by rememberSaveable { mutableStateOf("") }
    var request by rememberSaveable { mutableStateOf("") }
    var signup by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        app.go(quiet = true, onError = { error = (it as? ApiError)?.message ?: T("Something went wrong. Please try again."); busy = false }) { block(); busy = false }
    }

    fun sendCode() = run {
        request = app.api.post<Answer>("/auth/start", "email" to email.trim()).request
        step = CODE
    }

    fun back() { step = if (step == CODE) EMAIL else WELCOME; error = null }
    app.device.Back(step == EMAIL || step == CODE) { back() }

    // Once the account exists, only the PIN is left; signing out from there starts over
    val pin = app.stage == EmChat.Stage.PIN
    LaunchedEffect(pin) { if (pin) { step = WELCOME; email = ""; signup = "" } }
    val now = if (pin) PIN else step

    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF03050B), Color(0xFF0A1020), Color(0xFF111A33))))) {
        val density = LocalDensity.current
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val under = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()
        var words by remember { mutableStateOf(maxHeight * .6f) }
        // The moon takes the room the words leave free, and goes when there is none, for example above a keyboard
        val start = top + if (now == WELCOME) 28.dp else 12.dp
        val room = maxHeight - under - words - start
        val wide = (room - 44.dp).coerceIn(0.dp, if (now == WELCOME) 184.dp else 112.dp)
        val moon = animateDpAsState(if (wide < 52.dp) 0.dp else wide, tween(420, easing = FastOutSlowInEasing))
        val middle = animateDpAsState(start + room.coerceAtLeast(40.dp) * .5f, tween(420, easing = FastOutSlowInEasing))
        Sky(Modifier.fillMaxSize(), moon, middle)

        val mark by animateFloatAsState(if (now == WELCOME) 1f else 0f, tween(200))
        if (mark > 0) Glyph(Wordmark, "EMChat Media", Color.White, 30, Modifier.padding(start = 26.dp, top = top + 16.dp).size(82.dp, 30.dp).graphicsLayer { alpha = mark })

        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = 480.dp).fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)).padding(horizontal = 26.dp),
            Arrangement.Bottom,
        ) {
            Spacer(Modifier.height(top + if (now == WELCOME) 62.dp else 12.dp))
            AnimatedContent(now, Modifier.onSizeChanged { words = with(density) { it.height.toDp() } + 18.dp }, transitionSpec = {
                val way = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(320)) { it / 4 * way } + fadeIn(tween(260))) togetherWith (slideOutHorizontally(tween(240)) { -it / 4 * way } + fadeOut(tween(140)))
            }) { shown ->
                Column(Modifier.fillMaxWidth()) {
                    when (shown) {
                        WELCOME -> Welcome { new -> fresh = new; step = EMAIL }
                        EMAIL -> EmailStep(fresh, email, { email = it }, busy, error, ::back, ::sendCode)
                        CODE -> CodeStep(email, busy, error, onBack = ::back, onAgain = ::sendCode) { code ->
                            run {
                                val answer = app.api.post<Answer>("/auth/verify", "request" to request, "code" to code, "device" to app.device.name)
                                if (answer.token.isNotEmpty()) app.signedIn(answer.token) else { signup = answer.signup; step = NAME }
                            }
                        }
                        NAME -> NameStep(email, busy, error) { name, username, private ->
                            run {
                                app.signedIn(app.api.post<Answer>("/auth/create", "signup" to signup, "username" to username, "display_name" to name, "is_private" to if (private) 1 else 0, "device" to app.device.name).token)
                            }
                        }
                        else -> PinStep(busy, error, { error = it }) { chosen -> run { app.choosePin(chosen) } }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

/** The first thing anyone sees: what EMChat is and what it stands for. */
@Composable
private fun Welcome(onNext: (Boolean) -> Unit) {
    val app = LocalApp.current
    Txt(T("The social media network built for privacy."), size = 29, weight = 700, line = 1.18f)
    Txt(T("An independent social network for sharing posts, photos and private messages with the people you choose."), Modifier.padding(top = 12.dp, bottom = 20.dp), size = 16, color = look.soft, line = 1.45f)
    listOf(
        Icons.lock to T("End-to-end encrypted messages and groups"),
        Icons.block to T("Free to use, without advertising"),
        Icons.globe to T("Built in North Macedonia"),
    ).forEach { (icon, text) ->
        Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(icon, null, look.accent, 20)
            Txt(text, Modifier.padding(start = 13.dp), size = 15, weight = 500)
        }
    }
    Cta(T("Create account"), Modifier.fillMaxWidth().padding(top = 24.dp)) { onNext(true) }
    Quiet(T("Sign in"), Modifier.fillMaxWidth().padding(top = 10.dp)) { onNext(false) }
    // The two parts in brackets lead to the pages on the website
    val pages = listOf("/terms", "/privacy")
    Txt(
        buildAnnotatedString {
            T("By continuing you agree to our [Terms] and [Privacy Policy].").split('[', ']').forEachIndexed { i, part ->
                if (i % 2 == 0) append(part)
                else withLink(LinkAnnotation.Clickable(pages[i / 2], TextLinkStyles(SpanStyle(color = look.text))) { app.device.open(app.device.server + pages[i / 2]) }) { append(part) }
            }
        },
        Modifier.fillMaxWidth().padding(top = 16.dp), size = 12, color = look.soft, align = TextAlign.Center,
    )
}

@Composable
private fun Head(title: String, text: String) {
    Txt(title, size = 32, weight = 720, line = 1.16f)
    Txt(text, Modifier.padding(top = 10.dp, bottom = 26.dp), size = 16, color = look.soft)
}

@Composable
private fun Problem(text: String?) {
    if (text != null) Txt(text, Modifier.padding(start = 4.dp, top = 10.dp), size = 14, color = look.bad)
}

@Composable
private fun EmailStep(fresh: Boolean, email: String, onEmail: (String) -> Unit, busy: Boolean, error: String?, onBack: () -> Unit, onSend: () -> Unit) {
    val ready = Regex(".+@.+\\..+").matches(email.trim())
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(330); runCatching { focus.requestFocus() } }
    Tool(Icons.back, T("Back"), Modifier.graphicsLayer { translationX = -10.dp.toPx() }, onClick = onBack)
    Head(if (fresh) T("Create your account") else T("Sign in"), T("Enter your email address. We'll send you a six-digit code, so you don't need a password."))
    Entry(
        email, onEmail, T("Email address"), Modifier.focusRequester(focus), icon = Icons.mail, error = error != null,
        options = KeyboardOptions(KeyboardCapitalization.None, false, KeyboardType.Email, ImeAction.Go), actions = KeyboardActions(onGo = { if (ready) onSend() }),
    )
    Problem(error)
    Cta(T("Continue"), Modifier.fillMaxWidth().padding(top = 14.dp), busy, ready, onClick = onSend)
}

@Composable
private fun CodeStep(email: String, busy: Boolean, error: String?, onBack: () -> Unit, onAgain: () -> Unit, onCode: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var wait by remember { mutableStateOf(45) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(wait) { if (wait > 0) { delay(1000); wait-- } }
    LaunchedEffect(error) { if (error != null) { code = ""; runCatching { focus.requestFocus() } } }

    Tool(Icons.back, T("Back"), Modifier.graphicsLayer { translationX = -10.dp.toPx() }, onClick = onBack)
    Head(T("Check your email"), T("Enter the six-digit code we sent to {0}.", email.trim()))
    BasicTextField(
        code, { new -> val next = new.filter(Char::isDigit).take(6); if (next != code) { code = next; if (next.length == 6) onCode(next) } },
        Modifier.fillMaxWidth().focusRequester(focus), enabled = !busy, singleLine = true, cursorBrush = SolidColor(Color.Transparent),
        textStyle = type(1, color = Color.Transparent), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
    ) { field ->
        Box {
            Box(Modifier.size(1.dp).graphicsLayer { alpha = 0f }) { field() }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                repeat(6) { i ->
                    val here = code.length == i && !busy
                    Box(
                        Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(16.dp)).background(look.raised)
                            .border(1.5.dp, if (error != null) look.bad else if (here) look.accent else Color.Transparent, RoundedCornerShape(16.dp)),
                        Alignment.Center,
                    ) { Txt(code.getOrNull(i)?.toString() ?: "", size = 24, weight = 650) }
                }
            }
        }
    }
    Problem(error)
    Box(Modifier.fillMaxWidth().height(62.dp), Alignment.Center) {
        when {
            busy -> Spin()
            wait > 0 -> Txt(T("You can request a new code in {0} seconds.", wait), size = 14, color = look.soft)
            else -> Txt(T("Send a new code"), Modifier.press { wait = 45; onAgain() }.padding(10.dp), size = 15, weight = 600, color = look.accent)
        }
    }
}

@Composable
private fun NameStep(email: String, busy: Boolean, error: String?, onDone: (String, String, Boolean) -> Unit) {
    val app = LocalApp.current
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf(email.substringBefore('@').lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)) }
    var private by rememberSaveable { mutableStateOf(false) }
    var hint by remember { mutableStateOf("") }
    var free by remember { mutableStateOf(false) }
    LaunchedEffect(username) {
        free = false
        delay(350)
        runCatching { app.api.get<Answer>("/auth/username", "u" to username) }.onSuccess { free = it.available; hint = it.reason }
    }
    Head(T("Create your profile"), T("Choose the name people will see. You can change it at any time."))
    Entry(name, { name = it }, T("Your name"), label = T("Name"), limit = 60, options = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next))
    Entry(
        username, { new -> username = new.filter { it.isLetterOrDigit() && it.code < 128 || it == '_' }.take(30) }, "username", Modifier.padding(top = 16.dp), label = T("Username"),
        options = KeyboardOptions(KeyboardCapitalization.None, false, imeAction = ImeAction.Done),
    ) { if (hint.isNotEmpty()) Txt(hint, size = 13, color = if (free) look.good else look.bad) }
    Row(Modifier.padding(top = 18.dp).press(scale = .99f) { private = !private }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(start = 4.dp, end = 16.dp)) {
            Txt(T("Private account"), weight = 600)
            Txt(T("You approve who can follow you."), size = 13, color = look.soft)
        }
        Toggle(private)
    }
    Problem(error)
    Cta(T("Create account"), Modifier.fillMaxWidth().padding(top = 20.dp), busy, free && name.isNotBlank()) { onDone(name.trim(), username, private) }
}

/** Locks the backup of the new member's encryption key. The PIN itself never leaves the phone. */
@Composable
private fun PinStep(busy: Boolean, error: String?, onError: (String?) -> Unit, onDone: (String) -> Unit) {
    val app = LocalApp.current
    var pin by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    val ready = pin.length >= 6 && again.isNotEmpty()
    fun finish() { if (pin != again) onError(T("The two PINs don't match.")) else onDone(pin) }

    Head(T("Protect your messages"), T("Your private messages are end-to-end encrypted. Choose a PIN so you can also open them on a new phone or in another browser."))
    val hidden = if (show) VisualTransformation.None else PasswordVisualTransformation()
    Entry(
        pin, { pin = it; onError(null) }, T("At least 6 characters"), label = T("PIN"), error = error != null, show = hidden,
        options = KeyboardOptions(KeyboardCapitalization.None, false, KeyboardType.Password, ImeAction.Next),
    ) { Txt(if (show) T("Hide") else T("Show"), Modifier.press { show = !show }.padding(8.dp), size = 14, weight = 600, color = look.accent) }
    Entry(
        again, { again = it; onError(null) }, "", Modifier.padding(top = 14.dp), label = T("Repeat PIN"), error = error != null, show = hidden,
        options = KeyboardOptions(KeyboardCapitalization.None, false, KeyboardType.Password, ImeAction.Done), actions = KeyboardActions(onDone = { if (ready && !busy) finish() }),
    )
    Row(Modifier.padding(start = 4.dp, top = 16.dp)) {
        Glyph(Icons.key, null, look.soft, 18, Modifier.padding(top = 1.dp).size(18.dp))
        Txt(T("We never see your PIN and can't reset it. If you forget it, your earlier messages can't be opened on another device."), Modifier.padding(start = 10.dp), size = 13, color = look.soft)
    }
    Problem(error)
    Cta(T("Finish"), Modifier.fillMaxWidth().padding(top = 18.dp), busy, ready, onClick = ::finish)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.Center) {
        Txt(T("Sign out"), Modifier.press { app.signOut() }.padding(8.dp), size = 13, color = look.soft)
        Txt(T("Delete account"), Modifier.press { delete = true }.padding(8.dp), size = 13, color = look.soft)
    }
    if (delete) DeleteAccount { delete = false }
}

/** The night sky of the website: quiet stars, now and then a falling one, and the moon coming up slowly. */
@Composable
private fun Sky(modifier: Modifier, moon: State<Dp>, middle: State<Dp>) {
    class Star(val x: Float, val y: Float, val r: Float, val light: Float, val phase: Float)
    val app = LocalApp.current
    val stars = remember { Random(7).let { r -> List(52) { Star(r.nextFloat(), r.nextFloat() * .44f, .5f + r.nextFloat() * r.nextFloat() * 1.3f, .2f + r.nextFloat() * .6f, r.nextFloat() * 6.28f) } } }
    val time by rememberInfiniteTransition().animateFloat(0f, 2 * PI.toFloat(), infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart))
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(2200, easing = FastOutSlowInEasing)) }
    val fall = remember { Animatable(1f) }
    var from by remember { mutableStateOf(Offset(.7f, .1f)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(5000, 11000))
            from = Offset(.35f + Random.nextFloat() * .6f, .03f + Random.nextFloat() * .22f)
            fall.snapTo(0f)
            fall.animateTo(1f, tween(900, easing = LinearEasing))
        }
    }
    Canvas(modifier) {
        stars.forEach { s -> drawCircle(Color.White, s.r.dp.toPx() * .8f, Offset(s.x * size.width, s.y * size.height), alpha = (s.light * (.72f + .28f * sin(time + s.phase))).coerceIn(0f, 1f)) }
        if (fall.value < 1f) {
            val way = Offset(-.86f, .5f)
            val head = Offset(from.x * size.width, from.y * size.height) + way * (fall.value * 170.dp.toPx())
            val tail = head - way * (sin(fall.value * PI.toFloat()) * 64.dp.toPx())
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFDDE7FF)), tail, head), tail, head, 1.3.dp.toPx(), StrokeCap.Round, alpha = sin(fall.value * PI.toFloat()) * .8f)
        }
    }
    val big = 184.dp
    Box(modifier) {
        AsyncImage(app.device.moon, null, Modifier.align(Alignment.TopCenter).size(big).graphicsLayer {
            val part = moon.value / big
            scaleX = part
            scaleY = part
            alpha = rise.value * (moon.value / 52.dp).coerceIn(0f, 1f)
            translationY = middle.value.toPx() - big.toPx() / 2 + (1 - rise.value) * 46.dp.toPx()
        })
    }
}

/** The EMChat Media lettering, the same lines as on the website. */
private val Wordmark: ImageVector by lazy {
    ImageVector.Builder(defaultWidth = 82.dp, defaultHeight = 30.dp, viewportWidth = 687f, viewportHeight = 253f).apply {
        addGroup(translationX = -205f, translationY = -439f)
        listOf(
            "M212.4 446.4H293V466.5H233.5V496.1H286V516.3H233.5V544.1H295V564.7H212.4Z",
            "M320 446.4H343.6L380.6 511.6 416.7 446.4H440.9V564.8H420V482L384.8 544.9H376.3L341 483V564.8H320Z",
            "M551 445.6H512C481.4 445.6 460.8 469.5 460.8 505.3S481.4 565 512 565H551V544H509C492.1 544 480.8 528.3 480.8 505.4S492.1 466.9 509 466.9H551Z",
            "M576 446.8H596.3V494.6H651.9V446.8H672.1V564.8H651.9V516H596.3V564.8H576Z",
            "M733.5 446.9H758L804.3 564.8H782.8L772.7 539H720.7L710.7 564.8H688.9ZM746 469.3L764.6 517.5H728.2Z",
            "M795.9 447.1H885.1V467H852V564.8H831V467H795.9Z",
            "M323.5 606H335.4L366 649 396.6 606H407.5V685H396V626.5L366 670.5 335.1 626V685H323.5Z",
            "M443.6 606H499.9V618H455.8V638.9H496V651.8H455.8V673H500.1V685H443.6Z",
            "M533 606H565A39 39.5 0 0 1 565 685H533ZM545 618V673H562A30.5 27.5 0 0 0 562 618Z",
            "M634.1 606H646V685H634.1Z",
            "M708 606H723.2L754.7 685H741.6L734 666H696.5L688.9 685H676.4ZM715.4 618.5L729.3 653.5H701.6Z",
        ).forEach { addPath(PathParser().parsePathString(it).toNodes(), PathFillType.EvenOdd, fill = SolidColor(Color.Black), fillAlpha = .42f, stroke = SolidColor(Color.Black), strokeLineWidth = 6.5f, strokeLineJoin = StrokeJoin.Round) }
        clearGroup()
    }.build()
}
