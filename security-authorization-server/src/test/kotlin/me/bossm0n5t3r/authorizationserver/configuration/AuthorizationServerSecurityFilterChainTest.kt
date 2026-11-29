package me.bossm0n5t3r.authorizationserver.configuration

import java.net.URI
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.util.UriComponentsBuilder

// Code challenge example from RFC 7636 Appendix B.
private const val CODE_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationServerSecurityFilterChainTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var clientProperties: ClientProperties

    // The authorization endpoint reads GET parameters from the query string only.
    private fun authorizationUri(clientId: String = clientProperties.rest.clientId): URI =
        UriComponentsBuilder.fromPath("/oauth2/authorize")
            .queryParam("response_type", "code")
            .queryParam("client_id", clientId)
            .queryParam("redirect_uri", clientProperties.rest.redirectUri)
            .queryParam("scope", "projects:read")
            .queryParam("state", "test-state")
            .queryParam("code_challenge", CODE_CHALLENGE)
            .queryParam("code_challenge_method", "S256")
            .encode()
            .build()
            .toUri()

    @Test
    fun authorize_redirects_to_login_if_browser_is_unauthenticated() {
        mockMvc
            .get(authorizationUri()) { accept = MediaType.TEXT_HTML }
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("/login")
            }
    }

    @Test
    fun authorize_redirects_to_consent_page_if_user_is_authenticated() {
        val response =
            mockMvc
                .get(authorizationUri()) {
                    accept = MediaType.TEXT_HTML
                    with(user("alice"))
                }
                .andReturn()
                .response

        assertEquals(HttpStatus.FOUND.value(), response.status)
        val location = URI(assertNotNull(response.redirectedUrl))
        assertEquals(CONSENT_PAGE_URI, location.path)
    }

    @Test
    fun authorize_returns_400_if_client_is_unknown() {
        mockMvc
            .get(authorizationUri(clientId = "unknown-client")) {
                accept = MediaType.TEXT_HTML
                with(user("alice"))
            }
            .andExpect { status { isBadRequest() } }
    }

    @Test
    fun token_returns_401_without_redirect_if_client_is_unauthenticated() {
        mockMvc
            .post("/oauth2/token") {
                param("grant_type", "authorization_code")
                param("code", "invalid-code")
            }
            .andExpect {
                status { isUnauthorized() }
                header { doesNotExist("Location") }
            }
    }

    @Test
    fun authorizationServerMetadata_returns_200_without_authentication() {
        mockMvc.get("/.well-known/oauth-authorization-server").andExpect {
            status { isOk() }
            jsonPath("$.authorization_endpoint") { exists() }
            jsonPath("$.token_endpoint") { exists() }
        }
    }
}
