package com.dinecore.features.login

import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeErrorCode
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import java.time.Instant

class LoginServiceTest {
    private val users = Mockito.mock(UserRepository::class.java)
    private val encoder = BCryptPasswordEncoder()
    private val service = LoginService(users, encoder, HttpSessionSecurityContextRepository())
    private val password = "secure-login-password"
    private val activeUser = AppUser(1, "staff-login", "Staff Login", UserRole.EMPLOYEE, true, Instant.EPOCH)

    @AfterEach
    fun clearSecurityContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun authenticatesAndPersistsTheSessionSecurityContext() {
        Mockito.`when`(users.findAccountByUserId(activeUser.userId))
            .thenReturn(UserAccount(activeUser, encoder.encode(password)))
        val request = MockHttpServletRequest()
        val response = MockHttpServletResponse()

        val result = service.login(LoginRequest(activeUser.userId, password), request, response)

        assertEquals(activeUser.userId, (result as Outcome.Success).value.userId)
        assertNotNull(request.getSession(false))
        assertEquals(activeUser.userId, SecurityContextHolder.getContext().authentication.name)
    }

    @Test
    fun rejectsMissingIncorrectAndDisabledCredentialsWithSameError() {
        Mockito.`when`(users.findAccountByUserId("missing")).thenReturn(null)
        val missing = service.login(
            LoginRequest("missing", password),
            MockHttpServletRequest(),
            MockHttpServletResponse()
        )
        Mockito.`when`(users.findAccountByUserId(activeUser.userId))
            .thenReturn(UserAccount(activeUser, encoder.encode(password)))
        val incorrect = service.login(
            LoginRequest(activeUser.userId, "another-password"),
            MockHttpServletRequest(),
            MockHttpServletResponse()
        )
        val disabled = service.loginWithAccount(
            LoginRequest(activeUser.userId, password),
            MockHttpServletRequest(),
            MockHttpServletResponse(),
            UserAccount(activeUser.copy(active = false), encoder.encode(password))
        )

        assertEquals(OutcomeErrorCode.UNAUTHORIZED, (missing as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.UNAUTHORIZED, (incorrect as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.UNAUTHORIZED, (disabled as Outcome.Failure).error.code)
    }

    @Test
    fun logsOutSuccessfully() {
        val request = MockHttpServletRequest()
        request.session = org.springframework.mock.web.MockHttpSession()

        assertEquals(Outcome.Success(Unit), service.logout(request, MockHttpServletResponse(), null))
    }

    private fun LoginService.login(
        request: LoginRequest,
        servletRequest: MockHttpServletRequest,
        response: MockHttpServletResponse,
        account: UserAccount
    ): Outcome<LoginResponse> {
        Mockito.`when`(users.findAccountByUserId(request.userId)).thenReturn(account)
        return login(request, servletRequest, response)
    }

    private fun LoginService.loginWithAccount(
        request: LoginRequest,
        servletRequest: MockHttpServletRequest,
        response: MockHttpServletResponse,
        account: UserAccount
    ): Outcome<LoginResponse> = login(request, servletRequest, response, account)
}
