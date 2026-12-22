package com.dinecore.features.login

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class CsrfResponse(val token: String)

data class LoginRequest(
    @field:NotBlank val userId: String,
    @field:NotBlank val password: String
)

data class LoginResponse(val userId: String, val displayName: String, val role: UserRole)

data class LoginApiError(val message: String)

@RestController
@RequestMapping("/api")
class LoginController(
    private val authenticationManager: AuthenticationManager,
    private val securityContextRepository: SecurityContextRepository,
    private val users: UserService,
    private val restaurantSettings: RestaurantSettingsService
) {
    @GetMapping("/config")
    fun config() = RestaurantConfig(restaurantSettings.restaurantName())

    @GetMapping("/auth/csrf")
    fun csrf(token: CsrfToken) = CsrfResponse(token.token)

    @PostMapping("/auth/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        servletRequest: HttpServletRequest,
        servletResponse: HttpServletResponse
    ): ResponseEntity<Any> {
        val authentication = try {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken(request.userId.trim(), request.password)
            )
        } catch (_: AuthenticationException) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(LoginApiError("Invalid user ID or password"))
        }

        servletRequest.getSession(true)
        servletRequest.changeSessionId()
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, servletRequest, servletResponse)
        val user = users.getByUserId(authentication.name)
        return ResponseEntity.ok(user.toLoginResponse())
    }

    @GetMapping("/auth/me")
    fun me(authentication: Authentication) = users.getByUserId(authentication.name).toLoginResponse()

    @PostMapping("/auth/logout")
    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication?
    ): Map<String, String> {
        SecurityContextLogoutHandler().logout(request, response, authentication)
        return mapOf("message" to "Logged out")
    }

    private fun AppUser.toLoginResponse() = LoginResponse(userId, displayName, role)
}
