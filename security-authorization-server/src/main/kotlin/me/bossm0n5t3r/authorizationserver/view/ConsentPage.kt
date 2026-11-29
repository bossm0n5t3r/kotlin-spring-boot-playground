package me.bossm0n5t3r.authorizationserver.view

import kotlinx.html.ButtonType
import kotlinx.html.FlowContent
import kotlinx.html.FormMethod
import kotlinx.html.InputType
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.hiddenInput
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.p
import kotlinx.html.span

private data class ScopeDescription(
    val text: String,
    val dangerous: Boolean = false,
)

private val SCOPE_DESCRIPTIONS =
    mapOf(
        "projects:read" to ScopeDescription("View your projects"),
        "projects:write" to ScopeDescription("Create and update your projects"),
        "projects:delete" to ScopeDescription("Permanently delete your projects", dangerous = true),
    )

// Scopes arrive in no particular order, so list known scopes in the order described above.
private val SCOPE_ORDER = SCOPE_DESCRIPTIONS.keys.withIndex().associate { it.value to it.index }

private fun List<String>.inDisplayOrder(): List<String> = sortedBy {
    SCOPE_ORDER[it] ?: Int.MAX_VALUE
}

/**
 * Both forms post back to the authorization endpoint with the internal state it issued. The deny
 * form sends no scope, which the authorization server treats as a rejection.
 */
fun consentPage(
    authorizationUri: String,
    clientId: String,
    principalName: String,
    state: String,
    scopesToApprove: List<String>,
    previouslyApprovedScopes: List<String>,
): String =
    layout(title = "Authorize Access") {
        h1 { +"Authorize Access" }
        subtitle("// $clientId requests access to your account")

        p(classes = "info-text") {
            +"Signed in as "
            code { +principalName }
            +". Select the permissions to grant."
        }

        form(action = authorizationUri, method = FormMethod.post) {
            hiddenInput(name = "client_id") { value = clientId }
            hiddenInput(name = "state") { value = state }

            div(classes = "scope-list") {
                scopesToApprove.inDisplayOrder().forEach { scopeItem(it, approved = false) }
                previouslyApprovedScopes.inDisplayOrder().forEach { scopeItem(it, approved = true) }
            }

            div(classes = "consent-actions") { button(type = ButtonType.submit) { +"Approve" } }
        }

        form(action = authorizationUri, method = FormMethod.post, classes = "consent-deny") {
            hiddenInput(name = "client_id") { value = clientId }
            hiddenInput(name = "state") { value = state }
            div(classes = "consent-actions") {
                button(type = ButtonType.submit, classes = "btn-secondary") { +"Deny" }
            }
        }
    }

// Previously approved scopes are kept by the authorization server, so they are shown but not sent.
private fun FlowContent.scopeItem(
    scope: String,
    approved: Boolean,
) {
    val description = SCOPE_DESCRIPTIONS[scope]
    val classes =
        listOfNotNull(
                "scope-item",
                "approved".takeIf { approved },
                "dangerous".takeIf { description?.dangerous == true },
            )
            .joinToString(" ")
    label(classes = classes) {
        if (approved) {
            input(type = InputType.checkBox) {
                checked = true
                disabled = true
            }
        } else {
            input(type = InputType.checkBox, name = "scope") { value = scope }
        }
        span {
            span(classes = "scope-name") { +scope }
            span(classes = "scope-description") {
                +(if (approved) "Already approved" else description?.text ?: "")
            }
        }
    }
}
