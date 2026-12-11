package com.example.domain

import android.content.Context
import com.example.data.MarketType
import com.example.ui.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class LivePriceResult(
    val price: Double,
    val source: String,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

object LivePriceService {
    private const val IDR_PREFS_NAME = "fx_rate_cache"
    private const val KEY_IDR_RATE = "usd_idr_rate"
    private const val KEY_IDR_FETCHED_AT = "usd_idr_fetched_at_ms"
    private const val IDR_REFRESH_INTERVAL_MS = 30L * 60L * 1000L
    private const val IDR_API_URL = "https://open.er-api.com/v6/latest/USD"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun refreshLiveIdrRate(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            val prefs = appContext.getSharedPreferences(IDR_PREFS_NAME, Context.MODE_PRIVATE)
            val cachedRate = prefs.getString(KEY_IDR_RATE, null)
                ?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it > 10_000.0 }
            val lastFetchedAt = prefs.getLong(KEY_IDR_FETCHED_AT, 0L)

            if (cachedRate != null) {
                withContext(Dispatchers.Main) {
                    if (Formatters.idrRate != cachedRate) {
                        Formatters.idrRate = cachedRate
                    }
                }
            }

            val elapsed = System.currentTimeMillis() - lastFetchedAt
            if (!force && cachedRate != null && elapsed in 0L until IDR_REFRESH_INTERVAL_MS) {
                return@withContext
            }

            var connection: HttpURLConnection? = null
            try {
                connection = (URL(IDR_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "JournalApp/1.0")
                }
                if (connection.responseCode in 200..299) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val fetchedRate = JSONObject(body)
                        .optJSONObject("rates")
                        ?.optDouble("IDR", Double.NaN)
                        ?: Double.NaN
                    if (!fetchedRate.isNaN() && fetchedRate.isFinite() && fetchedRate > 10_000.0) {
                        prefs.edit()
                            .putString(KEY_IDR_RATE, fetchedRate.toString())
                            .putLong(KEY_IDR_FETCHED_AT, System.currentTimeMillis())
                            .apply()
                        withContext(Dispatchers.Main) {
                            Formatters.idrRate = fetchedRate
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall back cleanly to cached rate or Formatters.DEFAULT_IDR_RATE (16_000.0)
            } finally {
                connection?.disconnect()
            }
        }
    }

    /**
     * Normalizes user-entered crypto pair strings into (usdtSymbol, baseAsset).
     * Examples:
     *  - "BTCUSDT.P" -> ("BTCUSDT", "BTC")
     *  - "ETH"       -> ("ETHUSDT", "ETH")
     *  - "1000PEPE"  -> ("1000PEPEUSDT", "1000PEPE")
     *  - "HYPE"      -> ("HYPEUSDT", "HYPE")
     *  - "XMR"       -> ("XMRUSDT", "XMR")
     */
    fun normalizeSymbol(rawPair: String): Pair<String, String> {
        val cleaned = rawPair
            .trim()
            .uppercase(Locale.US)
            .replace(".P", "")
            .replace("/", "")
            .replace("-", "")
            .replace(" ", "")

        if (cleaned.isEmpty()) return "" to ""

        return when {
            cleaned.endsWith("USDT") && cleaned.length > 4 -> {
                val base = cleaned.removeSuffix("USDT")
                cleaned to base
            }
            cleaned.endsWith("USDC") && cleaned.length > 4 -> {
                val base = cleaned.removeSuffix("USDC")
                "${base}USDT" to base
            }
            else -> {
                "${cleaned}USDT" to cleaned
            }
        }
    }

    suspend fun fetchLivePrice(
        rawPair: String,
        marketType: MarketType
    ): Result<LivePriceResult> = withContext(Dispatchers.IO) {
        val (usdtSymbol, baseAsset) = normalizeSymbol(rawPair)
        if (usdtSymbol.isEmpty() || baseAsset.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Pair symbol is empty."))
        }

        var networkFailureCount = 0
        val attempts = listOf<() -> LivePriceResult?>(
            { fetchFromBinance(usdtSymbol, marketType) },
            { fetchFromBybit(usdtSymbol, marketType) },
            { fetchFromOkx(baseAsset, marketType) }
        )

        for (attempt in attempts) {
            try {
                val result = attempt()
                if (result != null && result.price > 0.0 && result.price.isFinite()) {
                    return@withContext Result.success(result)
                }
            } catch (e: IOException) {
                if (e is UnknownHostException || e is SocketTimeoutException || e is ConnectException) {
                    networkFailureCount++
                }
            } catch (_: Exception) {
                // Fall through to next public exchange endpoint
            }
        }

        val message = if (networkFailureCount == attempts.size) {
            "Unable to connect to exchange APIs. Check your internet connection."
        } else {
            "Live price for $usdtSymbol not found on Binance, Bybit, or OKX."
        }
        Result.failure(IllegalStateException(message))
    }

    private fun fetchFromBybit(usdtSymbol: String, marketType: MarketType): LivePriceResult? {
        val category = if (marketType == MarketType.FUTURE) "linear" else "spot"
        val encodedSymbol = URLEncoder.encode(usdtSymbol, "UTF-8")
        val url = "https://api.bybit.com/v5/market/tickers?category=$category&symbol=$encodedSymbol"
        val body = executeGet(url) ?: return null
        val root = JSONObject(body)
        if (root.optInt("retCode", -1) != 0) return null
        val list = root.optJSONObject("result")?.optJSONArray("list") ?: return null
        if (list.length() == 0) return null
        val ticker = list.optJSONObject(0) ?: return null

        val price = if (marketType == MarketType.FUTURE) {
            ticker.optString("markPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
                ?: ticker.optString("lastPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
        } else {
            ticker.optString("lastPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
        } ?: return null

        return LivePriceResult(
            price = price,
            source = "Bybit",
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun fetchFromOkx(baseAsset: String, marketType: MarketType): LivePriceResult? {
        val instId = if (marketType == MarketType.FUTURE) {
            "${baseAsset}-USDT-SWAP"
        } else {
            "${baseAsset}-USDT"
        }
        val encodedInstId = URLEncoder.encode(instId, "UTF-8")
        val url = "https://www.okx.com/api/v5/market/ticker?instId=$encodedInstId"
        val body = executeGet(url) ?: return null
        val root = JSONObject(body)
        if (root.optString("code") != "0") return null
        val data = root.optJSONArray("data") ?: return null
        if (data.length() == 0) return null
        val ticker = data.optJSONObject(0) ?: return null
        val price = ticker.optString("last").toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null

        return LivePriceResult(
            price = price,
            source = "OKX",
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun fetchFromBinance(usdtSymbol: String, marketType: MarketType): LivePriceResult? {
        val encodedSymbol = URLEncoder.encode(usdtSymbol, "UTF-8")
        val endpoints = if (marketType == MarketType.FUTURE) {
            listOf(
                "https://fapi.binance.com/fapi/v1/ticker/price?symbol=$encodedSymbol" to "price",
                "https://fapi.binance.com/fapi/v1/premiumIndex?symbol=$encodedSymbol" to "markPrice"
            )
        } else {
            listOf(
                "https://api.binance.com/api/v3/ticker/price?symbol=$encodedSymbol" to "price",
                "https://data-api.binance.vision/api/v3/ticker/price?symbol=$encodedSymbol" to "price"
            )
        }

        var lastNetworkException: IOException? = null
        for ((url, field) in endpoints) {
            try {
                val body = executeGet(url) ?: continue
                val root = JSONObject(body)
                val price = root.optString(field).toDoubleOrNull()?.takeIf { it > 0.0 }
                if (price != null) {
                    return LivePriceResult(
                        price = price,
                        source = "Binance",
                        fetchedAtMillis = System.currentTimeMillis()
                    )
                }
            } catch (e: IOException) {
                lastNetworkException = e
            } catch (_: Exception) {
                // Try fallback Binance endpoint
            }
        }
        if (lastNetworkException != null) {
            throw lastNetworkException
        }
        return null
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "JournalApp/1.0")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()?.takeIf { it.isNotBlank() }
        }
    }
}
