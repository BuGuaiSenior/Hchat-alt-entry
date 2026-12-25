package h.Hchat.updates

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ModuleUpdateSettings {
    const val GITHUB_REPO = "BuGuaiSenior/Hchat-alt-entry"
    const val API_BASE = "https://api.github.com/repos/$GITHUB_REPO"
    const val ALT_ENTRY_APK_NAME = "Hchat-alt-entry-release-signed.apk"
}

object ModuleUpdateClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .build()

    fun moduleUpdate(): JSONObject {
        return toUpdateJson(requestObject("releases/latest"), requireApk = true)
    }

    fun moduleVersionHistory(): List<JSONObject> {
        val releases = requestArray("releases?per_page=30")
        return buildList {
            for (index in 0 until releases.length()) {
                val release = releases.optJSONObject(index) ?: continue
                if (release.optBoolean("draft", false)) continue
                val item = runCatching { toUpdateJson(release, requireApk = true) }.getOrNull() ?: continue
                add(item)
            }
        }
    }

    private fun toUpdateJson(release: JSONObject, requireApk: Boolean): JSONObject {
        val tag = release.optString("tag_name").trim()
        val versionName = tag.removePrefix("v").removePrefix("V").ifBlank {
            release.optString("name").trim().removePrefix("v").removePrefix("V")
        }
        if (versionName.isBlank()) {
            throw IllegalStateException("GitHub Release 缺少版本号")
        }
        val asset = pickApkAsset(release.optJSONArray("assets"))
        val apkUrl = asset?.optString("browser_download_url")
            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
            .orEmpty()
        if (requireApk && apkUrl.isBlank()) {
            throw IllegalStateException("Release $versionName 未附带可下载的 APK")
        }
        return JSONObject()
            .put("versionName", versionName)
            .put("versionCode", 0)
            .put("releaseNotes", release.optString("body").trim())
            .put("apkUrl", apkUrl)
            .put("size", asset?.optLong("size") ?: 0L)
    }

    private fun pickApkAsset(assets: JSONArray?): JSONObject? {
        if (assets == null) return null
        var fallback: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            if (name.equals(ModuleUpdateSettings.ALT_ENTRY_APK_NAME, ignoreCase = true)) return asset
            if (fallback == null) fallback = asset
        }
        return fallback
    }

    private fun requestObject(path: String): JSONObject {
        val raw = execute(path)
        return runCatching { JSONObject(raw.ifBlank { "{}" }) }
            .getOrElse { throw IllegalStateException("版本仓库返回无效 JSON", it) }
    }

    private fun requestArray(path: String): JSONArray {
        val raw = execute(path)
        return runCatching { JSONArray(raw.ifBlank { "[]" }) }
            .getOrElse { throw IllegalStateException("版本仓库返回无效 JSON", it) }
    }

    private fun execute(path: String): String {
        val request = Request.Builder()
            .url("${ModuleUpdateSettings.API_BASE}/$path")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Hchat")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(raw).optString("message") }.getOrDefault("")
                if (response.code == 404 && path == "releases/latest") {
                    throw IllegalStateException("你的 GitHub 仓库尚未发布正式 Release")
                }
                throw IllegalStateException(
                    message.ifBlank { "版本仓库请求失败（HTTP ${response.code}）" }
                )
            }
            return raw
        }
    }
}
