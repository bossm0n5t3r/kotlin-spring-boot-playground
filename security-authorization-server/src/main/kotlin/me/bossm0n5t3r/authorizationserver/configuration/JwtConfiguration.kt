package me.bossm0n5t3r.authorizationserver.configuration

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import kotlin.uuid.Uuid
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer

val JWT_SIGNATURE_ALGORITHM = SignatureAlgorithm.ES256

@Configuration
class JwtConfiguration {
    /**
     * Development-only signing key: generated in memory at startup, so tokens issued before a
     * restart can no longer be verified.
     */
    @Bean fun jwkSource(): JWKSource<SecurityContext> = ImmutableJWKSet(JWKSet(generateEcKey()))

    @Bean
    fun jwtDecoder(jwkSource: JWKSource<SecurityContext>): JwtDecoder =
        NimbusJwtDecoder.withJwkSource(jwkSource).jwsAlgorithm(JWT_SIGNATURE_ALGORITHM).build()

    /** The JWT generator signs with RS256 by default, which the EC key cannot do. */
    @Bean
    fun jwtSignatureAlgorithmCustomizer(): OAuth2TokenCustomizer<JwtEncodingContext> =
        OAuth2TokenCustomizer { context ->
            context.jwsHeader.algorithm(JWT_SIGNATURE_ALGORITHM)
        }

    private fun generateEcKey(): ECKey =
        ECKeyGenerator(Curve.P_256)
            .keyID(Uuid.random().toHexDashString())
            .keyUse(KeyUse.SIGNATURE)
            .algorithm(JWSAlgorithm.ES256)
            .generate()
}
