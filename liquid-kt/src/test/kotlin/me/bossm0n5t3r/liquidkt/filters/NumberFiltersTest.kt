package me.bossm0n5t3r.liquidkt.filters

import kotlin.test.Test
import kotlin.test.assertEquals

class NumberFiltersTest {
    private val example = NumberFiltersExample()

    @Test
    fun arithmetic_returns_integer_and_decimal_results() {
        assertEquals("10|4|21|3|3.5", example.arithmetic())
    }

    @Test
    fun rounding_returns_rounded_integers_and_decimal() {
        assertEquals("3.14|3|2|1", example.rounding())
    }

    @Test
    fun clamping_returns_bounded_values() {
        assertEquals("5|5", example.clamping())
    }
}
