package com.itmsd.aistudysprint.data.remote

import com.google.gson.Gson
import com.itmsd.aistudysprint.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * REST client for the Google Gemini generateContent API using OkHttp and Gson.
 */
class GeminiApiService(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val gson: Gson = Gson(),
    private val modelName: String = DEFAULT_MODEL,
    private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY }
) {
    suspend fun generateJsonContent(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "Gemini API key is missing. Add GEMINI_API_KEY to local.properties and rebuild."
            )
        }

        val requestPayload = GeminiGenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.6,
                responseMimeType = "application/json"
            )
        )

        val requestBody = gson.toJson(requestPayload).toRequestBody(JSON_MEDIA_TYPE)
        val endpoint = "$BASE_URL/models/$modelName:generateContent"

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()

            if (!response.isSuccessful) {
                val apiErrorMessage = runCatching {
                    gson.fromJson(rawBody, GeminiGenerateContentResponse::class.java)?.error?.message
                }.getOrNull()

                val userFriendlyMessage = when (response.code) {
                    400 -> apiErrorMessage ?: "Invalid request sent to Gemini API."
                    401, 403 -> "Authentication failed. Please check your GEMINI_API_KEY in local.properties."
                    429 -> "Gemini API rate limit reached. Please wait a moment and try again."
                    in 500..599 -> "Gemini service is temporarily unavailable. Please try again."
                    else -> apiErrorMessage ?: "Gemini API request failed (HTTP ${response.code})."
                }
                throw IOException(userFriendlyMessage)
            }

            val parsedResponse = gson.fromJson(rawBody, GeminiGenerateContentResponse::class.java)
            if (parsedResponse?.error != null) {
                throw IOException(
                    parsedResponse.error.message ?: "Gemini returned an error response."
                )
            }

            val generatedText = parsedResponse?.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.firstOrNull { it.thought != true && !it.text.isNullOrBlank() }
                ?.text
                ?.trim()

            if (generatedText.isNullOrBlank()) {
                throw IOException("Gemini returned an empty response. Please try again.")
            }

            generatedText
        }
    }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
