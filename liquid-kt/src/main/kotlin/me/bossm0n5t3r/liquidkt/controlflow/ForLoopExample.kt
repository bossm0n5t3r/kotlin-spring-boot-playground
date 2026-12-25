package me.bossm0n5t3r.liquidkt.controlflow

import com.m0n5t3r.boss.liquid.LiquidTemplate

class ForLoopExample {
    fun rangeWithOptions(): String =
        LiquidTemplate.compile(
                "{% for i in (1..5) reversed offset: 1 limit: 2 %}{{ i }}{% endfor %}",
            )
            .render()

    fun forloopProperties(): String =
        LiquidTemplate.compile(
                "{% for name in names %}{{ forloop.index }}/{{ forloop.length }}:{{ name }}" +
                    "{% unless forloop.last %}, {% endunless %}{% endfor %}",
            )
            .render(mapOf("names" to listOf("a", "b", "c")))

    fun forElse(): String =
        LiquidTemplate.compile(
                "{% for item in items %}{{ item }}{% else %}No items{% endfor %}",
            )
            .render(mapOf("items" to emptyList<String>()))

    fun breakAndContinue(): String =
        LiquidTemplate.compile(
                "{% for i in (1..5) %}{% if i == 2 %}{% continue %}{% endif %}" +
                    "{% if i == 4 %}{% break %}{% endif %}{{ i }}{% endfor %}",
            )
            .render()

    fun cycle(): String =
        LiquidTemplate.compile("{% for i in (1..4) %}{% cycle 'odd', 'even' %} {% endfor %}")
            .render()

    fun run(): String =
        listOf(rangeWithOptions(), forloopProperties(), forElse(), breakAndContinue(), cycle())
            .joinToString("\n")
}
