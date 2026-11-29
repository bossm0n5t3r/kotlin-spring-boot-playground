package me.bossm0n5t3r.authorizationserver.configuration

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

class ClientPropertiesTest {
    private fun properties(
        clientId: String = "test-rest-client",
        redirectUri: String = "http://127.0.0.1:8080/test-callback",
        scopes: Set<String> = setOf("projects:read"),
        audience: String = "http://localhost:18081",
    ) =
        ClientProperties(
            rest = ClientProperties.Registration(clientId, redirectUri, scopes, audience),
        )

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun init_throws_IllegalArgumentException_if_client_id_is_blank(clientId: String) {
        assertFailsWith<IllegalArgumentException> { properties(clientId = clientId) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun init_throws_IllegalArgumentException_if_redirect_uri_is_blank(redirectUri: String) {
        assertFailsWith<IllegalArgumentException> { properties(redirectUri = redirectUri) }
    }

    @Test
    fun init_throws_IllegalArgumentException_if_scopes_are_empty() {
        assertFailsWith<IllegalArgumentException> { properties(scopes = emptySet()) }
    }

    @Test
    fun init_throws_IllegalArgumentException_if_scopes_contain_blank_value() {
        assertFailsWith<IllegalArgumentException> {
            properties(scopes = setOf("projects:read", " "))
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun init_throws_IllegalArgumentException_if_audience_is_blank(audience: String) {
        assertFailsWith<IllegalArgumentException> { properties(audience = audience) }
    }

    @Test
    fun init_throws_IllegalArgumentException_with_property_key_in_message() {
        val exception = assertFailsWith<IllegalArgumentException> { properties(clientId = "") }

        assertEquals("playground.clients.rest.client-id must not be blank", exception.message)
    }
}

@SpringBootTest
class ClientPropertiesBindingTest {
    @Autowired private lateinit var properties: ClientProperties

    @Test
    fun binding_reads_rest_client_from_application_yaml() {
        assertEquals(
            ClientProperties.Registration(
                clientId = "playground-rest-client",
                redirectUri = "http://127.0.0.1:8080/callback",
                scopes = setOf("projects:read", "projects:write", "projects:delete"),
                audience = "http://localhost:8081",
            ),
            properties.rest,
        )
    }
}
