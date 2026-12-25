package me.bossm0n5t3r.liquidkt.filters

import com.m0n5t3r.boss.liquid.LiquidTemplate

class CollectionFiltersExample {
    private val products =
        listOf(
            mapOf("title" to "Keyboard", "price" to 100, "available" to true),
            mapOf("title" to "Mouse", "price" to 30, "available" to false),
            mapOf("title" to "Monitor", "price" to 200, "available" to true),
        )

    fun whereMapJoin(): String =
        LiquidTemplate.compile("{{ products | where: 'available' | map: 'title' | join: ', ' }}")
            .render(mapOf("products" to products))

    fun compactUniqSortJoin(): String =
        LiquidTemplate.compile("{{ numbers | compact | uniq | sort | join: ', ' }}")
            .render(mapOf("numbers" to listOf(3, 1, null, 2, 3, 1)))

    fun sumProperty(): String =
        LiquidTemplate.compile("{{ products | sum: 'price' }}")
            .render(mapOf("products" to products))

    fun defaultValue(): String =
        LiquidTemplate.compile(
                "{{ missing | default: 'N/A' }}|" +
                    "{{ false | default: 'N/A', allow_false: true }}|" +
                    "{{ 0 | default: 'N/A' }}",
            )
            .render()

    fun run(): String =
        listOf(whereMapJoin(), compactUniqSortJoin(), sumProperty(), defaultValue())
            .joinToString("\n")
}
