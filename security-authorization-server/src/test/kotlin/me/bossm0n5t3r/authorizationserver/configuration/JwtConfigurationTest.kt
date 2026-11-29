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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.BadJwtException
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings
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
        typ: String? = ACCESS_TOKEN_TYPE,
    ): String {
        val header = JwsHeader.with(algorithm).apply { typ?.let { type(it) } }.build()
        return NimbusJwtEncoder(jwkSource)
            .encode(JwtEncoderParameters.from(header, claims()))
            .tokenValue
    }

    private fun registeredClient(audience: String?): RegisteredClient =
        RegisteredClient.withId(Uuid.random().toHexDashString())
            .clientId("test-rest-client")
            .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("http://127.0.0.1:8080/test-callback")
            .clientSettings(
                ClientSettings.builder()
                    .apply { audience?.let { setting(ACCESS_TOKEN_AUDIENCE_SETTING, it) } }
                    .build(),
            )
            .build()

    private fun encodingContext(
        tokenType: OAuth2TokenType,
        audience: String? = "http://localhost:18081",
    ): JwtEncodingContext =
        JwtEncodingContext.with(
                JwsHeader.with(SignatureAlgorithm.RS256),
                JwtClaimsSet.builder().audience(listOf("test-rest-client")),
            )
            .registeredClient(registeredClient(audience))
            .tokenType(tokenType)
            .build()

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
    fun jwtDecoder_throws_BadJwtException_if_typ_is_jwt() {
        assertFailsWith<BadJwtException> { jwtDecoder.decode(encode(jwkSource, typ = "JWT")) }
    }

    @Test
    fun jwtDecoder_throws_BadJwtException_if_typ_is_missing() {
        assertFailsWith<BadJwtException> { jwtDecoder.decode(encode(jwkSource, typ = null)) }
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
    fun jwtTokenCustomizer_sets_es256_header() {
        val context = encodingContext(OAuth2TokenType.ACCESS_TOKEN)

        configuration.jwtTokenCustomizer().customize(context)

        assertEquals(SignatureAlgorithm.ES256, context.jwsHeader.build().algorithm)
    }

    @Test
    fun jwtTokenCustomizer_sets_at_jwt_type_on_access_token() {
        val context = encodingContext(OAuth2TokenType.ACCESS_TOKEN)

        configuration.jwtTokenCustomizer().customize(context)

        assertEquals(ACCESS_TOKEN_TYPE, context.jwsHeader.build().type)
    }

    @Test
    fun jwtTokenCustomizer_replaces_access_token_audience_with_client_setting() {
        val context = encodingContext(OAuth2TokenType.ACCESS_TOKEN)

        configuration.jwtTokenCustomizer().customize(context)

        val claims = context.claims.build()
        assertEquals(listOf("http://localhost:18081"), claims.audience)
        assertEquals("test-rest-client", claims.getClaim<String>("client_id"))
    }

    @Test
    fun jwtTokenCustomizer_keeps_claims_if_token_is_not_access_token() {
        val context = encodingContext(OAuth2TokenType.REFRESH_TOKEN)

        configuration.jwtTokenCustomizer().customize(context)

        val claims = context.claims.build()
        assertEquals(listOf("test-rest-client"), claims.audience)
        assertNull(claims.getClaim<String>("client_id"))
        assertNull(context.jwsHeader.build().type)
    }

    @Test
    fun jwtTokenCustomizer_throws_IllegalStateException_if_client_has_no_audience() {
        val context = encodingContext(OAuth2TokenType.ACCESS_TOKEN, audience = null)

        assertFailsWith<IllegalStateException> {
            configuration.jwtTokenCustomizer().customize(context)
        }
    }
}
