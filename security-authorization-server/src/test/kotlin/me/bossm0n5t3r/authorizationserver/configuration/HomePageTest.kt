package me.bossm0n5t3r.authorizationserver.configuration

import kotlin.test.assertNotNull
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsent
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl

private const val TEST_PASSWORD = "test-password"

@SpringBootTest(properties = ["playground.test-users.password=$TEST_PASSWORD"])
@AutoConfigureMockMvc
class HomePageTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var clientProperties: ClientProperties

    @Autowired private lateinit var registeredClientRepository: RegisteredClientRepository

    @Autowired private lateinit var authorizationConsentService: OAuth2AuthorizationConsentService

    @Test
    fun formLogin_redirects_to_home_if_no_request_was_saved() {
        mockMvc
            .perform(formLogin().user("alice").password(TEST_PASSWORD))
            .andExpect(authenticated().withUsername("alice"))
            .andExpect(redirectedUrl("/"))
    }

    @Test
    fun home_shows_signed_in_user_and_logout_form() {
        mockMvc
            .get("/") { with(user("alice")) }
            .andExpect {
                status { isOk() }
                content {
                    string(containsString("<code>alice</code>"))
                    string(containsString("""<form action="/logout" method="post">"""))
                    string(containsString("""name="_csrf""""))
                }
            }
    }

    @Test
    fun home_shows_no_approved_clients_if_user_has_not_consented() {
        mockMvc
            .get("/") { with(user("new-user")) }
            .andExpect {
                content {
                    string(containsString("No client has been granted access yet."))
                    string(not(containsString(clientProperties.rest.clientId)))
                }
            }
    }

    @Test
    fun home_shows_scopes_approved_by_user() {
        val client =
            assertNotNull(registeredClientRepository.findByClientId(clientProperties.rest.clientId))
        authorizationConsentService.save(
            OAuth2AuthorizationConsent.withId(client.id, "consented-user")
                .scope("projects:read")
                .scope("projects:write")
                .build(),
        )

        mockMvc
            .get("/") { with(user("consented-user")) }
            .andExpect {
                content {
                    string(containsString("<code>${client.clientId}</code>"))
                    string(containsString("projects:read projects:write"))
                }
            }
    }
}
