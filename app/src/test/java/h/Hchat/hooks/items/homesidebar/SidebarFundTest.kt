package h.Hchat.hooks.items.homesidebar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SidebarFundTest {
    @Test
    fun normalizesFundCodes() {
        assertEquals("000001", SidebarFund.normalizeCode("000001"))
        assertEquals("161725", SidebarFund.normalizeCode(" 161725 "))
        assertEquals("000001", SidebarFund.normalizeCode("000001.OF"))
        assertEquals("000001", SidebarFund.normalizeCode("OF000001"))
        assertEquals("", SidebarFund.normalizeCode("贵州茅台"))
        assertEquals("", SidebarFund.normalizeCode("12345"))
    }

    @Test
    fun parsesIntradayEstimateQuote() {
        val body = """
            {"Datas":[{"FCODE":"000001","SHORTNAME":"华夏成长混合","PDATE":"2026-12-28",
            "NAV":"0.9580","ACCNAV":"3.5310","NAVCHGRT":"-0.42",
            "GSZ":"0.9650","GSZZL":"0.73","GZTIME":"2026-12-29 10:30",
            "NEWPRICE":null,"CHANGERATIO":null,"HQDATE":null}]}
        """.trimIndent()
        val quote = SidebarFund.parseQuote("000001", body)
        assertNotNull(quote)
        quote!!
        assertEquals("华夏成长混合", quote.name)
        assertEquals(0.965, quote.price, 0.0)
        assertEquals(0.73, quote.changePct, 0.0)
        assertEquals("估算净值", quote.priceLabel)
        assertTrue(quote.isRealtime)
        assertEquals("2026-12-29 10:30", quote.quoteTime)
    }

    @Test
    fun prefersExchangePriceForEtf() {
        val body = """
            {"Datas":[{"FCODE":"510300","SHORTNAME":"沪深300ETF华泰柏瑞","PDATE":"2026-12-28",
            "NAV":"3.9771","ACCNAV":"1.8017","NAVCHGRT":"-0.08",
            "GSZ":null,"GSZZL":null,"GZTIME":null,
            "NEWPRICE":"3.971","CHANGERATIO":"-0.18","HQDATE":"2026-12-28 16:11:35"}]}
        """.trimIndent()
        val quote = SidebarFund.parseQuote("510300", body)
        assertNotNull(quote)
        quote!!
        assertEquals(3.971, quote.price, 0.0)
        assertEquals(-0.18, quote.changePct, 0.0)
        assertEquals("场内价格", quote.priceLabel)
        assertTrue(quote.isRealtime)
    }

    @Test
    fun fallsBackToPublishedNavOutsideTradingHours() {
        val body = """
            {"Datas":[{"FCODE":"110022","SHORTNAME":"易方达消费行业股票A","PDATE":"2026-12-28",
            "NAV":"3.0930","ACCNAV":"3.0930","NAVCHGRT":"-0.80",
            "GSZ":null,"GSZZL":null,"GZTIME":null,
            "NEWPRICE":null,"CHANGERATIO":null,"HQDATE":null}]}
        """.trimIndent()
        val quote = SidebarFund.parseQuote("110022", body)
        assertNotNull(quote)
        quote!!
        assertEquals(3.093, quote.price, 0.0)
        assertEquals(-0.80, quote.changePct, 0.0)
        assertEquals("单位净值", quote.priceLabel)
        assertFalse(quote.isRealtime)
        assertEquals("2026-12-28", quote.quoteTime)
    }

    @Test
    fun parsesFundSearchPayload() {
        val body = """
            {"Datas":[
              {"CODE":"161725","NAME":"招商中证白酒指数(LOF)A","CATEGORYDESC":"基金"},
              {"CODE":"012414","NAME":"招商中证白酒指数(LOF)C","CATEGORYDESC":"基金"},
              {"CODE":"600519","NAME":"贵州茅台","CATEGORYDESC":"股票"}
            ]}
        """.trimIndent()
        val items = SidebarFund.parseSearchPayload(body)
        assertEquals(listOf("161725", "012414"), items.map { it.code })
        assertEquals("招商中证白酒指数(LOF)A", items.first().name)
    }
}
