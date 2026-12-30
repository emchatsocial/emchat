import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.exitProcess

/** Walks through every screen and saves a picture of each. Arguments: app data folder, picture folder, theme, language, which part. */
fun main(args: Array<String>) {
    val (data, shots, theme, language, part) = args
    val server = System.getProperty("emchat.server") ?: "http://127.0.0.1:8130"
    val code = runBlocking(Dispatchers.Main) {
        val device = DesktopDevice(server, File(data), language).apply { nextPhotos = emptyList() }
        val phone = Phone(device, File(shots))
        phone.app.change(phone.app.prefs.copy(theme = theme, language = language))
        try {
            when (part) {
                "main" -> phone.main()
                "menu" -> phone.menu()
                "talk" -> phone.talk()
                "chat" -> phone.chat()
                "settings" -> phone.settings()
                "signin" -> phone.signin()
            }
            println("$part $theme $language: done")
            0
        } catch (e: Throwable) {
            println("$part $theme $language: ${e.message ?: e}")
            if (e !is IllegalStateException) e.printStackTrace(System.out)
            1
        }
    }
    exitProcess(code)
}

private fun t(text: String) = social.emchat.T(text)

private suspend fun Phone.signin() {
    see(t("Create account")); run(2600); shot("signin"); tap(t("Sign in")); see(t("Email address")); run(500); shot("signin-mail")
    type("someone@example.test"); shot("signin-email")
}

private suspend fun Phone.main() {
    see("Ana Dimitrova"); run(900); shot("feed")
    swipe(at(.5f, .8f), at(.5f, .25f)); run(600); shot("feed-2")
    swipe(at(.5f, .3f), at(.5f, .9f)); run(300)
    tap(t("Notifications")); see("Mira Koleva"); run(400); shot("alerts"); tap(t("Home")); run(300); tap(t("Chats")); see("Friday dinner"); run(300); shot("inbox"); back()
    tap(t("Search")); see(t("Find people you know")); run(400); shot("search")
    tap(t("Profile")); see("@egzon"); run(500); shot("profile")
    tap(t("New post")); run(400); type("A quiet evening walk along the river."); shot("compose")
    back(); run(200); shot("discard"); tap(t("Discard"))
    tap(t("Home")); run(300)
    app.nav.open(social.emchat.Page.PostPage(101)); see("Luka Petrov"); run(500); shot("post")
    swipe(at(.5f, .8f), at(.5f, .4f)); see("Save me a plate"); app.nav.back(); run(500)
    app.nav.open(social.emchat.Page.ProfilePage("daniel")); see("@daniel"); run(700); shot("person")
    tap(t("More")); run(400); shot("person-menu"); back()
}

/** Only the menu, on two screens. */
private suspend fun Phone.menu() {
    see("Ana Dimitrova"); until("news") { app.news.isNotEmpty() }; run(1900); shot("menu-home"); tap(t("Notifications")); see("Mira Koleva"); run(400); shot("menu-alerts"); tap(t("Search")); see(t("Find people you know")); run(300); shot("menu-search"); tap(t("Home")); run(300); tap(t("Chats")); see("Friday dinner"); run(500); shot("menu-chats")
}

private suspend fun Phone.talk() {
    see(t("Home")); app.nav.open(social.emchat.Page.PostPage(108)); see("Sunday coffee sounds good too."); run(600); shot("talk")
    tap(t("Reply"), 1); run(500); type("Great"); run(300); shot("talk-answer")
}

private suspend fun Phone.chat() {
    see(t("Home")); tap(t("Chats")); see("Friday dinner"); run(500); shot("chats")
    tap("Ana Dimitrova"); see("See you there at 10"); run(900); shot("chat")
    type("Perfect, see you then"); shot("chat-typing")
    tap("See you there at 10", hold = 700); run(300); shot("chat-menu")
    back(); run(300)
    app.nav.back(); run(500)
    tap("Friday dinner"); see("Bringing dessert".let { "Me! Bringing dessert" }); run(500); shot("group")
    app.nav.open(social.emchat.Page.GroupPage(app.nav.stack.last().page.let { (it as social.emchat.Page.ChatPage).id })); see(t("Leave group")); run(300); shot("group-info")
    app.nav.back(); run(400); app.nav.back(); run(400)
    tap(t("New chat")); see("Ana Dimitrova"); run(300); shot("new-chat")
    tap(t("New group"), 0); run(200); tap("Ana Dimitrova"); tap("Luka Petrov"); shot("new-group")
}

private suspend fun Phone.settings() {
    see(t("Home")); tap(t("Profile")); tap(t("Settings")); run(300); shot("settings")
    for ((name, page) in listOf("look" to social.emchat.Page.LookPage, "privacy" to social.emchat.Page.PrivacyPage, "encryption" to social.emchat.Page.EncryptionPage, "account" to social.emchat.Page.AccountPage, "edit-profile" to social.emchat.Page.EditProfilePage)) {
        app.nav.open(page); run(1100); shot(name); app.nav.back(); run(500)
    }
}
