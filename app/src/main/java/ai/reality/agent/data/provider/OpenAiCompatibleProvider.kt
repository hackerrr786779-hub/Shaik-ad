package ai.reality.agent.data.provider

import ai.reality.agent.domain.chat.AiProvider
import ai.reality.agent.domain.chat.AiProviderException
import ai.reality.agent.domain.chat.AiRequest
import ai.reality.agent.domain.chat.AiTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class OpenAiConfig(val endpoint: String, val model: String, val apiKey: String) {
    override fun toString(): String =
        "OpenAiConfig(endpoint=$endpoint, model=$model, apiKey=[REDACTED])"
}

object ProviderConfigValidation {
    fun validate(config: OpenAiConfig): OpenAiConfig {
        val uri = runCatching { URI(config.endpoint.trim()) }.getOrNull()
            ?: throw AiProviderException("Enter a valid provider endpoint URL.")
        val host = uri.host?.lowercase()
            ?: throw AiProviderException("The provider endpoint must include a host name.")
        val scheme = uri.scheme?.lowercase()
            ?: throw AiProviderException("The provider endpoint must include HTTPS.")
        val isLocal = host.trim('[', ']') in setOf("localhost", "127.0.0.1", "::1", "10.0.2.2")
        if (scheme != "https" && !(scheme == "http" && isLocal)) {
            throw AiProviderException("Provider endpoints must use HTTPS. HTTP is allowed only for a local development host.")
        }
        if (uri.userInfo != null || uri.query != null || uri.fragment != null) {
            throw AiProviderException("The endpoint must not contain credentials, query parameters, or fragments.")
        }
        if (config.model.isBlank()) throw AiProviderException("Enter a model name in Settings.")
        if (config.apiKey.isBlank() && !isLocal) {
            throw AiProviderException("Add an API key in Settings or select the local provider.")
        }
        return config.copy(endpoint = uri.toASCIIString().trimEnd('/'), model = config.model.trim())
    }
}

data class HttpResult(val statusCode: Int, val body: String)

fun interface AiHttpTransport {
    fun execute(endpoint: String, apiKey: String, requestBody: String): HttpResult
}

class OpenAiCompatibleProvider(
    private val config: OpenAiConfig,
    private val transport: AiHttpTransport = UrlConnectionAiTransport(),
) : AiProvider {
    override suspend fun replyTo(request: AiRequest): String = withContext(Dispatchers.IO) {
        val valid = ProviderConfigValidation.validate(config)
        val body = JsonCodec.encodeChatRequest(valid.model, request)
        val result = try {
            transport.execute(valid.endpoint, valid.apiKey, body)
        } catch (_: ProviderResponseTooLargeException) {
            throw AiProviderException("The provider response was too large to process.")
        } catch (_: Exception) {
            throw AiProviderException("Could not reach the configured AI provider. Check the endpoint and network.")
        }
        if (result.statusCode !in 200..299) {
            val message = when (result.statusCode) {
                401, 403 -> "The provider rejected the API key. Check the key in Settings."
                429 -> "The provider rate limit was reached. Please try again later."
                in 500..599 -> "The provider is temporarily unavailable. Please try again."
                else -> "The provider returned an HTTP ${result.statusCode} error."
            }
            throw AiProviderException(message)
        }
        val content = try {
            JsonCodec.readAssistantContent(result.body)
        } catch (_: Exception) {
            throw AiProviderException("The provider returned an invalid response.")
        }
        content.takeIf(String::isNotBlank)
            ?: throw AiProviderException("The provider returned an empty response.")
    }
}

private class UrlConnectionAiTransport : AiHttpTransport {
    override fun execute(endpoint: String, apiKey: String, requestBody: String): HttpResult {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            instanceFollowRedirects = false
            useCaches = false
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        return try {
            connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val responseStream = if (status in 200..299) connection.inputStream else connection.errorStream
            HttpResult(status, responseStream?.use { it.readUtf8(MAX_RESPONSE_CHARS) }.orEmpty())
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.readUtf8(maxChars: Int): String =
        BufferedReader(InputStreamReader(this, Charsets.UTF_8)).use { reader ->
            val output = StringBuilder()
            val buffer = CharArray(8_192)
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                if (output.length + count > maxChars) {
                    throw ProviderResponseTooLargeException()
                }
                output.append(buffer, 0, count)
            }
            output.toString()
        }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val MAX_RESPONSE_CHARS = 100_000
    }
}

private class ProviderResponseTooLargeException : Exception()

private object JsonCodec {
    fun encodeChatRequest(model: String, request: AiRequest): String = buildString {
        append("{\"model\":")
        append(quote(model))
        append(",\"messages\":[")
        request.turns.forEachIndexed { index, turn ->
            if (index > 0) append(',')
            append("{\"role\":")
            append(quote(turn.role))
            append(",\"content\":")
            append(quote(turn.content))
            append('}')
        }
        append("]}")
    }

