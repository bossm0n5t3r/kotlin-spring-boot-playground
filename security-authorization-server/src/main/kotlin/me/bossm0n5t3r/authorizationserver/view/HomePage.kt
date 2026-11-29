package me.bossm0n5t3r.authorizationserver.view

import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h3
import kotlinx.html.p
import kotlinx.html.span
import org.springframework.security.web.csrf.CsrfToken

data class ApprovedClient(
    val clientId: String,
    val scopes: List<String>,
)

/** Landing page after a direct login, which has no authorization request to return to. */
fun homePage(
    username: String,
    issuer: String?,
    approvedClients: List<ApprovedClient>,
    csrf: CsrfToken,
): String =
    layout(title = "Authorization Server") {
        h1 { +"Signed In" }
        subtitle("// No authorization request in progress")

        p(classes = "info-text") {
            +"Signed in as "
            code { +username }
            +". Start an authorization request from a client to grant it access."
        }

        div(classes = "status-box") {
            h3 { +"Approved Clients" }
            if (approvedClients.isEmpty()) {
                div(classes = "status-item") { +"No client has been granted access yet." }
            }
            approvedClients.forEach { client ->
                div(classes = "status-item") {
                    span(classes = "check") { +"✔" }
                    span {
                        code { +client.clientId }
                        +" "
                        +client.scopes.joinToString(" ")
                    }
                }
            }
        }

        div(classes = "status-box") {
            h3 { +"Server" }
            div(classes = "status-item") {
                span { +"Issuer " }
                code { +(issuer ?: "resolved from request") }
            }
            div(classes = "status-item") {
                a(href = "/.well-known/oauth-authorization-server") { +"Metadata" }
            }
            div(classes = "status-item") { a(href = "/oauth2/jwks") { +"JWKS" } }
        }

        form(action = "/logout", method = FormMethod.post) {
            csrfInput(csrf)
            button(type = ButtonType.submit, classes = "btn-secondary") { +"Sign Out" }
        }
    }
