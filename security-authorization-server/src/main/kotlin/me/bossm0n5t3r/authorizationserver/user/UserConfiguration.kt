package me.bossm0n5t3r.authorizationserver.user

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.provisioning.InMemoryUserDetailsManager

@Configuration
class UserConfiguration {
    @Bean
    fun passwordEncoder(): PasswordEncoder =
        PasswordEncoderFactories.createDelegatingPasswordEncoder()

    @Bean
    fun userDetailsService(
        properties: TestUserProperties,
        passwordEncoder: PasswordEncoder,
    ): UserDetailsService {
        val password = passwordEncoder.encode(properties.password)
        return InMemoryUserDetailsManager(
            User.withUsername("alice").password(password).roles("USER").build(),
            User.withUsername("bob").password(password).roles("USER").build(),
            User.withUsername("admin").password(password).roles("ADMIN").build(),
        )
    }
}
