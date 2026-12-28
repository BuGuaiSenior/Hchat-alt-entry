package h.Hchat.hooks.items.homesidebar

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * 侧滑栏自选基金估值。
 *
 * 搜索走天天基金联想接口；行情走天天基金移动接口：
 *  - 场外基金优先使用盘中估值（GSZ/GSZZL/GZTIME）
 *  - ETF/LOF 优先使用场内价格（NEWPRICE/CHANGERATIO/HQDATE）
 *  - 非交易时段回落到最新公布的单位净值（NAV/NAVCHGRT/PDATE）
 */
object SidebarFund {
    const val DEFAULT_CODE = "000001"
    const val DEFAULT_NAME = "华夏成长混合"

    data class SearchItem(
        val code: String,
        val name: String
    )

    val POPULAR = listOf(
        SearchItem("000001", "华夏成长混合"),
        SearchItem("110022", "易方达消费行业股票A"),
        SearchItem("161725", "招商中证白酒指数(LOF)A"),
        SearchItem("005827", "易方达蓝筹精选混合A"),
        SearchItem("003095", "中欧医疗健康混合A"),
        SearchItem("001714", "工银文体产业股票A"),
        SearchItem("510300", "沪深300ETF华泰柏瑞"),
        SearchItem("588000", "科创50ETF华夏"),
        SearchItem("513100", "纳指ETF国泰"),
        SearchItem("000961", "天弘沪深300ETF联接A")
    )

    class Quote {
        var code: String = DEFAULT_CODE
        var name: String = DEFAULT_NAME
        var nav: Double = 0.0
        var accumNav: Double = 0.0
        var navChangePct: Double = 0.0
        var navDate: String = ""
        var estimateNav: Double = 0.0
        var estimateChangePct: Double = 0.0
        var estimateTime: String = ""
        var marketPrice: Double = 0.0
        var marketChangePct: Double = 0.0
        var marketTime: String = ""
        var source: String = "天天基金"
        var currency: String = "CNY"
        var fetchedAt: Long = 0L
        var ok: Boolean = false
        var error: String = ""

        val price: Double
            get() = when {
                marketPrice > 0 -> marketPrice
                estimateNav > 0 -> estimateNav
                else -> nav
            }

        val changePct: Double
            get() = when {
                marketPrice > 0 -> marketChangePct
                estimateNav > 0 -> estimateChangePct
                else -> navChangePct
            }

        val priceLabel: String
            get() = when {
                marketPrice > 0 -> "场内价格"
                estimateNav > 0 -> "估算净值"
                else -> "单位净值"
            }

        val isRealtime: Boolean
            get() = marketPrice > 0 || estimateNav > 0

        val quoteTime: String
            get() = when {
                marketPrice > 0 && marketTime.isNotBlank() -> marketTime
                estimateNav > 0 && estimateTime.isNotBlank() -> estimateTime
                else -> navDate
            }
    }

    private const val PREF_CACHE = "sidebar_fund_cache"
    private val loading = HashSet<String>()

    /** 支持 000001、000001.OF、OF000001；基金代码固定为 6 位。 */
    fun normalizeCode(input: String?): String {
        val raw = input?.trim()?.replace(" ", "")?.lowercase(Locale.ROOT).orEmpty()
        if (raw.isEmpty()) return ""
        val body = when {
            raw.startsWith("of") -> raw.drop(2).removeSuffix(".of")
            raw.endsWith(".of") -> raw.removeSuffix(".of")
            else -> raw
        }
        return if (body.matches(Regex("\\d{6}"))) body else ""
    }

    fun nameOf(code: String): String =
        POPULAR.firstOrNull { it.code == code }?.name ?: DEFAULT_NAME

    fun cached(code: String): Quote? {
        val id = normalizeCode(code).ifBlank { return null }
        val raw = SidebarPrefs.getString(PREF_CACHE, null) ?: return null
        return runCatching {
            val o = JSONObject(raw).optJSONObject(id) ?: return@runCatching null
            Quote().apply {
                this.code = id
                name = o.optString("name").ifBlank { nameOf(id) }
                nav = o.optDouble("nav", 0.0)
                accumNav = o.optDouble("acc", 0.0)
                navChangePct = o.optDouble("navPct", 0.0)
                navDate = o.optString("navDate")
                estimateNav = o.optDouble("est", 0.0)
                estimateChangePct = o.optDouble("estPct", 0.0)
                estimateTime = o.optString("estTime")
                marketPrice = o.optDouble("mkt", 0.0)
                marketChangePct = o.optDouble("mktPct", 0.0)
                marketTime = o.optString("mktTime")
                source = o.optString("source", "天天基金")
                currency = o.optString("currency", "CNY")
                fetchedAt = o.optLong("at", 0L)
                ok = nav > 0 || estimateNav > 0 || marketPrice > 0
            }
        }.getOrNull()
    }

