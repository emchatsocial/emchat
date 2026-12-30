package social.emchat

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A problem worth showing: the message is already in the member's language. */
class ApiError(message: String, val status: Int) : Exception(message)

/** A file on its way to the server. */
class Upload(val field: String, val name: String, val mime: String, val bytes: ByteArray)

val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

/** Talks to the EMChat server. Every request carries this device's own sign-in token. */
class Api(private val server: String, private val language: () -> String, private val signedOut: () -> Unit) {
    @Volatile var token: String = ""

    /** Only for checks: behaves as if there were no connection. */
    @Volatile var offline = false

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    /** Pictures are listed as /media/…; this makes them complete addresses. */
    fun link(path: String): String = if (path.startsWith("/")) server + path else path

    suspend inline fun <reified T> get(path: String, vararg query: Pair<String, Any?>): T =
        json.decodeFromString(send(path, query.toList(), null, emptyList()))

    suspend inline fun <reified T> post(path: String, vararg form: Pair<String, Any?>, files: List<Upload> = emptyList()): T =
        json.decodeFromString(send(path, emptyList(), form.toList(), files))

    suspend fun send(path: String, query: List<Pair<String, Any?>>, form: List<Pair<String, Any?>>?, files: List<Upload>): String {
        if (offline) throw ApiError(T("No connection. Check your internet and try again."), 0)
        val url = "$server/api$path".toHttpUrl().newBuilder()
        query.forEach { (k, v) -> if (v != null) url.addQueryParameter(k, v.toString()) }
        val request = Request.Builder().url(url.build()).header("Accept", "application/json").header("Accept-Language", language())
        val used = token
        if (used.isNotEmpty()) request.header("X-EMChat-Token", used)
        if (form != null) {
            request.post(
                if (files.isEmpty()) {
                    FormBody.Builder().apply { form.forEach { (k, v) -> if (v != null) add(k, v.toString()) } }.build()
                } else {
                    MultipartBody.Builder().setType(MultipartBody.FORM).apply {
                        form.forEach { (k, v) -> if (v != null) addFormDataPart(k, v.toString()) }
                        files.forEach { addFormDataPart(it.field, it.name, it.bytes.toRequestBody(it.mime.toMediaType())) }
                    }.build()
                },
            )
        }
        val (status, text) = http.newCall(request.build()).await { it.code to it.body.string() }
        if (status in 200..299) return text
        val answer = runCatching { json.decodeFromString<Answer>(text) }.getOrNull()
        if (status == 401 && answer?.auth == false && used.isNotEmpty() && used == token) signedOut()
        throw ApiError(answer?.error ?: T("Something went wrong. Please try again."), status)
    }

    suspend fun download(path: String): ByteArray =
        http.newCall(Request.Builder().url(link(path)).build()).await {
            if (!it.isSuccessful) throw ApiError(T("This file couldn't be loaded."), it.code)
            it.body.bytes()
        }

    private suspend fun <R> Call.await(read: (Response) -> R): R = suspendCancellableCoroutine { wait ->
        wait.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!wait.isCancelled) wait.resumeWithException(ApiError(T("No connection. Check your internet and try again."), 0))
            }

            override fun onResponse(call: Call, response: Response) {
                val result = runCatching { response.use(read) }
                if (wait.isCancelled) return
                result.fold({ wait.resume(it) }, { wait.resumeWithException(if (it is IOException) ApiError(T("No connection. Check your internet and try again."), 0) else it) })
            }
        })
    }
}
