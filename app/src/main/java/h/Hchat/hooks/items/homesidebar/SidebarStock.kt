package h.Hchat.hooks.items.homesidebar

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * 侧滑栏自选股票行情。
 *
 * 代码/名称搜索走腾讯 Smartbox，实时报价走腾讯财经 qt.gtimg.cn。
 * 支持 A 股（sh/sz/bj）、港股（hk）和美股（us）；用户输入裸代码时自动补市场前缀。
 */
object SidebarStock {
    const val DEFAULT_SYMBOL = "sh600519"

    data class SearchItem(
        val symbol: String,
        val name: String,
        val code: String = SidebarStock.codeOf(symbol)
    )

    val POPULAR = listOf(
        SearchItem("sh600519", "贵州茅台"),
        SearchItem("sz300750", "宁德时代"),
        SearchItem("sz002594", "比亚迪"),
        SearchItem("sz000001", "平安银行"),
        SearchItem("sh601318", "中国平安"),
        SearchItem("hk00700", "腾讯控股"),
        SearchItem("hk09988", "阿里巴巴-W"),
        SearchItem("usAAPL", "苹果"),
        SearchItem("usTSLA", "特斯拉"),
        SearchItem("sh000001", "上证指数"),
        SearchItem("sz399001", "深证成指")
    )

    class Quote {
        var symbol: String = DEFAULT_SYMBOL
        var code: String = "600519"
        var name: String = "贵州茅台"
        var price: Double = 0.0
        var open: Double = 0.0
        var high: Double = 0.0
        var low: Double = 0.0
        var prevClose: Double = 0.0
        var time: String = ""
        var source: String = "腾讯财经"
        var currency: String = "CNY"
        var fetchedAt: Long = 0L
        var hasOpen: Boolean = true
        var ok: Boolean = false
        var error: String = ""

        val change: Double get() = price - prevClose
        val changePct: Double get() = if (prevClose > 0) change / prevClose * 100.0 else 0.0
    }

    private const val PREF_CACHE = "sidebar_stock_cache"
    private val loading = HashSet<String>()

    fun codeOf(symbol: String): String {
        val id = symbol.trim()
        return when {
            id.startsWith("sh") || id.startsWith("sz") || id.startsWith("bj") -> id.drop(2)
            id.startsWith("hk") -> id.drop(2)
            id.startsWith("us") -> id.drop(2)
            else -> id
        }
    }

    fun currencyOf(symbol: String): String = when {
        symbol.startsWith("hk") -> "HKD"
        symbol.startsWith("us") -> "USD"
        else -> "CNY"
    }

    fun nameOf(symbol: String): String =
        POPULAR.firstOrNull { it.symbol == symbol }?.name ?: symbol

    /**
     * 支持 600519 / sh600519 / 600519.SH / 00700 / hk00700 / 00700.HK / AAPL / usAAPL。
     * 裸六位代码按 A 股规则推断：6 开头沪市，0/3 开头深市，4/8/9 开头北交所；
     * 裸五位数字按港股处理；纯字母代码按美股处理。
     */
    fun normalizeSymbol(input: String?): String {
        val raw = input?.trim()?.replace(" ", "").orEmpty()
        if (raw.isEmpty()) return ""
        val lower = raw.lowercase(Locale.ROOT)
        var body = lower
        var market = ""
        val suffix = Regex("^([0-9a-z.\\-]+)\\.(sh|ss|sz|bj|hk|us)$").matchEntire(lower)
        if (suffix != null) {
            body = suffix.groupValues[1]
            market = suffix.groupValues[2].let { if (it == "ss") "sh" else it }
        }
        if (market.isEmpty()) {
            for (prefix in listOf("sh", "sz", "bj", "hk", "us")) {
                if (lower.startsWith(prefix) && lower.length > prefix.length) {
                    market = prefix
                    body = lower.drop(prefix.length)
                    break
                }
            }
        }
        if (market.isEmpty()) {
            market = when {
                body.matches(Regex("\\d{6}")) -> when {
                    body.startsWith("6") -> "sh"
                    body.startsWith("0") || body.startsWith("3") -> "sz"
                    body.startsWith("4") || body.startsWith("8") || body.startsWith("9") -> "bj"
                    else -> "sz"
                }
                body.matches(Regex("\\d{1,5}")) -> "hk"
                body.matches(Regex("[a-z][a-z0-9.\\-]*")) -> "us"
                else -> return ""
            }
        }
        return when (market) {
            "sh", "sz", "bj" -> if (body.matches(Regex("\\d{6}"))) market + body else ""
            "hk" -> if (body.matches(Regex("\\d{1,5}"))) {
                "hk" + body.padStart(5, '0')
            } else ""
            "us" -> if (body.matches(Regex("[a-z0-9][a-z0-9.\\-]*"))) {
                "us" + body.uppercase(Locale.ROOT)
            } else ""
            else -> ""
        }
    }

