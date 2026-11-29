package me.bossm0n5t3r.authorizationserver.configuration

import kotlin.uuid.Uuid
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.server.authorization.InMemoryOAuth2AuthorizationConsentService
import org.springframework.security.oauth2.server.authorization.InMemoryOAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings

/** Client setting holding the only `aud` value issued in that client's access tokens. */
const val ACCESS_TOKEN_AUDIENCE_SETTING = "playground.access-token-audience"

@Configuration
class AuthorizationServerConfiguration {
    /** Public client without a secret: it must prove possession of the code with S256 PKCE. */
    @Bean
    fun registeredClientRepository(properties: ClientProperties): RegisteredClientRepository {
        val rest = properties.rest
        val restClient =
            RegisteredClient.withId(Uuid.random().toHexDashString())
                .clientId(rest.clientId)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(rest.redirectUri)
                .scopes { scopes -> scopes.addAll(rest.scopes) }
                .clientSettings(
                    ClientSettings.builder()
                        .requireProofKey(true)
                        .requireAuthorizationConsent(true)
                        .setting(ACCESS_TOKEN_AUDIENCE_SETTING, rest.audience)
                        .build(),
                )
                .build()
        return InMemoryRegisteredClientRepository(restClient)
    }

    @Bean
    fun authorizationService(): OAuth2AuthorizationService = InMemoryOAuth2AuthorizationService()

    @Bean
    fun authorizationConsentService(): OAuth2AuthorizationConsentService =
        InMemoryOAuth2AuthorizationConsentService()
}
