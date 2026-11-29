package me.bossm0n5t3r.authorizationserver.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Environment-specific values of the registered clients. Security policy such as the client
 * authentication method or PKCE stays in code.
 */
@ConfigurationProperties("playground.clients")
data class ClientProperties(
    val rest: Registration,
) {
    init {
        rest.validate("playground.clients.rest")
    }

    data class Registration(
        val clientId: String,
        val redirectUri: String,
        val scopes: Set<String>,
        val audience: String,
    ) {
        fun validate(prefix: String) {
            require(clientId.isNotBlank()) { "$prefix.client-id must not be blank" }
            require(redirectUri.isNotBlank()) { "$prefix.redirect-uri must not be blank" }
            require(scopes.isNotEmpty()) { "$prefix.scopes must not be empty" }
            require(scopes.none { it.isBlank() }) { "$prefix.scopes must not contain blank values" }
            require(audience.isNotBlank()) { "$prefix.audience must not be blank" }
        }
    }
}
