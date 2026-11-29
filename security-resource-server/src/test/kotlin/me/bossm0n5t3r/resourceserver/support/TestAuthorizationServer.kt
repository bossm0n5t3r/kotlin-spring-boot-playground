package me.bossm0n5t3r.resourceserver.support

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.time.Instant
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
    private val signingKey: ECKey =
        ECKeyGenerator(Curve.P_256)
            .keyID("test-signing-key")
            .keyUse(KeyUse.SIGNATURE)
            .algorithm(JWSAlgorithm.ES256)
            .generate()

    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)

    val issuer: String = "http://127.0.0.1:${server.address.port}"

    init {
        server.createContext("/.well-known/oauth-authorization-server") { exchange ->
            exchange.respondJson("""{"issuer":"$issuer","jwks_uri":"$issuer/oauth2/jwks"}""")
        }
        server.createContext("/oauth2/jwks") { exchange ->
            exchange.respondJson(JWKSet(signingKey.toPublicJWK()).toString())
        }
        server.start()
    }

    private val encoder = NimbusJwtEncoder(ImmutableJWKSet(JWKSet(signingKey)))

    fun accessToken(
        audience: List<String>? = listOf(REST_AUDIENCE),
        scopes: List<String> = listOf("projects:read"),
    ): String {
        val now = Instant.now()
        val claims =
            JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("alice")
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(now.plusSeconds(300))
                .claim("client_id", "playground-rest-client")
                .claim("scope", scopes)
                .apply { audience?.let { audience(it) } }
                .build()
        val header = JwsHeader.with(SignatureAlgorithm.ES256).keyId(signingKey.keyID).build()
        return encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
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
    }
}
