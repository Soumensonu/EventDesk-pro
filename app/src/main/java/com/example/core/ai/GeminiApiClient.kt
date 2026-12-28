package com.example.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight Gemini REST client using HttpURLConnection (60s connect & read timeouts).
 * Sends the user-provided API key via the x-goog-api-key header and never hardcodes any model ID.
 * Returns exact HTTP status codes and exact server error messages on failure.
 */
object GeminiApiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    private const val TIMEOUT_MS = 60_000

    suspend fun fetchAvailableModels(apiKey: String): GeminiResult<List<String>> =
        withContext(Dispatchers.IO) {
            val trimmedKey = apiKey.trim()
            if (trimmedKey.isBlank()) {
                return@withContext GeminiResult.Error(null, "API key is empty. Enter and save your API key first.")
            }
            val startMs = System.currentTimeMillis()
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$BASE_URL/models")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("x-goog-api-key", trimmedKey)
                    setRequestProperty("Accept", "application/json")
                }

                val code = conn.responseCode
                val body = readResponseBody(conn, isSuccess = code in 200..299)
                val latency = System.currentTimeMillis() - startMs

                if (code !in 200..299) {
                    return@withContext GeminiResult.Error(code, extractServerErrorMessage(code, body), latency)
                }

                val json = JSONObject(body)
                val modelsArr = json.optJSONArray("models") ?: JSONArray()
                val filtered = buildList {
                    for (i in 0 until modelsArr.length()) {
                        val m = modelsArr.optJSONObject(i) ?: continue
                        val methods = m.optJSONArray("supportedGenerationMethods") ?: continue
                        var supportsGenerate = false
                        for (j in 0 until methods.length()) {
                            if (methods.optString(j) == "generateContent") {
                                supportsGenerate = true
                                break
                            }
                        }
                        if (!supportsGenerate) continue
                        val rawName = m.optString("name").trim()
                        val cleaned = rawName.removePrefix("models/").trim()
                        if (cleaned.isNotBlank()) add(cleaned)
                    }
                }.distinct().sorted()

                if (filtered.isEmpty()) {
                    GeminiResult.Error(code, "No models supporting generateContent were returned by the server.", latency)
                } else {
                    GeminiResult.Success(filtered, latency)
                }
            } catch (e: Exception) {
                val latency = System.currentTimeMillis() - startMs
                GeminiResult.Error(null, e.message ?: e.javaClass.simpleName, latency)
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun generateContent(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        conversation: List<Pair<String, String>>,
        userPrompt: String
    ): GeminiResult<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        val trimmedModel = modelId.trim().removePrefix("models/").trim()
        if (trimmedKey.isBlank()) {
            return@withContext GeminiResult.Error(null, "API key is missing. Add your key in Settings → AI Assistant.")
        }
        if (trimmedModel.isBlank()) {
            return@withContext GeminiResult.Error(null, "No model selected. Tap 'Load All Models' and pick a model in Settings → AI Assistant.")
        }

        val startMs = System.currentTimeMillis()
        var conn: HttpURLConnection? = null
        try {
            val url = URL("$BASE_URL/models/$trimmedModel:generateContent")
            val payload = JSONObject().apply {
                if (systemInstruction.isNotBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", systemInstruction))
                        )
                    )
                }

                val contents = JSONArray()
                conversation.takeLast(8).forEach { (role, text) ->
                    if (text.isNotBlank()) {
                        contents.put(
                            JSONObject()
                                .put("role", role)
                                .put("parts", JSONArray().put(JSONObject().put("text", text)))
                        )
                    }
                }
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.25)
                        .put("maxOutputTokens", 2048)
                )
            }

            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("x-goog-api-key", trimmedKey)
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val body = readResponseBody(conn, isSuccess = code in 200..299)
            val latency = System.currentTimeMillis() - startMs

            if (code !in 200..299) {
                return@withContext GeminiResult.Error(code, extractServerErrorMessage(code, body), latency)
            }

            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
            val textBuilder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotEmpty()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(partText)
                    }
                }
            }

            val replyText = textBuilder.toString().trim()
            if (replyText.isBlank()) {
                val finishReason = firstCandidate?.optString("finishReason").orEmpty()
                val msg = if (finishReason.isNotBlank()) {
                    "Server returned no text (finishReason: $finishReason)."
                } else {
                    "Server returned an empty response."
                }
                GeminiResult.Error(code, msg, latency)
            } else {
                GeminiResult.Success(replyText, latency)
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startMs
            GeminiResult.Error(null, e.message ?: e.javaClass.simpleName, latency)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun testConnection(apiKey: String, modelId: String): GeminiResult<String> =
        generateContent(
            apiKey = apiKey,
            modelId = modelId,
            systemInstruction = "Reply briefly with 'OK' and confirm connection.",
            conversation = emptyList(),
            userPrompt = "Ping"
        )

    private fun readResponseBody(conn: HttpURLConnection, isSuccess: Boolean): String {
        val stream = (if (isSuccess) conn.inputStream else conn.errorStream) ?: return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun extractServerErrorMessage(httpCode: Int, rawBody: String): String {
        if (rawBody.isBlank()) return "HTTP $httpCode (empty error body)"
        return try {
            val json = JSONObject(rawBody)
            val errObj = json.optJSONObject("error")
            val message = errObj?.optString("message").orEmpty()
            val status = errObj?.optString("status").orEmpty()
            when {
                message.isNotBlank() && status.isNotBlank() -> "HTTP $httpCode ($status): $message"
                message.isNotBlank() -> "HTTP $httpCode: $message"
                else -> "HTTP $httpCode: ${rawBody.take(400)}"
            }
        } catch (_: Exception) {
            "HTTP $httpCode: ${rawBody.take(400)}"
        }
    }
}
