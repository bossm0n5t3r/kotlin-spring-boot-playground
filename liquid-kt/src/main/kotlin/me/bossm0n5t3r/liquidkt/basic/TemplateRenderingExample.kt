package me.bossm0n5t3r.liquidkt.basic

import com.m0n5t3r.boss.liquid.LiquidTemplate

class TemplateRenderingExample {
    fun renderGreeting(): String =
        LiquidTemplate.compile("Hello, {{ name | capitalize }}!").render(mapOf("name" to "world"))

    fun reuseCompiledTemplate(): String {
        val template = LiquidTemplate.compile("{{ product }}: {{ price }}")
        return listOf(
                template.render(mapOf("product" to "Keyboard", "price" to 100)),
                template.render(mapOf("product" to "Mouse", "price" to 30)),
            )
            .joinToString(" / ")
    }

    fun renderExpressionTypes(): String =
        LiquidTemplate.compile("{{ text }}|{{ number }}|{{ flag }}|{{ missing }}")
            .render(mapOf("text" to "liquid", "number" to 42, "flag" to true))

    fun trimWhitespace(): String =
        LiquidTemplate.compile("{%- for i in (1..3) -%} {{ i }} {%- endfor -%}").render()

    fun run(): String =
        listOf(
                renderGreeting(),
                reuseCompiledTemplate(),
                renderExpressionTypes(),
                trimWhitespace(),
            )
            .joinToString("\n")
}
