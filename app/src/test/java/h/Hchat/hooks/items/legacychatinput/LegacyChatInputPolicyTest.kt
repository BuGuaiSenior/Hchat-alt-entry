package h.Hchat.hooks.items.legacychatinput

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyChatInputPolicyTest {
    @Test
    fun restoreSwitchDefaultsOff() {
        assertFalse(LegacyChatInputSettings.DEFAULT_ENABLE)
        assertFalse(
            LegacyChatInputPolicy.shouldForceLegacy(
                enabled = LegacyChatInputSettings.DEFAULT_ENABLE,
                versionCode = 3220,
                configClassName = LegacyChatInputPolicy.INPUT_BAR_CONFIG_CLASS_NAME
            )
        )
    }

    @Test
    fun onlyEnabledTargetVersionAndInputBarConfigAreOverridden() {
        assertTrue(
            LegacyChatInputPolicy.shouldForceLegacy(
                enabled = true,
                versionCode = 3220,
                configClassName = LegacyChatInputPolicy.INPUT_BAR_CONFIG_CLASS_NAME
            )
        )
        assertFalse(
            LegacyChatInputPolicy.shouldForceLegacy(
                enabled = false,
                versionCode = 3220,
                configClassName = LegacyChatInputPolicy.INPUT_BAR_CONFIG_CLASS_NAME
            )
        )
        assertFalse(
            LegacyChatInputPolicy.shouldForceLegacy(
                enabled = true,
                versionCode = 3200,
                configClassName = LegacyChatInputPolicy.INPUT_BAR_CONFIG_CLASS_NAME
            )
        )
        assertFalse(
            LegacyChatInputPolicy.shouldForceLegacy(
                enabled = true,
                versionCode = 3240,
                configClassName = "com.tencent.mm.repairer.config.chatting.RepairerConfigUseNewVoice2TxtComponent"
            )
        )
    }

    @Test
    fun supportsTheWeChat081ConfigLayout() {
        assertTrue(
            LegacyChatInputPolicy.shouldForceLegacy(
                enabled = true,
                versionCode = 3240,
                configClassName = LegacyChatInputPolicy.INPUT_BAR_CONFIG_CLASS_NAME
            )
        )
    }
}
