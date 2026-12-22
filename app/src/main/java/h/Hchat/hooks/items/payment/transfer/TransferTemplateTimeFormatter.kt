package h.Hchat.hooks.items.payment.transfer

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TransferTemplateTimeFormatter {
    const val DEFAULT_PATTERN = "yyyy-MM-dd HH:mm:ss"

    fun normalizePattern(value: String?): String = value.orEmpty().trim().ifBlank { DEFAULT_PATTERN }

    fun isValidPattern(value: String?): Boolean = runCatching {
        SimpleDateFormat(normalizePattern(value), Locale.CHINA)
    }.isSuccess

    fun format(pattern: String?, timestamp: Long): String {
        val date = Date(timestamp)
        return runCatching { SimpleDateFormat(normalizePattern(pattern), Locale.CHINA).format(date) }
            .getOrElse { SimpleDateFormat(DEFAULT_PATTERN, Locale.CHINA).format(date) }
    }
}
