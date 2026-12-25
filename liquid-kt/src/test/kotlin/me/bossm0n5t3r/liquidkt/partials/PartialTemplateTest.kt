package me.bossm0n5t3r.liquidkt.partials

import kotlin.test.Test
import kotlin.test.assertEquals

class PartialTemplateTest {
    private val example = PartialTemplateExample()

    @Test
    fun renderWithItem_binds_arguments_to_partial() {
        assertEquals(
            "<article><h2>Keyboard</h2><p>100</p></article>",
            example.renderWithItem(),
        )
    }

    @Test
    fun includeSharesScope_shares_variables_both_ways() {
        assertEquals("[out]in", example.includeSharesScope())
    }

    @Test
    fun renderIsolatesScope_does_not_share_variables() {
        assertEquals("[]", example.renderIsolatesScope())
    }

    @Test
    fun renderForEach_provides_forloop_to_partial() {
        assertEquals("1:a 2:b 3:c ", example.renderForEach())
    }

    @Test
    fun customFileSystem_resolves_partial_from_lambda() {
        assertEquals("[NEW]", example.customFileSystem())
    }
}
