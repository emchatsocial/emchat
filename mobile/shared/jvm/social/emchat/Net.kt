package social.emchat

import kotlinx.coroutines.suspendCancellableCoroutine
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

/** Sends requests on Android and on computers. The iPhone has its own version with the same name. */
class Net {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        // The sign-in token goes to EMChat only, wherever an answer may point
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /** Posts when there is a [form], otherwise only reads. Throws [NoConnection] when the server can't be reached. */
    suspend fun send(url: String, query: List<Pair<String, String>>, headers: List<Pair<String, String>>, form: List<Pair<String, String>>?, files: List<Upload>): Reply {
        val address = url.toHttpUrl().newBuilder()
        query.forEach { (k, v) -> address.addQueryParameter(k, v) }
        val request = Request.Builder().url(address.build())
        headers.forEach { (k, v) -> request.header(k, v) }
        if (form != null) {
            request.post(
                if (files.isEmpty()) {
                    FormBody.Builder().apply { form.forEach { (k, v) -> add(k, v) } }.build()
                } else {
                    MultipartBody.Builder().setType(MultipartBody.FORM).apply {
                        form.forEach { (k, v) -> addFormDataPart(k, v) }
                        files.forEach { addFormDataPart(it.field, it.name, it.bytes.toRequestBody(it.mime.toMediaType())) }
                    }.build()
                },
            )
        }
        return http.newCall(request.build()).await()
    }

    private suspend fun Call.await(): Reply = suspendCancellableCoroutine { wait ->
        wait.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!wait.isCancelled) wait.resumeWithException(NoConnection())
            }

            override fun onResponse(call: Call, response: Response) {
                val result = runCatching { response.use { Reply(it.code, it.body.bytes()) } }
                if (wait.isCancelled) return
                result.fold({ wait.resume(it) }, { wait.resumeWithException(if (it is IOException) NoConnection() else it) })
            }
        })
    }
}