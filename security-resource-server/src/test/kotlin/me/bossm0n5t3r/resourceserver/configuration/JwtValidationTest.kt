package me.bossm0n5t3r.resourceserver.configuration

import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer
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
    fun get_returns_404_instead_of_401_if_audience_matches() {
        getWithToken(authorizationServer.accessToken()).andExpect { status { isNotFound() } }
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
}
