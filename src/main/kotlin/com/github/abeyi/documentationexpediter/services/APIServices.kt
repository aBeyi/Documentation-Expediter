package com.github.abeyi.documentationexpediter.services

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

object OpenAIService {
    private const val API_KEY = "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" // PASTE YOUR KEY HERE
    private const val MODEL_NAME = "gpt-3.5-turbo"
    private const val API_URL = "https://api.openai.com/v1/chat/completions"

    private val client by lazy { HttpClient.newHttpClient() }
    private val gson by lazy { GsonBuilder().disableHtmlEscaping().create() }

    // UPDATED: Now accepts an optional 'systemPrompt' to customize the AI's personality
    fun getCommentForCode(
        userPrompt: String,
        systemPrompt: String = "You are a helpful coding assistant. Return ONLY the comment for the code."
    ): String {

        val messages = listOf(
            mapOf("role" to "system", "content" to systemPrompt),
            mapOf("role" to "user", "content" to userPrompt)
        )

        val requestBodyMap = mapOf(
            "model" to MODEL_NAME,
            "messages" to messages,
            "temperature" to 0.3 // Lower temperature = more deterministic/structured output
        )

        val jsonBody = gson.toJson(requestBodyMap)

        val request = HttpRequest.newBuilder()
            .uri(URI.create(API_URL))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $API_KEY")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        val responseBody = response.body()

        if (response.statusCode() != 200) {
            throw Exception("OpenAI Error ${response.statusCode()}")
        }

        val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
        return jsonResponse.getAsJsonArray("choices")
            .get(0).asJsonObject
            .get("message").asJsonObject
            .get("content").asString.trim()
    }
}