package me.bossm0n5t3r.liquidkt.basic

import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateRenderingTest {
    private val example = TemplateRenderingExample()

    @Test
    fun renderGreeting_returns_capitalized_greeting() {
        assertEquals("Hello, World!", example.renderGreeting())
    }

    @Test
    fun reuseCompiledTemplate_returns_independent_results() {
        assertEquals("Keyboard: 100 / Mouse: 30", example.reuseCompiledTemplate())
    }

    @Test
    fun renderExpressionTypes_renders_primitives_and_empty_missing() {
        assertEquals("liquid|42|true|", example.renderExpressionTypes())
    }

    @Test
    fun trimWhitespace_removes_adjacent_whitespace() {
        assertEquals("123", example.trimWhitespace())
    }
}
