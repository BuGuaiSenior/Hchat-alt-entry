package h.Hchat.updates

import android.content.Context
import h.Hchat.preferences.HchatStorage
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ModuleUpdateSettings {
    const val DEFAULT_SERVICE_URL = "https://hchat.103.97.179.142.sslip.io"
    private const val PREFS_NAME = "hchat_module_updates"
    private const val LEGACY_PREFS_NAME = "Hchat_script_plugin_market"
    private const val KEY_SERVICE_URL = "service_url"

    fun serviceUrl(context: Context): String {
        val preferences = HchatStorage.preferences(context.applicationContext ?: context, PREFS_NAME)
        val legacy = HchatStorage.preferences(context.applicationContext ?: context, LEGACY_PREFS_NAME)
        return (preferences.getString(KEY_SERVICE_URL, null) ?: legacy.getString(KEY_SERVICE_URL, null))
            ?.trim()
            ?.trimEnd('/')
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_SERVICE_URL
    }
}

object ModuleUpdateClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .build()

    fun moduleUpdate(context: Context): JSONObject = request(context, "v1/module/update")

    fun moduleVersionHistory(context: Context): List<JSONObject> {
        val root = request(context, "v1/module/versions")
        val items = root.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) items.optJSONObject(index)?.let(::add)
        }
    }

    private fun request(context: Context, path: String): JSONObject {
        val url = requireNotNull(ModuleUpdateSettings.serviceUrl(context).toHttpUrlOrNull())
            .newBuilder()
            .addPathSegments(path)
            .build()
        val request = Request.Builder().url(url).header("Accept", "application/json").get().build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val root = runCatching { JSONObject(raw.ifBlank { "{}" }) }
                .getOrElse { throw IllegalStateException("版本服务器返回无效 JSON（HTTP ${response.code}）", it) }
            if (!response.isSuccessful || (root.has("ok") && !root.optBoolean("ok", false))) {
                val message = root.optString("message").ifBlank { root.optString("error") }
                throw IllegalStateException(message.ifBlank { "版本服务器请求失败（HTTP ${response.code}）" })
            }
            return root.optJSONObject("data") ?: JSONObject()
        }
    }
}
