package com.example.domain

import com.example.data.MarketType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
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
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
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
            { fetchFromBybit(usdtSymbol, marketType) },
            { fetchFromOkx(baseAsset, marketType) },
            { fetchFromBinance(usdtSymbol, marketType) }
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
            "Live price for $usdtSymbol not found on Bybit, OKX, or Binance."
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
        val url = if (marketType == MarketType.FUTURE) {
            "https://fapi.binance.com/fapi/v1/premiumIndex?symbol=$encodedSymbol"
        } else {
            "https://data-api.binance.vision/api/v3/ticker/price?symbol=$encodedSymbol"
        }
        val body = executeGet(url) ?: return null
        val root = JSONObject(body)
        val field = if (marketType == MarketType.FUTURE) "markPrice" else "price"
        val price = root.optString(field).toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null

        return LivePriceResult(
            price = price,
            source = "Binance",
            fetchedAtMillis = System.currentTimeMillis()
        )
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
