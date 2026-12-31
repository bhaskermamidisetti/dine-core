package com.dinecore.features.login

import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeErrorCode
import com.dinecore.features.util.failure
import com.dinecore.features.util.success
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class LoginService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val securityContextRepository: SecurityContextRepository
) {
    fun login(
        request: LoginRequest,
        servletRequest: HttpServletRequest,
        servletResponse: HttpServletResponse
    ): Outcome<LoginResponse> {
        val account = users.findAccountByUserId(request.userId.trim())
            ?: return invalidCredentials()
        if (!account.user.active || !passwordEncoder.matches(request.password, account.passwordHash)) {
            return invalidCredentials()
        }

        servletRequest.getSession(true)
        servletRequest.changeSessionId()
        val authentication = UsernamePasswordAuthenticationToken(
            account.user.userId,
            null,
            listOf(SimpleGrantedAuthority("ROLE_${account.user.role.name}"))
        )
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, servletRequest, servletResponse)

        return success(LoginResponse(account.user.userId, account.user.displayName, account.user.role))
    }

    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: org.springframework.security.core.Authentication?
    ): Outcome<Unit> {
        SecurityContextLogoutHandler().logout(request, response, authentication)
        return success(Unit)
    }

    private fun invalidCredentials(): Outcome<LoginResponse> =
        failure(OutcomeErrorCode.UNAUTHORIZED, "Invalid user ID or password")
}
