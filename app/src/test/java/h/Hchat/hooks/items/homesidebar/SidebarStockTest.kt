package h.Hchat.hooks.items.homesidebar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarStockTest {
    @Test
    fun normalizesCommonStockInputs() {
        assertEquals("sh600519", SidebarStock.normalizeSymbol("600519"))
        assertEquals("sh600519", SidebarStock.normalizeSymbol("SH600519"))
        assertEquals("sh600519", SidebarStock.normalizeSymbol("600519.SH"))
        assertEquals("sz000001", SidebarStock.normalizeSymbol("000001"))
        assertEquals("sh000001", SidebarStock.normalizeSymbol("000001.SH"))
        assertEquals("hk00700", SidebarStock.normalizeSymbol("00700.HK"))
        assertEquals("hk00700", SidebarStock.normalizeSymbol("700"))
        assertEquals("usAAPL", SidebarStock.normalizeSymbol("aapl"))
        assertEquals("usAAPL", SidebarStock.normalizeSymbol("usAAPL"))
        assertEquals("", SidebarStock.normalizeSymbol("腾讯控股"))
    }

    @Test
    fun parsesTencentQuotePayload() {
        val fields = MutableList(40) { "0" }
        fields[1] = "贵州茅台"
        fields[2] = "600519"
        fields[3] = "1500.00"
        fields[4] = "1490.00"
        fields[5] = "1495.00"
        fields[30] = "20261228150000"
        fields[33] = "1510.00"
        fields[34] = "1488.00"
        val quote = SidebarStock.parseQuote(
            "sh600519",
            "v_sh600519=\"" + fields.joinToString("~") + "\";"
        )
        assertNotNull(quote)
        quote!!
        assertEquals("贵州茅台", quote.name)
        assertEquals(1500.0, quote.price, 0.0)
        assertEquals(10.0, quote.change, 0.0)
        assertTrue(quote.changePct > 0.0)
        assertEquals("2026-12-28 15:00:00", quote.time)
        assertEquals("CNY", quote.currency)
    }

    @Test
    fun parsesSmartboxSearchPayload() {
        val items = SidebarStock.parseSearchPayload(
            "v_hint=\"sh~600519~贵州茅台~gzmt~GP-A^hk~00700~腾讯控股~tx~GP-HK^us~AAPL~苹果~apple~GP-US\""
        )
        assertEquals(listOf("sh600519", "hk00700", "usAAPL"), items.map { it.symbol })
        assertEquals("贵州茅台", items.first().name)
    }
}
