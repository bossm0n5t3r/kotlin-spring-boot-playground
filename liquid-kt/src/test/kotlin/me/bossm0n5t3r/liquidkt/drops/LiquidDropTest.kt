package me.bossm0n5t3r.liquidkt.drops

import kotlin.test.Test
import kotlin.test.assertEquals

class LiquidDropTest {
    private val example = LiquidDropExample()

    @Test
    fun accessProperties_reads_drop_properties() {
        assertEquals("Keyboard: 100", example.accessProperties())
    }

    @Test
    fun computedAndIteratedProperties_exposes_computed_and_collection_values() {
        assertEquals("#mechanical #wireless |90", example.computedAndIteratedProperties())
    }

    @Test
    fun valueConversion_uses_toLiquidValue_for_output_and_filters() {
        assertEquals("100 USD|100|100 USD", example.valueConversion())
    }
}
