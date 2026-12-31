package com.dinecore.features.config

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class QueryConfigurationTest {
    @Autowired
    private lateinit var queries: QueryConfiguration

    @Test
    fun loadsPostgresQueriesFromYamlForBothRepositories() {
        assertTrue(queries.users.findByUserId.contains("FROM app_users"))
        assertTrue(queries.users.insert.contains("INSERT INTO app_users"))
        assertTrue(queries.attendance.findOwn.contains("JOIN app_users"))
        assertTrue(queries.attendance.checkIn.contains("INSERT INTO attendance_records"))

        val productionYaml = ClassPathResource("application.yml").inputStream.bufferedReader().use { it.readText() }
        assertTrue(productionYaml.contains("ON CONFLICT (user_id) DO NOTHING"))
        assertTrue(productionYaml.contains("ON CONFLICT DO NOTHING"))
    }
}
