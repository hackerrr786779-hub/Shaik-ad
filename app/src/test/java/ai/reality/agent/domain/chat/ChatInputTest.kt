package ai.reality.agent.domain.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatInputTest {
    @Test
    fun trimsMessageBeforeSending() {
        assertEquals("hello", ChatInput.normalizedOrNull("  hello  "))
    }

    @Test
    fun rejectsBlankMessage() {
        assertNull(ChatInput.normalizedOrNull(" \n "))
    }

    @Test
    fun rejectsMessagesAboveTheBoundedRequestSize() {
        assertNull(ChatInput.normalizedOrNull("x".repeat(ChatInput.MAX_MESSAGE_LENGTH + 1)))
    }
}
