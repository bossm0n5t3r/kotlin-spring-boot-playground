package me.bossm0n5t3r.authorizationserver.configuration

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWKMatcher
import com.nimbusds.jose.jwk.JWKSelector
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.BadJwtException
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext

class JwtConfigurationTest {
    private val configuration = JwtConfiguration()
    private val jwkSource = configuration.jwkSource()
    private val jwtDecoder = configuration.jwtDecoder(jwkSource)

    private fun JWKSource<SecurityContext>.keys() =
        get(JWKSelector(JWKMatcher.Builder().build()), null)

    private fun claims(): JwtClaimsSet =
        JwtClaimsSet.builder()
            .subject("alice")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60))
            .build()

    private fun encode(
        jwkSource: JWKSource<SecurityContext>,
        algorithm: SignatureAlgorithm = JWT_SIGNATURE_ALGORITHM,
    ): String =
        NimbusJwtEncoder(jwkSource)
            .encode(JwtEncoderParameters.from(JwsHeader.with(algorithm).build(), claims()))
            .tokenValue

    @Test
    fun jwkSource_returns_single_ec_p256_signing_key() {
        val key = assertIs<ECKey>(jwkSource.keys().single())

        assertTrue(key.isPrivate)
        assertEquals(Curve.P_256, key.curve)
        assertEquals(KeyUse.SIGNATURE, key.keyUse)
        assertEquals(JWSAlgorithm.ES256, key.algorithm)
        assertNotNull(key.keyID)
    }

    @Test
    fun jwkSource_generates_new_key_per_instance() {
        val otherKey = JwtConfiguration().jwkSource().keys().single()

        assertNotEquals(jwkSource.keys().single().keyID, otherKey.keyID)
    }

    @Test
    fun jwtDecoder_decodes_es256_jwt_signed_with_jwk_source() {
        val jwt = jwtDecoder.decode(encode(jwkSource))

        assertEquals("alice", jwt.subject)
        assertEquals("ES256", jwt.headers["alg"])
    }

    @Test
    fun jwtDecoder_throws_BadJwtException_if_signed_with_other_key() {
        val token = encode(JwtConfiguration().jwkSource())

        assertFailsWith<BadJwtException> { jwtDecoder.decode(token) }
    }

    @Test
    fun jwtDecoder_throws_BadJwtException_if_signed_with_rs256() {
        // The decoder holds the matching RSA key, so only the algorithm restriction can reject it.
        val rsaJwkSource =
            ImmutableJWKSet<SecurityContext>(
                JWKSet(RSAKeyGenerator(2048).keyID("rsa-test-key").generate()),
            )
        val token = encode(rsaJwkSource, SignatureAlgorithm.RS256)

        assertFailsWith<BadJwtException> { configuration.jwtDecoder(rsaJwkSource).decode(token) }
    }

    @Test
    fun jwtSignatureAlgorithmCustomizer_sets_es256_header() {
        val context =
            JwtEncodingContext.with(
                    JwsHeader.with(SignatureAlgorithm.RS256),
                    JwtClaimsSet.builder(),
                )
                .build()

        configuration.jwtSignatureAlgorithmCustomizer().customize(context)

        assertEquals(SignatureAlgorithm.ES256, context.jwsHeader.build().algorithm)
    }
}
