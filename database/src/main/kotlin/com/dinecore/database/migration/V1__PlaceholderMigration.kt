package com.dinecore.database.migration

import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import java.sql.Statement

/**
 * Example Kotlin-based Flyway migration.
 * When you run Flyway, this (compiled) class will be executed.
 * You can remove or replace with SQL scripts in src/main/resources/db/migration.
 */
class V1__PlaceholderMigration : BaseJavaMigration() {
    override fun migrate(context: Context) {
        val stmt: Statement = context.connection.createStatement()
        // Example: create a placeholder table
        stmt.execute("""
            CREATE TABLE IF NOT EXISTS welcome (
                id BIGINT PRIMARY KEY,
                message VARCHAR(255) NOT NULL
            );
        """.trimIndent())
        stmt.close()
    }
}

