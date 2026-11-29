package me.bossm0n5t3r.resourceserver.configuration

import jakarta.servlet.DispatcherType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfiguration {
    @Bean
    fun resourceServerSecurityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .authorizeHttpRequests { authorize ->
                // Spring MVC also serves HEAD for GET mappings, so HEAD needs the same rule.
                for (method in listOf(HttpMethod.GET, HttpMethod.HEAD)) {
                    authorize
                        .requestMatchers(method, "/api/projects", "/api/projects/*")
                        .hasAuthority("SCOPE_projects:read")
                }
                authorize.requestMatchers(HttpMethod.GET, "/api/me").authenticated()
                // The original request was already authorized; denying the error dispatch would
                // turn every error status into 403.
                authorize.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                authorize.anyRequest().denyAll()
            }
            .oauth2ResourceServer { resourceServer -> resourceServer.jwt {} }
            .sessionManagement { session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            }
            // Browsers never attach Bearer tokens automatically, so CSRF does not apply.
            .csrf { csrf -> csrf.disable() }
            .build()
}
