package social.emchat.android

import android.app.Application
import androidx.compose.runtime.snapshotFlow
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import social.emchat.BuildConfig
import social.emchat.EmChat

/** Starts once and lives as long as the app does, so turning the phone never loses anything. */
class Phone : Application() {
    val device by lazy { AndroidDevice(this, BuildConfig.SERVER) }

    val app by lazy {
        EmChat(device).also { app ->
            app.active = false
            app.scope.launch {
                snapshotFlow { app.stage }.collect {
                    when (it) {
                        EmChat.Stage.IN -> News.start(this@Phone)
                        EmChat.Stage.SIGNED_OUT -> { News.stop(this@Phone); withContext(Dispatchers.IO) { SingletonImageLoader.get(this@Phone).run { memoryCache?.clear(); diskCache?.clear() } } }
                        EmChat.Stage.STARTING, EmChat.Stage.PIN -> {}
                    }
                }
            }
        }
    }
}
