package me.bossm0n5t3r.resourceserver.configuration

import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServerConfiguration
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestAuthorizationServerConfiguration::class)
class SecurityConfigurationTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var authorizationServer: TestAuthorizationServer

    @Test
    fun get_returns_401_with_bearer_challenge_if_token_is_missing() {
        mockMvc.get("/api/me").andExpect {
            status { isUnauthorized() }
            header { string("WWW-Authenticate", startsWith("Bearer")) }
            header { doesNotExist("Location") }
            header { doesNotExist("Set-Cookie") }
        }
    }

    @Test
    fun post_returns_401_instead_of_403_if_token_is_missing() {
        mockMvc.post("/api/projects").andExpect {
            status { isUnauthorized() }
            header { string("WWW-Authenticate", startsWith("Bearer")) }
        }
    }

    @Test
    fun get_returns_403_if_path_has_no_access_rule() {
        mockMvc
            .get("/api/unknown") {
                header("Authorization", "Bearer ${authorizationServer.accessToken()}")
            }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun post_returns_403_if_method_has_no_access_rule() {
        val token =
            authorizationServer.accessToken(scopes = listOf("projects:read", "projects:write"))
        mockMvc
            .post("/api/projects") { header("Authorization", "Bearer $token") }
            .andExpect { status { isForbidden() } }
    }
}
