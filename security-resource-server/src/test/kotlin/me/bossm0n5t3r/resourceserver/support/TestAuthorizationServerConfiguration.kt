package me.bossm0n5t3r.resourceserver.support

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.test.context.DynamicPropertyRegistrar

/**
 * Test classes importing this configuration share one cached context and one fake authorization
 * server, which stops when the context closes.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestAuthorizationServerConfiguration {
    @Bean fun testAuthorizationServer(): TestAuthorizationServer = TestAuthorizationServer()

    @Bean
    fun testAuthorizationServerProperties(
        server: TestAuthorizationServer,
    ): DynamicPropertyRegistrar = DynamicPropertyRegistrar { registry ->
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri") { server.issuer }
    }
}
