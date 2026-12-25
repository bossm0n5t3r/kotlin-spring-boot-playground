package me.bossm0n5t3r.liquidkt.filters

import com.m0n5t3r.boss.liquid.LiquidTemplate

class HtmlUrlBase64FilterExample {
    fun escapeHtml(): String =
        LiquidTemplate.compile(
                "{{ html | escape }}|{{ '&amp; <b>' | escape_once }}",
            )
            .render(mapOf("html" to "<a href=\"x\">Tom & Jerry</a>"))

    fun stripHtmlAndConvertNewlines(): String =
        LiquidTemplate.compile("{{ html | strip_html }}|{{ lines | newline_to_br }}")
            .render(mapOf("html" to "<p>Hi <b>there</b></p>", "lines" to "a\nb"))

    fun urlEncodeAndDecode(): String =
        LiquidTemplate.compile(
                "{{ 'a b&c=d' | url_encode }}|{{ 'a+b%26c%3Dd' | url_decode }}",
            )
            .render()

    fun base64(): String =
        LiquidTemplate.compile(
                "{{ 'liquid' | base64_encode }}|{{ 'bGlxdWlk' | base64_decode }}|" +
                    "{{ '??>' | base64_url_safe_encode }}|{{ 'Pz8-' | base64_url_safe_decode }}",
            )
            .render()

    fun run(): String =
        listOf(escapeHtml(), stripHtmlAndConvertNewlines(), urlEncodeAndDecode(), base64())
            .joinToString("\n")
}
