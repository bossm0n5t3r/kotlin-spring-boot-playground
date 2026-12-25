package me.bossm0n5t3r.liquidkt.variables

import com.m0n5t3r.boss.liquid.LiquidTemplate

class AssignCaptureExample {
    fun assign(): String =
        LiquidTemplate.compile("{% assign name = 'liquid' %}{{ name | upcase }}").render()

    fun capture(): String =
        LiquidTemplate.compile(
                "{% capture greeting %}Hello, {{ name }}!{% endcapture %}{{ greeting }}",
            )
            .render(mapOf("name" to "Kotlin"))

    fun increment(): String =
        LiquidTemplate.compile(
                "{% increment counter %}{% increment counter %}{% increment counter %}",
            )
            .render()

    fun decrement(): String =
        LiquidTemplate.compile("{% decrement counter %}{% decrement counter %}").render()

    fun run(): String = listOf(assign(), capture(), increment(), decrement()).joinToString("\n")
}
