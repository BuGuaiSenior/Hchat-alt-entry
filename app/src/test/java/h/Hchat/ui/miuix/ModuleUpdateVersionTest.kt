package h.Hchat.ui.miuix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleUpdateVersionTest {
    @Test
    fun comparesNumericVersionComponents() {
        assertTrue(compareVersionNames("1.0.10", "1.0.9")!! > 0)
        assertTrue(compareVersionNames("2.0.0", "1.99.99")!! > 0)
        assertEquals(0, compareVersionNames("1.2.3", "1.2.3"))
        assertTrue(compareVersionNames("1.2.2", "1.2.3")!! < 0)
    }

    @Test
    fun malformedVersionNamesFallBackToVersionCode() {
        assertNull(compareVersionNames("nightly", "1.2.3"))
        val update = ModuleUpdateInfo("nightly", 42, "", "https://example.com/app.apk")
        assertTrue(update.isNewerThan("1.2.3", 41))
        assertFalse(update.isNewerThan("1.2.3", 42))
    }

    @Test
    fun higherVersionCodeBreaksEqualVersionNameTies() {
        val update = ModuleUpdateInfo("1.2.3", 42, "", "https://example.com/app.apk")
        assertTrue(update.isNewerThan("1.2.3", 41))
        assertFalse(update.isNewerThan("1.2.3", 42))
    }
}
