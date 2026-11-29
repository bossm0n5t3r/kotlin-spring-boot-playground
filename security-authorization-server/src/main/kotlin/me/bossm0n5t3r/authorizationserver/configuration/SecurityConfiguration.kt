package me.bossm0n5t3r.authorizationserver.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.http.MediaType
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher

@Configuration
@EnableWebSecurity
class SecurityConfiguration {
    /** Handles only the OAuth2 protocol endpoints (authorize, token, jwks, metadata, ...). */
    @Bean
    @Order(1)
    fun authorizationServerSecurityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .oauth2AuthorizationServer { authorizationServer ->
                http.securityMatcher(authorizationServer.endpointsMatcher)
            }
            .authorizeHttpRequests { authorize -> authorize.anyRequest().authenticated() }
            // Browser requests to the authorization endpoint go to the login page; other
            // clients keep the protocol error responses.
            .exceptionHandling { exceptions ->
                exceptions.defaultAuthenticationEntryPointFor(
                    LoginUrlAuthenticationEntryPoint("/login"),
                    MediaTypeRequestMatcher(MediaType.TEXT_HTML).apply {
                        setIgnoredMediaTypes(setOf(MediaType.ALL))
                    },
                )
            }
            .build()

    /** Handles everything else, including the login page used by the authorization endpoint. */
    @Bean
    @Order(2)
    fun defaultSecurityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .authorizeHttpRequests { authorize -> authorize.anyRequest().authenticated() }
            .formLogin(Customizer.withDefaults())
            .build()
}
