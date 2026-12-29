package h.Hchat.hooks.items.inputhint

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InputHintStats(
    val totalMessages: Long = 0L,
    val textMessages: Long = 0L,
    val textCharacters: Long = 0L,
    val emojiMessages: Long = 0L,
    val transferMessages: Long = 0L,
    val redPacketMessages: Long = 0L,
    val fileMessages: Long = 0L
)

internal object InputHintSettings {
    fun dayKey(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestamp))
}
