package me.bossm0n5t3r.resourceserver.configuration

import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigurationTest {
    @Autowired private lateinit var mockMvc: MockMvc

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
}
