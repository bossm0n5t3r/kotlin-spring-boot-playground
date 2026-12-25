package me.bossm0n5t3r.liquidkt.filters

import kotlin.test.Test
import kotlin.test.assertEquals

class StringFiltersTest {
    private val example = StringFiltersExample()

    @Test
    fun changeCaseAndWhitespace_returns_transformed_strings() {
        assertEquals("Hello world|LIQUID|liquid|a b", example.changeCaseAndWhitespace())
    }

    @Test
    fun appendAndPrepend_returns_combined_string() {
        assertEquals("my-template.liquid", example.appendAndPrepend())
    }

    @Test
    fun replaceAndRemove_returns_modified_strings() {
        assertEquals("a_b_c|ab-c|a-bc", example.replaceAndRemove())
    }

    @Test
    fun splitSliceAndJoin_returns_selected_segments() {
        assertEquals("b|c", example.splitSliceAndJoin())
    }

    @Test
    fun truncateAndTruncateWords_returns_truncated_strings() {
        assertEquals("Ground control to...|hello...", example.truncateAndTruncateWords())
    }
}
