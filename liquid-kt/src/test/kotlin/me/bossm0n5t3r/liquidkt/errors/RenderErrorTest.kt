package me.bossm0n5t3r.liquidkt.errors

import kotlin.test.Test
import kotlin.test.assertEquals

class RenderErrorTest {
    private val example = RenderErrorExample()

    @Test
    fun parseError_returns_message_and_line() {
        assertEquals("[:dot, \".\"] is not a valid expression (line 2)", example.parseError())
    }

    @Test
    fun renderError_returns_message_and_line() {
        assertEquals("divided by 0 (line 2)", example.renderError())
    }

    @Test
    fun collectInlineErrors_returns_inline_message_and_collects_error() {
        assertEquals(
            "ALiquid error (line 1): divided by 0B|divided by 0",
            example.collectInlineErrors(),
        )
    }
}
