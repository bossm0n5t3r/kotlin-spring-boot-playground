package me.bossm0n5t3r.liquidkt.filters

import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionFiltersTest {
    private val example = CollectionFiltersExample()

    @Test
    fun whereMapJoin_returns_available_product_titles() {
        assertEquals("Keyboard, Monitor", example.whereMapJoin())
    }

    @Test
    fun compactUniqSortJoin_returns_sorted_distinct_numbers() {
        assertEquals("1, 2, 3", example.compactUniqSortJoin())
    }

    @Test
    fun sumProperty_returns_total_price() {
        assertEquals("330", example.sumProperty())
    }

    @Test
    fun defaultValue_replaces_falsy_but_keeps_zero() {
        assertEquals("N/A|false|0", example.defaultValue())
    }
}
