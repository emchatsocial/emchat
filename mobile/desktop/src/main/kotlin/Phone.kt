import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.delay
import org.jetbrains.skia.EncodedImageFormat
import social.emchat.EmChat
import social.emchat.ui.EmChatApp
import java.io.File

/** A phone that exists only in memory: draws the real app, taps it like a finger and saves pictures of it. */
class Phone(val device: DesktopDevice, private val shots: File, width: Int = System.getProperty("emchat.width")?.toInt() ?: 412, height: Int = 892, private val scale: Float = 2f) {
    val app = EmChat(device)
    private val scene = ImageComposeScene((width * scale).toInt(), (height * scale).toInt(), Density(scale), coroutineContext = kotlinx.coroutines.Dispatchers.Main) { EmChatApp(app) }
    private var time = 0L
    private val h = height * scale
    private val w = width * scale

    suspend fun run(ms: Int) = repeat(ms / 16) { frame() }

    private suspend fun frame() {
        scene.render(time)
        time += 16_000_000
        delay(3)
    }

    suspend fun until(what: String, limit: Int = 9000, done: () -> Boolean) {
        val from = System.currentTimeMillis()
        while (!done()) {
            frame()
            if (System.currentTimeMillis() - from > limit) { shot("failed-" + device.id); error("${device.id} waited for: $what. Note: ${app.note}. On screen: ${words().take(40)}") }
        }
    }

    suspend fun see(text: String) { until("“$text”") { nodes(text).isNotEmpty() }; run(420) }
    suspend fun gone(text: String) = until("“$text” to disappear") { nodes(text).isEmpty() }

    suspend fun shot(name: String) {
        shots.mkdirs()
        File(shots, "$name.png").writeBytes(scene.render(time).encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    // ---------------------------------------------------------------- looking

    private fun all(): List<SemanticsNode> {
        val out = ArrayList<SemanticsNode>()
        fun walk(n: SemanticsNode) { if (n.config.getOrNull(SemanticsProperties.TestTag) == "covered") return; out.add(n); n.children.forEach(::walk) }
        scene.semanticsOwners.forEach { walk(it.unmergedRootSemanticsNode) }
        return out
    }

    private fun SemanticsNode.words() = (config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + listOfNotNull(config.getOrNull(SemanticsProperties.EditableText)?.text))

    private fun SemanticsNode.shown() = boundsInRoot.let { it.width > 0 && it.height > 0 && it.center.x in 0f..w && it.center.y in 0f..h }

    fun words() = all().filter { it.shown() }.flatMap { it.words() }.filter { it.isNotBlank() }
    fun nodes(text: String) = all().filter { n -> n.shown() && n.words().any { it == text || text.endsWith("…") && it.startsWith(text.dropLast(1)) } }

    // ---------------------------------------------------------------- touching

    private fun event(type: PointerEventType, at: Offset) = scene.sendPointerEvent(type, at, timeMillis = time / 1_000_000, type = PointerType.Touch)

    suspend fun touch(at: Offset, hold: Int = 48) {
        event(PointerEventType.Press, at)
        run(hold)
        event(PointerEventType.Release, at)
        run(60)
    }

    suspend fun tap(text: String, which: Int = -1, hold: Int = 48) {
        see(text)
        val found = nodes(text)
        touch((if (which < 0) found.last() else found[which]).boundsInRoot.center, hold)
        run(500)
    }

    suspend fun twice(text: String) {
        val at = nodes(text).last().boundsInRoot.center
        touch(at, 32); touch(at, 32)
    }

    suspend fun swipe(from: Offset, to: Offset, ms: Int = 160) {
        event(PointerEventType.Press, from)
        val steps = ms / 16
        for (i in 1..steps) { event(PointerEventType.Move, from + (to - from) * (i / steps.toFloat())); frame() }
        event(PointerEventType.Release, to)
        run(500)
    }

    fun at(x: Float, y: Float) = Offset(x * w, y * h)

    /** Types into the n-th text field on screen. */
    suspend fun type(text: String, field: Int = -1) {
        val fields = all().filter { it.shown() && it.config.getOrNull(SemanticsActions.SetText) != null }
        val node = if (field < 0) fields.last() else fields[field]
        node.config[SemanticsActions.SetText].action!!(AnnotatedString(text))
        run(120)
    }

    suspend fun back() { device.back(); run(500) }
    fun close() = scene.close()
}
