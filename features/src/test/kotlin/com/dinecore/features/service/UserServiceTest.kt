package com.dinecore.features.login

import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import java.time.Instant

class UserServiceTest {
    private val users = Mockito.mock(UserRepository::class.java)
    private val service = UserService(users, org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder())

    @Test
    fun exposesConfiguredRestaurantName() {
        assertEquals("Cafe", RestaurantSettingsService("Cafe").restaurantName())
    }

    @Test
    fun returnsTypedValidationDuplicateAndNotFoundFailures() {
        val invalidPassword = service.createUser("staff", "Staff", "short", UserRole.EMPLOYEE)
        Mockito.`when`(users.findByUserId("existing")).thenReturn(user(userId = "existing"))
        val duplicate = service.createUser("existing", "Staff", "secure-password-1", UserRole.EMPLOYEE)
        Mockito.`when`(users.findByUserId("missing")).thenReturn(null)
        val notFound = service.getByUserId("missing")

        assertEquals(OutcomeErrorCode.BAD_REQUEST, (invalidPassword as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.CONFLICT, (duplicate as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.NOT_FOUND, (notFound as Outcome.Failure).error.code)
    }

    @Test
    fun preservesAtLeastOneActiveAdminAndProvisionsOnlyFirstAdmin() {
        val admin = user(role = UserRole.ADMIN)
        Mockito.`when`(users.findById(admin.id)).thenReturn(admin)
        Mockito.`when`(users.countActiveAdmins()).thenReturn(1)
        val demotion = service.updateRole(admin.id, UserRole.EMPLOYEE)
        val deactivation = service.updateActive(admin.id, false)

        Mockito.`when`(users.countAdmins()).thenReturn(1)
        val alreadyProvisioned = service.provisionFirstAdmin("ignored", "Ignored", "secure-password-1")

        assertEquals(OutcomeErrorCode.CONFLICT, (demotion as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.CONFLICT, (deactivation as Outcome.Failure).error.code)
        assertEquals(Outcome.Success(Unit), alreadyProvisioned)
        Mockito.verify(users, Mockito.never()).updateRole(admin.id, UserRole.EMPLOYEE)
    }

    private fun user(
        id: Long = 1,
        userId: String = "admin",
        displayName: String = "Admin",
        role: UserRole = UserRole.EMPLOYEE,
        active: Boolean = true
    ) = AppUser(id, userId, displayName, role, active, Instant.parse("2026-12-16T00:00:00Z"))
}
