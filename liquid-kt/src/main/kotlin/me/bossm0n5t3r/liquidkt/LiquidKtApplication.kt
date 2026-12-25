package me.bossm0n5t3r.liquidkt

import me.bossm0n5t3r.liquidkt.basic.TemplateRenderingExample
import me.bossm0n5t3r.liquidkt.controlflow.ConditionalExample
import me.bossm0n5t3r.liquidkt.controlflow.ForLoopExample
import me.bossm0n5t3r.liquidkt.controlflow.TableRowExample
import me.bossm0n5t3r.liquidkt.datetime.DateFilterExample
import me.bossm0n5t3r.liquidkt.drops.LiquidDropExample
import me.bossm0n5t3r.liquidkt.errors.RenderErrorExample
import me.bossm0n5t3r.liquidkt.filters.CollectionFiltersExample
import me.bossm0n5t3r.liquidkt.filters.HtmlUrlBase64FilterExample
import me.bossm0n5t3r.liquidkt.filters.NumberFiltersExample
import me.bossm0n5t3r.liquidkt.filters.StringFiltersExample
import me.bossm0n5t3r.liquidkt.limits.ResourceLimitExample
import me.bossm0n5t3r.liquidkt.partials.PartialTemplateExample
import me.bossm0n5t3r.liquidkt.variables.AssignCaptureExample

fun main() {
    runExample("Template rendering") { TemplateRenderingExample().run() }
    runExample("Assign and capture") { AssignCaptureExample().run() }
    runExample("String filters") { StringFiltersExample().run() }
    runExample("Number filters") { NumberFiltersExample().run() }
    runExample("Collection filters") { CollectionFiltersExample().run() }
    runExample("HTML, URL and Base64 filters") { HtmlUrlBase64FilterExample().run() }
    runExample("Conditional tags") { ConditionalExample().run() }
    runExample("For loops") { ForLoopExample().run() }
    runExample("Table rows") { TableRowExample().run() }
    runExample("Partial templates") { PartialTemplateExample().run() }
    runExample("Date filter") { DateFilterExample().run() }
    runExample("LiquidDrop") { LiquidDropExample().run() }
    runExample("Render errors") { RenderErrorExample().run() }
    runExample("Resource limits") { ResourceLimitExample().run() }
}

private fun runExample(title: String, block: () -> String) {
    println("=== $title ===")
    println(block())
    println()
}
