package social.emchat

import kotlinx.serialization.json.Json
import kotlin.concurrent.Volatile

/** A problem worth showing: the message is already in the member's language. */
class ApiError(message: String, val status: Int) : Exception(message)

/** A file on its way to the server. */
class Upload(val field: String, val name: String, val mime: String, val bytes: ByteArray)

/** What came back from the server. */
class Reply(val status: Int, val body: ByteArray)

/** The server couldn't be reached. */
class NoConnection : Exception()

val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

/** Talks to the EMChat server. Every request carries this device's own sign-in token. [Net] is the phone's own part. */
class Api(private val server: String, private val language: () -> String, private val signedOut: () -> Unit) {
    @Volatile var token: String = ""

    /** Only for checks: behaves as if there were no connection. */
    @Volatile var offline = false

    private val net = Net()

    /** Pictures are listed as /media/…; this makes them complete addresses. */
    fun link(path: String): String = if (path.startsWith("/")) server + path else path

    suspend inline fun <reified T> get(path: String, vararg query: Pair<String, Any?>): T =
        json.decodeFromString(send(path, query.toList(), null, emptyList()))

    suspend inline fun <reified T> post(path: String, vararg form: Pair<String, Any?>, files: List<Upload> = emptyList()): T =
        json.decodeFromString(send(path, emptyList(), form.toList(), files))

    suspend fun send(path: String, query: List<Pair<String, Any?>>, form: List<Pair<String, Any?>>?, files: List<Upload>): String {
        if (offline) throw noConnection()
        val used = token
        val headers = buildList {
            add("Accept" to "application/json")
            add("Accept-Language" to language())
            if (used.isNotEmpty()) add("X-EMChat-Token" to used)
        }
        val reply = try { net.send("$server/api$path", given(query), headers, form?.let(::given), files) } catch (_: NoConnection) { throw noConnection() }
        val text = reply.body.decodeToString()
        if (reply.status in 200..299) return text
        val answer = runCatching { json.decodeFromString<Answer>(text) }.getOrNull()
        if (reply.status == 401 && answer?.auth == false && used.isNotEmpty() && used == token) signedOut()
        throw ApiError(answer?.error ?: T("Something went wrong. Please try again."), reply.status)
    }

    suspend fun download(path: String): ByteArray {
        val reply = try { net.send(link(path), emptyList(), emptyList(), null, emptyList()) } catch (_: NoConnection) { throw noConnection() }
        if (reply.status !in 200..299) throw ApiError(T("This file couldn't be loaded."), reply.status)
        return reply.body
    }

    private fun given(list: List<Pair<String, Any?>>) = list.mapNotNull { (k, v) -> v?.let { k to it.toString() } }
    private fun noConnection() = ApiError(T("No connection. Check your internet and try again."), 0)
}