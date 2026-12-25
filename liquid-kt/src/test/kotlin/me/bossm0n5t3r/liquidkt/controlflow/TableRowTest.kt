package me.bossm0n5t3r.liquidkt.controlflow

import kotlin.test.Test
import kotlin.test.assertEquals

class TableRowTest {
    private val example = TableRowExample()

    @Test
    fun tableRow_returns_html_table_rows_with_cols() {
        assertEquals(
            "<tr class=\"row1\">\n" +
                "<td class=\"col1\">Keyboard</td><td class=\"col2\">Mouse</td></tr>\n" +
                "<tr class=\"row2\"><td class=\"col1\">Monitor</td></tr>\n",
            example.tableRow(),
        )
    }

    @Test
    fun loopMetadata_returns_row_and_column_positions() {
        assertEquals(
            "<tr class=\"row1\">\n" +
                "<td class=\"col1\">1.1</td><td class=\"col2\">1.2</td></tr>\n" +
                "<tr class=\"row2\"><td class=\"col1\">2.1</td><td class=\"col2\">2.2</td></tr>\n",
            example.loopMetadata(),
        )
    }
}
