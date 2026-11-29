package me.bossm0n5t3r.authorizationserver.web

import java.security.Principal
import me.bossm0n5t3r.authorizationserver.configuration.ClientProperties
import me.bossm0n5t3r.authorizationserver.view.ApprovedClient
import me.bossm0n5t3r.authorizationserver.view.homePage
import org.springframework.http.MediaType
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ResponseBody

@Controller
class HomeController(
    private val clientProperties: ClientProperties,
    private val registeredClientRepository: RegisteredClientRepository,
    private val authorizationConsentService: OAuth2AuthorizationConsentService,
    private val authorizationServerSettings: AuthorizationServerSettings,
) {
    @GetMapping("/", produces = [MediaType.TEXT_HTML_VALUE])
    @ResponseBody
    fun home(
        principal: Principal,
        csrfToken: CsrfToken,
    ): String =
        homePage(
            username = principal.name,
            issuer = authorizationServerSettings.issuer,
            approvedClients = approvedClients(principal.name),
            csrf = csrfToken,
        )

    // The consent service has no lookup by user, so check each configured client.
    private fun approvedClients(username: String): List<ApprovedClient> =
        listOf(clientProperties.rest.clientId).mapNotNull { clientId ->
            val client =
                registeredClientRepository.findByClientId(clientId) ?: return@mapNotNull null
            val consent =
                authorizationConsentService.findById(client.id, username) ?: return@mapNotNull null
            ApprovedClient(clientId, consent.scopes.sorted())
        }
}