    private fun saveCache(q: Quote) {
        runCatching {
            val root = SidebarPrefs.getString(PREF_CACHE, null)?.let { JSONObject(it) } ?: JSONObject()
            root.put(q.code, JSONObject().apply {
                put("name", q.name)
                put("nav", q.nav)
                put("acc", q.accumNav)
                put("navPct", q.navChangePct)
                put("navDate", q.navDate)
                put("est", q.estimateNav)
                put("estPct", q.estimateChangePct)
                put("estTime", q.estimateTime)
                put("mkt", q.marketPrice)
                put("mktPct", q.marketChangePct)
                put("mktTime", q.marketTime)
                put("source", q.source)
                put("currency", q.currency)
                put("at", q.fetchedAt)
            })
            SidebarPrefs.putString(PREF_CACHE, root.toString())
        }
    }

    /** 阻塞拉取一只基金行情；同一基金并发请求去重。 */
    fun refresh(code: String): Quote? {
        val id = normalizeCode(code).ifBlank { DEFAULT_CODE }
        synchronized(loading) {
            if (loading.contains(id)) return cached(id)
            loading.add(id)
        }
        try {
            val q = fetchEastmoney(id)
            if (q != null && q.ok) saveCache(q)
            return q
        } catch (t: Throwable) {
            SidebarLog.w("sidebar-fund: $id 失败 ${t.javaClass.simpleName}: ${t.message}")
            return cached(id)?.also { it.error = "刷新失败，显示上次估值" }
        } finally {
            synchronized(loading) { loading.remove(id) }
        }
    }

    private fun fetchEastmoney(code: String): Quote? {
        val url = "https://fundmobapi.eastmoney.com/FundMNewApi/FundMNFInfo" +
            "?plat=Android&appType=ttjj&product=EFund&Version=1" +
            "&deviceid=000000000000000000000000&Fcodes=$code&_=${System.currentTimeMillis()}"
        val body = httpGetText(url) ?: throw IllegalStateException("empty body")
        return parseQuote(code, body)
    }

    /** 基金代码或名称搜索；网络失败且输入是 6 位代码时仍返回该代码，便于离线手动添加。 */
    fun search(query: String): List<SearchItem> {
        val raw = query.trim()
        if (raw.isEmpty()) return POPULAR
        val found = runCatching {
            val encoded = URLEncoder.encode(raw, "UTF-8")
            val body = httpGetText(
                "https://fundsuggest.eastmoney.com/FundSearch/api/FundSearchAPI.ashx" +
                    "?m=1&key=$encoded&_=${System.currentTimeMillis()}"
            ) ?: ""
            parseSearchPayload(body)
        }.onFailure {
            SidebarLog.w("sidebar-fund: 搜索失败 ${it.javaClass.simpleName}: ${it.message}")
        }.getOrDefault(emptyList())
        if (found.isNotEmpty()) return found
        val code = normalizeCode(raw)
        if (code.isNotBlank()) return listOf(SearchItem(code, nameOf(code)))
        return POPULAR.filter {
            it.name.contains(raw, ignoreCase = true) || it.code.contains(raw, ignoreCase = true)
        }
    }

    internal fun parseQuote(code: String, body: String, source: String = "天天基金"): Quote? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val o = root.optJSONArray("Datas")?.optJSONObject(0) ?: return null
        val nav = num(o, "NAV")
        val accumNav = num(o, "ACCNAV")
        val estimateNav = num(o, "GSZ")
        val marketPrice = num(o, "NEWPRICE")
        if (nav <= 0 && estimateNav <= 0 && marketPrice <= 0) return null
        return Quote().apply {
            this.code = o.optString("FCODE").trim().ifBlank { code }
            name = o.optString("SHORTNAME").trim().ifBlank { nameOf(this.code) }
            this.nav = nav
            this.accumNav = accumNav
            navChangePct = num(o, "NAVCHGRT")
            navDate = o.optString("PDATE").trim()
            this.estimateNav = estimateNav
            estimateChangePct = num(o, "GSZZL")
            estimateTime = o.optString("GZTIME").trim()
            this.marketPrice = marketPrice
            marketChangePct = num(o, "CHANGERATIO")
            marketTime = o.optString("HQDATE").trim()
            this.source = source
            currency = "CNY"
            fetchedAt = System.currentTimeMillis()
            ok = true
        }
    }

    internal fun parseSearchPayload(body: String): List<SearchItem> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("Datas") ?: return emptyList()
        val out = ArrayList<SearchItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("CATEGORYDESC") != "基金") continue
            val code = o.optString("CODE").trim()
            if (!code.matches(Regex("\\d{6}"))) continue
            val name = o.optString("NAME").trim().ifBlank {
                o.optJSONObject("FundBaseInfo")?.optString("SHORTNAME").orEmpty().trim()
            }
            if (name.isEmpty()) continue
            out.add(SearchItem(code, name))
            if (out.size >= 16) break
        }
        return out.distinctBy { it.code }
    }

    private fun num(o: JSONObject, key: String): Double {
        val value = o.opt(key)
        return when (value) {
            is Number -> value.toDouble()
            is String -> value.trim().toDoubleOrNull() ?: 0.0
            else -> 0.0
        }
    }

    private fun httpGetText(url: String): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Referer", "https://fund.eastmoney.com/")
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            runCatching { conn.disconnect() }
        }
    }.getOrNull()
}
