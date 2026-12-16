package com.dinecore.apis.repository

import com.dinecore.apis.model.AppUser
import com.dinecore.apis.model.UserRole
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Repository

data class UserAccount(
    val user: AppUser,
    val passwordHash: String
)

@Repository
class UserRepository(private val jdbc: JdbcTemplate) {
    private val userMapper = RowMapper<AppUser> { rs, _ ->
        AppUser(
            id = rs.getLong("id"),
            userId = rs.getString("user_id"),
            displayName = rs.getString("display_name"),
            role = UserRole.valueOf(rs.getString("role")),
            active = rs.getBoolean("active"),
            createdAt = rs.getTimestamp("created_at").toInstant()
        )
    }

    fun findByUserId(userId: String): AppUser? =
        jdbc.query(
            "SELECT id, user_id, display_name, role, active, created_at FROM app_users WHERE user_id = ?",
            userMapper,
            userId
        ).firstOrNull()

    fun findById(id: Long): AppUser? =
        jdbc.query(
            "SELECT id, user_id, display_name, role, active, created_at FROM app_users WHERE id = ?",
            userMapper,
            id
        ).firstOrNull()

    fun findAccountByUserId(userId: String): UserAccount? =
        jdbc.query(
            """
                SELECT id, user_id, display_name, role, active, created_at, password_hash
                FROM app_users
                WHERE user_id = ?
            """.trimIndent(),
            { rs, _ ->
                UserAccount(
                    user = AppUser(
                        id = rs.getLong("id"),
                        userId = rs.getString("user_id"),
                        displayName = rs.getString("display_name"),
                        role = UserRole.valueOf(rs.getString("role")),
                        active = rs.getBoolean("active"),
                        createdAt = rs.getTimestamp("created_at").toInstant()
                    ),
                    passwordHash = rs.getString("password_hash")
                )
            },
            userId
        ).firstOrNull()

    fun listAll(): List<AppUser> =
        jdbc.query(
            "SELECT id, user_id, display_name, role, active, created_at FROM app_users ORDER BY display_name, user_id",
            userMapper
        )

    fun create(userId: String, displayName: String, passwordHash: String, role: UserRole): AppUser {
        jdbc.update(
            """
                INSERT INTO app_users (user_id, display_name, password_hash, role)
                VALUES (?, ?, ?, ?)
            """.trimIndent(),
            userId,
            displayName,
            passwordHash,
            role.name
        )
        return requireNotNull(findByUserId(userId))
    }

    fun updateRole(id: Long, role: UserRole): Int =
        jdbc.update("UPDATE app_users SET role = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", role.name, id)

    fun updateActive(id: Long, active: Boolean): Int =
        jdbc.update("UPDATE app_users SET active = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", active, id)

    fun updatePassword(id: Long, passwordHash: String): Int =
        jdbc.update(
            "UPDATE app_users SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
            passwordHash,
            id
        )

    fun countActiveAdmins(): Int =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM app_users WHERE role = 'ADMIN' AND active = TRUE",
            Int::class.javaObjectType
        ) ?: 0

    fun countAdmins(): Int =
        jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE role = 'ADMIN'", Int::class.javaObjectType) ?: 0
}

@Repository
class DatabaseUserDetailsService(private val users: UserRepository) : UserDetailsService {
    override fun loadUserByUsername(username: String): UserDetails {
        val account = users.findAccountByUserId(username)
            ?: throw UsernameNotFoundException("User not found")
        return User.withUsername(account.user.userId)
            .password(account.passwordHash)
            .authorities("ROLE_${account.user.role.name}")
            .disabled(!account.user.active)
            .build()
    }
}
