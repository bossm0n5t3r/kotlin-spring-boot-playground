package me.bossm0n5t3r.liquidkt.limits

import com.m0n5t3r.boss.liquid.LiquidException
import com.m0n5t3r.boss.liquid.LiquidResourceLimitException
import com.m0n5t3r.boss.liquid.LiquidResourceLimits
import com.m0n5t3r.boss.liquid.LiquidResourceUsage
import com.m0n5t3r.boss.liquid.LiquidTemplate

class ResourceLimitExample {
    fun renderLengthLimit(): String =
        try {
            LiquidTemplate.compile("{{ text }}")
                .render(
                    mapOf("text" to "x".repeat(100)),
                    resourceLimits = LiquidResourceLimits(renderLengthLimit = 80),
                )
            "no error"
        } catch (error: LiquidResourceLimitException) {
            "${error.message} (line ${error.line})"
        }

    fun renderScoreLimit(): String =
        try {
            LiquidTemplate.compile("{% for i in (1..10) %}{{ i }}{% endfor %}")
                .render(resourceLimits = LiquidResourceLimits(renderScoreLimit = 5))
            "no error"
        } catch (error: LiquidResourceLimitException) {
            "${error.message} (line ${error.line})"
        }

    fun inlineLimitError(): String {
        val template = LiquidTemplate.compile("before {{ text }} after")
        val errors = mutableListOf<LiquidException>()
        val output =
            template.render(
                mapOf("text" to "x".repeat(100)),
                resourceLimits = LiquidResourceLimits(renderLengthLimit = 80),
                errors = errors,
            )
        return "$output|${errors.single()::class.simpleName}"
    }

    fun cumulativeLimit(): String {
        val usage = LiquidResourceUsage()
        val limits = LiquidResourceLimits(cumulativeRenderScoreLimit = 3)
        val template = LiquidTemplate.compile("{{ 1 }}{{ 2 }}")
        val first = template.render(resourceLimits = limits, resourceUsage = usage)
        return try {
            template.render(resourceLimits = limits, resourceUsage = usage)
            "$first|second render allowed"
        } catch (error: LiquidResourceLimitException) {
            "$first|${error.message} (line ${error.line})"
        }
    }

    fun run(): String =
        listOf(renderLengthLimit(), renderScoreLimit(), inlineLimitError(), cumulativeLimit())
            .joinToString("\n")
}
