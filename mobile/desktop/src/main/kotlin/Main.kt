import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import social.emchat.EmChat
import social.emchat.ui.EmChatApp
import java.io.File

/** The app in a phone-sized window. Escape is the back button. */
fun main() {
    val server = System.getProperty("emchat.server") ?: "http://127.0.0.1:8130"
    val folder = File(System.getProperty("emchat.data") ?: "preview-data")
    val device = DesktopDevice(server, folder, System.getProperty("emchat.language") ?: "en")
    application {
        Window(
            ::exitApplication, rememberWindowState(width = 412.dp, height = 880.dp, position = WindowPosition(60.dp, 30.dp)), title = "EMChat app preview",
            onKeyEvent = { if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) { device.back(); true } else false },
        ) {
            val app = androidx.compose.runtime.remember { EmChat(device) }
            EmChatApp(app)
        }
    }
}
