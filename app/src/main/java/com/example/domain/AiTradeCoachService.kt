package com.example.domain

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.MarketType
import com.example.data.RuleCheckStatus
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

data class AiReviewResult(
    val text: String,
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val includedChartImage: Boolean = false,
    val modelUsed: String = AiTradeCoachService.PRIMARY_MODEL_ID,
    val usedFallback: Boolean = false
) {
    val modelDisplayLabel: String
        get() = AiTradeCoachService.formatModelDisplayName(modelUsed, usedFallback)
}

object AiTradeCoachService {

    const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
    const val FALLBACK_MODEL_ID = "gemini-3.8-flash"
    const val COACH_STYLE_STRICT = "STRICT"
    const val COACH_STYLE_BALANCED = "BALANCED"
    const val COACH_STYLE_CONCISE = "CONCISE"
    private const val ENDPOINT_PREFIX = "https://generativelanguage.googleapis.com/v1beta/models/"
    private const val RETRY_DELAY_MS = 1500L
    private const val PLACEHOLDER_KEY = "MY_GEMINI_API_KEY"
    private const val MAX_IMAGE_DIMENSION = 1024
    private const val JPEG_QUALITY = 75

    fun normalizeCoachStyle(style: String?): String = when (style?.trim()?.uppercase()) {
        COACH_STYLE_STRICT -> COACH_STYLE_STRICT
        COACH_STYLE_CONCISE -> COACH_STYLE_CONCISE
        else -> COACH_STYLE_BALANCED
    }

    internal fun buildSystemInstruction(
        aiCoachStyle: String = COACH_STYLE_BALANCED,
        language: String = "EN"
    ): String {
        val normalized = normalizeCoachStyle(aiCoachStyle)
        val isIndonesian = language.equals("ID", ignoreCase = true)
        return if (isIndonesian) {
            when (normalized) {
                COACH_STYLE_STRICT ->
                    "Kamu adalah crypto trading coach yang sangat tegas dan jujur tanpa basa-basi. " +
                        "Soroti kesalahan disiplin, pelanggaran risk management, dan kelemahan eksekusi TERLEBIH DAHULU secara langsung tanpa memperhalus fakta. " +
                        "Jawab dalam Bahasa Indonesia berbasis data."
                COACH_STYLE_CONCISE ->
                    "Kamu adalah crypto trading coach yang super ringkas untuk pembacaan cepat di layar ponsel. " +
                        "WAJIB jawab maksimal 4–5 poin bullet singkat yang tajam secara total — tanpa paragraf panjang, tanpa pembuka, dan tanpa basa-basi. " +
                        "Jawab dalam Bahasa Indonesia berbasis data."
                else ->
                    "Kamu adalah crypto trading coach yang objektif, konstruktif, dan berbasis data. " +
                        "Berikan evaluasi seimbang antara kekuatan eksekusi (edge) dan area perbaikan risk management serta psikologi. " +
                        "Jawab dalam Bahasa Indonesia yang jelas dan terstruktur."
            }
        } else {
            when (normalized) {
                COACH_STYLE_STRICT ->
                    "You are a direct, brutally honest crypto trading coach with zero sugarcoating. " +
                        "Highlight discipline failures, risk management mistakes, and execution flaws FIRST with blunt clarity. " +
                        "Respond in sharp, data-driven English."
                COACH_STYLE_CONCISE ->
                    "You are an ultra-concise crypto trading coach optimized for fast mobile reading. " +
                        "You MUST keep your entire response to a maximum of 4–5 punchy bullet points total — no intro, no filler, no long paragraphs. " +
                        "Respond in sharp, data-driven English."
                else ->
                    "You are an objective, constructive, data-driven crypto trading coach. " +
                        "Provide balanced coaching that highlights core edge while offering actionable improvements for risk management and discipline. " +
                        "Respond in clear, structured English."
            }
        }
    }

