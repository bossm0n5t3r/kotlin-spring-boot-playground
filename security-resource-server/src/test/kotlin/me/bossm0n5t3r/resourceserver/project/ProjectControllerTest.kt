package me.bossm0n5t3r.resourceserver.project

import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServer
import me.bossm0n5t3r.resourceserver.support.TestAuthorizationServerConfiguration
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.head

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestAuthorizationServerConfiguration::class)
class ProjectControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Autowired private lateinit var authorizationServer: TestAuthorizationServer

    private fun get(
        path: String,
        scopes: List<String> = listOf("projects:read"),
    ): ResultActionsDsl =
        mockMvc.get(path) {
            header("Authorization", "Bearer ${authorizationServer.accessToken(scopes = scopes)}")
        }

    private fun head(path: String, scopes: List<String>): ResultActionsDsl =
        mockMvc.head(path) {
            header("Authorization", "Bearer ${authorizationServer.accessToken(scopes = scopes)}")
        }

    private fun ResultActionsDsl.andExpectInsufficientScope() = andExpect {
        status { isForbidden() }
        header { string("WWW-Authenticate", containsString("error=\"insufficient_scope\"")) }
    }

    @Test
    fun listProjects_returns_all_projects_if_scope_is_projects_read() {
        get("/api/projects").andExpect {
            status { isOk() }
            jsonPath("$[*].id") {
                value(contains("project-alpha", "project-beta", "project-gamma"))
            }
        }
    }

    @Test
    fun getProject_returns_project_if_scope_is_projects_read() {
        get("/api/projects/project-alpha").andExpect {
            status { isOk() }
            jsonPath("$.id") { value("project-alpha") }
            jsonPath("$.name") { value("Alpha") }
            jsonPath("$.ownerId") { value("user-alice") }
            jsonPath("$.tenantId") { value("tenant-a") }
        }
    }

    @Test
    fun getProject_returns_404_if_project_is_unknown() {
        get("/api/projects/project-unknown").andExpect { status { isNotFound() } }
    }

    @Test
    fun listProjects_returns_403_if_scope_is_missing() {
        get("/api/projects", scopes = listOf("projects:write")).andExpectInsufficientScope()
    }

    @Test
    fun getProject_returns_403_if_scope_is_missing() {
        get("/api/projects/project-alpha", scopes = emptyList()).andExpectInsufficientScope()
    }

    @Test
    fun getProject_returns_403_instead_of_404_if_scope_is_missing_and_project_is_unknown() {
        get("/api/projects/project-unknown", scopes = emptyList()).andExpectInsufficientScope()
    }

    @Test
    fun headProject_returns_200_if_scope_is_projects_read() {
        head("/api/projects/project-alpha", scopes = listOf("projects:read")).andExpect {
            status { isOk() }
        }
    }

    @Test
    fun headProject_returns_403_if_scope_is_missing() {
        head("/api/projects/project-alpha", scopes = emptyList()).andExpectInsufficientScope()
    }

    @Test
    fun headProject_returns_403_instead_of_404_if_scope_is_missing_and_project_is_unknown() {
        head("/api/projects/project-unknown", scopes = emptyList()).andExpectInsufficientScope()
    }
}
