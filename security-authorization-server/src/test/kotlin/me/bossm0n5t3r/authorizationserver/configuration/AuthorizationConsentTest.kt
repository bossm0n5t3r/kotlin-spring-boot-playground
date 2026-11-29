package me.bossm0n5t3r.authorizationserver.configuration

import java.net.URI
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.util.HtmlUtils
import org.springframework.web.util.UriComponentsBuilder

// Code challenge example from RFC 7636 Appendix B.
private const val CODE_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
private const val CLIENT_STATE = "client-state"
private val CONSENT_STATE_INPUT = Regex("""name="state" value="([^"]+)"""")

// Consents are stored per user, so each test that stores one uses its own user.
@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationConsentTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var clientProperties: ClientProperties

    @Autowired private lateinit var registeredClientRepository: RegisteredClientRepository

    @Autowired private lateinit var authorizationConsentService: OAuth2AuthorizationConsentService

    private val clientId
        get() = clientProperties.rest.clientId

    // The authorization endpoint reads GET parameters from the query string only.
    private fun authorizationUri(scope: String): URI =
        UriComponentsBuilder.fromPath("/oauth2/authorize")
            .queryParam("response_type", "code")
            .queryParam("client_id", clientId)
            .queryParam("redirect_uri", clientProperties.rest.redirectUri)
            .queryParam("scope", scope)
            .queryParam("state", CLIENT_STATE)
            .queryParam("code_challenge", CODE_CHALLENGE)
            .queryParam("code_challenge_method", "S256")
            .encode()
            .build()
            .toUri()

    private fun requestConsentState(username: String, scope: String): String {
        val page =
            mockMvc
                .get(authorizationUri(scope)) {
                    accept = MediaType.TEXT_HTML
                    with(user(username))
                }
                .andReturn()
                .response
                .contentAsString
        val state = assertNotNull(CONSENT_STATE_INPUT.find(page)).groupValues[1]
        return HtmlUtils.htmlUnescape(state)
    }

    private fun submitConsent(username: String, consentState: String, vararg scopes: String) =
        mockMvc
            .post("/oauth2/authorize") {
                param("client_id", clientId)
                param("state", consentState)
                scopes.forEach { param("scope", it) }
                with(user(username))
            }
            .andReturn()
            .response

    private fun redirectParameters(location: String?): Map<String, String?> {
        val uri = UriComponentsBuilder.fromUriString(assertNotNull(location)).build()
        assertEquals(
            clientProperties.rest.redirectUri,
            uri.toUriString().substringBefore('?'),
        )
        return uri.queryParams.toSingleValueMap()
    }

    @Test
    fun authorize_shows_only_requested_scopes_on_consent_page() {
        mockMvc
            .get(authorizationUri("projects:read projects:write")) {
                accept = MediaType.TEXT_HTML
                with(user("alice"))
            }
            .andExpect {
                status { isOk() }
                content {
                    string(containsString("""value="projects:read""""))
                    string(containsString("""value="projects:write""""))
                    string(not(containsString("""value="projects:delete"""")))
                }
            }
    }

    @Test
    fun authorize_redirects_with_invalid_scope_if_scope_is_not_registered() {
        val response =
            mockMvc
                .get(authorizationUri("projects:read admin:all")) {
                    accept = MediaType.TEXT_HTML
                    with(user("alice"))
                }
                .andReturn()
                .response

        val parameters = redirectParameters(response.redirectedUrl)
        assertEquals("invalid_scope", parameters["error"])
        assertNull(parameters["code"])
    }

    @Test
    fun consent_redirects_with_code_if_user_approves() {
        val consentState = requestConsentState("approving-user", "projects:read")

        val response = submitConsent("approving-user", consentState, "projects:read")

        val parameters = redirectParameters(response.redirectedUrl)
        assertNotNull(parameters["code"])
        assertEquals(CLIENT_STATE, parameters["state"])
    }

    @Test
    fun consent_redirects_with_access_denied_if_user_rejects() {
        val consentState = requestConsentState("rejecting-user", "projects:read")

        val response = submitConsent("rejecting-user", consentState)

        val parameters = redirectParameters(response.redirectedUrl)
        assertEquals("access_denied", parameters["error"])
        assertNull(parameters["code"])
        val client = assertNotNull(registeredClientRepository.findByClientId(clientId))
        assertNull(authorizationConsentService.findById(client.id, "rejecting-user"))
    }

    @Test
    fun consent_stores_only_approved_scopes() {
        val consentState =
            requestConsentState("partially-approving-user", "projects:read projects:write")

        submitConsent("partially-approving-user", consentState, "projects:read")

        val client = assertNotNull(registeredClientRepository.findByClientId(clientId))
        val consent =
            assertNotNull(
                authorizationConsentService.findById(client.id, "partially-approving-user"),
            )
        assertEquals(setOf("SCOPE_projects:read"), consent.authorities.map { it.authority }.toSet())
    }

    @Test
    fun authorize_skips_consent_page_if_scopes_were_already_approved() {
        val consentState = requestConsentState("returning-user", "projects:read")
        submitConsent("returning-user", consentState, "projects:read")

        val response =
            mockMvc
                .get(authorizationUri("projects:read")) {
                    accept = MediaType.TEXT_HTML
                    with(user("returning-user"))
                }
                .andReturn()
                .response

        assertNotNull(redirectParameters(response.redirectedUrl)["code"])
    }
}
