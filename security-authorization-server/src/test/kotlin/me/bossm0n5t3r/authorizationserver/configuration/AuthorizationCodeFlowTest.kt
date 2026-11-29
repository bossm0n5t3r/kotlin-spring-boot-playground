package me.bossm0n5t3r.authorizationserver.configuration

import com.jayway.jsonpath.JsonPath
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.net.URI
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.util.HtmlUtils
import org.springframework.web.util.UriComponentsBuilder

// Code verifier and challenge example from RFC 7636 Appendix B.
private const val CODE_VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
private const val CODE_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
private const val ISSUER = "http://localhost:9001"
private const val SCOPE = "projects:read"

// A dedicated user, so the consent stored here does not affect tests sharing the context.
private const val USERNAME = "token-user"
private val CONSENT_STATE_INPUT = Regex("""name="state" value="([^"]+)"""")

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationCodeFlowTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var clientProperties: ClientProperties

    @Autowired private lateinit var jwtDecoder: JwtDecoder

    @Autowired private lateinit var registeredClientRepository: RegisteredClientRepository

    private val clientId
        get() = clientProperties.rest.clientId

    private val redirectUri
        get() = clientProperties.rest.redirectUri

    private val authorizationCodeTimeToLive: Duration
        get() =
            assertNotNull(registeredClientRepository.findByClientId(clientId))
                .tokenSettings
                .authorizationCodeTimeToLive

    // The framework reads the current time with Instant.now() when it issues and checks a code.
    private fun <T> atInstant(instant: Instant, block: () -> T): T {
        mockkStatic(Instant::class)
        try {
            every { Instant.now() } returns instant
            return block()
        } finally {
            unmockkStatic(Instant::class)
        }
    }

    // The authorization endpoint reads GET parameters from the query string only.
    private fun authorizationUri(redirectUri: String = this.redirectUri): URI =
        UriComponentsBuilder.fromPath("/oauth2/authorize")
            .queryParam("response_type", "code")
            .queryParam("client_id", clientId)
            .queryParam("redirect_uri", redirectUri)
            .queryParam("scope", SCOPE)
            .queryParam("state", "client-state")
            .queryParam("code_challenge", CODE_CHALLENGE)
            .queryParam("code_challenge_method", "S256")
            .encode()
            .build()
            .toUri()

    /** Returns a new code, approving the consent page if the user has not consented yet. */
    private fun authorizationCode(): String {
        val authorizationRedirect =
            URI(
                assertNotNull(
                    mockMvc
                        .get(authorizationUri()) {
                            accept = MediaType.TEXT_HTML
                            with(user(USERNAME))
                        }
                        .andReturn()
                        .response
                        .redirectedUrl,
                ),
            )
        val location =
            if (authorizationRedirect.path == CONSENT_PAGE_URI) {
                approveConsent(authorizationRedirect)
            } else {
                authorizationRedirect.toString()
            }
        val parameters =
            UriComponentsBuilder.fromUriString(assertNotNull(location)).build().queryParams
        return assertNotNull(parameters.getFirst("code"))
    }

    private fun approveConsent(consentPageUri: URI): String? {
        val page =
            mockMvc
                .get(consentPageUri) { with(user(USERNAME)) }
                .andReturn()
                .response
                .contentAsString
        return mockMvc
            .post("/oauth2/authorize") {
                param("client_id", clientId)
                param("state", consentState(page))
                param("scope", SCOPE)
                with(user(USERNAME))
            }
            .andReturn()
            .response
            .redirectedUrl
    }

    private fun consentState(page: String): String =
        HtmlUtils.htmlUnescape(assertNotNull(CONSENT_STATE_INPUT.find(page)).groupValues[1])

    private fun requestToken(
        code: String,
        codeVerifier: String? = CODE_VERIFIER,
        redirectUri: String = this.redirectUri,
    ): ResultActionsDsl =
        mockMvc.post("/oauth2/token") {
            param("grant_type", "authorization_code")
            param("code", code)
            param("redirect_uri", redirectUri)
            param("client_id", clientId)
            codeVerifier?.let { param("code_verifier", it) }
        }

    @Test
    fun token_returns_bearer_access_token_if_code_and_verifier_are_valid() {
        requestToken(authorizationCode()).andExpect {
            status { isOk() }
            jsonPath("$.access_token") { exists() }
            jsonPath("$.token_type") { value("Bearer") }
            jsonPath("$.scope") { value(SCOPE) }
            jsonPath("$.refresh_token") { doesNotExist() }
            jsonPath("$.id_token") { doesNotExist() }
        }
    }

    @Test
    fun token_issues_es256_jwt_with_expected_claims() {
        val body = requestToken(authorizationCode()).andReturn().response.contentAsString
        val jwt = jwtDecoder.decode(JsonPath.read(body, "$.access_token"))

        assertEquals("ES256", jwt.headers["alg"])
        assertEquals(ACCESS_TOKEN_TYPE, jwt.headers["typ"])
        assertEquals(ISSUER, jwt.issuer.toString())
        assertEquals(USERNAME, jwt.subject)
        assertEquals(listOf(clientProperties.rest.audience), jwt.audience)
        assertEquals(clientId, jwt.getClaimAsString("client_id"))
        assertEquals(listOf(SCOPE), jwt.getClaimAsStringList("scope"))
        assertTrue(assertNotNull(jwt.expiresAt).isAfter(Instant.now()))
    }

    @Test
    fun token_returns_400_if_code_verifier_does_not_match() {
        requestToken(
                authorizationCode(),
                codeVerifier = "wrong-code-verifier-wrong-code-verifier-0",
            )
            .andExpect {
                status { isBadRequest() }
                jsonPath("$.error") { value("invalid_grant") }
                jsonPath("$.access_token") { doesNotExist() }
            }
    }

    // Without code_verifier a public client cannot authenticate, so the request is anonymous.
    @Test
    fun token_returns_401_if_code_verifier_is_missing() {
        requestToken(authorizationCode(), codeVerifier = null).andExpect {
            status { isUnauthorized() }
            jsonPath("$.access_token") { doesNotExist() }
        }
    }

    @Test
    fun token_returns_400_if_code_is_reused() {
        val code = authorizationCode()
        requestToken(code).andExpect { status { isOk() } }

        requestToken(code).andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { value("invalid_grant") }
            jsonPath("$.access_token") { doesNotExist() }
        }
    }

    @Test
    fun token_returns_400_if_code_is_used_after_time_to_live() {
        val issuedAt = Instant.now().minus(authorizationCodeTimeToLive).minusSeconds(1)
        val code = atInstant(issuedAt) { authorizationCode() }

        requestToken(code).andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { value("invalid_grant") }
            jsonPath("$.access_token") { doesNotExist() }
        }
    }

    @Test
    fun token_returns_access_token_if_code_is_used_within_time_to_live() {
        val issuedAt = Instant.now().minus(authorizationCodeTimeToLive).plusSeconds(30)
        val code = atInstant(issuedAt) { authorizationCode() }

        requestToken(code).andExpect {
            status { isOk() }
            jsonPath("$.access_token") { exists() }
        }
    }

    @Test
    fun token_returns_400_if_redirect_uri_differs_from_authorization_request() {
        requestToken(authorizationCode(), redirectUri = "http://127.0.0.1:8080/other").andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { value("invalid_grant") }
            jsonPath("$.access_token") { doesNotExist() }
        }
    }

    @Test
    fun token_returns_401_if_public_client_sends_client_secret() {
        mockMvc
            .post("/oauth2/token") {
                param("grant_type", "authorization_code")
                param("code", authorizationCode())
                param("redirect_uri", redirectUri)
                param("code_verifier", CODE_VERIFIER)
                with(httpBasic(clientId, "guessed-secret"))
            }
            .andExpect {
                status { isUnauthorized() }
                jsonPath("$.error") { value("invalid_client") }
            }
    }

    @Test
    fun authorize_returns_400_without_redirect_if_redirect_uri_is_not_registered() {
        val response =
            mockMvc
                .get(authorizationUri(redirectUri = "http://127.0.0.1:8080/attacker")) {
                    accept = MediaType.TEXT_HTML
                    with(user(USERNAME))
                }
                .andReturn()
                .response

        assertEquals(HttpStatus.BAD_REQUEST.value(), response.status)
        assertNull(response.redirectedUrl)
    }
}
