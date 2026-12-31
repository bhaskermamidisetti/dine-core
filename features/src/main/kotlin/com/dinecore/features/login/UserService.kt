package com.dinecore.features.login
import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeError
import com.dinecore.features.util.OutcomeErrorCode
import com.dinecore.features.util.failure
import com.dinecore.features.util.success
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(private val users: UserRepository, private val passwordEncoder: PasswordEncoder) {
    fun listUsers(): Outcome<List<AppUser>> = success(users.listAll())

    fun getByUserId(userId: String): Outcome<AppUser> =
        users.findByUserId(userId)?.let(::success)
            ?: failure(OutcomeErrorCode.NOT_FOUND, "User not found")

    @Transactional
    fun createUser(userId: String, displayName: String, password: String, role: UserRole): Outcome<AppUser> {
        val normalizedUserId = userId.trim()
        val normalizedDisplayName = displayName.trim()
        if (normalizedUserId.isEmpty() || normalizedUserId.length > 80) {
            return failure(OutcomeErrorCode.BAD_REQUEST, "User ID must be between 1 and 80 characters")
        }
        if (normalizedDisplayName.isEmpty() || normalizedDisplayName.length > 160) {
            return failure(OutcomeErrorCode.BAD_REQUEST, "Display name must be between 1 and 160 characters")
        }
        validatePassword(password)?.let { return Outcome.Failure(it) }
        if (users.findByUserId(normalizedUserId) != null) {
            return failure(OutcomeErrorCode.CONFLICT, "User ID already exists")
        }
        return users.create(normalizedUserId, normalizedDisplayName, passwordEncoder.encode(password), role)
            ?.let(::success)
            ?: failure(OutcomeErrorCode.CONFLICT, "User ID already exists")
    }

    @Transactional
    fun provisionFirstAdmin(userId: String, displayName: String, password: String): Outcome<Unit> {
        val normalizedUserId = userId.trim()
        val normalizedDisplayName = displayName.trim()
        if (normalizedUserId.isEmpty() || normalizedUserId.length > 80) {
            return failure(OutcomeErrorCode.BAD_REQUEST, "Bootstrap admin user ID must be between 1 and 80 characters")
        }
        if (normalizedDisplayName.isEmpty() || normalizedDisplayName.length > 160) {
            return failure(
                OutcomeErrorCode.BAD_REQUEST,
                "Bootstrap admin display name must be between 1 and 160 characters"
            )
        }
        validatePassword(password)?.let { return Outcome.Failure(it) }
        if (users.countAdmins() > 0) return success(Unit)
        if (users.findByUserId(normalizedUserId) != null) {
            return failure(
                OutcomeErrorCode.CONFLICT,
                "Bootstrap admin user ID is already assigned to a non-admin account"
            )
        }
        return if (
            users.create(
                normalizedUserId,
                normalizedDisplayName,
                passwordEncoder.encode(password),
                UserRole.ADMIN
            ) != null
        ) {
            success(Unit)
        } else {
            failure(OutcomeErrorCode.CONFLICT, "Could not provision the bootstrap admin account")
        }
    }

    @Transactional
    fun updateRole(id: Long, role: UserRole): Outcome<Unit> {
        val target = users.findById(id)
            ?: return failure(OutcomeErrorCode.NOT_FOUND, "User not found")
        if (target.active && target.role == UserRole.ADMIN && role != UserRole.ADMIN && users.countActiveAdmins() <= 1) {
            return failure(OutcomeErrorCode.CONFLICT, "At least one active admin account must remain")
        }
        return updateResult(users.updateRole(id, role))
    }

    @Transactional
    fun updateActive(id: Long, active: Boolean): Outcome<Unit> {
        val target = users.findById(id)
            ?: return failure(OutcomeErrorCode.NOT_FOUND, "User not found")
        if (!active && target.active && target.role == UserRole.ADMIN && users.countActiveAdmins() <= 1) {
            return failure(OutcomeErrorCode.CONFLICT, "At least one active admin account must remain")
        }
        return updateResult(users.updateActive(id, active))
    }

    @Transactional
    fun resetPassword(id: Long, password: String): Outcome<Unit> {
        validatePassword(password)?.let { return Outcome.Failure(it) }
        if (users.findById(id) == null) return failure(OutcomeErrorCode.NOT_FOUND, "User not found")
        return updateResult(users.updatePassword(id, passwordEncoder.encode(password)))
    }

    private fun updateResult(updatedRows: Int): Outcome<Unit> =
        if (updatedRows == 0) failure(OutcomeErrorCode.NOT_FOUND, "User not found") else success(Unit)

    private fun validatePassword(password: String): OutcomeError? {
        if (password.length < 12) {
            return OutcomeError(OutcomeErrorCode.BAD_REQUEST, "Password must be at least 12 characters")
        }
        if (password.toByteArray(Charsets.UTF_8).size > 72) {
            return OutcomeError(OutcomeErrorCode.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes")
        }
        return null
    }
}

@Service
class RestaurantSettingsService(
    @Value("\${dine.restaurant-name}") private val restaurantName: String
) {
    fun restaurantName(): String = restaurantName
}
