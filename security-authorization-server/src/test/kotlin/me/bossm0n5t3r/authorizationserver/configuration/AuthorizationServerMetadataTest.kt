package me.bossm0n5t3r.authorizationserver.configuration

import com.nimbusds.jose.jwk.JWKMatcher
import com.nimbusds.jose.jwk.JWKSelector
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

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
            jsonPath("$.jwks_uri") { value("$ISSUER/oauth2/jwks") }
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
