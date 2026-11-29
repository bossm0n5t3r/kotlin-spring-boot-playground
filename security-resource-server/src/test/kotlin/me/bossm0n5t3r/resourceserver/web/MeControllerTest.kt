package me.bossm0n5t3r.resourceserver.web

import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServerConfiguration
import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestAuthorizationServerConfiguration::class)
class MeControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var authorizationServer: TestAuthorizationServer

    @Test
    fun me_returns_token_subject_client_audience_and_authorities() {
        mockMvc
            .get("/api/me") {
                header("Authorization", "Bearer ${authorizationServer.accessToken()}")
            }
            .andExpect {
                status { isOk() }
                jsonPath("$.subject") { value("alice") }
                jsonPath("$.clientId") { value("playground-rest-client") }
                jsonPath("$.audience") { value(contains(TestAuthorizationServer.REST_AUDIENCE)) }
                jsonPath("$.authorities") {
                    value(contains("FACTOR_BEARER", "SCOPE_projects:read"))
                }
            }
    }
}
