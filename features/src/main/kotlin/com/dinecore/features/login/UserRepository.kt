package com.dinecore.features.login

import com.dinecore.features.config.QueryConfiguration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository

data class UserAccount(
    val user: AppUser,
    val passwordHash: String
)

@Repository
class UserRepository(
    private val jdbc: JdbcTemplate,
    private val queries: QueryConfiguration
) {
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
        jdbc.query(queries.users.findByUserId, userMapper, userId).firstOrNull()

    fun findById(id: Long): AppUser? =
        jdbc.query(queries.users.findById, userMapper, id).firstOrNull()

    fun findAccountByUserId(userId: String): UserAccount? =
        jdbc.query(
            queries.users.findAccountByUserId,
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

    fun listAll(): List<AppUser> = jdbc.query(queries.users.listAll, userMapper)

    fun create(userId: String, displayName: String, passwordHash: String, role: UserRole): AppUser? {
        val inserted = jdbc.update(queries.users.insert, userId, displayName, passwordHash, role.name)
        return if (inserted == 0) null else findByUserId(userId)
    }

    fun updateRole(id: Long, role: UserRole): Int =
        jdbc.update(queries.users.updateRole, role.name, id)

    fun updateActive(id: Long, active: Boolean): Int =
        jdbc.update(queries.users.updateActive, active, id)

    fun updatePassword(id: Long, passwordHash: String): Int =
        jdbc.update(queries.users.updatePassword, passwordHash, id)

    fun countActiveAdmins(): Int =
        jdbc.queryForObject(queries.users.countActiveAdmins, Int::class.javaObjectType) ?: 0

    fun countAdmins(): Int =
        jdbc.queryForObject(queries.users.countAdmins, Int::class.javaObjectType) ?: 0
}
