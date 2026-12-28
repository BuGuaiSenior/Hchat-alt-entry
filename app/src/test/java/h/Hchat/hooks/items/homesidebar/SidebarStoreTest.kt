package h.Hchat.hooks.items.homesidebar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SidebarStoreTest {
    @Before
    fun clearLayout() {
        val context = RuntimeEnvironment.getApplication()
        SidebarPrefs.init(context)
        SidebarPrefs.preferences(context).edit().clear().apply()
    }

    @Test
    fun defaultLayoutContainsExpectedCards() {
        val cards = SidebarStore.load()
        assertEquals(7, cards.size)
        assertEquals(SidebarStore.TYPE_TEXT, cards.first().type)
        assertTrue(cards.any { it.type == SidebarStore.TYPE_DATETIME })
        assertTrue(cards.any { it.type == SidebarStore.TYPE_WEATHER })
        assertTrue(cards.any { it.type == SidebarStore.TYPE_ACTIONS })
    }

    @Test
    fun saveAndLoadRoundTripsCardSettings() {
        val cards = SidebarStore.defaultLayout()
        val weather = cards.first { it.type == SidebarStore.TYPE_WEATHER }
        weather.city = "上海"
        weather.cityNum = "101020100"
        weather.cityAuto = false

        SidebarStore.save(cards)
        val loaded = SidebarStore.load()
        val restored = loaded.first { it.type == SidebarStore.TYPE_WEATHER }
        assertEquals("上海", restored.city)
        assertEquals("101020100", restored.cityNum)
        assertEquals(false, restored.cityAuto)
    }

    @Test
    fun stockCardIsAvailableAndRoundTripsSelection() {
        assertTrue(SidebarStore.ADD_ORDER.any { it.first == SidebarStore.TYPE_STOCK })
        val cards = SidebarStore.defaultLayout()
        val stock = SidebarStore.newCard(SidebarStore.TYPE_STOCK)
        stock.stockSymbol = "hk00700"
        stock.stockName = "腾讯控股"
        cards.add(stock)
        SidebarStore.save(cards)

        val restored = SidebarStore.load().last { it.type == SidebarStore.TYPE_STOCK }
        assertEquals("hk00700", restored.stockSymbol)
        assertEquals("腾讯控股", restored.stockName)
    }

    @Test
    fun fundCardIsAvailableAndRoundTripsSelection() {
        assertTrue(SidebarStore.ADD_ORDER.any { it.first == SidebarStore.TYPE_FUND })
        val cards = SidebarStore.defaultLayout()
        val fund = SidebarStore.newCard(SidebarStore.TYPE_FUND)
        fund.fundCode = "161725"
        fund.fundName = "招商中证白酒指数(LOF)A"
        cards.add(fund)
        SidebarStore.save(cards)

        val restored = SidebarStore.load().last { it.type == SidebarStore.TYPE_FUND }
        assertEquals("161725", restored.fundCode)
        assertEquals("招商中证白酒指数(LOF)A", restored.fundName)
    }
}
