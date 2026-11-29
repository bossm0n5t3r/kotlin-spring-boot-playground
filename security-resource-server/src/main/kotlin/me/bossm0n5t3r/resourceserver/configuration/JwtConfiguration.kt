package me.bossm0n5t3r.resourceserver.configuration

import org.springframework.boot.security.oauth2.server.resource.autoconfigure.JwkSetUriJwtDecoderBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtTypeValidator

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

    /**
     * RFC 9068 access token type. Boot adds this to its issuer and audience validators, and it
     * replaces the default validator that accepts `JWT` or a missing `typ`.
     */
    @Bean
    fun accessTokenTypeValidator(): OAuth2TokenValidator<Jwt> =
        JwtTypeValidator("at+jwt", "application/at+jwt")
}
