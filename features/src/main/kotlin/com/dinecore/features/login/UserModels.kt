package com.dinecore.features.login

import java.time.Instant

enum class UserRole {
    ADMIN,
    EMPLOYEE
}

data class AppUser(
    val id: Long,
    val userId: String,
    val displayName: String,
    val role: UserRole,
    val active: Boolean,
    val createdAt: Instant
)

data class RestaurantConfig(val restaurantName: String)
