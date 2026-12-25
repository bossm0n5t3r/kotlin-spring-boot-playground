package me.bossm0n5t3r.liquidkt.errors

import com.m0n5t3r.boss.liquid.LiquidException
import com.m0n5t3r.boss.liquid.LiquidParseException
import com.m0n5t3r.boss.liquid.LiquidRenderException
import com.m0n5t3r.boss.liquid.LiquidTemplate

class RenderErrorExample {
    fun parseError(): String =
        try {
            LiquidTemplate.compile("first\n{{ . }}")
            "no error"
        } catch (error: LiquidParseException) {
            "${error.message} (line ${error.line})"
        }

    fun renderError(): String =
        try {
            LiquidTemplate.compile("first\n{{ 1 | divided_by: 0 }}\nthird").render()
            "no error"
        } catch (error: LiquidRenderException) {
            "${error.message} (line ${error.line})"
        }

    fun collectInlineErrors(): String {
        val template = LiquidTemplate.compile("A{{ 1 | divided_by: 0 }}B")
        val errors = mutableListOf<LiquidException>()
        val output = template.render(errors = errors)
        return "$output|${errors.joinToString(",") { it.message ?: "" }}"
    }

    fun run(): String =
        listOf(parseError(), renderError(), collectInlineErrors()).joinToString("\n")
}
