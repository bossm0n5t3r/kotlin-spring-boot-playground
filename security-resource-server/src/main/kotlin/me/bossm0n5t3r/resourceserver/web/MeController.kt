package me.bossm0n5t3r.resourceserver.web

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class MeController {
    @GetMapping("/me")
    fun me(authentication: JwtAuthenticationToken): MeResponse {
        val jwt = authentication.token
        return MeResponse(
            subject = authentication.name,
            clientId = jwt.getClaimAsString("client_id"),
            audience = jwt.audience.orEmpty(),
            authorities = authentication.authorities.mapNotNull { it.authority }.sorted(),
        )
    }
}
