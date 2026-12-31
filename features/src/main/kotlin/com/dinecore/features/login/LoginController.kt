package com.dinecore.features.login

import com.dinecore.features.util.map
import com.dinecore.features.util.toResponseEntity
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class LoginController(
    private val loginService: LoginService,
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
    ): ResponseEntity<Any> =
        loginService.login(request, servletRequest, servletResponse).toResponseEntity()

    @GetMapping("/auth/me")
    fun me(authentication: Authentication): ResponseEntity<Any> =
        users.getByUserId(authentication.name)
            .map { LoginResponse(it.userId, it.displayName, it.role) }
            .toResponseEntity()

    @PostMapping("/auth/logout")
    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication?
    ): ResponseEntity<Any> = loginService.logout(request, response, authentication).toResponseEntity()
}
