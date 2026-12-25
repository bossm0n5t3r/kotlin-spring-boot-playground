package me.bossm0n5t3r.liquidkt.controlflow

import com.m0n5t3r.boss.liquid.LiquidTemplate

class TableRowExample {
    fun tableRow(): String =
        LiquidTemplate.compile(
                "{% tablerow product in products cols: 2 %}{{ product }}{% endtablerow %}",
            )
            .render(mapOf("products" to listOf("Keyboard", "Mouse", "Monitor")))

    fun loopMetadata(): String =
        LiquidTemplate.compile(
                "{% tablerow i in (1..4) cols: 2 %}{{ tablerowloop.row }}.{{ tablerowloop.col }}" +
                    "{% endtablerow %}",
            )
            .render()

    fun run(): String = listOf(tableRow(), loopMetadata()).joinToString("\n")
}
