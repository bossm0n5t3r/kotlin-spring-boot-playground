package me.bossm0n5t3r.authorizationserver.user

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("playground.test-users")
data class TestUserProperties(
    val password: String,
) {
    init {
        require(password.isNotBlank()) { "playground.test-users.password must not be blank" }
    }
}
