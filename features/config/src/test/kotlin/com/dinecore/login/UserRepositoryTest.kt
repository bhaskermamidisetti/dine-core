package com.dinecore.login

import com.dinecore.features.DineCoreFeaturesApplication
import com.dinecore.login.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles

@SpringBootTest(classes = [DineCoreFeaturesApplication::class])
@ActiveProfiles("test")
class UserRepositoryTest {
    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Test
    fun supportsUserLookupCreationListingAndUpdates() {
        val userId = "repository-${System.nanoTime()}"
        val created = requireNotNull(users.create(userId, "Repository Test", passwordEncoder.encode("password-hash"), UserRole.EMPLOYEE))

        assertEquals(created, users.findByUserId(userId))
        assertEquals(created, users.findById(created.id))
        assertNotNull(users.findAccountByUserId(userId))
        assertTrue(users.listAll().any { it.id == created.id })
        assertEquals(1, users.updateRole(created.id, UserRole.ADMIN))
        assertEquals(UserRole.ADMIN, users.findById(created.id)?.role)
        assertEquals(1, users.updateActive(created.id, false))
        assertFalse(requireNotNull(users.findById(created.id)).active)
        assertEquals(1, users.updatePassword(created.id, passwordEncoder.encode("new-password-hash")))
        assertNotNull(users.findAccountByUserId(userId)?.passwordHash)
        assertTrue(users.countAdmins() >= 1)
        assertEquals(1, users.updateActive(created.id, true))
        assertEquals(1, users.updateRole(created.id, UserRole.EMPLOYEE))
        assertNull(users.findById(-1))
    }

    @Test
    fun bootstrapConfigurationCreatesAnAdminAccount() {
        assertEquals(UserRole.ADMIN, users.findByUserId("test-admin")?.role)
    }

}
