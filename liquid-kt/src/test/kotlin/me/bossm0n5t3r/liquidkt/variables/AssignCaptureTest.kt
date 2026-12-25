package me.bossm0n5t3r.liquidkt.variables

import kotlin.test.Test
import kotlin.test.assertEquals

class AssignCaptureTest {
    private val example = AssignCaptureExample()

    @Test
    fun assign_returns_filtered_variable() {
        assertEquals("LIQUID", example.assign())
    }

    @Test
    fun capture_returns_interpolated_text() {
        assertEquals("Hello, Kotlin!", example.capture())
    }

    @Test
    fun increment_returns_zero_based_sequence() {
        assertEquals("012", example.increment())
    }

    @Test
    fun decrement_returns_negative_sequence() {
        assertEquals("-1-2", example.decrement())
    }
}