    fun readAssistantContent(json: String): String {
        val root = JsonReader(json).readValue() as? Map<*, *>
            ?: throw IllegalArgumentException("Expected a JSON object.")
        val choices = root["choices"] as? List<*> ?: throw IllegalArgumentException("Missing choices.")
        val choice = choices.firstOrNull() as? Map<*, *> ?: throw IllegalArgumentException("Missing choice.")
        val message = choice["message"] as? Map<*, *> ?: throw IllegalArgumentException("Missing message.")
        return message["content"] as? String ?: throw IllegalArgumentException("Missing content.")
    }

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char.code < 0x20) append("\\u%04x".format(char.code)) else append(char)
            }
        }
        append('"')
    }
}

private class JsonReader(private val source: String) {
    private var index = 0
    private var nestingDepth = 0

    fun readValue(): Any? {
        skipWhitespace()
        val value = when (source.getOrNull(index)) {
            '{' -> nested { readObject() }
            '[' -> nested { readArray() }
            '"' -> readString()
            't' -> readLiteral("true", true)
            'f' -> readLiteral("false", false)
            'n' -> readLiteral("null", null)
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Invalid JSON.")
        }
        skipWhitespace()
        if (index != source.length) throw IllegalArgumentException("Unexpected JSON trailing content.")
        return value
    }

    private fun readObject(): Map<String, Any?> {
        expect('{')
        skipWhitespace()
        val result = linkedMapOf<String, Any?>()
        if (consume('}')) return result
        do {
            skipWhitespace()
            val key = readString()
            skipWhitespace()
            expect(':')
            result[key] = readNestedValue()
            skipWhitespace()
            if (consume('}')) return result
            expect(',')
        } while (true)
    }

    private fun readArray(): List<Any?> {
        expect('[')
        skipWhitespace()
        val result = mutableListOf<Any?>()
        if (consume(']')) return result
        do {
            result += readNestedValue()
            skipWhitespace()
            if (consume(']')) return result
            expect(',')
        } while (true)
    }

    private fun readNestedValue(): Any? {
        skipWhitespace()
        return when (source.getOrNull(index)) {
            '{' -> nested { readObject() }
            '[' -> nested { readArray() }
            '"' -> readString()
            't' -> readLiteral("true", true)
            'f' -> readLiteral("false", false)
            'n' -> readLiteral("null", null)
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Invalid JSON.")
        }
    }

    private fun readString(): String {
        expect('"')
        val result = StringBuilder()
        while (index < source.length) {
            val char = source[index++]
            when {
                char == '"' -> return result.toString()
                char == '\\' -> {
                    if (index >= source.length) throw IllegalArgumentException("Invalid JSON escape.")
                    when (val escaped = source[index++]) {
                        '"', '\\', '/' -> result.append(escaped)
                        'b' -> result.append('\b')
                        'f' -> result.append('\u000C')
                        'n' -> result.append('\n')
                        'r' -> result.append('\r')
                        't' -> result.append('\t')
                        'u' -> {
                            val hex = source.substring(index, (index + 4).coerceAtMost(source.length))
                            if (hex.length != 4) throw IllegalArgumentException("Invalid JSON unicode escape.")
                            result.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> throw IllegalArgumentException("Invalid JSON escape.")
                    }
                }
                char.code < 0x20 -> throw IllegalArgumentException("Invalid JSON string.")
                else -> result.append(char)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string.")
    }

    private fun readNumber(): Number {
        val start = index
        while (true) {
            val char = source.getOrNull(index) ?: break
            if (char != '-' && char != '+' && char != '.' && char != 'e' && char != 'E' && !char.isDigit()) break
            index++
        }
        return source.substring(start, index).toDouble()
    }

    private fun readLiteral(word: String, value: Any?): Any? {
        if (!source.startsWith(word, index)) throw IllegalArgumentException("Invalid JSON literal.")
        index += word.length
        return value
    }

    private fun skipWhitespace() {
        while (source.getOrNull(index)?.isWhitespace() == true) index++
    }

    private fun consume(char: Char): Boolean {
        if (source.getOrNull(index) != char) return false
        index++
        return true
    }

    private fun expect(char: Char) {
        if (!consume(char)) throw IllegalArgumentException("Invalid JSON structure.")
    }

    private inline fun <T> nested(block: () -> T): T {
        if (nestingDepth >= MAX_NESTING_DEPTH) throw IllegalArgumentException("JSON response is too deeply nested.")
        nestingDepth++
        return try {
            block()
        } finally {
            nestingDepth--
        }
    }

    private companion object {
        const val MAX_NESTING_DEPTH = 100
    }
}