    fun cached(symbol: String): Quote? {
        val id = normalizeSymbol(symbol).ifBlank { return null }
        val raw = SidebarPrefs.getString(PREF_CACHE, null) ?: return null
        return runCatching {
            val o = JSONObject(raw).optJSONObject(id) ?: return@runCatching null
            Quote().apply {
                this.symbol = id
                code = o.optString("code").ifBlank { codeOf(id) }
                name = o.optString("name").ifBlank { nameOf(id) }
                price = o.optDouble("price", 0.0)
                open = o.optDouble("open", 0.0)
                high = o.optDouble("high", 0.0)
                low = o.optDouble("low", 0.0)
                prevClose = o.optDouble("prev", 0.0)
                time = o.optString("time")
                source = o.optString("source", "腾讯财经")
                currency = o.optString("currency").ifBlank { currencyOf(id) }
                fetchedAt = o.optLong("at", 0L)
                hasOpen = o.optBoolean("hasOpen", open > 0.0)
                ok = price > 0
            }
        }.getOrNull()
    }

    private fun saveCache(q: Quote) {
        runCatching {
            val root = SidebarPrefs.getString(PREF_CACHE, null)?.let { JSONObject(it) } ?: JSONObject()
            root.put(q.symbol, JSONObject().apply {
                put("code", q.code)
                put("name", q.name)
                put("price", q.price)
                put("open", q.open)
                put("high", q.high)
                put("low", q.low)
                put("prev", q.prevClose)
                put("time", q.time)
                put("source", q.source)
                put("currency", q.currency)
                put("at", q.fetchedAt)
                put("hasOpen", q.hasOpen)
            })
            SidebarPrefs.putString(PREF_CACHE, root.toString())
        }
    }

    /** 阻塞拉取一条实时行情；同一股票并发请求去重。 */
    fun refresh(symbol: String): Quote? {
        val id = normalizeSymbol(symbol).ifBlank { DEFAULT_SYMBOL }
        synchronized(loading) {
            if (loading.contains(id)) return cached(id)
            loading.add(id)
        }
        try {
            val q = fetchTencent(id)
            if (q != null && q.ok) saveCache(q)
            return q
        } catch (t: Throwable) {
            SidebarLog.w("sidebar-stock: $id 失败 ${t.javaClass.simpleName}: ${t.message}")
            return cached(id)?.also { it.error = "刷新失败，显示上次行情" }
        } finally {
            synchronized(loading) { loading.remove(id) }
        }
    }

    private fun fetchTencent(symbol: String): Quote? {
        val body = httpGetGbk("https://qt.gtimg.cn/q=$symbol") ?: throw IllegalStateException("empty body")
        return parseQuote(symbol, body, "腾讯财经")
    }

