package me.bossm0n5t3r.liquidkt.filters

import com.m0n5t3r.boss.liquid.LiquidTemplate

class NumberFiltersExample {
    fun arithmetic(): String =
        LiquidTemplate.compile(
                "{{ 7 | plus: 3 }}|{{ 7 | minus: 3 }}|{{ 7 | times: 3 }}|" +
                    "{{ 7 | divided_by: 2 }}|{{ 7.0 | divided_by: 2 }}",
            )
            .render()

    fun rounding(): String =
        LiquidTemplate.compile(
                "{{ 3.14159 | round: 2 }}|{{ 2.5 | round }}|" +
                    "{{ 1.2 | ceil }}|{{ 1.8 | floor }}",
            )
            .render()

    fun clamping(): String =
        LiquidTemplate.compile("{{ 4 | at_least: 5 }}|{{ 9 | at_most: 5 }}").render()

    fun run(): String = listOf(arithmetic(), rounding(), clamping()).joinToString("\n")
}
