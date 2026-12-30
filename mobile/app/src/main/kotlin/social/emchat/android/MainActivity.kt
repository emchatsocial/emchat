package social.emchat.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import social.emchat.EmChat
import social.emchat.Page
import social.emchat.Tab
import social.emchat.Words
import social.emchat.ui.EmChatApp

class MainActivity : ComponentActivity() {
    private val phone get() = application as Phone
    private val allowNews = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        val app = phone.app
        phone.device.screen = this
        if (app.prefs.language.isEmpty()) Words.language = Words.match(phone.device.language)
        setContent { EmChatApp(app) }
        lifecycleScope.launch {
            snapshotFlow { app.stage }.first { it == EmChat.Stage.IN }
            if (state == null) show(intent)
            askForNews()
        }
    }

    /** Asked once, after signing in, when it is clear what the notifications are for. */
    private fun askForNews() {
        if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        if (phone.device.load("asked") != null) return
        phone.device.save("asked", byteArrayOf(1))
        allowNews.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    /** Opens what a notification was about. */
    private fun show(intent: Intent) {
        val app = phone.app
        if (app.stage != EmChat.Stage.IN) return
        when (intent.getStringExtra(News.OPEN)) {
            News.CHATS -> { app.nav.reset(); app.nav.open(Page.ChatsPage) }
            News.ALERTS -> { app.nav.reset(); app.nav.tab = Tab.ALERTS }
        }
    }

    override fun onStart() {
        super.onStart()
        phone.app.active = true
        News.clear(this)
    }

    override fun onStop() {
        phone.app.active = false
        if (phone.app.stage == EmChat.Stage.IN) News.seen(phone.device, phone.app.pulse)
        super.onStop()
    }

    override fun onDestroy() {
        if (phone.device.screen === this) phone.device.screen = null
        super.onDestroy()
    }
}
