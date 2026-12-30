import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import social.emchat.Answer
import social.emchat.EmChat
import social.emchat.Page
import social.emchat.Picked
import social.emchat.Room
import social.emchat.Vault
import java.io.File

/** Signs sample people in to the private test server and lets them write to each other, encrypted, through the app's own code. */
class Sample(val name: String, server: String, data: File, private val mail: File) {
    val device = DesktopDevice(server, File(data, name), "en").apply { nextPhotos = emptyList() }
    val app = EmChat(device)

    suspend fun signIn() {
        val before = mail.list().orEmpty().toSet()
        val request = app.api.post<Answer>("/auth/start", "email" to "$name@example.test").request
        val file = mail.listFiles().orEmpty().filter { it.name !in before }.maxBy { it.lastModified() }
        val code = Regex("\\b\\d{6}\\b").find(file.readText())!!.value
        app.signedIn(app.api.post<Answer>("/auth/verify", "request" to request, "code" to code, "device" to device.name).token)
        check(app.vaultState == Vault.State.READY) { "$name: ${app.vaultState}" }
    }

    suspend fun chatWith(username: String) = Room(app, app.api.post<Answer>("/chats", "username" to username).id).also { it.load() }

    suspend fun Room.say(text: String, files: List<Picked> = emptyList(), to: Int? = null) {
        sync()
        send(text, files, to?.let { items[items.size - it] })
        val from = System.currentTimeMillis()
        while (waiting.isNotEmpty()) { delay(20); check(waiting.none { it.failed }) { "not sent: $text / ${app.note}" }; check(System.currentTimeMillis() - from < 20_000) }
    }
}

fun photo(file: File): Picked {
    val bytes = file.readBytes()
    val image = org.jetbrains.skia.Image.makeFromEncoded(bytes)
    return Picked(file.name, "image/webp", bytes, image.width, image.height)
}

/** arguments: folder of the test server, folder for the app's data */
fun main(args: Array<String>) = runBlocking {
    val site = File(args[0])
    val server = System.getProperty("emchat.server") ?: "http://127.0.0.1:8130"
    withContext(Dispatchers.Main) {
        val (egzon, ana, luka, daniel) = listOf("egzon", "ana", "luka", "daniel").map { Sample(it, server, File(args[1]), File(site, "storage/mail")).also { s -> s.signIn() } }
        val media = File(site, "media")
        val a = ana.chatWith("egzon")
        val e = egzon.chatWith("ana")
        with(ana) { a.say("Are you still coming on Sunday?"); a.say("The market opens at eight") }
        with(egzon) { e.say("Yes, I'll be there"); e.say("Save me some of that lemon cake 🍋") }
        with(ana) { a.say("Only if you try the new one first", to = 1); a.say("", listOf(photo(File(media, "rest9.webp")))); a.say("Fourth try. Finally happy with it.") }
        with(egzon) { e.say("That looks great"); e.say("😍") }
        with(ana) { a.say("See you there at 10") }
        val l = luka.chatWith("egzon")
        with(luka) { l.say("Morning session moved to 7, does that work for you?") }
        val d = daniel.chatWith("egzon")
        with(daniel) { d.say("Table for four on Friday is yours."); d.say("I put you by the window.") }
        val group = egzon.app.api.send("/groups", emptyList(), listOf("title" to "Friday dinner", "members[]" to ana.app.me.id, "members[]" to luka.app.me.id, "members[]" to daniel.app.me.id), emptyList())
        val id = social.emchat.json.decodeFromString<Answer>(group).id
        with(egzon) { Room(app, id).also { it.load() }.say("Who's in for Friday at eight?") }
        with(ana) { Room(app, id).also { it.load() }.say("Me! Bringing dessert") }
        with(luka) { Room(app, id).also { it.load() }.say("In, but I'll be twenty minutes late") }
        with(daniel) { Room(app, id).also { it.load() }.say("Kitchen's open until eleven, no rush") }
        System.getProperty("emchat.pin")?.let { egzon.app.vault!!.backUp(it, replace = false) }
        println("samples ready: ${egzon.app.api.get<social.emchat.ChatList>("/chats").chats.size} chats")
    }
}
