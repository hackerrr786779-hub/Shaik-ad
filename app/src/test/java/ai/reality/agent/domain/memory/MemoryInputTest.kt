package ai.reality.agent.domain.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryInputTest {
    @Test
    fun trimsApprovedMemoryContent() {
        assertEquals("I prefer Hindi.", MemoryInput.validate("  I prefer Hindi.  "))
    }

    @Test
    fun refusesCredentialLikeContent() {
        val result = runCatching { MemoryInput.validate("password: never-store-this-value") }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("not saved"))
    }
}
