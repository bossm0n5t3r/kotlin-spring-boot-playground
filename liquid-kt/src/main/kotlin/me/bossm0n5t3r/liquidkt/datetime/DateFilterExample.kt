package me.bossm0n5t3r.liquidkt.datetime

import com.m0n5t3r.boss.liquid.LiquidTemplate
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class DateFilterExample {
    private val clock = Clock.fixed(Instant.parse("2026-12-23T00:00:00Z"), ZoneId.of("Asia/Seoul"))

    fun nowFromClock(): String =
        LiquidTemplate.compile("{{ 'now' | date: '%Y-%m-%d %H:%M' }}").render(clock = clock)

    fun formatDateString(): String =
        LiquidTemplate.compile("{{ '2020-06-15T14:30:45-04:00' | date: '%Y-%m-%d %H:%M' }}")
            .render(clock = clock)

    fun formatUnixTimestamp(): String =
        LiquidTemplate.compile("{{ timestamp | date: '%Y-%m-%d %H:%M' }}")
            .render(mapOf("timestamp" to 0), clock = clock)

    fun formatJvmDateTime(): String =
        LiquidTemplate.compile("{{ published_at | date: '%Y-%m-%d %H:%M' }}")
            .render(
                mapOf(
                    "published_at" to
                        ZonedDateTime.of(2026, 12, 23, 9, 30, 0, 0, ZoneId.of("Asia/Seoul")),
                ),
                clock = clock,
            )

    fun run(): String =
        listOf(nowFromClock(), formatDateString(), formatUnixTimestamp(), formatJvmDateTime())
            .joinToString("\n")
}
