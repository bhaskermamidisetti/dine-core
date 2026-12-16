package com.dinecore.apis.service

import com.dinecore.apis.model.AppUser
import com.dinecore.apis.model.UserRole
import com.dinecore.apis.repository.UserRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

@Service
class UserService(private val users: UserRepository, private val passwordEncoder: PasswordEncoder) {
    fun listUsers(): List<AppUser> = users.listAll()

    fun getByUserId(userId: String): AppUser =
        users.findByUserId(userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")

    @Transactional
    fun createUser(userId: String, displayName: String, password: String, role: UserRole): AppUser {
        validatePassword(password)
        if (users.findByUserId(userId) != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "User ID already exists")
        }
        return try {
            users.create(userId.trim(), displayName.trim(), passwordEncoder.encode(password), role)
        } catch (exception: DuplicateKeyException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "User ID already exists", exception)
        }
    }

    @Transactional
    fun provisionFirstAdmin(userId: String, displayName: String, password: String) {
        val normalizedUserId = userId.trim()
        val normalizedDisplayName = displayName.trim()
        require(normalizedUserId.isNotEmpty() && normalizedUserId.length <= 80) {
            "Bootstrap admin user ID must be between 1 and 80 characters"
        }
        require(normalizedDisplayName.isNotEmpty() && normalizedDisplayName.length <= 160) {
            "Bootstrap admin display name must be between 1 and 160 characters"
        }
        validatePassword(password)
        if (users.countAdmins() > 0) return
        if (users.findByUserId(normalizedUserId) != null) {
            throw IllegalStateException("Bootstrap admin user ID is already assigned to a non-admin account")
        }
        try {
            users.create(normalizedUserId, normalizedDisplayName, passwordEncoder.encode(password), UserRole.ADMIN)
        } catch (exception: DuplicateKeyException) {
            throw IllegalStateException("Could not provision the bootstrap admin account", exception)
        }
    }

    @Transactional
    fun updateRole(id: Long, role: UserRole) {
        val target = findById(id)
        if (target.active && target.role == UserRole.ADMIN && role != UserRole.ADMIN && users.countActiveAdmins() <= 1) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "At least one active admin account must remain")
        }
        users.updateRole(id, role)
    }

    @Transactional
    fun updateActive(id: Long, active: Boolean) {
        val target = findById(id)
        if (!active && target.active && target.role == UserRole.ADMIN && users.countActiveAdmins() <= 1) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "At least one active admin account must remain")
        }
        users.updateActive(id, active)
    }

    @Transactional
    fun resetPassword(id: Long, password: String) {
        validatePassword(password)
        findById(id)
        users.updatePassword(id, passwordEncoder.encode(password))
    }

    private fun findById(id: Long): AppUser =
        users.findById(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")

    private fun validatePassword(password: String) {
        if (password.length < 12) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 12 characters")
        }
        if (password.toByteArray(Charsets.UTF_8).size > 72) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes")
        }
    }
}

@Service
class RestaurantSettingsService(
    @org.springframework.beans.factory.annotation.Value("\${dine.restaurant-name}") private val restaurantName: String
) {
    fun restaurantName(): String = restaurantName
}

@Configuration
class PasswordConfiguration {
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
}
