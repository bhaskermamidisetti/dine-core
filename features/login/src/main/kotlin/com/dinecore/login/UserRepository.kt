package com.dinecore.login

import dinecore.data.postgresql.DineCoreDatabase
import org.springframework.stereotype.Repository

data class UserAccount(
    val user: AppUser,
    val passwordHash: String
)

@Repository
class UserRepository(
    private val database: DineCoreDatabase
) {
    fun findByUserId(userId: String): AppUser? =
        database.usersQueries.findByUserId(userId).executeAsOneOrNull()?.toAppUser()

    fun findById(id: Long): AppUser? =
        database.usersQueries.findById(id).executeAsOneOrNull()?.toAppUser()

    fun findAccountByUserId(userId: String): UserAccount? {
        val account = database.usersQueries.findAccountByUserId(userId).executeAsOneOrNull()
            ?: return null
        return UserAccount(account.toAppUser(), account.password_hash)
    }

    fun listAll(): List<AppUser> =
        database.usersQueries.listAll().executeAsList().map { it.toAppUser() }

    fun create(userId: String, displayName: String, passwordHash: String, role: UserRole): AppUser? {
        val insertedId = database.usersQueries
            .insert(userId, displayName, passwordHash, role.name)
            .executeAsOneOrNull()
            ?: return null
        return findById(insertedId)
    }

    fun updateRole(id: Long, role: UserRole): Int =
        database.usersQueries.updateRole(role.name, id).executeAsList().size

    fun updateActive(id: Long, active: Boolean): Int =
        database.usersQueries.updateActive(active, id).executeAsList().size

    fun updatePassword(id: Long, passwordHash: String): Int =
        database.usersQueries.updatePassword(passwordHash, id).executeAsList().size

    fun countActiveAdmins(): Int =
        database.usersQueries.countActiveAdmins().executeAsOne().toInt()

    fun countAdmins(): Int =
        database.usersQueries.countAdmins().executeAsOne().toInt()

    private fun dinecore.data.postgresql.FindByUserId.toAppUser() =
        AppUser(id, user_id, display_name, UserRole.valueOf(role), active, created_at.toInstant())

    private fun dinecore.data.postgresql.users.FindById.toAppUser() =
        AppUser(id, user_id, display_name, UserRole.valueOf(role), active, created_at.toInstant())

    private fun dinecore.data.postgresql.FindAccountByUserId.toAppUser() =
        AppUser(id, user_id, display_name, UserRole.valueOf(role), active, created_at.toInstant())

    private fun dinecore.data.postgresql.ListAll.toAppUser() =
        AppUser(id, user_id, display_name, UserRole.valueOf(role), active, created_at.toInstant())
}
