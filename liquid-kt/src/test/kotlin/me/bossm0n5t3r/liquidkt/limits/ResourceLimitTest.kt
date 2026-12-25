package me.bossm0n5t3r.liquidkt.limits

import kotlin.test.Test
import kotlin.test.assertEquals

class ResourceLimitTest {
    private val example = ResourceLimitExample()

    @Test
    fun renderLengthLimit_throws_if_output_exceeds_bytes() {
        assertEquals("Memory limits exceeded (line 1)", example.renderLengthLimit())
    }

    @Test
    fun renderScoreLimit_throws_if_work_exceeds_score() {
        assertEquals("Memory limits exceeded (line 1)", example.renderScoreLimit())
    }

    @Test
    fun inlineLimitError_returns_limit_message_and_collects_error() {
        assertEquals(
            "Liquid error: Memory limits exceeded|LiquidResourceLimitException",
            example.inlineLimitError(),
        )
    }

    @Test
    fun cumulativeLimit_throws_if_shared_usage_exceeds_limit() {
        assertEquals("12|Memory limits exceeded (line 1)", example.cumulativeLimit())
    }
}
