// Agentic Support: Gemini network client (OkHttp3) - Steps 2, 3, 4, 5, 7, 8 of Lab 07
package com.example.gymworkoutlogger.data.ai

import com.example.gymworkoutlogger.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiConfig {
    // Step 2: Model
    const val MODEL = "gemini-3.5-flash-lite"

    // Step 4: API reference (URL)
    const val URL = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
}

class GeminiClient(
    // Step 3: API key (read from local.properties through BuildConfig, never hard-coded)
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) {

    private val client = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Sends the full messages array (system + history + current user message)
     * and returns the raw text of the model reply.
     */
    suspend fun chat(messages: JSONArray): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            check(apiKey.isNotBlank()) { "Missing GEMINI_API_KEY. Add it to local.properties." }

            val requestBody = JSONObject().apply {
                put("model", GeminiConfig.MODEL)
                put("messages", messages)
            }

            val request = Request.Builder()
                .url(GeminiConfig.URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(
                    requestBody.toString()
                        .toRequestBody("application/json".toMediaType())
                )
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("API error ${response.code}")
                }
                JSONObject(body)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
            }
        }
    }
}
