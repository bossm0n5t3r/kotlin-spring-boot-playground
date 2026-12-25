package me.bossm0n5t3r.liquidkt.filters

import com.m0n5t3r.boss.liquid.LiquidTemplate

class StringFiltersExample {
    fun changeCaseAndWhitespace(): String =
        LiquidTemplate.compile(
                "{{ '  hello world  ' | strip | capitalize }}|" +
                    "{{ 'Liquid' | upcase }}|{{ 'Liquid' | downcase }}|" +
                    "{{ '  a   b  ' | squish }}",
            )
            .render()

    fun appendAndPrepend(): String =
        LiquidTemplate.compile("{{ 'template' | append: '.liquid' | prepend: 'my-' }}").render()

    fun replaceAndRemove(): String =
        LiquidTemplate.compile(
                "{{ 'a-b-c' | replace: '-', '_' }}|" +
                    "{{ 'a-b-c' | remove_first: '-' }}|" +
                    "{{ 'a-b-c' | remove_last: '-' }}",
            )
            .render()

    fun splitSliceAndJoin(): String =
        LiquidTemplate.compile("{{ 'a,b,c,d' | split: ',' | slice: 1, 2 | join: '|' }}").render()

    fun truncateAndTruncateWords(): String =
        LiquidTemplate.compile(
                "{{ 'Ground control to Major Tom.' | truncate: 20 }}|" +
                    "{{ 'hello world' | truncatewords: 1, '...' }}",
            )
            .render()

    fun run(): String =
        listOf(
                changeCaseAndWhitespace(),
                appendAndPrepend(),
                replaceAndRemove(),
                splitSliceAndJoin(),
                truncateAndTruncateWords(),
            )
            .joinToString("\n")
}
