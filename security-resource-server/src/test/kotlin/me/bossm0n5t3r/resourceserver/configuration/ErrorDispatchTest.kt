package me.bossm0n5t3r.resourceserver.configuration

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServerConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import

/** MockMvc does not perform the servlet error dispatch, so this test uses a real server. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestAuthorizationServerConfiguration::class)
class ErrorDispatchTest {
    @LocalServerPort private var port: Int = 0

    @Autowired private lateinit var authorizationServer: TestAuthorizationServer

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun get_returns_406_instead_of_403_if_media_type_is_not_acceptable() {
        val request =
            HttpRequest.newBuilder(URI("http://localhost:$port/api/projects"))
                .header("Authorization", "Bearer ${authorizationServer.accessToken()}")
                .header("Accept", "application/xml")
                .GET()
                .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.discarding())

        assertEquals(406, response.statusCode())
    }
}
