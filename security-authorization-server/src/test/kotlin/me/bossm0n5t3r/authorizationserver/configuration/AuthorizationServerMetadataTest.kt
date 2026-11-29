package me.bossm0n5t3r.authorizationserver.configuration

import com.jayway.jsonpath.JsonPath
import com.nimbusds.jose.jwk.JWKMatcher
import com.nimbusds.jose.jwk.JWKSelector
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import java.net.URI
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request

private const val ISSUER = "http://localhost:9001"

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationServerMetadataTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var jwkSource: JWKSource<SecurityContext>

    @Test
    fun authorizationServerMetadata_returns_configured_issuer() {
        mockMvc.get("/.well-known/oauth-authorization-server").andExpect {
            status { isOk() }
            jsonPath("$.issuer") { value(ISSUER) }
        }
    }

    @Test
    fun authorizationServerMetadata_advertises_endpoints_under_issuer() {
        mockMvc.get("/.well-known/oauth-authorization-server").andExpect {
            jsonPath("$.authorization_endpoint") { value("$ISSUER/oauth2/authorize") }
            jsonPath("$.token_endpoint") { value("$ISSUER/oauth2/token") }
            jsonPath("$.jwks_uri") { value("$ISSUER/oauth2/jwks") }
            jsonPath("$.revocation_endpoint") { value("$ISSUER/oauth2/revoke") }
            jsonPath("$.introspection_endpoint") { value("$ISSUER/oauth2/introspect") }
        }
    }

    @Test
    fun authorizationServerMetadata_advertises_code_response_type_and_s256_pkce_only() {
        mockMvc.get("/.well-known/oauth-authorization-server").andExpect {
            jsonPath("$.response_types_supported") { value(contains("code")) }
            jsonPath("$.code_challenge_methods_supported") { value(contains("S256")) }
        }
    }

    // An endpoint outside the authorization server chain would redirect to the login page.
    @ParameterizedTest
    @CsvSource(
        "authorization_endpoint, GET",
        "token_endpoint, POST",
        "jwks_uri, GET",
        "revocation_endpoint, POST",
        "introspection_endpoint, POST",
    )
    fun advertisedEndpoint_is_handled_by_authorization_server_chain(
        metadataKey: String,
        method: String,
    ) {
        val metadata = mockMvc.get("/.well-known/oauth-authorization-server").andReturn().response
        val path = URI(JsonPath.read(metadata.contentAsString, "$.$metadataKey")).path

        val response =
            mockMvc.perform(request(HttpMethod.valueOf(method), path)).andReturn().response

        assertNull(response.redirectedUrl)
        assertNotEquals(HttpStatus.NOT_FOUND.value(), response.status)
    }

    @ParameterizedTest
    @CsvSource("/oauth2/par", "/oauth2/device_authorization")
    fun unadvertisedEndpoint_redirects_to_login(path: String) {
        mockMvc.post(path).andExpect {
            status { is3xxRedirection() }
            redirectedUrl("/login")
        }
    }

    @Test
    fun jwks_returns_public_signing_key_from_jwk_source() {
        val keyId = jwkSource.get(JWKSelector(JWKMatcher.Builder().build()), null).single().keyID

        mockMvc.get("/oauth2/jwks").andExpect {
            status { isOk() }
            jsonPath("$.keys.length()") { value(1) }
            jsonPath("$.keys[0].kid") { value(keyId) }
            jsonPath("$.keys[0].kty") { value("EC") }
            jsonPath("$.keys[0].crv") { value("P-256") }
            jsonPath("$.keys[0].use") { value("sig") }
            jsonPath("$.keys[0].alg") { value("ES256") }
        }
    }

    @Test
    fun jwks_excludes_private_key_parameters() {
        mockMvc.get("/oauth2/jwks").andExpect {
            status { isOk() }
            jsonPath("$.keys[0].d") { doesNotExist() }
        }
    }
}
