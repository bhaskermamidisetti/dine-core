package com.dinecore.features.config

import com.dinecore.features.login.PasswordConfiguration

import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PasswordConfigurationTest {
    @Test
    fun passwordEncoderHashesAndVerifiesPasswords() {
        val encoder = PasswordConfiguration().passwordEncoder()
        val hash = encoder.encode("a-secure-password")

        assertNotEquals("a-secure-password", hash)
        assertTrue(encoder.matches("a-secure-password", hash))
    }
}
