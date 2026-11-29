package me.bossm0n5t3r.authorizationserver.view

import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.InputType
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.p
import org.springframework.security.web.csrf.CsrfToken

fun loginPage(
    csrf: CsrfToken,
    error: String? = null,
    message: String? = null,
): String =
    layout(title = "Sign In") {
        h1 { +"Sign In" }
        subtitle("// Sign in to the authorization server")

        alert("error", error)
        alert("success", message)

        form(action = "/login", method = FormMethod.post) {
            csrfInput(csrf)
            div(classes = "form-group") {
                label {
                    htmlFor = "username"
                    +"Username"
                }
                input(type = InputType.text, name = "username") {
                    id = "username"
                    placeholder = "Enter username"
                    required = true
                    autoFocus = true
                    attributes["autocomplete"] = "username"
                }
            }
            div(classes = "form-group") {
                label {
                    htmlFor = "password"
                    +"Password"
                }
                input(type = InputType.password, name = "password") {
                    id = "password"
                    placeholder = "Enter password"
                    required = true
                    attributes["autocomplete"] = "current-password"
                }
            }
            button(type = ButtonType.submit) { +"Sign In" }
        }

        p(classes = "info-text") {
            +"Test users: "
            code { +"alice" }
            +", "
            code { +"bob" }
            +", "
            code { +"admin" }
        }
    }
