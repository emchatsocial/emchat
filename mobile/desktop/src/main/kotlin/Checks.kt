import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import social.emchat.Answer
import social.emchat.ApiError
import social.emchat.ChatInfo
import social.emchat.EmChat
import social.emchat.Page
import social.emchat.Payload
import social.emchat.Read
import social.emchat.Room
import social.emchat.Seal
import social.emchat.Tab
import social.emchat.Unreadable
import social.emchat.Vault
import social.emchat.read
import java.io.File
import kotlin.system.exitProcess

/** Uses the app like a person would and checks what happens. Arguments: test server folder, app data folder, picture folder, part. */
fun main(args: Array<String>) {
    val (site, data, shots, part) = args
    val server = System.getProperty("emchat.server")!!
    var good = 0
    var bad = 0
    fun check(what: String, ok: Boolean) { if (ok) good++ else { bad++; println("FAIL $part: $what") } }

    fun phone(name: String, from: String?) = Phone(DesktopDevice(server, File(data, name).also { to -> if (from != null) File(data, from).copyRecursively(to, true) }, "en").apply { nextPhotos = emptyList() }, File(shots))
    fun lastCode() = Regex("\\b\\d{6}\\b").find(File(site, "storage/mail").listFiles()!!.maxBy { it.lastModified() }.readText())!!.value

    /** A discussion with replies to replies: always one page, one step of indentation. */
    suspend fun talk() {
        val p = phone("check-talk", "egzon"); val app = p.app
        val root = app.api.get<Answer>("/users/mira/posts").posts.first { it.body.startsWith("Weekend plan") }
        suspend fun server() = app.api.get<Answer>("/posts/${root.id}", "thread" to 1)
        suspend fun tapBelow(text: String, what: String) { p.see(text); val y = p.nodes(text).last().boundsInRoot.top; p.touch(p.nodes(what).filter { it.boundsInRoot.top > y }.minBy { it.boundsInRoot.top }.boundsInRoot.center); p.run(500) }
        app.nav.open(Page.PostPage(root.id)); p.see("Sunday coffee sounds good too."); p.run(600); p.shot("talk")
        check("two replies and a way to the rest", p.nodes("View more replies (2)").size == 1 && p.nodes("@luka Deal.").isEmpty())
        p.tap("View more replies (2)"); p.see("@luka Deal."); p.shot("talk-open")
        check("never indented twice", p.nodes("@luka Deal.").last().boundsInRoot.left == p.nodes("Around nine, before it gets busy.").last().boundsInRoot.left)
        tapBelow("@luka Deal.", "Reply"); p.see("Replying to Ana Dimitrova"); p.type("Fine by me"); p.run(300); p.shot("talk-answer")
        p.tap("Post comment"); p.see("@ana Fine by me"); p.run(300); p.shot("talk-answered")
        check("still the same page", app.nav.stack.size == 1 && p.nodes("Replying to Ana Dimitrova").isEmpty())
        var now = server(); val mine = now.replies.first { it.body == "Fine by me" }
        check("answers the right comment", mine.answers == "ana" && app.posts[mine.reply_to]?.body == "Deal." && app.posts[mine.under]?.body?.startsWith("Count me in") == true)
        check("the number covers everything", now.post!!.replies == now.replies.size && app.posts[root.id]!!.replies == now.replies.size)
        tapBelow("@ana Fine by me", "Reply"); p.see("Replying to Egzon"); p.type("And snacks"); p.tap("Post comment"); p.see("@egzon And snacks")
        tapBelow("@egzon And snacks", "Reply"); p.tap("Cancel"); check("cancel answers the post again", p.nodes("Replying to Egzon").isEmpty())
        p.type("One for everybody"); p.tap("Post comment"); p.see("One for everybody"); p.run(1500)
        check("a comment on the post itself", server().replies.last().let { it.body == "One for everybody" && it.under == null && it.reply_to == root.id })
        val whole = server().replies.size
        app.nav.back(); p.run(500)
        // from a notification: straight to the comment, also when it is one of the hidden ones
        app.nav.open(Page.PostPage(mine.id)); p.see("@ana Fine by me"); p.run(300); p.shot("talk-linked"); p.run(1800)
        val y = p.nodes("@ana Fine by me").last().boundsInRoot.top; p.touch(p.nodes("Like").filter { it.boundsInRoot.top < y }.maxBy { it.boundsInRoot.top }.boundsInRoot.center); p.run(500); check("like a comment", server().replies.first { it.id == mine.id }.liked)
        app.nav.open(Page.ComposePage(edit = app.posts[mine.id])); p.see("Edit comment"); p.type("Fine by all"); p.tap("Save"); p.see("@ana Fine by all")
        tapBelow("@ana Fine by all", "More"); p.see("Copy link"); p.shot("talk-menu"); check("words for a comment", p.nodes("Edit").isNotEmpty() && p.nodes("Edit post").isEmpty())
        p.tap("Delete"); p.see("Delete this comment?"); p.tap("Delete"); p.see("Comment deleted"); p.run(600)
        check("its replies go with it", p.nodes("@ana Fine by all").isEmpty() && p.nodes("@egzon And snacks").isEmpty())
        now = server(); check("counted again", now.replies.size == whole - 2 && now.post!!.replies == whole - 2 && app.posts[root.id]!!.replies == whole - 2)
        // photos go through the big editor and land in the same place
        app.nav.back(); p.run(400); app.nav.open(Page.PostPage(root.id)); p.see("Sunday coffee sounds good too."); p.run(400)
        p.device.nextPhotos = listOf(File(site, "media/_original.jpg").takeIf { it.exists() } ?: File(site, "media/rest2.webp"))
        tapBelow("Sunday coffee sounds good too.", "Reply"); p.see("Replying to Luka Petrov"); p.tap("Add photos"); p.see("Write a reply"); p.tap("Add photos"); p.see("Remove"); p.tap("Post"); p.run(1500); p.shot("talk-photo")
        now = server(); check("photo reply", now.replies.any { it.media.size == 1 && app.posts[it.under]?.body?.startsWith("Sunday coffee") == true } && app.nav.stack.size == 1)
        p.close()
    }

    /** A server that only sends the direct replies: a comment's answers are one tap away. */
    suspend fun old() {
        val p = phone("check-old", "egzon"); val app = p.app
        val root = app.api.get<Answer>("/users/mira/posts").posts.first { it.body.startsWith("Weekend plan") }
        app.nav.open(Page.PostPage(root.id)); p.see("Sunday coffee sounds good too."); p.run(500); p.shot("old")
        check("answers are one tap away", !app.api.get<Answer>("/posts/${root.id}", "thread" to 1).thread && p.nodes("View more replies (1)").size == 2)
        p.type("From the new app"); p.tap("Post comment"); p.see("From the new app"); p.run(1500)
        p.swipe(p.at(.5f, .3f), p.at(.5f, .8f)); p.tap("View more replies (1)", 0); p.see("Around nine, before it gets busy."); p.run(400); p.shot("old-comment"); check("opens the comment with its answers", app.nav.stack.size == 2)
        p.type("Works here too"); p.tap("Post comment"); p.see("Works here too"); check("answered the comment", app.api.get<Answer>("/posts/${(app.nav.stack.last().page as Page.PostPage).id}").replies.any { it.body == "Works here too" })
        p.close()
    }

    suspend fun posts() {
        val p = phone("check-posts", "egzon")
        val app = p.app
        p.see("Ana Dimitrova")
        // what is new pops up over the bell once, and goes away again
        p.until("the bubble") { app.announced > 0 }; p.run(700); p.shot("bubble"); check("the bubble told about everything", app.announced == app.news.maxOf { it.at })
        // the menu stays where it is, however far the feed is scrolled
        val menu = p.nodes("Profile").last().boundsInRoot
        repeat(3) { p.swipe(p.at(.5f, .75f), p.at(.5f, .25f)); check("menu in place while scrolling, ${it + 1}", p.nodes("Profile").lastOrNull()?.boundsInRoot == menu); p.run(500) }
        check("menu in place after scrolling", p.nodes("Profile").lastOrNull()?.boundsInRoot == menu && p.nodes("Second photo post").isEmpty()); p.shot("feed-down")
        check("the top row is out of the way while reading", p.nodes("Chats").all { it.boundsInRoot.top < 0f || it.boundsInRoot.height < 4f })
        p.swipe(p.at(.5f, .3f), p.at(.5f, .5f)); p.shot("feed-up"); check("a swipe up brings the chat button back", p.nodes("Chats").last().boundsInRoot.top >= 0f)
        p.tap("Home"); p.run(1200); check("Home leads back to the top", p.nodes("Second photo post").isNotEmpty())
        // like by button and by double tap
        val first = app.posts.values.first { it.body == "Second photo post" }
        p.tap("Like", 0); p.run(300)
        check("like shows", app.posts[first.id]!!.liked && app.posts[first.id]!!.likes == first.likes + 1)
        check("like reached the server", app.api.get<Answer>("/posts/${first.id}").post!!.liked)
        p.tap("Unlike", 0); p.run(300)
        check("unlike", !app.api.get<Answer>("/posts/${first.id}").post!!.liked)
        p.twice("Photo"); p.run(900)
        check("double tap likes", app.api.get<Answer>("/posts/${first.id}").post!!.liked)
        check("double tap doesn't open the photo", app.nav.stack.isEmpty())
        p.tap("Photo", 0); p.see("Save photo"); p.shot("viewer")
        p.swipe(p.at(.5f, .45f), p.at(.5f, .85f)); p.run(500)
        check("drag down closes the photo", app.nav.stack.isEmpty())
        // write with a photo
        p.device.nextPhotos = listOf(File(site, "media/_original.jpg").takeIf { it.exists() } ?: File(site, "media/rest2.webp"))
        p.tap("New post"); p.type("Checked from the app #test"); p.tap("Add photos"); p.see("Remove"); p.shot("compose-photo")
        p.tap("Everyone"); p.run(300); p.shot("audience"); p.tap("Only people who follow you."); p.run(400)
        p.tap("Post"); p.see("Checked from the app #test"); p.run(500); p.shot("posted")
        val mine = app.posts.values.first { it.body.startsWith("Checked") }
        check("photo arrived", mine.media.size == 1 && mine.media[0].w > 0)
        check("audience kept", mine.visibility == "followers")
        check("compose closed", app.nav.stack.isEmpty())
        // reply, edit, delete
        app.nav.open(Page.PostPage(mine.id)); p.see("Add a comment"); p.type("First reply"); p.tap("Post comment"); p.see("First reply")
        check("reply counted", app.posts[mine.id]!!.replies == 1)
        app.nav.back(); p.run(500)
        app.nav.open(Page.ComposePage(edit = app.posts[mine.id])); p.run(500); p.type("Edited from the app"); p.tap("Save"); p.run(600)
        check("edit", app.posts[mine.id]!!.let { it.body == "Edited from the app" && it.edited })
        p.tap("More", 0); p.tap("Delete post"); p.run(500); p.shot("delete"); p.tap("Delete"); p.run(700)
        check("deleted here", mine.id !in app.posts)
        check("deleted on the server", runCatching { app.api.get<Answer>("/posts/${mine.id}") }.exceptionOrNull() is ApiError)
        // search and follow
        p.tap("Search"); p.see("Find people you know"); check("search is in the menu", app.nav.tab == Tab.SEARCH && app.nav.stack.isEmpty()); p.type("stef"); p.see("Stefan Iliev"); p.run(300)
        p.tap("Follow", 0); p.run(400); p.see("Following")
        p.tap("Following"); p.run(400); p.see("Follow")
        p.type("zzzz"); p.see("No results")
        // pin a post to the profile
        app.api.post<Answer>("/posts", "body" to "A newer post", "visibility" to "public"); app.nav.select(Tab.ME); p.see("Edit profile"); p.see("A newer post"); p.run(700)
        val own = app.api.get<Answer>("/users/egzon/posts").posts.map { it.id }; val oldest = own.last(); val body = app.posts[oldest]!!.body
        app.pin(oldest, true); p.see("Pinned"); p.see(body); p.run(500); p.shot("pinned")
        check("pinned comes first on the server", app.api.get<Answer>("/users/egzon/posts").posts.first().let { it.id == oldest && it.pinned == true })
        p.tap("More", 0); p.see("Unpin from profile"); p.shot("pin-menu"); p.tap("Unpin from profile"); p.gone("Pinned"); p.run(500)
        check("the order on screen", p.nodes("A newer post").isNotEmpty() && p.nodes(body).isNotEmpty() && p.nodes("A newer post").last().boundsInRoot.top < p.nodes(body).last().boundsInRoot.top); check("unpinned", own.size == 2 && app.api.get<Answer>("/users/egzon/posts").posts.map { it.id } == own)
        // the bell: its number, the bubble, and the list behind it
        app.look(); val kinds = app.news.map { it.type }; val unread = app.pulse.notifications
        check("the bell knows what is new", unread > 0 && app.news.size == unread && "message" !in kinds)
        app.nav.select(Tab.HOME); p.run(500)
        p.tap("Notifications"); check("the bell opens the notifications", app.nav.tab == Tab.ALERTS); p.see("Mira Koleva"); p.run(400); p.shot("alerts-check"); check("the number goes away", app.pulse.notifications == 0 && app.news.isEmpty())
        app.look(); check("the server counts them as seen", app.pulse.notifications == 0 && app.news.isEmpty())
        p.tap("Home"); p.run(400); p.tap("Chats"); p.see("Friday dinner"); check("chats open from the top of Home", app.nav.stack.last().page == Page.ChatsPage); p.back(); p.run(400); check("and lead back to Home", app.nav.stack.isEmpty() && app.nav.tab == Tab.HOME)
        // profile: private account, block and unblock
        app.nav.open(Page.ProfilePage("elena")); p.see("This account is private"); p.shot("private"); app.nav.back(); p.run(500)
        app.nav.open(Page.ProfilePage("stefan")); p.see("@stefan"); p.run(400); p.tap("More"); p.tap("Block @stefan"); p.tap("Block"); p.see("You blocked @stefan")
        p.tap("Unblock"); p.gone("You blocked @stefan"); app.nav.back(); p.run(500)
        // edge swipe goes back
        app.nav.open(Page.SettingsPage); p.see("Sign out"); p.swipe(Offset(8f, 600f), Offset(620f, 620f)); p.run(500)
        check("edge swipe goes back", app.nav.stack.isEmpty())
        // settings
        app.nav.open(Page.PrivacyPage); p.see("Show me in search"); p.tap("Show me in search"); p.run(500)
        check("search switch saved", !app.api.get<Answer>("/privacy").discoverable)
        p.tap("Show me in search"); p.run(400); app.nav.back(); p.run(400)
        app.nav.open(Page.EditProfilePage); p.see("Bio"); p.type("Writing from the app", 2); p.tap("Save"); p.see("Profile saved"); p.run(400)
        check("profile saved", app.me.bio == "Writing from the app")
        app.nav.open(Page.LookPage); p.see("Deutsch"); p.tap("Deutsch"); p.run(400)
        check("language changes at once", p.nodes("Sprache").isNotEmpty())
        app.change(app.prefs.copy(language = "en", theme = "light")); p.run(400); app.change(app.prefs.copy(theme = "dark")); app.nav.back(); p.run(400)
        app.nav.open(Page.AccountPage); p.see("Download your data"); p.tap("Download your data"); p.see("Saved to your downloads")
        check("export saved", p.device.kept.any { it.startsWith("emchat-egzon") })
        app.nav.back(); p.run(400)
        // scrolling loads more and hides the bar
        app.nav.select(Tab.HOME); p.run(400)
        val before = app.posts.size
        repeat(5) { p.swipe(p.at(.5f, .85f), p.at(.5f, .15f), 80) }
        p.run(900)
        check("older posts load while scrolling (${before} to ${app.posts.size})", app.posts.size > before)
    }

    suspend fun chats() {
        val a = phone("check-ana", "ana"); val l = phone("check-luka", "luka")
        a.app.start(); l.app.start()
        a.see("Home"); l.see("Home")
        a.until("keys") { a.app.vaultState == Vault.State.READY }; l.until("keys") { l.app.vaultState == Vault.State.READY }
        val id = a.app.api.post<Answer>("/chats", "username" to "luka").id
        a.app.nav.open(Page.ChatPage(id)); a.see("End-to-end encrypted")
        a.type("Hello from Ana"); a.tap("Send"); a.see("Sent")
        l.app.nav.open(Page.ChatsPage); l.run(300)
        l.until("chat in the list or request") { l.nodes("Ana Dimitrova").isNotEmpty() || l.nodes("Message requests").isNotEmpty() }
        val request = l.nodes("Message requests").isNotEmpty()
        l.app.nav.open(Page.ChatPage(id)); l.see("Hello from Ana")
        if (request) { l.shot("request"); l.tap("Accept"); l.run(700) }
        a.see("Seen"); check("seen shows", true)
        val raw = a.app.api.get<social.emchat.MessagePage>("/chats/$id/messages").items.last().body
        check("the server only has the locked text", raw.startsWith("e2e2:") && "Hello" !in raw)
        l.type("Hello back 👋"); l.tap("Send"); a.see("Hello back 👋")
        // swipe to reply
        val at = a.nodes("Hello back 👋").last().boundsInRoot.center
        a.swipe(at, at + Offset(260f, 0f)); a.see("Reply to Luka Petrov"); a.type("Answering that"); a.tap("Send"); l.see("Answering that"); l.shot("quoted")
        // photo
        a.device.nextPhotos = listOf(File(site, "media/_original.jpg"))
        a.tap("Attach"); a.tap("Photos"); a.see("Remove"); a.tap("Send"); a.see("photo.jpg")
        l.until("the photo") { l.nodes("photo.jpg").isNotEmpty() }; l.run(700); l.shot("chat-photo")
        val file = l.app.api.get<social.emchat.MessagePage>("/chats/$id/messages").items.last().files.single()
        val stored = l.app.api.download(file.url)
        check("the stored photo is locked", !(stored[0] == 0xFF.toByte() && stored[1] == 0xD8.toByte()) && file.name == "encrypted")
        l.tap("photo.jpg"); l.see("Save photo"); l.tap("Save photo"); l.run(500); check("photo saved", "photo.jpg" in l.device.kept); l.app.nav.back(); l.run(500)
        // edit and delete
        a.tap("Answering that", hold = 700); a.tap("Edit"); a.type("Changed my answer"); a.tap("Send"); a.run(900); a.shot("edited"); l.see("Changed my answer"); l.see("Edited")
        a.tap("Changed my answer", hold = 700); a.tap("Delete for everyone"); l.see("Message deleted")
        l.tap("Hello from Ana", hold = 700); l.tap("Delete for me"); l.until("the message to go") { (l.app.nav.stack.last().bag["Room"] as Room).items.none { m -> (l.app.nav.stack.last().bag["Room"] as Room).read[m.id].let { it is Read.Clear && it.text == "Hello from Ana" } } }
        check("still there for the other person", a.nodes("Hello from Ana").isNotEmpty())
        // no connection: the message waits and can be sent again
        val token = a.app.api.token
        a.app.api.offline = true
        a.type("While offline"); a.tap("Send"); a.see("Not sent. Tap for options."); a.shot("not-sent")
        a.app.api.offline = false
        a.tap("Not sent. Tap for options."); a.tap("Send again"); l.see("While offline"); a.gone("Not sent. Tap for options.")
        check("still signed in", a.app.api.token == token)
        // blocking closes the chat
        l.app.api.post<Answer>("/users/ana/block"); a.type("Can you read this"); a.tap("Send"); a.see("Not sent. Tap for options.")
        l.app.api.post<Answer>("/users/ana/unblock")

        // a second phone: locked, wrong PIN, right PIN, old messages open
        a.app.nav.reset(); a.app.nav.open(Page.EncryptionPage); a.see("Set a backup PIN"); a.type("482915", 0); a.type("482916", 1); a.tap("Save backup"); a.see("The two PINs don't match.")
        a.type("482915", 1); a.tap("Save backup"); a.see("Backup saved")
        val second = phone("check-ana2", null)
        val before = File(site, "storage/mail").list()!!.size
        second.tap("Sign in"); second.see("Email address"); second.type("ana@example.test"); second.tap("Continue"); second.see("Check your email")
        check("a code was mailed", File(site, "storage/mail").list()!!.size == before + 1)
        second.type("000000"); second.see("That code isn't right or has expired. Check the email or request a new one."); second.shot("wrong-code")
        second.type(lastCode()); second.see("Chats"); second.until("locked") { second.app.vaultState == Vault.State.LOCKED }
        second.app.nav.open(Page.ChatPage(id)); second.see("Encrypted messages are locked on this phone."); second.see("Locked on this device"); second.shot("locked")
        second.tap("Unlock"); second.see("Your PIN"); second.type("111111"); second.tap("Unlock"); second.see("That PIN doesn't match any of your backups.")
        second.type("482915"); second.tap("Unlock"); second.see("Your chats are end-to-end encrypted"); second.app.nav.back(); second.run(600)
        second.see("Hello from Ana"); second.see("Hello back 👋"); second.shot("unlocked"); check("both phones share one key", second.app.vault!!.publicKey == a.app.vault!!.publicKey)
        second.app.signOut(); second.see("Create account")
        check("signing out ends the session", runCatching { second.app.api.token = token + "x"; second.app.api.get<Answer>("/me") }.exceptionOrNull().let { it is ApiError && it.status == 401 })
    }

    /** A group: add, rename, leave. With its own people, so it can run next to the other parts. */
    suspend fun groups() {
        val a = phone("check-daniel", "daniel"); val l = phone("check-egzon2", "egzon")
        a.app.start(); l.app.start(); a.see("Home"); l.see("Home")
        a.until("keys") { a.app.vaultState == Vault.State.READY }; l.until("keys") { l.app.vaultState == Vault.State.READY }
        val g = Regex("\"id\":(\\d+)").find(a.app.api.send("/groups", emptyList(), listOf("title" to "Checks", "members[]" to l.app.me.id), emptyList()))!!.groupValues[1].toLong()
        a.app.nav.reset(); a.app.nav.open(Page.GroupPage(g)); a.see("Add people"); a.tap("Rename"); a.type("Checked group"); a.tap("Save"); a.see("Checked group")
        a.tap("Add people"); a.run(400); a.type("ana"); a.see("Ana Dimitrova"); a.tap("Ana Dimitrova"); a.tap("Add"); a.see("3 members"); a.shot("group-details")
        l.app.nav.reset(); l.app.nav.open(Page.ChatPage(g)); l.see("Checked group"); l.run(800); l.shot("group-invite"); if (l.nodes("Accept").isNotEmpty()) { l.tap("Accept"); l.run(900) }; l.type("Hi all"); l.tap("Send"); l.see("Hi all"); l.see("3 members · Encrypted")
        l.app.nav.open(Page.GroupPage(g)); l.see("Leave group"); l.tap("Leave group"); l.tap("Leave group"); l.run(800)
        check("left the group", l.app.nav.stack.single().page == Page.ChatsPage && l.app.api.get<social.emchat.ChatList>("/chats").chats.none { it.id == g })
    }

    suspend fun signup() {
        val p = phone("check-new", null)
        val a0 = EmChat(DesktopDevice(server, File(data, "daniel"), "en")).also { it.start() }
        val name = "tester" + System.currentTimeMillis() % 100000
        p.see("The social media network built for privacy."); p.run(2300); p.shot("welcome"); p.tap("Create account"); p.see("Create your account"); p.see("Email address"); p.type("$name@example.test"); p.tap("Continue"); p.see("Check your email"); p.shot("code")
        p.type(lastCode()); p.see("Create your profile"); p.run(600); p.shot("name")
        p.type("Test Person", 0); p.type("ana", 1); p.run(900)
        check("taken names are refused", p.words().any { "taken" in it.lowercase() })
        p.type(name, 1); p.run(900); p.tap("Create account"); p.see("Protect your messages"); p.run(900); p.shot("pin")
        // the PIN step can't be skipped
        check("waiting at the PIN step", p.app.stage == EmChat.Stage.PIN && p.app.me.needs_pin)
        for (path in listOf("/feed", "/chats", "/discover", "/users/ana")) check("closed until then: $path", runCatching { p.app.api.get<Answer>(path) }.exceptionOrNull().let { it is ApiError && it.status == 403 })
        p.type("12345", 0); p.type("12345", 1); p.tap("Finish"); p.run(500); check("five characters are not enough", p.app.stage == EmChat.Stage.PIN && !p.app.vault!!.hasBackup)
        p.type("nova-482915", 0); p.type("nova-482916", 1); p.tap("Finish"); p.see("The two PINs don't match."); p.shot("pin-different")
        p.tap("Show"); p.run(300); check("the PIN can be shown", p.words().any { "nova-482915" in it })
        val reopened = Phone(DesktopDevice(server, File(data, "check-new"), "en").apply { nextPhotos = emptyList() }, File(shots))
        reopened.see("Protect your messages"); check("closing the app doesn't skip it", reopened.app.stage == EmChat.Stage.PIN)
        val elsewhere = phone("check-new2", null) // a second phone, before any PIN was chosen
        elsewhere.tap("Sign in"); elsewhere.see("Email address"); elsewhere.type("$name@example.test"); elsewhere.tap("Continue"); elsewhere.see("Check your email"); elsewhere.type(lastCode()); elsewhere.see("Protect your messages")
        elsewhere.tap("Sign out"); elsewhere.see("Create account"); check("signing out from the step", elsewhere.app.stage == EmChat.Stage.SIGNED_OUT)
        p.app.api.offline = true; p.type("nova-482915", 1); p.tap("Finish"); p.see("No connection. Check your internet and try again."); p.app.api.offline = false
        p.tap("Finish"); p.see("Welcome to EMChat"); p.shot("empty")
        check("PIN saved", p.app.vault!!.hasBackup && !p.app.me.needs_pin && p.app.me.pin_required)
        p.app.nav.open(Page.EncryptionPage); p.see("Change backup PIN"); check("no way to delete the backup", p.nodes("Delete backup").isEmpty()); p.shot("pin-settings"); p.app.nav.back(); p.run(500)
        check("the server refuses it too", runCatching { p.app.vault!!.removeBackups() }.exceptionOrNull().let { it is ApiError && it.status == 422 })
        // the other phone gets the key with that PIN
        elsewhere.tap("Sign in"); elsewhere.see("Email address"); elsewhere.type("$name@example.test"); elsewhere.tap("Continue"); elsewhere.see("Check your email"); elsewhere.type(lastCode()); elsewhere.see("Welcome to EMChat"); elsewhere.until("locked") { elsewhere.app.vaultState == Vault.State.LOCKED }
        elsewhere.app.nav.open(Page.EncryptionPage); elsewhere.see("Your PIN"); elsewhere.type("nova-482915"); elsewhere.tap("Unlock"); elsewhere.see("Your chats are end-to-end encrypted")
        check("same key on both phones", elsewhere.app.vault!!.publicKey == p.app.vault!!.publicKey); elsewhere.app.signOut(); elsewhere.see("Create account")
        check("account made", p.app.me.username == name && p.app.me.name == "Test Person")
        p.until("a key") { p.app.vaultState == Vault.State.READY }
        check("the first steps", listOf("Set up your account", "0/4", "Add a profile photo", "Share your first post", "Invite friends").all { p.nodes(it).isNotEmpty() }); p.tap("Find people you know"); p.see("Search by name or username.")
        p.back(); p.tap("Chats"); p.see("No chats yet"); p.shot("no-chats")
        // restarting keeps the member signed in, also without a connection
        val again = Phone(DesktopDevice(server, File(data, "check-new"), "en").apply { nextPhotos = emptyList() }, File(shots))
        again.app.api.offline = true
        again.see("Home"); again.see("Couldn't load this"); again.shot("offline")
        again.app.api.offline = false
        again.tap("Try again"); again.see("Welcome to EMChat")
        // a session ended elsewhere sends the member back to sign-in
        val member = p.app.me.id
        p.app.api.post<Answer>("/auth/logout"); again.app.nav.open(Page.ChatsPage); again.see("Create account")
        check("token removed from the device", again.device.load("token") == null)
        val key = again.device.load("keys-$member")
        check("the key stays on the device", key != null)
        // delete the account
        again.tap("Sign in"); again.see("Email address"); again.type("$name@example.test"); again.tap("Continue"); again.see("Check your email"); again.type(lastCode()); again.see("Home")
        again.until("same key") { again.app.vaultState == Vault.State.READY }
        again.app.nav.open(Page.AccountPage); again.see("Delete account"); again.tap("Delete account"); again.run(400); again.type(name); again.shot("delete-account"); again.tap("Delete account"); again.until("sign-in") { again.app.stage == EmChat.Stage.SIGNED_OUT }; again.see("Create account")
        check("account gone", runCatching { a0.api.get<Answer>("/users/$name") }.exceptionOrNull().let { it is ApiError && it.status == 404 })
    }

    /** Before and after the website joins in with the same account. */
    suspend fun web(second: Boolean) {
        val ana = phone("check-web-ana$second", "ana"); val egzon = phone("check-web-egzon$second", "egzon")
        egzon.see("Home"); ana.see("Home")
        egzon.until("keys") { egzon.app.vaultState == Vault.State.READY }; ana.until("keys") { ana.app.vaultState == Vault.State.READY }
        if (!second) { ana.app.vault!!.backUp("482915", true); check("backup", ana.app.vault!!.hasBackup); return }
        val id = egzon.app.api.post<Answer>("/chats", "username" to "ana").id
        egzon.app.nav.open(Page.ChatPage(id)); ana.app.nav.open(Page.ChatPage(id))
        egzon.see("From the website"); ana.see("From the website"); egzon.run(800); egzon.shot("from-website")
        check("sent encrypted by the website", (egzon.app.nav.stack.last().bag["Room"] as Room).let { r -> r.items.last { (r.read[it.id] as? Read.Clear)?.text == "From the website" }.body.startsWith("e2e2:") })
        check("same key as the website", ana.app.vaultState == Vault.State.READY)
        egzon.type("Answer from the app"); egzon.tap("Send"); ana.see("Answer from the app")
    }

    /** Sends one message to Ana, for looking at notifications on a phone. */
    suspend fun ping() {
        val egzon = phone("check-ping", "egzon"); egzon.see("Home"); egzon.until("keys") { egzon.app.vaultState == Vault.State.READY }
        egzon.app.nav.open(Page.ChatPage(egzon.app.api.post<Answer>("/chats", "username" to "ana").id))
        egzon.see("Message"); egzon.type("Are you coming tonight?"); egzon.tap("Send"); egzon.see("Sent")
        check("sent", true)
    }

    /** The PIN from the website opens the chats here, also when it was set after this app was started. */
    suspend fun pin() {
        val web = phone("check-pin1", "daniel"); web.see("Home"); web.until("keys") { web.app.vaultState == Vault.State.READY }
        val old = web.app.api.get<social.emchat.ChatList>("/chats").chats.first { it.last?.body?.startsWith("e2e") == true }
        suspend fun signIn(name: String) = phone(name, null).also { p -> p.tap("Sign in"); p.see("Email address"); p.type("daniel@example.test"); p.tap("Continue"); p.see("Check your email"); p.type(lastCode()); p.see("Chats"); p.until("locked") { p.app.vaultState == Vault.State.LOCKED } }
        suspend fun reads(p: Phone) = p.app.vault!!.prepare(listOf(old.last!!.body)).let { p.app.read(old.id, old.last!!.sender, old.last!!.body) } is Read.Clear
        suspend fun says(p: Phone, start: String) = p.until(start) { p.words().any { it.startsWith(start) } }
        // no PIN yet: there is a field all the same, and it says what to do
        val p = signIn("check-pin2"); p.tap("Chats"); p.see("Set a PIN in your browser first, then enter it here."); p.shot("pin-chats"); p.tap("Unlock your encrypted chats")
        says(p, "Your account doesn't have a PIN yet."); p.see("Your PIN"); p.run(500); p.shot("pin-none")
        p.type("482915"); p.tap("Unlock"); p.see("There is no PIN for your account yet."); p.run(300); p.shot("pin-none-error")
        // set in the browser while this page is open
        web.app.vault!!.backUp("482915", false); says(p, "Enter the PIN you set on the website"); p.run(300); p.shot("pin-field"); check("the old message is gone", p.nodes("There is no PIN for your account yet.").isEmpty())
        p.type("111111"); p.tap("Unlock"); p.see("That PIN doesn't match any of your backups."); check("not before the right PIN", !reads(p))
        p.type("482915"); p.tap("Unlock"); p.see("Your chats are end-to-end encrypted"); check("same key", p.app.vault!!.publicKey == web.app.vault!!.publicKey); check("earlier messages open", reads(p)); check("PIN can be changed now", p.nodes("Change backup PIN").isNotEmpty())
        // set in the browser while the app was somewhere else
        web.app.vault!!.removeBackups(); val q = signIn("check-pin3"); web.app.vault!!.backUp("482915", false); q.tap("Chats"); q.see("Enter your PIN to read earlier messages on this phone.")
        // a newer key that the PIN doesn't cover
        web.app.vault!!.startFresh(); val r = signIn("check-pin4"); r.app.nav.open(Page.EncryptionPage); r.see("Your PIN"); r.type("482915"); r.tap("Unlock"); says(r, "The PIN is right, but it only opens older messages."); r.run(300); r.shot("pin-older")
        check("says so instead of promising", r.app.vaultState == Vault.State.LOCKED && r.nodes("Your chats are unlocked").isEmpty()); check("older messages open anyway", reads(r))
        web.app.vault!!.backUp("592915", true); r.type("592915"); r.tap("Unlock"); r.see("Your chats are end-to-end encrypted"); check("the new PIN covers everything", r.app.vault!!.publicKey == web.app.vault!!.publicKey && reads(r))
        r.app.nav.back(); r.app.signOut(); r.see("Create account"); check("nothing left after signing out", !r.app.hasPin && r.app.vaultState == Vault.State.OFFLINE)
    }

    /** Known answers, so the building blocks can't drift from the website's. */
    fun blocks() {
        fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
        check("PIN key, plain", hex(Seal.pinKey("password", "salt".toByteArray(), 4096)) == "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a")
        val plain = Seal.pinKey("лозинка1", ByteArray(16), 1000)
        val mac = javax.crypto.Mac.getInstance("HmacSHA256").apply { init(javax.crypto.spec.SecretKeySpec("лозинка1".toByteArray(), "HmacSHA256")) }
        check("PIN key, Cyrillic, first round", hex(Seal.pinKey("лозинка1", ByteArray(16), 1)) == hex(mac.doFinal(ByteArray(16) + byteArrayOf(0, 0, 0, 1))) && plain.size == 32)
        val a = Seal.newPair(); val b = Seal.newPair()
        check("both sides agree", hex(Seal.shared(a.private, b.public, "s", "i")) == hex(Seal.shared(b.private, a.public, "s", "i")))
        check("private keys are written with their public half", Seal.unb64(a.private).size == 138 && Seal.unb64(a.public).size == 91)
        val key = Seal.random(32); val iv = Seal.random(12)
        val locked = Seal.lock(key, iv, "text".toByteArray(), "here".toByteArray())
        check("a message moved to another chat doesn't open", runCatching { Seal.open(key, iv, locked, "there".toByteArray()) }.isFailure)
        check("security code", Regex("(\\d{5} ){5}\\d{5}").matches(Seal.fingerprint(a.public)))
    }

    val problem = runBlocking(Dispatchers.Main) {
        runCatching { when (part) { "posts" -> posts(); "talk" -> talk(); "old" -> old(); "chats" -> chats(); "groups" -> groups(); "signup" -> signup(); "ping" -> ping(); "web1" -> web(false); "web2" -> web(true); "blocks" -> blocks(); "pin" -> pin() } }.exceptionOrNull()
    }
    if (problem != null) { bad++; println("STOPPED $part: ${problem.message ?: problem}"); if (problem !is IllegalStateException) problem.printStackTrace(System.out) }
    println("$part: $good passed, $bad failed")
    exitProcess(if (bad == 0) 0 else 1)
}