    fun formatModelDisplayName(
        modelId: String,
        usedFallback: Boolean = modelId == FALLBACK_MODEL_ID
    ): String {
        val base = when (modelId) {
            PRIMARY_MODEL_ID -> "Gemini 4 Hydrogen"
            FALLBACK_MODEL_ID -> "Gemini 3.8 Flash"
            else -> modelId
        }
        return if (usedFallback) "$base · Fallback" else base
    }

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun resolveEffectiveApiKey(customKey: String, buildConfigKey: String): String {
        val custom = customKey.trim()
        if (custom.isNotEmpty() && !custom.equals(PLACEHOLDER_KEY, ignoreCase = true)) {
            return custom
        }
        val builtIn = buildConfigKey.trim()
        if (builtIn.isNotEmpty() &&
            !builtIn.equals(PLACEHOLDER_KEY, ignoreCase = true) &&
            !builtIn.equals("null", ignoreCase = true)
        ) {
            return builtIn
        }
        return ""
    }

    suspend fun reviewPortfolio(
        analytics: RecapAnalytics,
        recentTrades: List<TradeEntity>,
        apiKey: String,
        language: String = "EN",
        aiCoachStyle: String = COACH_STYLE_BALANCED
    ): Result<AiReviewResult> = withContext(Dispatchers.IO) {
        val isIndonesian = language.equals("ID", ignoreCase = true)
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty() || cleanKey.equals(PLACEHOLDER_KEY, ignoreCase = true)) {
            return@withContext Result.failure(
                IllegalStateException(
                    if (isIndonesian) {
                        "Gemini API Key belum dikonfigurasi. Tambahkan GEMINI_API_KEY di panel Secrets AI Studio atau masukkan API key kustom di menu Settings."
                    } else {
                        "Gemini API Key is not configured. Add GEMINI_API_KEY in AI Studio Secrets or enter a custom key in Settings."
                    }
                )
            )
        }

        val closedRecent = recentTrades
            .filter { it.status != TradeStatus.RUN.name }
            .sortedByDescending { it.closeTimeMillis ?: it.openTimeMillis }
            .take(25)

