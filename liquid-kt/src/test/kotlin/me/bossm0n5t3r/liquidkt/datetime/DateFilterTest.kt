package me.bossm0n5t3r.liquidkt.datetime

import kotlin.test.Test
import kotlin.test.assertEquals

class DateFilterTest {
    private val example = DateFilterExample()

    @Test
    fun nowFromClock_formats_fixed_clock_in_clock_zone() {
        assertEquals("2026-12-23 09:00", example.nowFromClock())
    }

    @Test
    fun formatDateString_keeps_input_offset() {
        assertEquals("2020-06-15 14:30", example.formatDateString())
    }

    @Test
    fun formatUnixTimestamp_formats_epoch_in_clock_zone() {
        assertEquals("1970-01-01 09:00", example.formatUnixTimestamp())
    }

    @Test
    fun formatJvmDateTime_formats_zoned_date_time_value() {
        assertEquals("2026-12-23 09:30", example.formatJvmDateTime())
    }
}
