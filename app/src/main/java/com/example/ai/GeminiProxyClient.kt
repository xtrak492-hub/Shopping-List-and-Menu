package com.example.ai

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

private const val TAG = "GeminiProxyClient"
private const val CONNECT_TIMEOUT_MS = 12_000
private const val READ_TIMEOUT_MS = 30_000

data class ProxyChatTurn(
    val role: String, // "user" or "model"
    val text: String,
)

class ProxyApiException(
    val statusCode: Int,
    message: String,
) : IOException(message)

object GeminiProxyClient {

    private fun normalizedBaseUrl(): String =
        BuildConfig.AI_PROXY_URL.trim().trimEnd('/')

    fun isConfigured(): Boolean {
        val base = normalizedBaseUrl()
        if (base.isEmpty()) return false
        return try {
            val uri = URI(base)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun sendChat(
        history: List<ProxyChatTurn>,
        userPrompt: String,
    ): String = withContext(Dispatchers.IO) {
        val baseUrl = normalizedBaseUrl()
        if (!isConfigured()) {
            throw ProxyApiException(
                statusCode = 0,
                message = "AI proxy URL isn't configured in this build yet. Set the AI_PROXY_URL variable in GitHub Actions to your Cloudflare Worker HTTPS URL and rebuild.",
            )
        }

        val url = URL("$baseUrl/chat")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ShoppingListAndMenu/${BuildConfig.VERSION_NAME}")
        }

        try {
            val payload = JSONObject().apply {
                put(
                    "history",
                    JSONArray().apply {
                        history.forEach { turn ->
                            put(
                                JSONObject()
                                    .put("role", turn.role)
                                    .put("text", turn.text),
                            )
                        }
                    },
                )
                put("userPrompt", userPrompt)
            }

            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val body = if (code in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }

            if (code !in 200..299) {
                val errMsg = extractErrorMessage(body, code)
                Log.w(TAG, "Proxy HTTP $code: $errMsg")
                throw ProxyApiException(code, errMsg)
            }

            body.trim()
        } finally {
            connection.disconnect()
        }
    }

    private fun extractErrorMessage(errorBody: String, statusCode: Int): String {
        val serverMsg = try {
            JSONObject(errorBody).optString("error").trim()
        } catch (_: Exception) {
            ""
        }
        return when (statusCode) {
            429 -> serverMsg.ifBlank { "Too many requests right now. Please wait a moment and try again." }
            503 -> serverMsg.ifBlank { "The AI proxy server isn't ready yet. Check GEMINI_API_KEY in Cloudflare Worker settings." }
            else -> serverMsg.ifBlank { "Unable to reach the AI assistant (HTTP $statusCode)." }
        }
    }
}
