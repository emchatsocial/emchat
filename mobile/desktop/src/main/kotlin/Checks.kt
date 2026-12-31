import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import social.emchat.cut
import social.emchat.AlertPage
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

    /** Many follow requests are one line with a page of its own, a few are shown directly. Needs 40 of them on the test server. */
    suspend fun requests() {
        val p = phone("check-requests", "egzon"); val app = p.app
        suspend fun server() = app.api.get<AlertPage>("/notifications")
        fun waiting() = p.nodes("Approve").size
        p.see("Ana Dimitrova"); app.look(); p.run(400)
        check("requests count under the bell", app.news.count { it.type == "follow_request" } == 40 && app.news.size == app.pulse.notifications)
        p.tap("Notifications"); p.see("Lea Berger and 39 others"); p.run(400); p.shot("requests-line")
        check("one line instead of forty rows", waiting() == 0)
        val (one, two, three) = server().requests
        p.tap("Follow requests"); p.see("@${one.username}"); p.see("40"); p.run(500); p.shot("requests-page")
        p.tap("Approve", 0); p.see("Follow back"); p.see("39"); p.tap("Decline", 0); p.gone("@${two.username}"); p.see("38"); p.tap("Follow back"); p.see("Following"); p.run(500); p.shot("requests-answered")
        server().let { now -> check("the server knows", now.requests_total == 38 && now.requests.none { it.id == one.id || it.id == two.id } && now.items.none { it.unread && it.type == "follow_request" }) }
        check("following back", app.api.get<Answer>("/users/${one.username}").user!!.let { it.follow != "none" && it.follows_you })
        app.nav.open(Page.ProfilePage(three.username)); p.see("@${three.username}"); p.run(500); app.nav.back(); p.run(600); check("back on the same page", p.nodes("38").isNotEmpty() && p.nodes("Following").isNotEmpty())
        server().requests.drop(2).forEach { app.api.post<Answer>("/users/${it.username}/deny") }
        app.nav.back(); p.until("two rows") { waiting() == 2 }; p.run(400); p.shot("requests-few")
        check("no line for two", p.nodes("Follow requests").size == 1 && app.nav.stack.isEmpty())
        p.tap("Approve", 0); p.see("Follow back"); p.tap("Decline"); p.until("answered") { waiting() == 0 }; p.run(500); p.shot("requests-none-left")
        check("nobody is left", server().let { it.requests.isEmpty() && it.requests_total == 0 })
        app.nav.open(Page.RequestsPage(social.emchat.ui.AlertState(app))); p.see("You're all caught up"); p.run(400); p.shot("requests-empty")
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

    /** A real PNG of a few kilobytes that unfolds to [side] times [side] dots. */
    fun hugePicture(side: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(); val data = java.io.DataOutputStream(out)
        fun part(kind: String, bytes: ByteArray) { data.writeInt(bytes.size); val all = kind.toByteArray() + bytes; data.write(all); data.writeInt(java.util.zip.CRC32().apply { update(all) }.value.toInt()) }
        data.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 13, 10, 26, 10))
        part("IHDR", java.nio.ByteBuffer.allocate(13).putInt(side).putInt(side).put(1).put(0).put(0).put(0).put(0).array())
        val packed = java.io.ByteArrayOutputStream(); java.util.zip.DeflaterOutputStream(packed).use { z -> val row = ByteArray(1 + (side + 7) / 8); repeat(side) { z.write(row) } }
        part("IDAT", packed.toByteArray()); part("IEND", ByteArray(0))
        return out.toByteArray()
    }
    /** Messages from someone who wrote their own program: nothing in them may crash, freeze or mislead the app. Each one gets a group of its own. */
    suspend fun hostile(half: Int) {
        val l = phone("check-h$half-luka", "luka"); val a = phone("check-h$half-ana", "ana")
        l.app.start(); a.app.start(); l.see("Home"); a.see("Home")
        l.until("keys") { l.app.vaultState == Vault.State.READY }; a.until("keys") { a.app.vaultState == Vault.State.READY }
        a.app.vault!!.backUp("482915", true)
        val me = l.app.me.id
        val mine = Regex("\"([A-Za-z0-9+/=]{100,})\":\"([A-Za-z0-9+/=]{100,})\"").findAll(l.device.load("keys-$me")!!.decodeToString()).associate { it.groupValues[1] to it.groupValues[2] }
        fun words(text: String) = kotlinx.serialization.json.JsonPrimitive(text).toString()
        l.device.nextPhotos = listOf(File(site, "media/_original.jpg")); val photo = l.device.pickPhotos(1).single().bytes

        /** Locks whatever is in [raw], also when it isn't a message at all. */
        suspend fun send(name: String, raw: String, files: List<ByteArray> = emptyList()): Long {
            val chat = Regex("\"id\":(\\d+)").find(l.app.api.send("/groups", emptyList(), listOf("title" to name, "members[]" to a.app.me.id), emptyList()))!!.groupValues[1].toLong()
            runCatching { a.app.api.post<Answer>("/chats/$chat/accept") }
            val to = l.app.vault!!.recipients(chat).first!!
            val from = to.first { it.user_id == me }
            val key = Seal.random(32); val iv = Seal.random(12)
            val text = Seal.lock(key, iv, raw.encodeToByteArray(), "emchat2:$chat:$me:${from.id}".encodeToByteArray())
            val keys = to.joinToString(",") { val i = Seal.random(12); "\"${it.id}\":\"${Seal.b64u(i)}.${Seal.b64u(Seal.lock(Seal.shared(mine.getValue(from.public_key), it.public_key, "emchat-e2e2:$chat", "${from.id}:${it.id}"), i, key))}\"" }
            val body = "e2e2:" + Seal.b64u("{\"s\":${from.id},\"w\":{$keys},\"iv\":\"${Seal.b64u(iv)}\",\"ct\":\"${Seal.b64u(text)}\"}".encodeToByteArray())
            l.app.api.post<Answer>("/chats/$chat/messages", "body" to body, files = files.map { social.emchat.Upload("files[]", "encrypted.bin", "application/octet-stream", it) })
            return chat
        }
        fun text(t: String) = "{\"v\":2,\"t\":${words(t)},\"a\":[]}"

        /** A file as the sender describes it, which doesn't have to be true. */
        fun file(bytes: ByteArray, name: String, mime: String, w: String = "0", h: String = "0", s: String = "${bytes.size}") = l.app.vault!!.lockFile(name, mime, bytes, 0, 0).let { (info, locked) ->
            "{\"k\":\"${info.k}\",\"iv\":\"${info.iv}\",\"n\":${words(name)},\"m\":${words(mime)},\"s\":$s,\"w\":$w,\"h\":$h}" to locked
        }
        suspend fun files(name: String, vararg all: Pair<String, ByteArray>) = send(name, "{\"v\":2,\"t\":\"\",\"a\":[${all.joinToString(",") { it.first }}]}", all.map { it.second })

        val chats = linkedMapOf<String, suspend () -> Long>(
            "Long text" to { send("Long text", text("a".repeat(32_000))) },
            "Empty lines" to { send("Empty lines", text("a" + "\n".repeat(16_000) + "b")) },
            "Many links" to { send("Many links", text("http://a.co ".repeat(2_700))) },
            "Many names" to { send("Many names", text("@a ".repeat(10_900))) },
            "Stacked accents" to { send("Stacked accents", text("Z" + "\u0335\u0321\u0489".repeat(5_300))) },
            "Half letters" to { send("Half letters", "{\"v\":2,\"t\":\"" + "\\ud83d".repeat(5_000) + "\",\"a\":[]}") },
            "Turned text" to { send("Turned text", text("\u202E\u2066\u2067".repeat(3_000) + "abc")) },
            "Not a message" to { send("Not a message", "{\"v\":\"x\",\"t\":{\"a\":1},\"a\":\"no\"}") },
            "Nested" to { send("Nested", "{\"v\":2,\"t\":\"nested\",\"x\":" + "[".repeat(16_000) + "]".repeat(16_000) + "}") },
            "Nested files" to { send("Nested files", "{\"v\":2,\"t\":\"nested\",\"a\":" + "[".repeat(16_000) + "]".repeat(16_000) + "}") },
            "Odd sizes" to { files("Odd sizes", file(photo, "a.jpg", "image/jpeg", "1", "2147483647", "-5"), file(photo, "b.jpg", "image/jpeg", "-2147483648", "3"), file(photo, "c.jpg", "image/jpeg", "2147483647", "1", "9223372036854775807")) },
            "Too big numbers" to { files("Too big numbers", file(photo, "a.jpg", "image/jpeg", "99999999999999999999", "1e9")) },
            "No pictures" to { files("No pictures", file(ByteArray(3_000) { it.toByte() }, "a.png", "image/png"), file(ByteArray(12), "b.jpg", "image/jpeg"), file("<svg xmlns='http://www.w3.org/2000/svg'/>".toByteArray(), "c.svg", "image/svg+xml"), file("<h1>Not a photo</h1>".toByteArray(), "d.jpg", "text/html")) },
            "Huge picture" to { files("Huge picture", file(hugePicture(20_000), "holiday.png", "image/png", "1200", "900")) },
            "File names" to { files("File names", file(photo, "../../../../evil.apk", "application/vnd.android.package-archive"), file(photo, "holiday\u202Egpj.apk", "application/octet-stream"), file(photo, "n".repeat(3_000) + ".txt", "text/plain"), file(photo, "two\nlines\u0000.txt", "text/plain"), file(photo, "..", "text/plain"), file(photo, "", "")) },
            "Files that aren't there" to { send("Files that aren't there", "{\"v\":2,\"t\":\"\",\"a\":[" + List(140) { file(ByteArray(0), "x", "image/png").first }.joinToString(",") + "]}", listOf(ByteArray(64))) },
        ).entries.filterIndexed { i, _ -> i % 2 == half }.associate { it.key to it.value() }

        if (half == 0) {
            // A member whose key is made up: right shape, but nobody can write to it
            val m = phone("check-h-daniel", "daniel"); m.app.start(); m.see("Home"); m.until("keys") { m.app.vaultState == Vault.State.READY }
            m.app.api.post<Answer>("/e2e/setup", "public_key" to java.util.Base64.getEncoder().encodeToString(Seal.unb64(m.app.vault!!.publicKey).copyOf(27) + ByteArray(64) { 7 })); m.close()
            val g = Regex("\"id\":(\\d+)").find(l.app.api.send("/groups", emptyList(), listOf("title" to "Broken key", "members[]" to a.app.me.id, "members[]" to m.app.me.id), emptyList()))!!.groupValues[1].toLong()
            runCatching { a.app.api.post<Answer>("/chats/$g/accept") }
            l.app.nav.open(Page.ChatPage(g)); l.see("Broken key"); l.run(600); l.type("Still works"); l.tap("Send"); l.see("Still works"); l.run(1_200)
            val room = l.app.nav.stack.last().bag["Room"] as Room
            check("a broken key doesn't stop the group", room.waiting.isEmpty() && room.items.any { it.body.startsWith("e2e2:") })
            a.app.nav.open(Page.ChatPage(g)); a.see("Still works"); check("the others can read it", true); a.app.nav.back(); l.app.nav.back()
        }
        a.close()
        fun again() = Phone(DesktopDevice(server, File(data, "check-h$half-ana"), "en").apply { nextPhotos = emptyList() }, File(shots))
        suspend fun tried(what: String, block: suspend () -> Unit) {
            val from = System.currentTimeMillis()
            val problem = try { block(); null } catch (e: Throwable) { e }
            val took = System.currentTimeMillis() - from
            println("     $what: $took ms" + if (problem != null) " ${problem.javaClass.simpleName} ${problem.message.orEmpty().take(160)}" else "")
            check(what, problem == null && took < 9_000)
        }
        tried("the list of chats") { val p = again(); p.app.start(); p.see("Home"); p.until("keys") { p.app.vaultState == Vault.State.READY }; p.app.nav.open(Page.ChatsPage); p.run(1_200); p.shot("hostile-list"); p.close() }
        for ((name, chat) in chats) tried(name) {
            val p = again(); p.app.start(); p.see("Home"); p.until("keys") { p.app.vaultState == Vault.State.READY }
            p.app.nav.open(Page.ChatPage(chat)); p.until("the message") { (p.app.nav.stack.last().bag["Room"] as? Room)?.let { r -> r.loaded && r.items.any { it.sender.id == me && it.kind != "system" && r.read[it.id] != null } } == true }
            p.run(1_500); p.shot("hostile-" + name.lowercase().replace(' ', '-').replace("'", ""))
            p.swipe(p.at(.5f, .4f), p.at(.5f, .7f)); p.app.nav.back(); p.run(500)
            check("$name: back out of the chat", p.app.nav.stack.isEmpty()); p.close()
        }
        l.close()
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
        // no PIN yet: one can be chosen right there, and "I already have a PIN" asks the server again
        val p = signIn("check-pin2"); p.tap("Chats"); p.see("Choose a PIN to use encrypted chats on this phone."); p.shot("pin-chats"); p.tap("Set a PIN for your chats")
        p.see("New PIN"); p.see("Repeat PIN"); says(p, "Earlier messages can't be opened here."); p.run(500); p.shot("pin-none")
        p.tap("I already have a PIN"); p.see("There is no PIN for your account yet."); p.run(300); p.shot("pin-none-error"); check("nothing changed by asking", p.app.vaultState == Vault.State.LOCKED)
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
        // the first PIN, chosen on the new phone
        web.app.vault!!.removeBackups(); val before = web.app.vault!!.publicKey
        val n = signIn("check-pin5"); n.app.nav.open(Page.EncryptionPage); n.see("Repeat PIN"); n.type("735106", 0); n.type("735107", 1); n.tap("Set a PIN"); n.see("The two PINs don't match."); check("no key before the PIN is right", n.app.vaultState == Vault.State.LOCKED)
        n.type("735106", 1); n.tap("Set a PIN"); n.see("Your chats are end-to-end encrypted"); n.run(300); n.shot("pin-first"); check("PIN saved with the new key", n.app.hasPin && n.app.vault!!.publicKey != before)
        web.app.checkVault(); check("the other device asks for it", web.app.vaultState == Vault.State.LOCKED && web.app.hasPin)
        web.app.unlock("735106"); check("and opens with it, earlier messages included", web.app.vaultState == Vault.State.READY && web.app.vault!!.publicKey == n.app.vault!!.publicKey && reads(web))
    }

    /** A lost phone is on the list of another device, and signing it out there really shuts it out. */
    suspend fun devices() {
        suspend fun signIn(p: Phone) { p.tap("Sign in"); p.see("Email address"); p.type("ana@example.test"); p.tap("Continue"); p.see("Check your email"); p.type(lastCode()); p.until("signed in", 15000) { p.app.stage == EmChat.Stage.IN }; p.run(900) }
        val lost = phone("check-devices1", null); signIn(lost); check("the lost phone works", lost.app.api.get<social.emchat.ChatList>("/chats").chats.isNotEmpty())
        val p = phone("check-devices2", "ana"); p.see("Home"); val app = p.app
        suspend fun list() = app.api.get<Answer>("/devices").devices
        app.nav.open(Page.SettingsPage); p.tap("Devices"); p.see("This device"); p.see("Other devices"); p.run(500); p.shot("devices")
        val all = list(); val others = all.filter { !it.here }
        check("this phone is marked", all.count { it.here } == 1 && all.first().here); check("every other device has its button", p.nodes("Sign out").size == others.size); check("browsers and phones are listed", others.any { it.name == "Safari on iPad" } && others.any { it.name == "EMChat app on Samsung SM-S911B" })
        val old = lost.app.api.token
        p.tap("Sign out", others.indexOfFirst { it.name == "EMChat app on Preview window" }); p.see("That device is signed out."); p.run(300); p.shot("devices-one-out")
        check("gone from the list", list().size == all.size - 1 && p.nodes("Sign out").size == others.size - 1)
        lost.until("signed out", 40000) { lost.app.stage == EmChat.Stage.SIGNED_OUT }; lost.see("You've been signed out on this device. Please sign in again."); lost.run(500); lost.shot("devices-lost-phone")
        check("no sign-in left on the lost phone", lost.device.load("token") == null && lost.device.load("me") == null && lost.app.api.token.isEmpty() && lost.app.posts.isEmpty() && lost.app.opened.isEmpty())
        val thief = social.emchat.Api(server, { "en" }) {}.apply { token = old }
        listOf("/me", "/feed", "/chats", "/chats/1/messages", "/e2e/backup", "/devices").forEach { path -> check("the old sign-in opens $path", runCatching { thief.get<Answer>(path) }.exceptionOrNull().let { it is ApiError && it.status == 401 }) }
        phone("check-devices1", null).let { again -> again.see("Create account"); check("still out after a restart", again.app.stage == EmChat.Stage.SIGNED_OUT); again.close() }
        signIn(lost); check("the owner can sign in on it again", lost.app.stage == EmChat.Stage.IN)
        p.tap("Sign out all other devices"); p.see("This phone stays signed in."); p.run(400); p.shot("devices-all-ask"); p.tap("Cancel"); p.gone("This phone stays signed in."); p.run(400); check("cancel changes nothing", list().size == all.size)
        p.tap("Sign out all other devices"); p.see("This phone stays signed in."); p.run(400); p.tap("Sign out", p.nodes("Sign out").size - 1); p.see("All other devices are signed out."); p.see("No other devices are listed."); p.run(500); p.shot("devices-none")
        check("only this phone is left", list().let { it.size == 1 && it.first().here } && app.stage == EmChat.Stage.IN)
        lost.until("signed out", 40000) { lost.app.stage == EmChat.Stage.SIGNED_OUT }
        app.nav.back(); p.run(600); app.api.offline = true; p.tap("Devices"); p.see("Couldn't load this"); app.api.offline = false; p.tap("Try again"); p.see("This device"); check("loads after a lost connection", p.nodes("Couldn't load this").isEmpty())
        p.close(); lost.close()
    }

    /** Signing out: from the first moment on, nothing of the account may be drawn any more, also not an empty profile. */
    suspend fun leave() {
        val p = phone("check-leave", "ana"); p.see("Home"); p.tap("Profile"); p.see("Edit profile"); p.run(600)
        p.app.forget(); p.until("signed out") { p.app.stage == EmChat.Stage.SIGNED_OUT }
        val seen = LinkedHashSet<String>()
        repeat(30) { p.run(16); seen += p.words(); if (it == 6) p.shot("leave") }
        check("only the start screen appears: ${seen.take(12)}", seen.isNotEmpty() && listOf("This account is private", "Edit profile", "Profile", "Message", "Posts", "@", "New post").none { it in seen })
        p.see("Create account"); p.run(500); p.shot("leave-done"); p.close()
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

    /** Names, texts, pictures and answers that come from somebody else. */
    fun careful() {
        val names = mapOf(
            "../../../../evil.apk" to "evil.apk", "..\\..\\evil.bat" to "evil.bat", "/etc/hosts" to "hosts", ".." to "", "." to "", "" to "", "a/.." to "", " .hidden " to "hidden",
            "holiday\u202Egpj.apk" to "holidaygpj.apk", "two\nlines\u0000.txt" to "twolines.txt", "a:b*c?.txt" to "a_b_c_.txt", "Plan for Friday.pdf" to "Plan for Friday.pdf",
            "Скопје 2026.jpg" to "Скопје 2026.jpg", "\uD83D\uDE00.png" to "\uD83D\uDE00.png", "x".repeat(3_000) + ".txt" to "x".repeat(96) + ".txt", "y".repeat(300) to "y".repeat(100),
        )
        names.forEach { (from, to) -> val got = social.emchat.cleanName(from); check("name ${to.take(20)}: ${got.take(40)}", got == to) }
        check("cleaning twice changes nothing", names.keys.all { social.emchat.cleanName(it).let { once -> social.emchat.cleanName(once) == once } })
        val dice = java.util.Random(7); val odd = "../\\:\u202E\u0000\n. a\uD83D\uDE00\u200B\"é"
        check("no name gets out", (1..20_000).all { val made = social.emchat.cleanName(String(CharArray(dice.nextInt(140)) { odd[dice.nextInt(odd.length)] })); made.length <= 100 && made.none { it in "/\\:\u202E\u0000\n\"\u200B" } && !made.startsWith(".") && !made.endsWith(".") })

        val usual = "Hello\n\nhow are you? \uD83D\uDE00 https://emchat.social"
        check("ordinary messages stay as they are", social.emchat.readable(usual) == usual && "z".repeat(4_000).let { social.emchat.readable(it) == it })
        check("long ones end", social.emchat.readable("a".repeat(32_000)).length == 8_001 && social.emchat.readable("a" + "\n".repeat(16_000) + "b") == "a…" && social.emchat.readable("1\n".repeat(5_000)).count { it == '\n' } < 400)
        check("half letters are replaced", social.emchat.readable("\uD83D\uD83D!") == "\uFFFD\uFFFD!" && "ab\uD83D\uDE00".cut(3) == "ab")

        val pictures = File(site, "media").walk().filter { it.isFile && it.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif") }.toList()
        val wrong = pictures.filter { f -> val bytes = f.readBytes(); val real = org.jetbrains.skia.Image.makeFromEncoded(bytes); social.emchat.pictureSize(bytes) != (real.width to real.height) || !social.emchat.isPicture(bytes) }
        check("sizes of ${pictures.size} real pictures (${pictures.map { it.extension }.distinct()}) ${wrong.map { it.name }.take(3)}", pictures.isNotEmpty() && wrong.isEmpty())
        val drawn = java.awt.image.BufferedImage(321, 123, java.awt.image.BufferedImage.TYPE_INT_RGB)
        listOf("png", "jpg", "gif").forEach { kind -> val out = java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(drawn, kind, out); check("size of a $kind", social.emchat.pictureSize(out.toByteArray()) == 321 to 123) }
        org.jetbrains.skia.Image.makeFromEncoded(File(site, "media/_original.jpg").readBytes()).let { whole ->
            listOf(100, 60).forEach { quality -> val made = whole.encodeToData(org.jetbrains.skia.EncodedImageFormat.WEBP, quality)!!.bytes; check("size of a webp $quality", social.emchat.pictureSize(made) == whole.width to whole.height) }
        }
        check("far too large", !social.emchat.isPicture(hugePicture(20_000)) && social.emchat.isPicture(hugePicture(5_000)))
        check("not a picture", listOf(ByteArray(0), ByteArray(12), ByteArray(3_000) { it.toByte() }, "<svg xmlns='http://www.w3.org/2000/svg'/>".toByteArray(), "GIF89a".toByteArray()).none { social.emchat.isPicture(it) })
        val start = File(site, "media/_original.jpg").readBytes().copyOf(4_000)
        check("broken pictures never crash", (1..30_000).all { val cut = start.copyOf(dice.nextInt(4_000)); repeat(6) { if (cut.isNotEmpty()) cut[dice.nextInt(cut.size)] = dice.nextInt().toByte() }; runCatching { social.emchat.isPicture(cut) }.isSuccess })

        // A server that points somewhere else: the sign-in token must not go there
        var stolen: String? = null; var asked = false
        val other = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0).apply { createContext("/") { x -> asked = true; stolen = x.requestHeaders.getFirst("X-EMChat-Token"); x.sendResponseHeaders(200, 2); x.responseBody.use { it.write("{}".toByteArray()) } }; start() }
        val first = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0).apply { createContext("/") { x -> x.responseHeaders.add("Location", "http://localhost:${other.address.port}/"); x.sendResponseHeaders(302, -1); x.close() }; start() }
        val reply = runBlocking { social.emchat.Net().send("http://127.0.0.1:${first.address.port}/api/me", emptyList(), listOf("X-EMChat-Token" to "secret"), null, emptyList()) }
        check("the sign-in token stays with EMChat (${reply.status}, $stolen)", reply.status == 302 && !asked)
        first.stop(0); other.stop(0)
    }

    val problem = runBlocking(Dispatchers.Main) {
        runCatching { when (part) { "leave" -> leave(); "requests" -> requests(); "posts" -> posts(); "talk" -> talk(); "old" -> old(); "chats" -> chats(); "groups" -> groups(); "hostile1" -> hostile(0); "hostile2" -> hostile(1); "signup" -> signup(); "ping" -> ping(); "web1" -> web(false); "web2" -> web(true); "blocks" -> blocks(); "careful" -> careful(); "pin" -> pin(); "devices" -> devices() } }.exceptionOrNull()
    }
    if (problem != null) { bad++; println("STOPPED $part: ${problem.message ?: problem}"); if (problem !is IllegalStateException) problem.printStackTrace(System.out) }
    println("$part: $good passed, $bad failed")
    exitProcess(if (bad == 0) 0 else 1)
}
