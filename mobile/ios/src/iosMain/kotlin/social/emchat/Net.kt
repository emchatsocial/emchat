package social.emchat

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.parameters
import kotlinx.coroutines.CancellationException

/** Sends requests on the iPhone, through the system's own networking. */
class Net {
    private val http = HttpClient(Darwin) {
        expectSuccess = false
        // The sign-in token goes to EMChat only, wherever an answer may point
        followRedirects = false
        install(HttpTimeout) { connectTimeoutMillis = 15_000; socketTimeoutMillis = 60_000 }
        engine {
            configureSession {
                // Nothing the server sends is kept by the system: no cookies and no copies of answers
                setHTTPCookieStorage(null)
                setHTTPShouldSetCookies(false)
                setURLCache(null)
            }
        }
    }

    /** Posts when there is a [form], otherwise only reads. Throws [NoConnection] when the server can't be reached. */
    suspend fun send(url: String, query: List<Pair<String, String>>, headers: List<Pair<String, String>>, form: List<Pair<String, String>>?, files: List<Upload>): Reply = try {
        val answer = http.request(url) {
            method = if (form == null) HttpMethod.Get else HttpMethod.Post
            query.forEach { (k, v) -> parameter(k, v) }
            headers.forEach { (k, v) -> header(k, v) }
            if (form != null) {
                setBody(
                    if (files.isEmpty()) {
                        FormDataContent(parameters { form.forEach { (k, v) -> append(k, v) } })
                    } else {
                        MultiPartFormDataContent(
                            formData {
                                form.forEach { (k, v) -> append(k, v) }
                                files.forEach {
                                    val name = it.name.replace(Regex("[\"\\\\\\r\\n]"), "_")
                                    append(it.field, it.bytes, Headers.build { append(HttpHeaders.ContentType, it.mime); append(HttpHeaders.ContentDisposition, "filename=\"$name\"") })
                                }
                            },
                        )
                    },
                )
            }
        }
        Reply(answer.status.value, answer.bodyAsBytes())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        throw NoConnection()
    }
}