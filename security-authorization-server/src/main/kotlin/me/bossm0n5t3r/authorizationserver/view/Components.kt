package me.bossm0n5t3r.authorizationserver.view

import kotlinx.html.FORM
import kotlinx.html.FlowContent
import kotlinx.html.div
import kotlinx.html.hiddenInput
import kotlinx.html.p
import org.springframework.security.web.csrf.CsrfToken

fun FORM.csrfInput(csrf: CsrfToken) {
    hiddenInput(name = csrf.parameterName) { value = csrf.token }
}

fun FlowContent.alert(
    kind: String,
    message: String?,
) {
    message?.let { div(classes = kind) { +it } }
}

fun FlowContent.subtitle(text: String) {
    p(classes = "page-subtitle") { +text }
}
