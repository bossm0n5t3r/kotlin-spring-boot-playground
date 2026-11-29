package me.bossm0n5t3r.resourceserver

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication class SecurityResourceServerApplication

fun main(args: Array<String>) {
    runApplication<SecurityResourceServerApplication>(*args)
}
