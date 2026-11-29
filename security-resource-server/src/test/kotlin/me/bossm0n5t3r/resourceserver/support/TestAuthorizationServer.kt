package me.bossm0n5t3r.resourceserver.support

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.time.Instant
import java.util.Base64
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder

/**
 * Serves authorization server metadata and a JWKS on a loopback port, so tests exercise the real
 * issuer discovery and signature verification instead of a mocked JwtDecoder.
 */
class TestAuthorizationServer : AutoCloseable {
    private val signingKey: ECKey = ecKey()

    // Same kid as the published key, so verification fails on the signature itself.
    private val untrustedKey: ECKey = ecKey()

    // Published in the JWKS, so only the allowed algorithm list can reject its tokens.
    private val rsaKey =
        RSAKeyGenerator(2048)
            .keyID("test-rsa-key")
            .keyUse(KeyUse.SIGNATURE)
            .algorithm(JWSAlgorithm.RS256)
            .generate()

    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)

    val issuer: String = "http://127.0.0.1:${server.address.port}"

    init {
        server.createContext("/.well-known/oauth-authorization-server") { exchange ->
            exchange.respondJson("""{"issuer":"$issuer","jwks_uri":"$issuer/oauth2/jwks"}""")
        }
        server.createContext("/oauth2/jwks") { exchange ->
            exchange.respondJson(
                JWKSet(listOf(signingKey.toPublicJWK(), rsaKey.toPublicJWK())).toString(),
            )
        }
        server.start()
    }

    enum class Signer {
        TRUSTED_ES256,
        UNTRUSTED_ES256,
        TRUSTED_RS256,
    }

    fun accessToken(
        audience: List<String>? = listOf(REST_AUDIENCE),
        scopes: List<String> = listOf("projects:read"),
        issuer: String = this.issuer,
        notBefore: Instant = Instant.now(),
        expiresAt: Instant = notBefore.plusSeconds(300),
        signer: Signer = Signer.TRUSTED_ES256,
        typ: String? = "at+jwt",
    ): String {
        val claims =
            JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("alice")
                .issuedAt(notBefore)
                .notBefore(notBefore)
                .expiresAt(expiresAt)
                .claim("client_id", "playground-rest-client")
                .claim("scope", scopes)
                .apply { audience?.let { audience(it) } }
                .build()
        val (key, algorithm) =
            when (signer) {
                Signer.TRUSTED_ES256 -> signingKey to SignatureAlgorithm.ES256
                Signer.UNTRUSTED_ES256 -> untrustedKey to SignatureAlgorithm.ES256
                Signer.TRUSTED_RS256 -> rsaKey to SignatureAlgorithm.RS256
            }
        val header =
            JwsHeader.with(algorithm).keyId(key.keyID).apply { typ?.let { type(it) } }.build()
        return NimbusJwtEncoder(ImmutableJWKSet(JWKSet(key)))
            .encode(JwtEncoderParameters.from(header, claims))
            .tokenValue
    }

    /** A valid access token with its header replaced by `alg=none` and the signature removed. */
    fun unsignedAccessToken(): String {
        val payload = accessToken().split(".")[1]
        val header =
            Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".toByteArray())
        return "$header.$payload."
    }

    override fun close() = server.stop(0)

    private fun HttpExchange.respondJson(body: String) {
        val bytes = body.toByteArray()
        responseHeaders.add("Content-Type", "application/json")
        sendResponseHeaders(200, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }

    companion object {
        const val REST_AUDIENCE = "http://localhost:8081"

        private fun ecKey(): ECKey =
            ECKeyGenerator(Curve.P_256)
                .keyID("test-signing-key")
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.ES256)
                .generate()
    }
}