    /** 股票代码/简称搜索；网络失败且输入是代码时仍返回该代码，便于离线手动添加。 */
    fun search(query: String): List<SearchItem> {
        val raw = query.trim()
        if (raw.isEmpty()) return POPULAR
        val found = runCatching {
            val encoded = URLEncoder.encode(raw, "GB18030")
            val body = httpGetGbk("https://smartbox.gtimg.cn/s3/?v=2&q=$encoded&t=all&c=1") ?: ""
            parseSearchPayload(body)
        }.onFailure {
            SidebarLog.w("sidebar-stock: 搜索失败 ${it.javaClass.simpleName}: ${it.message}")
        }.getOrDefault(emptyList())
        if (found.isNotEmpty()) return found
        val normalized = normalizeSymbol(raw)
        if (normalized.isNotBlank()) {
            val name = POPULAR.firstOrNull { it.symbol == normalized }?.name ?: normalized
            return listOf(SearchItem(normalized, name, codeOf(normalized)))
        }
        return POPULAR.filter {
            it.name.contains(raw, ignoreCase = true) || it.code.contains(raw, ignoreCase = true)
        }
    }

    internal fun parseQuote(symbol: String, body: String, source: String = "腾讯财经"): Quote? {
        val start = body.indexOf('"')
        val end = body.lastIndexOf('"')
        if (start < 0 || end <= start) return null
        val payload = body.substring(start + 1, end)
        if (payload.isBlank()) return null
        val f = payload.split("~")
        val price = num(f, 3)
        if (price <= 0) return null
        val prevClose = num(f, 4)
        val open = num(f, 5)
        val high = num(f, 33).takeIf { it > 0 } ?: maxOf(price, open, prevClose)
        val low = num(f, 34).takeIf { it > 0 } ?: minOf(price, open, prevClose)
        return Quote().apply {
            this.symbol = symbol
            code = f.getOrNull(2)?.trim().orEmpty().ifBlank { codeOf(symbol) }
            name = f.getOrNull(1)?.trim().orEmpty().ifBlank { nameOf(symbol) }
            this.price = price
            this.prevClose = prevClose
            this.open = open
            this.high = high
            this.low = low
            time = formatQuoteTime(f.getOrNull(30).orEmpty())
            this.source = source
            currency = currencyOf(symbol)
            fetchedAt = System.currentTimeMillis()
            hasOpen = open > 0
            ok = true
        }
    }

    internal fun parseSearchPayload(body: String): List<SearchItem> {
        val start = body.indexOf('"')
        val end = body.lastIndexOf('"')
        if (start < 0 || end <= start) return emptyList()
        val payload = body.substring(start + 1, end).trim()
        if (payload.isEmpty() || payload.equals("none", ignoreCase = true)) return emptyList()
        val result = ArrayList<SearchItem>()
        for (raw in payload.split("^")) {
            val parts = raw.split("~")
            if (parts.size < 3) continue
            val market = parts[0].trim().lowercase(Locale.ROOT)
            val code = parts[1].trim()
            val name = parts[2].trim()
            if (code.isEmpty() || name.isEmpty()) continue
            val symbol = when (market) {
                "sh", "sz", "bj" -> market + code
                "hk" -> "hk" + code.padStart(5, '0')
                "us" -> "us" + code.uppercase(Locale.ROOT)
                else -> normalizeSymbol(code)
            }.takeIf { normalizeSymbol(it).isNotBlank() } ?: continue
            result.add(SearchItem(normalizeSymbol(symbol), name, code))
        }
        return result.distinctBy { it.symbol }.take(16)
    }

    internal fun formatQuoteTime(raw: String): String {
        val value = raw.trim()
        if (value.length >= 14 && value.take(14).all(Char::isDigit)) {
            return "${value.substring(0, 4)}-${value.substring(4, 6)}-${value.substring(6, 8)} " +
                "${value.substring(8, 10)}:${value.substring(10, 12)}:${value.substring(12, 14)}"
        }
        return value
    }

    private fun num(f: List<String>, index: Int): Double =
        f.getOrNull(index)?.trim()?.toDoubleOrNull() ?: 0.0

    private fun httpGetGbk(url: String): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Referer", "https://gu.qq.com/")
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            String(conn.inputStream.readBytes(), charset("GB18030"))
        } finally {
            runCatching { conn.disconnect() }
        }
    }.getOrNull()
}
