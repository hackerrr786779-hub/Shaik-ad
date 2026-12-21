package ai.reality.agent.domain.json

object JsonValueParser {
    fun parse(json: String): Any? = JsonReader(json).readValue()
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
        consume('-')
        when {
            consume('0') -> {
                if (source.getOrNull(index)?.isJsonDigit() == true) {
                    throw IllegalArgumentException("Invalid JSON number.")
                }
            }
            source.getOrNull(index)?.let { it in '1'..'9' } == true -> consumeDigits()
            else -> throw IllegalArgumentException("Invalid JSON number.")
        }
        if (consume('.')) {
            require(source.getOrNull(index)?.isJsonDigit() == true) { "Invalid JSON number." }
            consumeDigits()
        }
        if (consume('e') || consume('E')) {
            if (!consume('+')) consume('-')
            require(source.getOrNull(index)?.isJsonDigit() == true) { "Invalid JSON number." }
            consumeDigits()
        }
        return source.substring(start, index).toDouble()
    }

    private fun consumeDigits() {
        while (source.getOrNull(index)?.isJsonDigit() == true) index++
    }

    private fun Char.isJsonDigit() = this in '0'..'9'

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
