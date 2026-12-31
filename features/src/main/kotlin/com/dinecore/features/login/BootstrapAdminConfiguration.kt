package com.dinecore.features.login

import com.dinecore.features.util.Outcome
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class BootstrapAdminConfiguration {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Bean
    fun bootstrapAdmin(
        users: UserService,
        @Value("\${dine.bootstrap-admin.user-id}") userId: String,
        @Value("\${dine.bootstrap-admin.password}") password: String,
        @Value("\${dine.bootstrap-admin.display-name}") displayName: String
    ) = ApplicationRunner {
        if (userId.isBlank() && password.isBlank()) {
            logger.warn("No bootstrap admin configured; set BOOTSTRAP_ADMIN_USER_ID and BOOTSTRAP_ADMIN_PASSWORD")
            return@ApplicationRunner
        }
        require(userId.isNotBlank() && password.isNotBlank()) {
            "Both BOOTSTRAP_ADMIN_USER_ID and BOOTSTRAP_ADMIN_PASSWORD must be configured"
        }
        when (val result = users.provisionFirstAdmin(userId.trim(), displayName.trim(), password)) {
            is Outcome.Success -> Unit
            is Outcome.Failure -> throw IllegalStateException(
                "Could not provision bootstrap admin: ${result.error.message}"
            )
        }
    }
}
