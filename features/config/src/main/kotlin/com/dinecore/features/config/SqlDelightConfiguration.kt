package com.dinecore.features.config

import app.cash.sqldelight.driver.jdbc.asJdbcDriver
import app.cash.sqldelight.db.SqlDriver
import com.zaxxer.hikari.HikariDataSource
import dinecore.data.postgresql.DineCoreDatabase
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy

@Configuration
class SqlDelightConfiguration {
    @Bean
    fun sqlDelightDriver(dataSource: HikariDataSource): SqlDriver =
        TransactionAwareDataSourceProxy(dataSource).asJdbcDriver()

    @Bean
    fun dineCoreDatabase(driver: SqlDriver): DineCoreDatabase = DineCoreDatabase(driver)

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    fun initializeDatabase(driver: SqlDriver): ApplicationRunner =
        ApplicationRunner { DineCoreDatabase.Schema.create(driver) }
}
