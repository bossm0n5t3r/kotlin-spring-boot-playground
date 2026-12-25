package me.bossm0n5t3r.liquidkt.filters

import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlUrlBase64FilterTest {
    private val example = HtmlUrlBase64FilterExample()

    @Test
    fun escapeHtml_escapes_markup_and_keeps_entities() {
        assertEquals(
            "&lt;a href=&quot;x&quot;&gt;Tom &amp; Jerry&lt;/a&gt;|&amp; &lt;b&gt;",
            example.escapeHtml(),
        )
    }

    @Test
    fun stripHtmlAndConvertNewlines_returns_plain_text_and_breaks() {
        assertEquals("Hi there|a<br />\nb", example.stripHtmlAndConvertNewlines())
    }

    @Test
    fun urlEncodeAndDecode_round_trips_query_text() {
        assertEquals("a+b%26c%3Dd|a b&c=d", example.urlEncodeAndDecode())
    }

    @Test
    fun base64_encodes_and_decodes_standard_and_url_safe_values() {
        assertEquals("bGlxdWlk|liquid|Pz8-|??>", example.base64())
    }
}
