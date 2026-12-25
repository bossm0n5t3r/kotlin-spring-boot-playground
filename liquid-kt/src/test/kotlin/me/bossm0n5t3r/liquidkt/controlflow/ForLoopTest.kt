package me.bossm0n5t3r.liquidkt.controlflow

import kotlin.test.Test
import kotlin.test.assertEquals

class ForLoopTest {
    private val example = ForLoopExample()

    @Test
    fun rangeWithOptions_returns_reversed_slice() {
        assertEquals("32", example.rangeWithOptions())
    }

    @Test
    fun forloopProperties_returns_indices_length_and_names() {
        assertEquals("1/3:a, 2/3:b, 3/3:c", example.forloopProperties())
    }

    @Test
    fun forElse_returns_else_body_if_collection_is_empty() {
        assertEquals("No items", example.forElse())
    }

    @Test
    fun breakAndContinue_skips_and_stops_iterations() {
        assertEquals("13", example.breakAndContinue())
    }

    @Test
    fun cycle_alternates_values_on_each_iteration() {
        assertEquals("odd even odd even ", example.cycle())
    }
}
