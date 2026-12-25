package me.bossm0n5t3r.liquidkt.controlflow

import kotlin.test.Test
import kotlin.test.assertEquals

class ConditionalTest {
    private val example = ConditionalExample()

    @Test
    fun ifElsifElse_returns_matching_branch() {
        assertEquals("B", example.ifElsifElse())
    }

    @Test
    fun unless_returns_body_when_condition_is_false() {
        assertEquals("In stock", example.unless())
    }

    @Test
    fun caseWhen_returns_matching_when_branch() {
        assertEquals("Medium or Large", example.caseWhen())
    }

    @Test
    fun logicalOperators_returns_match_for_and_and_contains() {
        assertEquals("match", example.logicalOperators())
    }

    @Test
    fun truthiness_treats_zero_and_empty_string_as_truthy() {
        assertEquals("zero|empty|nil", example.truthiness())
    }
}
