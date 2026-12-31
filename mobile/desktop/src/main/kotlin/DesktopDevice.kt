import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import social.emchat.Device
import social.emchat.Feel
import social.emchat.Picked
import social.emchat.cleanName
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.nio.file.Files
import javax.imageio.ImageIO

/** Stands in for the phone while the app runs in a window on a computer. */
class DesktopDevice(override val server: String, private val folder: File, override val language: String) : Device {
    init { folder.mkdirs() }

    val id: String = folder.name
    override val name = "Preview window"
    override val moon: Any = DesktopDevice::class.java.getResourceAsStream("/moon.webp")!!.readBytes()
    override val font = FontFamily(listOf(400, 450, 500, 550, 600, 650, 700, 750).map { Font("onest.ttf", FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) })

    /** Set by the automatic checks so no file window opens. */
    var nextPhotos: List<File>? = null
    val kept = ArrayList<String>()

    override fun load(name: String) = File(folder, name).takeIf { it.exists() }?.readBytes()
    override fun save(name: String, data: ByteArray?) { File(folder, name).let { if (data == null) it.delete() else it.writeBytes(data) } }

    private suspend fun ask(title: String, many: Boolean, filter: String?): List<File> = withContext(Dispatchers.IO) {
        FileDialog(null as Frame?, title, FileDialog.LOAD).run { isMultipleMode = many; if (filter != null) file = filter; isVisible = true; files.toList() }
    }

    override suspend fun pickPhotos(max: Int): List<Picked> {
        val files = nextPhotos ?: ask("Photos", max > 1, "*.jpg;*.jpeg;*.png")
        return withContext(Dispatchers.IO) { files.take(max).mapNotNull(::shrink) }
    }

    private fun shrink(file: File): Picked? {
        val image = ImageIO.read(file) ?: return null
        val scale = minOf(1.0, 2048.0 / maxOf(image.width, image.height))
        val w = (image.width * scale).toInt()
        val h = (image.height * scale).toInt()
        val small = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        small.createGraphics().apply { setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); drawImage(image, 0, 0, w, h, null); dispose() }
        val out = ByteArrayOutputStream()
        ImageIO.write(small, "jpg", out)
        return Picked("photo.jpg", "image/jpeg", out.toByteArray(), w, h)
    }

    override suspend fun pickFile(): Picked? = ask("File", false, null).firstOrNull()?.let { Picked(it.name, Files.probeContentType(it.toPath()) ?: "application/octet-stream", it.readBytes()) }

    override fun open(url: String) { if (nextPhotos == null) Desktop.getDesktop().browse(URI(url)) }
    override fun share(text: String) = copy(text)
    override fun copy(text: String) { if (nextPhotos == null) Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }

    override suspend fun keep(name: String, mime: String, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val to = File(folder, "saved").also { it.mkdirs() }
        val clean = cleanName(name).ifEmpty { "file" }
        File(to, clean).writeBytes(bytes)
        kept.add(clean)
        true
    }

    override fun feel(kind: Feel) {}
    override fun bars(dark: Boolean) {}

    /** The Escape key is the phone's back button. */
    private val backs = ArrayList<() -> Unit>()
    fun back() = backs.lastOrNull()?.invoke()

    @Composable
    override fun Back(enabled: Boolean, onBack: () -> Unit) {
        val now by rememberUpdatedState(onBack)
        DisposableEffect(enabled) {
            val call = { now() }
            if (enabled) backs.add(call)
            onDispose { backs.remove(call) }
        }
    }
}
