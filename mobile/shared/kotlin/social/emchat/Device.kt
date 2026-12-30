package social.emchat

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

/** A photo or file chosen by the member, ready to send. */
class Picked(val name: String, val mime: String, val bytes: ByteArray, val w: Int = 0, val h: Int = 0) {
    val isPhoto get() = mime.startsWith("image/")
}

enum class Feel { TAP, LIKE, SUCCESS, WARNING }

/** Everything the app needs from the phone itself. */
interface Device {
    /** Address of the EMChat server, without a slash at the end. */
    val server: String

    /** What this device is called in the list of signed-in devices. */
    val name: String

    /** The device's language, such as "de". */
    val language: String

    val font: FontFamily

    /** The picture of the moon that comes with the app. */
    val moon: Any

    /** Private storage only this app can read. On Android it is also encrypted with a key kept by the phone. */
    fun load(name: String): ByteArray?
    fun save(name: String, data: ByteArray?)

    /** Photos come back turned the right way, made smaller and without location data. */
    suspend fun pickPhotos(max: Int): List<Picked>
    suspend fun pickFile(): Picked?

    fun open(url: String)
    fun share(text: String)
    fun copy(text: String)
    suspend fun keep(name: String, mime: String, bytes: ByteArray): Boolean

    /** What to say once a file was kept. */
    val savedFile: String get() = T("Saved to your downloads")

    fun feel(kind: Feel)

    /** Tells the phone's own bars whether the app is showing dark or light screens. */
    fun bars(dark: Boolean)

    @Composable
    fun Back(enabled: Boolean, onBack: () -> Unit)
}
