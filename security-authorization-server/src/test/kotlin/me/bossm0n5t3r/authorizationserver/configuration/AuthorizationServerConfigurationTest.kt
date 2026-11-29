package me.bossm0n5t3r.authorizationserver.configuration

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient

private const val CLIENT_ID = "test-rest-client"
private const val REDIRECT_URI = "http://127.0.0.1:8080/test-callback"
private val SCOPES = setOf("projects:read", "projects:write")
private const val AUDIENCE = "http://localhost:18081"

class AuthorizationServerConfigurationTest {
    private val repository =
        AuthorizationServerConfiguration()
            .registeredClientRepository(
                ClientProperties(
                    rest = ClientProperties.Registration(CLIENT_ID, REDIRECT_URI, SCOPES, AUDIENCE),
                ),
            )

    private fun restClient(): RegisteredClient = assertNotNull(repository.findByClientId(CLIENT_ID))

    @Test
    fun registeredClientRepository_registers_rest_client_as_public_client() {
        val client = restClient()

        assertEquals(setOf(ClientAuthenticationMethod.NONE), client.clientAuthenticationMethods)
        assertNull(client.clientSecret)
    }

    @Test
    fun registeredClientRepository_allows_only_authorization_code_grant() {
        assertEquals(
            setOf(AuthorizationGrantType.AUTHORIZATION_CODE),
            restClient().authorizationGrantTypes,
        )
    }

    @Test
    fun registeredClientRepository_requires_pkce_and_consent() {
        val settings = restClient().clientSettings

        assertTrue(settings.isRequireProofKey)
        assertTrue(settings.isRequireAuthorizationConsent)
    }

    @Test
    fun registeredClientRepository_registers_only_configured_redirect_uri() {
        assertEquals(setOf(REDIRECT_URI), restClient().redirectUris)
    }

    @Test
    fun registeredClientRepository_registers_configured_scopes() {
        assertEquals(SCOPES, restClient().scopes)
    }

    @Test
    fun registeredClientRepository_registers_configured_access_token_audience() {
        assertEquals(
            AUDIENCE,
            restClient().clientSettings.getSetting<String>(ACCESS_TOKEN_AUDIENCE_SETTING),
        )
    }

    @Test
    fun findByClientId_returns_null_if_client_is_unknown() {
        assertNull(repository.findByClientId("unknown-client"))
    }
}
