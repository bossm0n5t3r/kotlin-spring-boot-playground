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
import org.springframework.security.oauth2.jwt.JwtTypeValidator
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer

val JWT_SIGNATURE_ALGORITHM = SignatureAlgorithm.ES256

/** RFC 9068 media type, so an access token cannot be confused with another kind of JWT. */
const val ACCESS_TOKEN_TYPE = "at+jwt"

@Configuration
class JwtConfiguration {
    /**
     * Development-only signing key: generated in memory at startup, so tokens issued before a
     * restart can no longer be verified.
     */
    @Bean fun jwkSource(): JWKSource<SecurityContext> = ImmutableJWKSet(JWKSet(generateEcKey()))

    @Bean
    fun jwtDecoder(jwkSource: JWKSource<SecurityContext>): JwtDecoder =
        NimbusJwtDecoder.withJwkSource(jwkSource)
            .jwsAlgorithm(JWT_SIGNATURE_ALGORITHM)
            .build()
            .apply {
                setJwtValidator(
                    JwtValidators.createDefaultWithValidators(JwtTypeValidator(ACCESS_TOKEN_TYPE)),
                )
            }

    /**
     * The only JWT customizer: the authorization server ignores all of them if more than one bean
     * is registered.
     */
    @Bean
    fun jwtTokenCustomizer(): OAuth2TokenCustomizer<JwtEncodingContext> =
        OAuth2TokenCustomizer { context ->
            // The JWT generator signs with RS256 by default, which the EC key cannot do.
            context.jwsHeader.algorithm(JWT_SIGNATURE_ALGORITHM)
            if (context.tokenType == OAuth2TokenType.ACCESS_TOKEN) {
                context.jwsHeader.type(ACCESS_TOKEN_TYPE)
                val client = context.registeredClient
                val audience =
                    checkNotNull(
                        client.clientSettings.getSetting<String>(ACCESS_TOKEN_AUDIENCE_SETTING),
                    ) {
                        "Client ${client.clientId} has no access token audience"
                    }
                // Replaces the default audience, which is the client_id.
                context.claims.audience(listOf(audience)).claim("client_id", client.clientId)
            }
        }

    private fun generateEcKey(): ECKey =
        ECKeyGenerator(Curve.P_256)
            .keyID(Uuid.random().toHexDashString())
            .keyUse(KeyUse.SIGNATURE)
            .algorithm(JWSAlgorithm.ES256)
            .generate()
}
