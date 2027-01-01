package com.dinecore.login

import com.dinecore.features.DineCoreFeaturesApplication
import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles

@SpringBootTest(classes = [DineCoreFeaturesApplication::class])
@ActiveProfiles("test")
class UserServiceIntegrationTest {
    @Autowired
    private lateinit var service: UserService

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Test
    fun createsHashedAccountsAndReturnsTypedDuplicateOrValidationErrors() {
        val userId = "service-${System.nanoTime()}"
        val created = service.createUser(" $userId ", " Service Test ", "secure-password-1", UserRole.EMPLOYEE)
        val account = requireNotNull(users.findAccountByUserId(userId))
        val duplicate = service.createUser(userId, "Duplicate", "secure-password-1", UserRole.EMPLOYEE)
        val invalidPassword = service.createUser("another-user", "Another", "short", UserRole.EMPLOYEE)
        val userIdInRecord = (created as Outcome.Success).value.id
        val roleUpdate = service.updateRole(userIdInRecord, UserRole.EMPLOYEE)
        val deactivation = service.updateActive(userIdInRecord, false)
        val reactivation = service.updateActive(userIdInRecord, true)
        val passwordReset = service.resetPassword(userIdInRecord, "replacement-password-1")

        assertTrue(passwordEncoder.matches("secure-password-1", account.passwordHash))
        assertEquals(Outcome.Success(Unit), roleUpdate)
        assertEquals(Outcome.Success(Unit), deactivation)
        assertEquals(Outcome.Success(Unit), reactivation)
        assertEquals(Outcome.Success(Unit), passwordReset)
        assertTrue(passwordEncoder.matches(
            "replacement-password-1",
            requireNotNull(users.findAccountByUserId(userId)).passwordHash
        ))
        assertEquals(OutcomeErrorCode.CONFLICT, (duplicate as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.BAD_REQUEST, (invalidPassword as Outcome.Failure).error.code)
    }

    @Test
    fun doesNotReplaceProvisionedAdminCredentials() {
        val account = requireNotNull(users.findAccountByUserId("test-admin"))
        val originalHash = account.passwordHash
        val ignoredUserId = "ignored-${System.nanoTime()}"
        val secondProvisioning = service.provisionFirstAdmin(ignoredUserId, "Ignored", "secure-password-2")

        assertEquals(UserRole.ADMIN, account.user.role)
        assertEquals(Outcome.Success(Unit), secondProvisioning)
        assertEquals(originalHash, users.findAccountByUserId("test-admin")?.passwordHash)
        assertEquals(null, users.findByUserId(ignoredUserId))
    }
}
