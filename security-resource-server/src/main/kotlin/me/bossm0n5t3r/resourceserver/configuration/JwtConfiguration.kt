package me.bossm0n5t3r.resourceserver.configuration

import org.springframework.boot.security.oauth2.server.resource.autoconfigure.JwkSetUriJwtDecoderBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm

@Configuration
class JwtConfiguration {
    /**
     * The `jws-algorithms` property is ignored for an `issuer-uri` decoder, which then accepts any
     * algorithm matching a key in the JWKS.
     */
    @Bean
    fun jwsAlgorithmCustomizer(): JwkSetUriJwtDecoderBuilderCustomizer =
        JwkSetUriJwtDecoderBuilderCustomizer { builder ->
            builder.jwsAlgorithm(SignatureAlgorithm.ES256)
        }
}
