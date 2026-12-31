package com.dinecore.features.login

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant

data class CsrfResponse(val token: String)

data class LoginRequest(
    @field:NotBlank val userId: String,
    @field:NotBlank val password: String
)

data class LoginResponse(val userId: String, val displayName: String, val role: UserRole)

data class CreateUserRequest(
    @field:NotBlank @field:Size(max = 80) val userId: String,
    @field:NotBlank @field:Size(max = 160) val displayName: String,
    @field:Size(min = 12, max = 72) val password: String,
    val role: UserRole
)

data class RoleRequest(val role: UserRole)
data class ActiveRequest(val active: Boolean)
data class PasswordRequest(@field:Size(min = 12, max = 72) val password: String)
data class AttendanceUpdateRequest(val checkedInAt: Instant, val checkedOutAt: Instant?)
data class ApiError(val message: String)
