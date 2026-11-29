package me.bossm0n5t3r.resourceserver.configuration

import java.time.Instant
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer.Signer
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServerConfiguration
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestAuthorizationServerConfiguration::class)
class JwtValidationTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var authorizationServer: TestAuthorizationServer

    private fun getWithToken(token: String): ResultActionsDsl =
        mockMvc.get("/api/me") { header("Authorization", "Bearer $token") }

    @Test
    fun get_returns_200_if_audience_matches() {
        getWithToken(authorizationServer.accessToken()).andExpect { status { isOk() } }
    }

    @Test
    fun get_returns_401_if_audience_does_not_match() {
        getWithToken(
                authorizationServer.accessToken(audience = listOf("http://localhost:8087/mcp")),
            )
            .andExpect {
                status { isUnauthorized() }
                header { string("WWW-Authenticate", containsString("error=\"invalid_token\"")) }
            }
    }

    @Test
    fun get_returns_401_if_audience_is_client_id() {
        getWithToken(authorizationServer.accessToken(audience = listOf("playground-rest-client")))
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun get_returns_401_if_audience_is_missing() {
        getWithToken(authorizationServer.accessToken(audience = null)).andExpect {
            status { isUnauthorized() }
        }
    }

    private fun ResultActionsDsl.andExpectInvalidToken() = andExpect {
        status { isUnauthorized() }
        header { string("WWW-Authenticate", containsString("error=\"invalid_token\"")) }
    }

    @Test
    fun get_returns_401_if_token_is_expired() {
        // Beyond the default 60 second clock skew.
        val issuedAt = Instant.now().minusSeconds(600)
        getWithToken(
                authorizationServer.accessToken(
                    notBefore = issuedAt,
                    expiresAt = Instant.now().minusSeconds(120),
                ),
            )
            .andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_token_is_not_yet_valid() {
        getWithToken(authorizationServer.accessToken(notBefore = Instant.now().plusSeconds(120)))
            .andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_issuer_does_not_match() {
        getWithToken(authorizationServer.accessToken(issuer = "http://localhost:9001"))
            .andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_signed_with_untrusted_key() {
        getWithToken(authorizationServer.accessToken(signer = Signer.UNTRUSTED_ES256))
            .andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_signed_with_rs256_even_though_key_is_published() {
        getWithToken(authorizationServer.accessToken(signer = Signer.TRUSTED_RS256))
            .andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_token_is_unsigned() {
        getWithToken(authorizationServer.unsignedAccessToken()).andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_token_is_malformed() {
        getWithToken("not-a-jwt").andExpectInvalidToken()
    }

    @Test
    fun get_returns_200_if_typ_is_application_at_jwt() {
        getWithToken(authorizationServer.accessToken(typ = "application/at+jwt")).andExpect {
            status { isOk() }
        }
    }

    @Test
    fun get_returns_401_if_typ_is_jwt() {
        getWithToken(authorizationServer.accessToken(typ = "JWT")).andExpectInvalidToken()
    }

    @Test
    fun get_returns_401_if_typ_is_missing() {
        getWithToken(authorizationServer.accessToken(typ = null)).andExpectInvalidToken()
    }
}
