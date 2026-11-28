package me.bossm0n5t3r.authorizationserver.configuration

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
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
