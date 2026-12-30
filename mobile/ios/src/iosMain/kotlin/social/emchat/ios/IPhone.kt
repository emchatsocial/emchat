package social.emchat.ios

import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.uikit.ComposeUIViewControllerDelegate
import androidx.compose.ui.window.ComposeUIViewController
import coil3.PlatformContext
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewController
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import social.emchat.Api
import social.emchat.AppleLocks
import social.emchat.EmChat
import social.emchat.Locks
import social.emchat.Page
import social.emchat.Pulse
import social.emchat.T
import social.emchat.Tab
import social.emchat.Words
import social.emchat.json
import social.emchat.ui.EmChatApp

/** Everything Swift needs to know about: starts the app and tells it what the phone is doing. */
class IPhone(server: String, safe: Safe, locks: AppleLocks) {
    private val device: IPhoneDevice
    private val app: EmChat
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    init {
        Locks.apple = locks
        device = IPhoneDevice(server, safe)
        app = EmChat(device)
        app.active = false
        app.scope.launch {
            snapshotFlow { app.stage }.collect {
                if (it != EmChat.Stage.SIGNED_OUT) return@collect
                clear()
                withContext(Dispatchers.Default) { SingletonImageLoader.get(PlatformContext.INSTANCE).run { memoryCache?.clear(); diskCache?.clear() } }
            }
        }
        // Asked once, after signing in, when it is clear what the notifications are for
        app.scope.launch {
            snapshotFlow { app.stage }.first { it == EmChat.Stage.IN }
            if (device.load(ASKED) != null) return@launch
            device.save(ASKED, byteArrayOf(1))
            center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge) { _, _ -> }
        }
    }

    fun screen(): UIViewController = ComposeUIViewController(
        configure = {
            delegate = object : ComposeUIViewControllerDelegate {
                override val preferredStatusBarStyle: UIStatusBarStyle get() = if (device.dark) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent
            }
        },
    ) { EmChatApp(app) }.also { device.screen = it }

    /** The app is in front of the member. */
    fun opened() {
        if (app.prefs.language.isEmpty()) Words.language = Words.match(device.language)
        app.active = true
        clear()
    }

    fun closed() {
        app.active = false
        if (app.stage == EmChat.Stage.IN) seen(app.pulse)
    }

    /** Opens what a notification was about. */
    fun tapped(id: String) {
        app.scope.launch {
            snapshotFlow { app.stage }.first { it == EmChat.Stage.IN }
            app.nav.reset()
            if (id == CHATS) app.nav.open(Page.ChatsPage) else app.nav.tab = Tab.ALERTS
        }
    }

    /**
     * Looks for news while the app is closed, directly at the EMChat server and without any other company in
     * between. The iPhone decides when. The notification only says that something is new, never from whom or what.
     */
    fun news(done: () -> Unit) {
        app.scope.launch {
            val token = device.load("token")?.decodeToString().orEmpty()
            if (!app.active && token.isNotEmpty()) {
                val api = Api(device.server, { Words.language }) {}
                api.token = token
                runCatching { api.get<Pulse>("/pulse") }.onSuccess { now ->
                    val before = device.load(SEEN)?.let { runCatching { json.decodeFromString<Pulse>(it.decodeToString()) }.getOrNull() } ?: Pulse()
                    if (!app.active) {
                        val all = now.messages + now.requests + now.notifications
                        tell(CHATS, T("You have new messages"), now.messages + now.requests, before.messages + before.requests, all)
                        tell(ALERTS, T("You have new notifications"), now.notifications, before.notifications, all)
                        seen(now)
                    }
                }
            }
            done()
        }
    }

    private fun tell(id: String, text: String, now: Int, before: Int, all: Int) {
        if (now == 0) return center.removeDeliveredNotificationsWithIdentifiers(listOf(id))
        if (now <= before) return
        val content = UNMutableNotificationContent().apply { setTitle("EMChat"); setBody(text); setSound(UNNotificationSound.defaultSound); setBadge(platform.Foundation.NSNumber(int = all)) }
        center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(id, content, null), null)
    }

    private fun clear() {
        center.removeAllDeliveredNotifications()
        center.setBadgeCount(0, null)
    }

    /** Remembers what the member already knows about, so only something newer is announced. */
    private fun seen(pulse: Pulse) = device.save(SEEN, json.encodeToString(pulse).encodeToByteArray())

    private companion object {
        const val CHATS = "chats"
        const val ALERTS = "alerts"
        const val SEEN = "seen"
        const val ASKED = "asked"
    }
}