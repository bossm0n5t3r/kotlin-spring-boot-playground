package me.bossm0n5t3r.liquidkt.drops

import com.m0n5t3r.boss.liquid.LiquidDrop
import com.m0n5t3r.boss.liquid.LiquidTemplate

class ProductDrop(
    private val title: String,
    private val price: Int,
    private val tags: List<String>,
) : LiquidDrop {
    override fun get(key: Any?): Any? =
        when (key) {
            "title" -> title
            "price" -> price
            "tags" -> tags
            "discounted_price" -> price * 9 / 10
            else -> null
        }
}

class PriceDrop(private val amount: Int) : LiquidDrop {
    override fun get(key: Any?): Any? = if (key == "amount") amount else null

    override fun toLiquidValue(): Any? = "$amount USD"
}

class LiquidDropExample {
    fun accessProperties(): String =
        LiquidTemplate.compile("{{ product.title }}: {{ product.price }}")
            .render(
                mapOf("product" to ProductDrop("Keyboard", 100, listOf("mechanical", "wireless"))),
            )

    fun computedAndIteratedProperties(): String =
        LiquidTemplate.compile(
                "{% for tag in product.tags %}#{{ tag }} {% endfor %}|{{ product.discounted_price }}",
            )
            .render(
                mapOf("product" to ProductDrop("Keyboard", 100, listOf("mechanical", "wireless"))),
            )

    fun valueConversion(): String =
        LiquidTemplate.compile("{{ price }}|{{ price.amount }}|{{ price | upcase }}")
            .render(mapOf("price" to PriceDrop(100)))

    fun run(): String =
        listOf(accessProperties(), computedAndIteratedProperties(), valueConversion())
            .joinToString("\n")
}
