package dev.endeile.feelthedamage.server

import android.util.Log
import dev.endeile.feelthedamage.shared.DamageEvent
import dev.endeile.feelthedamage.shared.HealthResponse
import fi.iki.elonen.NanoHTTPD
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DamageHttpServer(
    port: Int,
    private val onDamage: (DamageEvent) -> Unit,
    private val onError: (String) -> Unit,
) : NanoHTTPD(port) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    override fun serve(session: IHTTPSession): Response {
        return try {
            when {
                session.method == Method.GET && session.uri == "/health" -> healthResponse()
                session.method == Method.POST && session.uri == "/damage" -> damageResponse(session)
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
            }
        } catch (exception: Exception) {
            Log.w(TAG, "Request failed: ${session.method} ${session.uri}", exception)
            onError(exception.message ?: "Request failed")
            newFixedLengthResponse(
                Response.Status.BAD_REQUEST,
                MIME_PLAINTEXT,
                exception.message ?: "Bad request",
            )
        }
    }

    private fun healthResponse(): Response {
        val body = json.encodeToString(HealthResponse())
        return newFixedLengthResponse(Response.Status.OK, "application/json", body)
    }

    private fun damageResponse(session: IHTTPSession): Response {
        val body = readPostBody(session)
        val event = json.decodeFromString<DamageEvent>(body)
        onDamage(event)
        return newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "")
    }

    private fun readPostBody(session: IHTTPSession): String {
        val files = HashMap<String, String>()
        session.parseBody(files)
        return files["postData"].orEmpty()
    }

    companion object {
        private const val TAG = "DamageHttpServer"
    }
}
