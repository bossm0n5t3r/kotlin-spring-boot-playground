package me.bossm0n5t3r.authorizationserver

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan @SpringBootApplication class SecurityAuthorizationServerApplication

fun main(args: Array<String>) {
    runApplication<SecurityAuthorizationServerApplication>(*args)
}
