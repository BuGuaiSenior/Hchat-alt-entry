package h.Hchat.hooks.items.reply

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

data class ReplyStep(
    val id: String,
    val mode: Int,
    val content: String,
    val delayMs: Long,
    val random: Boolean
) {
    fun nextDelayMillis(): Long {
        val fixed = delayMs.coerceAtLeast(0L)
        return if (random) fixed + Random.nextLong(0L, 2001L) else fixed
    }
}

object ReplyStepConfig {
    const val REPLY_OFF = 0
    const val REPLY_TEXT = 1
    const val REPLY_AT_SENDER = 2
    const val REPLY_IMAGE = 3
    const val REPLY_VOICE = 4
    const val REPLY_VIDEO = 5
    const val REPLY_EMOJI = 6
    const val REPLY_FILE = 7
    const val REPLY_XML = 8
    const val REPLY_FAVORITE = 9

    fun parseReplySteps(value: String?): List<ReplyStep> {
        if (value.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(value)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        ReplyStep(
                            id = item.optString("id").ifBlank { System.currentTimeMillis().toString() },
                            mode = item.optInt("mode", REPLY_OFF),
                            content = item.optString("content"),
                            delayMs = item.optLong("delayMs", 0L).coerceAtLeast(0L),
                            random = item.optBoolean("random", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeReplySteps(steps: List<ReplyStep>): String {
        val array = JSONArray()
        steps.forEach { step ->
            if (step.mode == REPLY_OFF) return@forEach
            array.put(
                JSONObject()
                    .put("id", step.id.ifBlank { System.currentTimeMillis().toString() })
                    .put("mode", step.mode)
                    .put("content", step.content)
                    .put("delayMs", step.delayMs.coerceAtLeast(0L))
                    .put("random", step.random)
            )
        }
        return array.toString()
    }

    fun legacyReplySteps(mode: Int, content: String, delayMs: Long, random: Boolean): List<ReplyStep> {
        if (mode == REPLY_OFF || content.isBlank()) return emptyList()
        return listOf(
            ReplyStep(System.currentTimeMillis().toString(), mode, content, delayMs.coerceAtLeast(0L), random)
        )
    }

    fun splitTokens(value: String?): List<String> = value.orEmpty()
        .split("|", ",", "，", "\n", "\r")
        .map(String::trim)
        .filter(String::isNotEmpty)

    fun bindingKey(targetId: String): String = targetId.trim()
}
