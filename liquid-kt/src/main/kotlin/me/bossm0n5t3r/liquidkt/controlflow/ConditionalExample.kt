package me.bossm0n5t3r.liquidkt.controlflow

import com.m0n5t3r.boss.liquid.LiquidTemplate

class ConditionalExample {
    fun ifElsifElse(): String =
        LiquidTemplate.compile(
                "{% if score >= 90 %}A{% elsif score >= 80 %}B{% else %}C{% endif %}",
            )
            .render(mapOf("score" to 85))

    fun unless(): String =
        LiquidTemplate.compile("{% unless sold_out %}In stock{% else %}Sold out{% endunless %}")
            .render(mapOf("sold_out" to false))

    fun caseWhen(): String =
        LiquidTemplate.compile(
                "{% case size %}{% when 'S' %}Small{% when 'M', 'L' %}Medium or Large" +
                    "{% else %}Other{% endcase %}",
            )
            .render(mapOf("size" to "M"))

    fun logicalOperators(): String =
        LiquidTemplate.compile(
                "{% if user.active and tags contains 'kotlin' %}match{% else %}no match{% endif %}",
            )
            .render(
                mapOf(
                    "user" to mapOf("active" to true),
                    "tags" to listOf("kotlin", "liquid"),
                ),
            )

    fun truthiness(): String =
        LiquidTemplate.compile(
                "{% if zero %}zero{% endif %}|{% if empty_string %}empty{% endif %}|" +
                    "{% if nothing %}nothing{% else %}nil{% endif %}",
            )
            .render(mapOf("zero" to 0, "empty_string" to "", "nothing" to null))

    fun run(): String =
        listOf(ifElsifElse(), unless(), caseWhen(), logicalOperators(), truthiness())
            .joinToString("\n")
}
