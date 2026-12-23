package com.everythinghumsafar.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectSmokeTest {
    @Test
    fun projectIdentity_isStable() {
        assertEquals("com.everythinghumsafar.ai", BuildConfig.APPLICATION_ID)
    }
}
