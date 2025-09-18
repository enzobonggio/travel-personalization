package org.example.travelpersonalization

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

@Component
class PerplexityClient {
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build()

    private val mapper = jacksonObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    fun generateProposal(prompt: String): String? {
        val apiKey = System.getenv("PPLX_API_KEY") ?: return null
        val model = System.getenv("PPLX_MODEL") ?: DEFAULT_MODEL
        val body = mapOf(
            "model" to model,
            "messages" to listOf(
                mapOf("role" to "system", "content" to SYSTEM_PROMPT),
                mapOf("role" to "user", "content" to prompt)
            ),
            "max_tokens" to 500,
            "temperature" to 0.7,
        )
        val request = HttpRequest.newBuilder()
            .uri(URI.create(API_URL))
            .timeout(Duration.ofSeconds(15))
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
            .build()
        return try {
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() in 200..299) {
                val parsed: ChatCompletionResponse = mapper.readValue(response.body())
                parsed.choices.firstOrNull()?.message?.content?.trim()
            } else {
                // attempt to parse error message
                val err = try { mapper.readValue<PerplexityErrorWrapper>(response.body()) } catch (_: Exception) { null }
                logger.warn("Perplexity API error status={} model={} message={}", response.statusCode(), model, err?.error?.message ?: response.body().take(300))
                null
            }
        } catch (e: Exception) {
            logger.warn("Perplexity API call failed: ${'$'}{e.message}")
            null
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(PerplexityClient::class.java)
        private const val API_URL = "https://api.perplexity.ai/chat/completions"
        // Updated valid default model; can override with env var PPLX_MODEL
        private const val DEFAULT_MODEL = "sonar-pro"
        private const val SYSTEM_PROMPT = "You are a travel personalization engine. Produce a concise, enticing travel proposal (max ~90 words)."
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class Choice(
    val message: Message? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class Message(
    val role: String? = null,
    val content: String? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class PerplexityErrorWrapper(
    val error: PerplexityError? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
private data class PerplexityError(
    val message: String? = null,
    val type: String? = null,
    val code: Int? = null
)
