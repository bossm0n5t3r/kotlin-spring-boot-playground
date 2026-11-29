package me.bossm0n5t3r.authorizationserver.web

import java.security.Principal
import me.bossm0n5t3r.authorizationserver.configuration.CONSENT_PAGE_URI
import me.bossm0n5t3r.authorizationserver.view.consentPage
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseBody
import org.springframework.web.server.ResponseStatusException

/** Renders the page the authorization endpoint redirects to when the user's consent is needed. */
@Controller
class ConsentController(
    private val registeredClientRepository: RegisteredClientRepository,
    private val authorizationConsentService: OAuth2AuthorizationConsentService,
    private val authorizationServerSettings: AuthorizationServerSettings,
) {
    @GetMapping(CONSENT_PAGE_URI, produces = [MediaType.TEXT_HTML_VALUE])
    @ResponseBody
    fun consent(
        principal: Principal,
        @RequestParam(OAuth2ParameterNames.CLIENT_ID) clientId: String,
        @RequestParam(OAuth2ParameterNames.SCOPE) scope: String,
        @RequestParam(OAuth2ParameterNames.STATE) state: String,
    ): String {
        val client =
            registeredClientRepository.findByClientId(clientId)
                ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown client")
        val approvedScopes =
            authorizationConsentService.findById(client.id, principal.name)?.scopes.orEmpty()
        val (previouslyApproved, toApprove) =
            scope
                .split(" ")
                .filter { it.isNotBlank() }
                .distinct()
                .partition { it in approvedScopes }

        return consentPage(
            authorizationUri = authorizationServerSettings.authorizationEndpoint,
            clientId = clientId,
            principalName = principal.name,
            state = state,
            scopesToApprove = toApprove,
            previouslyApprovedScopes = previouslyApproved,
        )
    }
}
