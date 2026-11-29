package me.bossm0n5t3r.authorizationserver.configuration

import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin
import org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated
import org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

private const val TEST_PASSWORD = "test-password"

@SpringBootTest(properties = ["playground.test-users.password=$TEST_PASSWORD"])
@AutoConfigureMockMvc
class FormLoginTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Test
    fun loginPage_returns_200() {
        mockMvc.get("/login").andExpect { status { isOk() } }
    }

    @Test
    fun loginPage_renders_form_with_csrf_token() {
        mockMvc.get("/login").andExpect {
            content {
                contentTypeCompatibleWith(MediaType.TEXT_HTML)
                string(containsString("""<form action="/login" method="post">"""))
                string(containsString("""name="_csrf""""))
                string(containsString("""name="username""""))
                string(containsString("""name="password""""))
                string(containsString("/css/main.css"))
            }
        }
    }

    @Test
    fun loginPage_shows_error_if_login_failed() {
        // Browsers send "?error" as an empty parameter value.
        mockMvc
            .get("/login") { param("error", "") }
            .andExpect { content { string(containsString("Invalid username or password")) } }
    }

    @Test
    fun loginPage_shows_message_if_logged_out() {
        // Browsers send "?logout" as an empty parameter value.
        mockMvc
            .get("/login") { param("logout", "") }
            .andExpect { content { string(containsString("You have been logged out")) } }
    }

    @Test
    fun stylesheet_is_served_without_login() {
        mockMvc.get("/css/main.css").andExpect { status { isOk() } }
    }

    @Test
    fun protectedPage_redirects_to_login_if_unauthenticated() {
        mockMvc.get("/").andExpect {
            status { is3xxRedirection() }
            redirectedUrl("/login")
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["alice", "bob", "admin"])
    fun formLogin_authenticates_test_user(username: String) {
        mockMvc
            .perform(formLogin().user(username).password(TEST_PASSWORD))
            .andExpect(authenticated().withUsername(username))
    }

    @Test
    fun formLogin_fails_if_password_is_wrong() {
        mockMvc.perform(formLogin().user("alice").password("wrong")).andExpect(unauthenticated())
    }

    @Test
    fun formLogin_fails_if_user_is_unknown() {
        mockMvc
            .perform(formLogin().user("mallory").password(TEST_PASSWORD))
            .andExpect(unauthenticated())
    }
}
