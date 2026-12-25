package me.bossm0n5t3r.liquidkt.partials

import com.m0n5t3r.boss.liquid.LiquidFileSystem
import com.m0n5t3r.boss.liquid.LiquidTemplate

class PartialTemplateExample {
    fun renderWithItem(): String {
        val files =
            LiquidFileSystem.of(
                mapOf(
                    "card" to "<article><h2>{{ item.title }}</h2><p>{{ item.price }}</p></article>",
                ),
            )
        val template = LiquidTemplate.compile("{% render 'card' with product as item %}")
        return template.render(
            mapOf("product" to mapOf("title" to "Keyboard", "price" to 100)),
            fileSystem = files,
        )
    }

    fun includeSharesScope(): String {
        val files = LiquidFileSystem.of(mapOf("note" to "[{{ x }}]{% assign y = 'in' %}"))
        val template = LiquidTemplate.compile("{% assign x = 'out' %}{% include 'note' %}{{ y }}")
        return template.render(fileSystem = files)
    }

    fun renderIsolatesScope(): String {
        val files = LiquidFileSystem.of(mapOf("note" to "[{{ x }}]{% assign y = 'in' %}"))
        val template = LiquidTemplate.compile("{% assign x = 'out' %}{% render 'note' %}{{ y }}")
        return template.render(fileSystem = files)
    }

    fun renderForEach(): String {
        val files = LiquidFileSystem.of(mapOf("row" to "{{ forloop.index }}:{{ item }} "))
        val template = LiquidTemplate.compile("{% render 'row' for items as item %}")
        return template.render(mapOf("items" to listOf("a", "b", "c")), fileSystem = files)
    }

    fun customFileSystem(): String {
        val files = LiquidFileSystem { name -> if (name == "badge") "[{{ label }}]" else null }
        val template = LiquidTemplate.compile("{% render 'badge', label: 'NEW' %}")
        return template.render(fileSystem = files)
    }

    fun run(): String =
        listOf(
                renderWithItem(),
                includeSharesScope(),
                renderIsolatesScope(),
                renderForEach(),
                customFileSystem(),
            )
            .joinToString("\n")
}