        if (closedRecent.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    if (isIndonesian) {
                        "Belum ada closed trade pada filter aktif untuk dianalisis."
                    } else {
                        "No closed trades match the active filter for analysis."
                    }
                )
            )
        }

        val normalizedStyle = normalizeCoachStyle(aiCoachStyle)
        val systemInstruction = buildSystemInstruction(aiCoachStyle = normalizedStyle, language = language)
        val promptText = buildPortfolioPrompt(
            analytics = analytics,
            closedRecentTrades = closedRecent,
            language = language,
            aiCoachStyle = normalizedStyle
        )
        val parts = JSONArray().apply {
            put(JSONObject().put("text", promptText))
        }

        callGeminiApi(
            apiKey = cleanKey,
            parts = parts,
            includedChartImage = false,
            systemInstruction = systemInstruction
        )
    }

    suspend fun reviewSingleTrade(
        trade: TradeEntity,
        apiKey: String,
        language: String = "EN",
        aiCoachStyle: String = COACH_STYLE_BALANCED
    ): Result<AiReviewResult> = withContext(Dispatchers.IO) {
        val isIndonesian = language.equals("ID", ignoreCase = true)
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty() || cleanKey.equals(PLACEHOLDER_KEY, ignoreCase = true)) {
            return@withContext Result.failure(
                IllegalStateException(
                    if (isIndonesian) {
                        "Gemini API Key belum dikonfigurasi. Tambahkan GEMINI_API_KEY di panel Secrets AI Studio atau masukkan API key kustom di menu Settings."
                    } else {
                        "Gemini API Key is not configured. Add GEMINI_API_KEY in AI Studio Secrets or enter a custom key in Settings."
                    }
                )
            )
        }

        val encodedBeforeChart = trade.screenshotPath
            ?.takeIf { it.isNotBlank() }
            ?.let { path -> encodeChartImageToBase64(path) }
        val encodedAfterChart = trade.afterScreenshotPath
            ?.takeIf { it.isNotBlank() }
            ?.let { path -> encodeChartImageToBase64(path) }

        val normalizedStyle = normalizeCoachStyle(aiCoachStyle)
        val systemInstruction = buildSystemInstruction(aiCoachStyle = normalizedStyle, language = language)
        val promptText = buildSingleTradePrompt(
            trade = trade,
            hasChartImage = encodedBeforeChart != null,
            hasAfterChartImage = encodedAfterChart != null,
            language = language,
            aiCoachStyle = normalizedStyle
        )
        val parts = JSONArray().apply {
            put(JSONObject().put("text", promptText))
            if (encodedBeforeChart != null) {
                put(JSONObject().put("text", "Before (Entry/Plan) Chart:"))
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", encodedBeforeChart)
                    )
                )
            }
            if (encodedAfterChart != null) {
                put(JSONObject().put("text", "After (Exit/Result) Chart:"))
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", encodedAfterChart)
                    )
                )
            }
        }

        callGeminiApi(
            apiKey = cleanKey,
            parts = parts,
            includedChartImage = encodedBeforeChart != null || encodedAfterChart != null,
            systemInstruction = systemInstruction
        )
    }

    internal fun buildPortfolioPrompt(
        analytics: RecapAnalytics,
        closedRecentTrades: List<TradeEntity>,
        language: String = "ID",
        aiCoachStyle: String = COACH_STYLE_BALANCED
    ): String {
        val isIndonesian = language.equals("ID", ignoreCase = true)
        val normalizedStyle = normalizeCoachStyle(aiCoachStyle)
        val st = analytics.statistics
        val sum = analytics.summary
        val pfLabel = if (st.profitFactor.isInfinite()) "Infinite (0 loss)" else String.format(Locale.US, "%.2f", st.profitFactor)
        val rrLabel = if (st.avgRiskRewardRealized.isInfinite()) "Infinite" else String.format(Locale.US, "1:%.2f", st.avgRiskRewardRealized)

        val sb = StringBuilder()
        if (isIndonesian) {
            when (normalizedStyle) {
                COACH_STYLE_STRICT -> {
                    sb.appendLine("Analisis data performa trading berikut secara tegas, blak-blakan, dan soroti kesalahan disiplin serta risiko terlebih dahulu.")
                    sb.appendLine()
                    sb.appendLine("WAJIB gunakan tepat 4 bagian terstruktur berikut:")
                    sb.appendLine("1) Ringkasan Performa")
                    sb.appendLine("2) Pola Kebocoran & Kesalahan Disiplin (Prioritas Utama)")
                    sb.appendLine("3) Pola Kekuatan (Edge)")
                    sb.appendLine("4) 3 Action Plan Konkret")
                }
                COACH_STYLE_CONCISE -> {
                    sb.appendLine("Analisis data performa trading berikut dalam format super ringkas (maksimal 4–5 poin bullet tajam secara total, tanpa paragraf panjang).")
                }
                else -> {
                    sb.appendLine("Analisis data performa trading berikut secara objektif dan konstruktif dalam Bahasa Indonesia yang jelas dan terstruktur.")
                    sb.appendLine()
                    sb.appendLine("WAJIB gunakan tepat 4 bagian terstruktur berikut:")
                    sb.appendLine("1) Ringkasan Performa")
                    sb.appendLine("2) Pola Kekuatan (Edge)")
                    sb.appendLine("3) Pola Kebocoran & Psikologi (Leaks)")
                    sb.appendLine("4) 3 Action Plan Konkret")
                }
            }
        } else {
            when (normalizedStyle) {
                COACH_STYLE_STRICT -> {
                    sb.appendLine("Analyze the trading performance data below with brutal honesty, calling out risk and discipline mistakes first without sugarcoating.")
                    sb.appendLine()
                    sb.appendLine("You MUST use these exact 4 structured sections:")
                    sb.appendLine("1) Performance Summary")
                    sb.appendLine("2) Critical Leaks & Discipline Failures (Top Priority)")
                    sb.appendLine("3) Core Strengths (Edge)")
                    sb.appendLine("4) 3 Concrete Action Plans")
                }
                COACH_STYLE_CONCISE -> {
                    sb.appendLine("Analyze the trading performance data below in an ultra-short format (maximum 4–5 punchy bullet points total, no filler paragraphs).")
                }
                else -> {
                    sb.appendLine("Analyze the trading performance data below objectively and constructively in clear, structured English.")
                    sb.appendLine()
                    sb.appendLine("You MUST use these exact 4 structured sections:")
                    sb.appendLine("1) Performance Summary")
                    sb.appendLine("2) Core Strengths (Edge)")
                    sb.appendLine("3) Leaks & Psychology Patterns")
                    sb.appendLine("4) 3 Concrete Action Plans")
                }
            }
        }
        sb.appendLine()
        sb.appendLine("=== RINGKASAN PORTOFOLIO ===")
        sb.appendLine("Starting Balance: $${fmt2(sum.startingBalance)} | Ending Balance: $${fmt2(sum.endingBalance)}")
        sb.appendLine("Net PnL: $${fmt2(sum.totalGainLoss)} (${fmt2(sum.percentChange)}%)")
        sb.appendLine("Total Trades: ${st.totalTrades} (Win: ${st.wins}, Loss: ${st.losses}, BEP: ${st.breakevens}, Open: ${st.openTrades})")
        sb.appendLine("Win Rate: ${fmt2(st.winRatePercent)}% | Long WR: ${fmt2(st.longWinRatePercent)}% | Short WR: ${fmt2(st.shortWinRatePercent)}%")
        sb.appendLine("Profit Factor: $pfLabel | Realized R:R: $rrLabel")
        sb.appendLine("Expectancy: $${fmt2(st.expectancyDollar)} (${fmt2(st.expectancyR)}R per trade)")
        sb.appendLine("Max Drawdown: ${fmt2(st.maxDrawdownPercent)}% ($${fmt2(st.maxDrawdownDollar)})")
        sb.appendLine("Avg Win: $${fmt2(st.avgWin)} | Avg Loss: $${fmt2(st.avgLoss)} | Win Streak: ${st.longestWinStreak} | Lose Streak: ${st.longestLoseStreak}")
        sb.appendLine()

        if (analytics.strategyBreakdown.isNotEmpty()) {
            sb.appendLine("=== BREAKDOWN STRATEGI ===")
            analytics.strategyBreakdown.forEach { s ->
                sb.appendLine("- ${s.strategy}: ${s.tradeCount} trades, WR ${fmt2(s.winRate)}%, Net PnL $${fmt2(s.netPnl)}")
            }
            sb.appendLine()
        }

        if (analytics.ruleDisciplineStats.isNotEmpty()) {
            sb.appendLine("=== DISIPLIN RULE CHECK ===")
            analytics.ruleDisciplineStats.forEach { r ->
                sb.appendLine("- ${r.label}: ${r.tradeCount} trades, WR ${fmt2(r.winRate)}%, Net PnL $${fmt2(r.netPnl)}")
            }
            sb.appendLine()
        }

        if (analytics.emotionBeforeStats.isNotEmpty()) {
            sb.appendLine("=== PSIKOLOGI (EMOTION BEFORE) ===")
            analytics.emotionBeforeStats.forEach { e ->
                sb.appendLine("- ${e.label}: ${e.tradeCount} trades, WR ${fmt2(e.winRate)}%, Net PnL $${fmt2(e.netPnl)}")
            }
            sb.appendLine()
        }

        if (analytics.sessionPerformanceStats.any { it.tradeCount > 0 }) {
            sb.appendLine("=== PERFORMA SESI (UTC) ===")
            analytics.sessionPerformanceStats.filter { it.tradeCount > 0 }.forEach { sp ->
                sb.appendLine("- ${sp.session.label}: ${sp.tradeCount} trades, WR ${fmt2(sp.winRate)}%, Net PnL $${fmt2(sp.netPnl)}")
            }
            sb.appendLine()
        }

        sb.appendLine("=== ${closedRecentTrades.size} CLOSED TRADES TERBARU ===")
        closedRecentTrades.forEachIndexed { idx, t ->
            sb.appendLine(
                "${idx + 1}. ${t.pair} | ${t.side} | Strat: ${t.strategy} | Rule: ${RuleCheckStatus.fromString(t.ruleCheck).label} | " +
                    "Emotion: ${t.emotionBefore.ifBlank { "-" }} | Status: ${t.status} | " +
                    "PnL: $${fmt2(t.pnlDollar)} (${fmt2(t.pnlRMultiple)}R) | Grade: ${t.grade}/10"
            )
            if (t.reasonBefore.isNotBlank()) {
                sb.appendLine("   Reason: ${t.reasonBefore.take(180)}")
            }
            if (t.lessonLearned.isNotBlank()) {
                sb.appendLine("   Lesson: ${t.lessonLearned.take(180)}")
            }
        }
        return sb.toString()
    }

    internal fun buildSingleTradePrompt(
        trade: TradeEntity,
        hasChartImage: Boolean,
        hasAfterChartImage: Boolean = false,
        language: String = "ID",
        aiCoachStyle: String = COACH_STYLE_BALANCED
    ): String {
        val isIndonesian = language.equals("ID", ignoreCase = true)
        val normalizedStyle = normalizeCoachStyle(aiCoachStyle)
        val marketType = MarketType.fromString(trade.marketType)
        val side = TradeSide.fromString(trade.side)
        val calc = RiskCalculator.calculate(
            marketType = marketType,
            accountBalance = trade.accountBalanceAtEntry,
            riskPercent = trade.riskPercent,
            side = side,
            entryPrice = trade.entryPrice,
            stopLossPrice = trade.stopLossPrice,
            takeProfitPrice = trade.takeProfitPrice,
            leverage = trade.leverage
        )
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val sb = StringBuilder()
        if (isIndonesian) {
            when {
                hasChartImage && hasAfterChartImage -> {
                    sb.appendLine("DUA screenshot chart dilampirkan: 'Before (Entry/Plan) Chart' dan 'After (Exit/Result) Chart'. Bandingkan secara eksplisit rencana entry awal pada chart Before dengan hasil eksekusi dan exit akhir pada chart After — apakah trader disiplin mengikuti rencana atau keluar terlalu cepat/terlambat.")
                }
                hasChartImage -> {
                    sb.appendLine("Screenshot 'Before (Entry/Plan) Chart' dilampirkan pada pesan ini — evaluasi struktur chart, penempatan entry, SL, dan TP pada gambar tersebut.")
                }
                hasAfterChartImage -> {
                    sb.appendLine("Screenshot 'After (Exit/Result) Chart' dilampirkan pada pesan ini — evaluasi kualitas eksekusi exit, manajemen posisi, dan struktur harga saat penutupan trade.")
                }
            }
            when (normalizedStyle) {
                COACH_STYLE_STRICT -> {
                    sb.appendLine("Berikan kritik jujur tanpa basa-basi (soroti kesalahan disiplin & risiko dulu) dalam tepat 3 bagian:")
                    sb.appendLine("1) Kesalahan Disiplin & Risk Management")
                    sb.appendLine("2) Evaluasi Setup & Eksekusi")
                    sb.appendLine("3) 1 Perbaikan Wajib untuk Trade Berikutnya")
                }
                COACH_STYLE_CONCISE -> {
                    sb.appendLine("Berikan review super ringkas dalam maksimal 4–5 poin bullet tajam secara total (setup, risiko, disiplin, dan 1 perbaikan utama).")
                }
                else -> {
                    sb.appendLine("Jawab dalam Bahasa Indonesia yang objektif dan konstruktif dengan tepat 3 bagian terstruktur berikut:")
                    sb.appendLine("1) Evaluasi Setup & Risk/Reward")
                    sb.appendLine("2) Disiplin & Psikologi")
                    sb.appendLine("3) 1 Perbaikan Utama untuk Trade Berikutnya")
                }
            }
        } else {
            when {
                hasChartImage && hasAfterChartImage -> {
                    sb.appendLine("TWO chart screenshots are attached: 'Before (Entry/Plan) Chart' and 'After (Exit/Result) Chart'. Explicitly compare the initial entry plan on the Before chart against the actual final exit execution on the After chart — evaluate plan adherence, entry precision, SL/TP placement, and whether the exit was disciplined or premature/late.")
                }
                hasChartImage -> {
                    sb.appendLine("A 'Before (Entry/Plan) Chart' screenshot is attached — evaluate the chart structure as well as entry, stop-loss, and take-profit placement.")
                }
                hasAfterChartImage -> {
                    sb.appendLine("An 'After (Exit/Result) Chart' screenshot is attached — evaluate the final exit execution quality, trade management, and price structure at close.")
                }
            }
            when (normalizedStyle) {
                COACH_STYLE_STRICT -> {
                    sb.appendLine("Deliver a brutally honest critique highlighting discipline and risk errors first in these exact 3 sections:")
                    sb.appendLine("1) Discipline & Risk Mistakes")
                    sb.appendLine("2) Setup & Execution Evaluation")
                    sb.appendLine("3) 1 Non-Negotiable Fix for the Next Trade")
                }
                COACH_STYLE_CONCISE -> {
                    sb.appendLine("Deliver an ultra-short review in at most 4–5 punchy bullet points total (covering setup, risk, discipline, and 1 key fix).")
                }
                else -> {
                    sb.appendLine("Respond in clear, objective, constructive English using these exact 3 structured sections:")
                    sb.appendLine("1) Setup & Risk/Reward Evaluation")
                    sb.appendLine("2) Discipline & Psychology")
                    sb.appendLine("3) 1 Key Improvement for the Next Trade")
                }
            }
        }
        sb.appendLine()
        sb.appendLine("=== DETAIL TRADE ===")
        sb.appendLine("Pair: ${trade.pair} | Market: ${trade.marketType} | Side: ${trade.side} | Leverage: ${fmt2(trade.leverage)}x")
        sb.appendLine("Strategy: ${trade.strategy} | Status: ${trade.status}")
        sb.appendLine("Open: ${df.format(Date(trade.openTimeMillis))} | Close: ${trade.closeTimeMillis?.let { df.format(Date(it)) } ?: "Masih Open"}")
        sb.appendLine("Account Balance at Entry: $${fmt2(trade.accountBalanceAtEntry)} | Risk: ${fmt2(trade.riskPercent)}% ($${fmt2(calc.riskAmountDollar)})")
        sb.appendLine("Entry: ${trade.entryPrice} | SL: ${trade.stopLossPrice} | TP: ${trade.takeProfitPrice} | Exit: ${if (trade.exitPrice > 0.0) trade.exitPrice else "-"}")
        sb.appendLine("Planned R:R: 1:${fmt2(calc.riskRewardRatio)} | Position Size: $${fmt2(calc.positionSizeUsdt)} | SL Moved to BEP: ${trade.isBreakevenMoved}")
        sb.appendLine("Fees: $${fmt2(trade.feeDollar)} | Funding: $${fmt2(trade.fundingDollar)}")
        sb.appendLine("Realized PnL: $${fmt2(trade.pnlDollar)} | PnL R: ${fmt2(trade.pnlRMultiple)}R | PnL %: ${fmt2(trade.pnlPercent)}%")
        sb.appendLine("Rule Check: ${RuleCheckStatus.fromString(trade.ruleCheck).label} | Grade: ${trade.grade}/10")
        sb.appendLine("Emotion Before: ${trade.emotionBefore.ifBlank { "-" }} | Emotion After: ${trade.emotionAfter.ifBlank { "-" }}")
        sb.appendLine("Pre-Trade Thesis: ${trade.reasonBefore.ifBlank { "(tidak diisi)" }}")
        sb.appendLine("Lesson Learned: ${trade.lessonLearned.ifBlank { "(tidak diisi)" }}")
        return sb.toString()
    }

    private sealed interface SingleModelOutcome {
        data class Success(val text: String) : SingleModelOutcome
        data class HttpError(val httpCode: Int, val rawBody: String) : SingleModelOutcome
        data class Failure(val error: Throwable) : SingleModelOutcome
    }

    private fun isTransientOverload(httpCode: Int): Boolean = httpCode == 503 || httpCode == 429

    private suspend fun callGeminiApi(
        apiKey: String,
        parts: JSONArray,
        includedChartImage: Boolean,
        systemInstruction: String = ""
    ): Result<AiReviewResult> {
        // Attempt 1: Primary model (gemini-4-hydrogen) with thinkingConfig
        val firstAttempt = executeSingleModelRequest(
            apiKey = apiKey,
            modelId = PRIMARY_MODEL_ID,
            parts = parts,
            includeThinkingConfig = true,
            systemInstruction = systemInstruction
        )
        when (firstAttempt) {
            is SingleModelOutcome.Success -> {
                return Result.success(
                    AiReviewResult(
                        text = firstAttempt.text,
                        generatedAtMillis = System.currentTimeMillis(),
                        includedChartImage = includedChartImage,
                        modelUsed = PRIMARY_MODEL_ID,
                        usedFallback = false
                    )
                )
            }
            is SingleModelOutcome.Failure -> return Result.failure(firstAttempt.error)
            is SingleModelOutcome.HttpError -> {
                if (!isTransientOverload(firstAttempt.httpCode)) {
                    return Result.failure(
                        IllegalStateException(
                            parseGeminiErrorMessage(firstAttempt.httpCode, firstAttempt.rawBody, PRIMARY_MODEL_ID)
                        )
                    )
                }
            }
        }

        // Wait 1500ms and retry primary model once on HTTP 503 / 429
        delay(RETRY_DELAY_MS)
        val retryAttempt = executeSingleModelRequest(
            apiKey = apiKey,
            modelId = PRIMARY_MODEL_ID,
            parts = parts,
            includeThinkingConfig = true,
            systemInstruction = systemInstruction
        )
        when (retryAttempt) {
            is SingleModelOutcome.Success -> {
                return Result.success(
                    AiReviewResult(
                        text = retryAttempt.text,
                        generatedAtMillis = System.currentTimeMillis(),
                        includedChartImage = includedChartImage,
                        modelUsed = PRIMARY_MODEL_ID,
                        usedFallback = false
                    )
                )
            }
            is SingleModelOutcome.Failure -> return Result.failure(retryAttempt.error)
            is SingleModelOutcome.HttpError -> {
                if (!isTransientOverload(retryAttempt.httpCode)) {
                    return Result.failure(
                        IllegalStateException(
                            parseGeminiErrorMessage(retryAttempt.httpCode, retryAttempt.rawBody, PRIMARY_MODEL_ID)
                        )
                    )
                }
            }
        }

        // Automatic fallback to gemini-3.8-flash (omitting thinkingConfig for safe compatibility)
        return when (
            val fallbackAttempt = executeSingleModelRequest(
                apiKey = apiKey,
                modelId = FALLBACK_MODEL_ID,
                parts = parts,
                includeThinkingConfig = false,
                systemInstruction = systemInstruction
            )
        ) {
            is SingleModelOutcome.Success -> {
                Result.success(
                    AiReviewResult(
                        text = fallbackAttempt.text,
                        generatedAtMillis = System.currentTimeMillis(),
                        includedChartImage = includedChartImage,
                        modelUsed = FALLBACK_MODEL_ID,
                        usedFallback = true
                    )
                )
            }
            is SingleModelOutcome.HttpError -> {
                Result.failure(
                    IllegalStateException(
                        parseGeminiErrorMessage(fallbackAttempt.httpCode, fallbackAttempt.rawBody, FALLBACK_MODEL_ID)
                    )
                )
            }
            is SingleModelOutcome.Failure -> Result.failure(fallbackAttempt.error)
        }
    }

    private fun executeSingleModelRequest(
        apiKey: String,
        modelId: String,
        parts: JSONArray,
        includeThinkingConfig: Boolean,
        systemInstruction: String = ""
    ): SingleModelOutcome {
        return try {
            val requestPayload = JSONObject().apply {
                if (systemInstruction.isNotBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", systemInstruction))
                        )
                    )
                }
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", parts)
                    )
                )
                if (includeThinkingConfig) {
                    put(
                        "generationConfig",
                        JSONObject().put(
                            "thinkingConfig",
                            JSONObject().put("thinkingLevel", "medium")
                        )
                    )
                }
            }

            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val url = "$ENDPOINT_PREFIX$modelId:generateContent?key=$encodedKey"

            val request = Request.Builder()
                .url(url)
                .post(requestPayload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return SingleModelOutcome.HttpError(response.code, rawBody)
                }

                val text = parseGeminiResponseText(rawBody)
                    ?: return SingleModelOutcome.Failure(
                        IllegalStateException("Gemini tidak mengembalikan teks review. Silakan coba lagi.")
                    )

                SingleModelOutcome.Success(text.trim())
            }
        } catch (_: UnknownHostException) {
            SingleModelOutcome.Failure(
                IOException("Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi.")
            )
        } catch (_: SocketTimeoutException) {
            SingleModelOutcome.Failure(
                IOException("Permintaan ke Gemini timeout (melebihi 60 detik). Coba lagi beberapa saat.")
            )
        } catch (e: IOException) {
            SingleModelOutcome.Failure(
                IOException("Gagal terhubung ke server Gemini: ${e.localizedMessage ?: "Network error"}")
            )
        } catch (e: Exception) {
            SingleModelOutcome.Failure(
                IllegalStateException("Gagal memproses AI Review: ${e.localizedMessage ?: "Unknown error"}")
            )
        }
    }

    internal fun parseGeminiResponseText(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        val root = JSONObject(rawBody)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val first = candidates.optJSONObject(0) ?: return null
        val content = first.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null
        val textBuilder = StringBuilder()
        for (i in 0 until parts.length()) {
            val partObj = parts.optJSONObject(i) ?: continue
            if (partObj.optBoolean("thought", false)) continue
            val partText = partObj.optString("text", "")
            if (partText.isNotEmpty()) {
                if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                textBuilder.append(partText)
            }
        }
        return textBuilder.toString().takeIf { it.isNotBlank() }
    }

    internal fun parseGeminiErrorMessage(
        httpCode: Int,
        rawBody: String,
        modelId: String = PRIMARY_MODEL_ID
    ): String {
        val apiMsg = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message", "").orEmpty()
        }.getOrDefault("")

        return when (httpCode) {
            400 -> if (apiMsg.contains("API key", ignoreCase = true)) {
                "API key Gemini tidak valid. Periksa kembali key Anda di Secrets panel atau Settings."
            } else {
                "Permintaan tidak valid (HTTP 400)${if (apiMsg.isNotBlank()) ": $apiMsg" else ""}"
            }
            401, 403 -> "Akses ditolak (HTTP $httpCode). Pastikan Gemini API Key aktif dan memiliki izin akses model $modelId."
            429 -> "Batas kuota / rate limit Gemini tercapai (HTTP 429). Tunggu sebentar lalu coba lagi."
            in 500..599 -> "Server Gemini sedang sibuk atau mengalami gangguan (HTTP $httpCode). Coba lagi nanti."
            else -> "Error API Gemini (HTTP $httpCode)${if (apiMsg.isNotBlank()) ": $apiMsg" else ""}"
        }
    }

    private fun encodeChartImageToBase64(path: String): String? {
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_IMAGE_DIMENSION * 2 || (srcH / sampleSize) > MAX_IMAGE_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null

            val maxDim = max(decoded.width, decoded.height)
            val scaled: Bitmap = if (maxDim > MAX_IMAGE_DIMENSION) {
                val scale = MAX_IMAGE_DIMENSION.toFloat() / maxDim.toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
            scaled.recycle()

            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun fmt2(value: Double): String = String.format(Locale.US, "%.2f", value)
}
