package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tradeledger_prefs")

data class RiskGuardrailSettings(
    val defaultRiskPercent: Double = 1.0,
    val dailyLossLimitPct: Double = 6.0,
    val dailyProfitLimitPct: Double = 6.0,
    val weeklyLossLimitPct: Double = 10.0,
    val weeklyProfitLimitPct: Double = 10.0,
    val maxActiveFutures: Int = 3,
    val maxTradesPerDay: Int = 2,
    val cooldownHoursAfterLosses: Int = 2,
    val consecutiveLossesForCooldown: Int = 2
)

data class AppPreferences(
    val appLanguage: String = "EN",
    val displayCurrency: String = "USD",
    val hapticsEnabled: Boolean = true,
    val compactDensityEnabled: Boolean = true
)

data class LastUsedTradeDefaults(
    val marketType: String = MarketType.FUTURE.name,
    val side: String = TradeSide.LONG.name,
    val accountId: Long = 0L,
    val strategy: String = "",
    val riskPercent: Double = 0.0,
    val leverage: Double = 5.0,
    val slDistancePercent: Double = 0.0,
    val tpDistancePercent: Double = 0.0,
    val emotionBefore: String = "Calm",
    val hasSavedDefaults: Boolean = false
)

class PreferencesManager(private val context: Context) {
    companion object {
        private val KEY_SEEDED = booleanPreferencesKey("is_seeded_v1")

        private val KEY_DEFAULT_RISK_PERCENT = doublePreferencesKey("default_risk_percent")
        private val KEY_DAILY_LOSS_LIMIT_PCT = doublePreferencesKey("daily_loss_limit_pct")
        private val KEY_DAILY_PROFIT_LIMIT_PCT = doublePreferencesKey("daily_profit_limit_pct")
        private val KEY_WEEKLY_LOSS_LIMIT_PCT = doublePreferencesKey("weekly_loss_limit_pct")
        private val KEY_WEEKLY_PROFIT_LIMIT_PCT = doublePreferencesKey("weekly_profit_limit_pct")
        private val KEY_MAX_ACTIVE_FUTURES = intPreferencesKey("max_active_futures")
        private val KEY_MAX_TRADES_PER_DAY = intPreferencesKey("max_trades_per_day")
        private val KEY_COOLDOWN_HOURS_AFTER_LOSSES = intPreferencesKey("cooldown_hours_after_losses")
        private val KEY_CONSECUTIVE_LOSSES_FOR_COOLDOWN = intPreferencesKey("consecutive_losses_for_cooldown")
        private val KEY_LAST_RISK_LIMIT_SAVED_AT = longPreferencesKey("last_risk_limit_saved_at_millis")
        private val KEY_CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")

        private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_DISPLAY_CURRENCY = stringPreferencesKey("display_currency")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_COMPACT_DENSITY_ENABLED = booleanPreferencesKey("compact_density_enabled")
        private val KEY_PRIVACY_MODE = booleanPreferencesKey("is_privacy_mode")
        val DEFAULT_SCALP_CHECKLIST_ITEMS: List<String> = listOf("MA Cross", "Sideways", "Break")

        private val KEY_SCALP_RISK_PERCENT = doublePreferencesKey("scalp_risk_percent")
        private val KEY_SCALP_LEVERAGE = doublePreferencesKey("scalp_leverage")
        private val KEY_SCALP_CHECKLIST_ITEMS = stringPreferencesKey("scalp_checklist_items_json")
        private val KEY_DEFAULT_MAKER_FEE_PCT = doublePreferencesKey("default_maker_fee_pct")
        private val KEY_DEFAULT_TAKER_FEE_PCT = doublePreferencesKey("default_taker_fee_pct")
        private val KEY_AUTO_FILL_FEE_ON_CLOSE = booleanPreferencesKey("auto_fill_fee_on_close")
        private val KEY_AI_COACH_STYLE = stringPreferencesKey("ai_coach_style")
        private val KEY_SESSION_TIMEZONE = stringPreferencesKey("session_timezone")
        private val KEY_APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        private val KEY_HAS_COMPLETED_AUTH_GATE = booleanPreferencesKey("has_completed_auth_gate")
        private val KEY_AUTO_CLOUD_SYNC_ENABLED = booleanPreferencesKey("auto_cloud_sync_enabled")
        private val KEY_LAST_CLOUD_SYNC_MILLIS = longPreferencesKey("last_cloud_sync_millis")

        private val KEY_LAST_TRADE_HAS_DEFAULTS = booleanPreferencesKey("last_trade_has_defaults")
        private val KEY_LAST_TRADE_MARKET = stringPreferencesKey("last_trade_market")
        private val KEY_LAST_TRADE_SIDE = stringPreferencesKey("last_trade_side")
        private val KEY_LAST_TRADE_ACCOUNT_ID = longPreferencesKey("last_trade_account_id")
        private val KEY_LAST_TRADE_STRATEGY = stringPreferencesKey("last_trade_strategy")
        private val KEY_LAST_TRADE_RISK_PCT = doublePreferencesKey("last_trade_risk_pct")
        private val KEY_LAST_TRADE_LEVERAGE = doublePreferencesKey("last_trade_leverage")
        private val KEY_LAST_TRADE_SL_DIST_PCT = doublePreferencesKey("last_trade_sl_dist_pct")
        private val KEY_LAST_TRADE_TP_DIST_PCT = doublePreferencesKey("last_trade_tp_dist_pct")
        private val KEY_LAST_TRADE_EMOTION_BEFORE = stringPreferencesKey("last_trade_emotion_before")
        private val KEY_ORIGINAL_SL_BY_TRADE_ID = stringPreferencesKey("original_sl_by_trade_id_json")
    }

    val customGeminiApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CUSTOM_GEMINI_API_KEY] ?: ""
    }

    val appPreferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val rawLang = (prefs[KEY_APP_LANGUAGE] ?: "EN").uppercase()
        val lang = if (rawLang == "ID") "ID" else "EN"
        val rawCurr = (prefs[KEY_DISPLAY_CURRENCY] ?: "USD").uppercase()
        val curr = if (rawCurr in setOf("USD", "USDT", "IDR")) rawCurr else "USD"
        AppPreferences(
            appLanguage = lang,
            displayCurrency = curr,
            hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: true,
            compactDensityEnabled = prefs[KEY_COMPACT_DENSITY_ENABLED] ?: true
        )
    }

    val isPrivacyMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PRIVACY_MODE] ?: false
    }

    val scalpRiskPercent: Flow<Double> = context.dataStore.data.map { prefs ->
        (prefs[KEY_SCALP_RISK_PERCENT] ?: 1.0).coerceIn(0.1, 100.0)
    }

    val scalpLeverage: Flow<Double> = context.dataStore.data.map { prefs ->
        (prefs[KEY_SCALP_LEVERAGE] ?: 50.0).coerceIn(1.0, 200.0)
    }

    val scalpChecklistItems: Flow<List<String>> = context.dataStore.data.map { prefs ->
        decodeScalpChecklist(prefs[KEY_SCALP_CHECKLIST_ITEMS])
    }

    val defaultMakerFeePct: Flow<Double> = context.dataStore.data.map { prefs ->
        (prefs[KEY_DEFAULT_MAKER_FEE_PCT] ?: 0.02).coerceIn(0.0, 5.0)
    }

    val defaultTakerFeePct: Flow<Double> = context.dataStore.data.map { prefs ->
        (prefs[KEY_DEFAULT_TAKER_FEE_PCT] ?: 0.05).coerceIn(0.0, 5.0)
    }

    val autoFillFeeOnClose: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_FILL_FEE_ON_CLOSE] ?: true
    }

    val aiCoachStyle: Flow<String> = context.dataStore.data.map { prefs ->
        normalizeAiCoachStyle(prefs[KEY_AI_COACH_STYLE])
    }

    val sessionTimezone: Flow<String> = context.dataStore.data.map { prefs ->
        normalizeSessionTimezone(prefs[KEY_SESSION_TIMEZONE])
    }

    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_APP_LOCK_ENABLED] ?: false
    }

    val hasCompletedAuthGate: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAS_COMPLETED_AUTH_GATE] ?: false
    }

    val autoCloudSyncEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_CLOUD_SYNC_ENABLED] ?: true
    }

    val lastCloudSyncMillis: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_CLOUD_SYNC_MILLIS] ?: 0L
    }

    val lastUsedTradeDefaults: Flow<LastUsedTradeDefaults> = context.dataStore.data.map { prefs ->
        LastUsedTradeDefaults(
            marketType = MarketType.fromString(prefs[KEY_LAST_TRADE_MARKET] ?: MarketType.FUTURE.name).name,
            side = TradeSide.fromString(prefs[KEY_LAST_TRADE_SIDE] ?: TradeSide.LONG.name).name,
            accountId = prefs[KEY_LAST_TRADE_ACCOUNT_ID] ?: 0L,
            strategy = prefs[KEY_LAST_TRADE_STRATEGY] ?: "",
            riskPercent = (prefs[KEY_LAST_TRADE_RISK_PCT] ?: 0.0).coerceIn(0.0, 100.0),
            leverage = (prefs[KEY_LAST_TRADE_LEVERAGE] ?: 5.0).coerceIn(1.0, 200.0),
            slDistancePercent = (prefs[KEY_LAST_TRADE_SL_DIST_PCT] ?: 0.0).coerceIn(0.0, 95.0),
            tpDistancePercent = (prefs[KEY_LAST_TRADE_TP_DIST_PCT] ?: 0.0).coerceIn(0.0, 500.0),
            emotionBefore = prefs[KEY_LAST_TRADE_EMOTION_BEFORE]?.takeIf { it.isNotBlank() } ?: "Calm",
            hasSavedDefaults = prefs[KEY_LAST_TRADE_HAS_DEFAULTS] ?: false
        )
    }

    val riskGuardrailSettings: Flow<RiskGuardrailSettings> = context.dataStore.data.map { prefs ->
        RiskGuardrailSettings(
            defaultRiskPercent = (prefs[KEY_DEFAULT_RISK_PERCENT] ?: 1.0).coerceIn(0.1, 100.0),
            dailyLossLimitPct = (prefs[KEY_DAILY_LOSS_LIMIT_PCT] ?: 6.0).coerceIn(0.1, 100.0),
            dailyProfitLimitPct = (prefs[KEY_DAILY_PROFIT_LIMIT_PCT] ?: 6.0).coerceIn(0.1, 1000.0),
            weeklyLossLimitPct = (prefs[KEY_WEEKLY_LOSS_LIMIT_PCT] ?: 10.0).coerceIn(0.1, 100.0),
            weeklyProfitLimitPct = (prefs[KEY_WEEKLY_PROFIT_LIMIT_PCT] ?: 10.0).coerceIn(0.1, 1000.0),
            maxActiveFutures = (prefs[KEY_MAX_ACTIVE_FUTURES] ?: 3).coerceAtLeast(1),
            maxTradesPerDay = (prefs[KEY_MAX_TRADES_PER_DAY] ?: 2).coerceAtLeast(1),
            cooldownHoursAfterLosses = (prefs[KEY_COOLDOWN_HOURS_AFTER_LOSSES] ?: 2).coerceAtLeast(0),
            consecutiveLossesForCooldown = (prefs[KEY_CONSECUTIVE_LOSSES_FOR_COOLDOWN] ?: 2).coerceAtLeast(1)
        )
    }

    val lastRiskLimitSavedAtMillis: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_RISK_LIMIT_SAVED_AT] ?: 0L
    }

    suspend fun saveLastUsedTradeDefaults(trade: TradeEntity) {
        val market = MarketType.fromString(trade.marketType)
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_TRADE_HAS_DEFAULTS] = true
            prefs[KEY_LAST_TRADE_MARKET] = market.name
            if (trade.accountId > 0L) {
                prefs[KEY_LAST_TRADE_ACCOUNT_ID] = trade.accountId
            }
            if (trade.strategy.isNotBlank()) {
                prefs[KEY_LAST_TRADE_STRATEGY] = trade.strategy.trim()
            }
            if (trade.riskPercent > 0.0) {
                prefs[KEY_LAST_TRADE_RISK_PCT] = trade.riskPercent.coerceIn(0.1, 100.0)
            }
            if (trade.emotionBefore.isNotBlank()) {
                prefs[KEY_LAST_TRADE_EMOTION_BEFORE] = trade.emotionBefore.trim()
            }
            if (market == MarketType.FUTURE) {
                prefs[KEY_LAST_TRADE_SIDE] = TradeSide.fromString(trade.side).name
                if (trade.leverage >= 1.0) {
                    prefs[KEY_LAST_TRADE_LEVERAGE] = trade.leverage.coerceIn(1.0, 200.0)
                }
            }
            if (trade.entryPrice > 0.0 && trade.stopLossPrice > 0.0) {
                val slPct = (abs(trade.entryPrice - trade.stopLossPrice) / trade.entryPrice) * 100.0
                if (slPct in 0.01..95.0) {
                    prefs[KEY_LAST_TRADE_SL_DIST_PCT] = slPct
                }
            }
            if (trade.entryPrice > 0.0 && trade.takeProfitPrice > 0.0) {
                val tpPct = (abs(trade.takeProfitPrice - trade.entryPrice) / trade.entryPrice) * 100.0
                if (tpPct in 0.01..500.0) {
                    prefs[KEY_LAST_TRADE_TP_DIST_PCT] = tpPct
                }
            }
        }
    }

    suspend fun setAppLanguage(language: String) {
        val normalized = if (language.equals("ID", ignoreCase = true)) "ID" else "EN"
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = normalized
        }
    }

    suspend fun setDisplayCurrency(currency: String) {
        val normalized = when (currency.uppercase()) {
            "USDT" -> "USDT"
            "IDR" -> "IDR"
            else -> "USD"
        }
        context.dataStore.edit { prefs ->
            prefs[KEY_DISPLAY_CURRENCY] = normalized
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setCompactDensityEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_COMPACT_DENSITY_ENABLED] = enabled
        }
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PRIVACY_MODE] = enabled
        }
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(KEY_CUSTOM_GEMINI_API_KEY)
            } else {
                prefs[KEY_CUSTOM_GEMINI_API_KEY] = trimmed
            }
        }
    }

    suspend fun saveRiskGuardrailSettings(
        settings: RiskGuardrailSettings,
        savedAtMillis: Long = System.currentTimeMillis()
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_RISK_PERCENT] = settings.defaultRiskPercent.coerceIn(0.1, 100.0)
            prefs[KEY_DAILY_LOSS_LIMIT_PCT] = settings.dailyLossLimitPct.coerceIn(0.1, 100.0)
            prefs[KEY_DAILY_PROFIT_LIMIT_PCT] = settings.dailyProfitLimitPct.coerceIn(0.1, 1000.0)
            prefs[KEY_WEEKLY_LOSS_LIMIT_PCT] = settings.weeklyLossLimitPct.coerceIn(0.1, 100.0)
            prefs[KEY_WEEKLY_PROFIT_LIMIT_PCT] = settings.weeklyProfitLimitPct.coerceIn(0.1, 1000.0)
            prefs[KEY_MAX_ACTIVE_FUTURES] = settings.maxActiveFutures.coerceAtLeast(1)
            prefs[KEY_MAX_TRADES_PER_DAY] = settings.maxTradesPerDay.coerceAtLeast(1)
            prefs[KEY_COOLDOWN_HOURS_AFTER_LOSSES] = settings.cooldownHoursAfterLosses.coerceAtLeast(0)
            prefs[KEY_CONSECUTIVE_LOSSES_FOR_COOLDOWN] = settings.consecutiveLossesForCooldown.coerceAtLeast(1)
            prefs[KEY_LAST_RISK_LIMIT_SAVED_AT] = savedAtMillis
        }
    }

    suspend fun saveScalpSettings(riskPercent: Double, leverage: Double) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SCALP_RISK_PERCENT] = riskPercent.coerceIn(0.1, 100.0)
            prefs[KEY_SCALP_LEVERAGE] = leverage.coerceIn(1.0, 200.0)
        }
    }

    suspend fun saveScalpChecklistItems(items: List<String>) {
        val sanitized = sanitizeScalpChecklist(items)
        context.dataStore.edit { prefs ->
            prefs[KEY_SCALP_CHECKLIST_ITEMS] = encodeScalpChecklist(sanitized)
        }
    }

    suspend fun getScalpChecklistItemsOnce(): List<String> {
        return scalpChecklistItems.first()
    }

    suspend fun saveFeeSettings(
        makerFeePct: Double,
        takerFeePct: Double,
        autoFillFeeOnClose: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_MAKER_FEE_PCT] = makerFeePct.coerceIn(0.0, 5.0)
            prefs[KEY_DEFAULT_TAKER_FEE_PCT] = takerFeePct.coerceIn(0.0, 5.0)
            prefs[KEY_AUTO_FILL_FEE_ON_CLOSE] = autoFillFeeOnClose
        }
    }

    suspend fun saveAiCoachStyle(style: String) {
        val normalized = normalizeAiCoachStyle(style)
        context.dataStore.edit { prefs ->
            prefs[KEY_AI_COACH_STYLE] = normalized
        }
    }

    suspend fun setSessionTimezone(timezone: String) {
        val normalized = normalizeSessionTimezone(timezone)
        context.dataStore.edit { prefs ->
            prefs[KEY_SESSION_TIMEZONE] = normalized
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setHasCompletedAuthGate(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAS_COMPLETED_AUTH_GATE] = completed
        }
    }

    suspend fun setAutoCloudSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_CLOUD_SYNC_ENABLED] = enabled
        }
    }

    suspend fun setLastCloudSyncMillis(timestampMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_CLOUD_SYNC_MILLIS] = timestampMillis.coerceAtLeast(0L)
        }
    }

    suspend fun saveOriginalStopLoss(tradeId: String, slPrice: Double) {
        if (tradeId.isBlank() || !slPrice.isFinite() || slPrice <= 0.0) return
        context.dataStore.edit { prefs ->
            val obj = runCatching {
                val raw = prefs[KEY_ORIGINAL_SL_BY_TRADE_ID]
                if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw)
            }.getOrElse { JSONObject() }
            obj.put(tradeId, slPrice)
            prefs[KEY_ORIGINAL_SL_BY_TRADE_ID] = obj.toString()
        }
    }

    suspend fun popOriginalStopLoss(tradeId: String): Double? {
        if (tradeId.isBlank()) return null
        var poppedSl: Double? = null
        context.dataStore.edit { prefs ->
            poppedSl = null
            val raw = prefs[KEY_ORIGINAL_SL_BY_TRADE_ID] ?: return@edit
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@edit
            if (obj.has(tradeId)) {
                val value = obj.optDouble(tradeId, Double.NaN)
                if (value.isFinite() && value > 0.0) {
                    poppedSl = value
                }
                obj.remove(tradeId)
                if (obj.length() == 0) {
                    prefs.remove(KEY_ORIGINAL_SL_BY_TRADE_ID)
                } else {
                    prefs[KEY_ORIGINAL_SL_BY_TRADE_ID] = obj.toString()
                }
            }
        }
        return poppedSl
    }

    private fun normalizeAiCoachStyle(raw: String?): String = when (raw?.trim()?.uppercase()) {
        "STRICT" -> "STRICT"
        "CONCISE" -> "CONCISE"
        else -> "BALANCED"
    }

    private fun normalizeSessionTimezone(raw: String?): String =
        if (raw?.trim()?.equals("UTC", ignoreCase = true) == true) "UTC" else "LOCAL"

    private fun sanitizeScalpChecklist(items: List<String>): List<String> {
        val cleaned = items
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (cleaned.isEmpty()) DEFAULT_SCALP_CHECKLIST_ITEMS else cleaned
    }

    private fun encodeScalpChecklist(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeScalpChecklist(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return DEFAULT_SCALP_CHECKLIST_ITEMS
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val value = arr.optString(i, "").trim()
                if (value.isNotEmpty()) {
                    list.add(value)
                }
            }
            if (list.isEmpty()) DEFAULT_SCALP_CHECKLIST_ITEMS else list
        }.getOrElse { DEFAULT_SCALP_CHECKLIST_ITEMS }
    }

    suspend fun exportSettingsBackup(): AppSettingsBackup {
        val prefs = context.dataStore.data.first()
        val rawLang = (prefs[KEY_APP_LANGUAGE] ?: "EN").uppercase()
        val lang = if (rawLang == "ID") "ID" else "EN"
        val rawCurr = (prefs[KEY_DISPLAY_CURRENCY] ?: "USD").uppercase()
        val curr = if (rawCurr in setOf("USD", "USDT", "IDR")) rawCurr else "USD"
        return AppSettingsBackup(
            defaultRiskPercent = (prefs[KEY_DEFAULT_RISK_PERCENT] ?: 1.0).coerceIn(0.1, 100.0),
            dailyLossLimitPct = (prefs[KEY_DAILY_LOSS_LIMIT_PCT] ?: 6.0).coerceIn(0.1, 100.0),
            dailyProfitLimitPct = (prefs[KEY_DAILY_PROFIT_LIMIT_PCT] ?: 6.0).coerceIn(0.1, 1000.0),
            weeklyLossLimitPct = (prefs[KEY_WEEKLY_LOSS_LIMIT_PCT] ?: 10.0).coerceIn(0.1, 100.0),
            weeklyProfitLimitPct = (prefs[KEY_WEEKLY_PROFIT_LIMIT_PCT] ?: 10.0).coerceIn(0.1, 1000.0),
            maxActiveFutures = (prefs[KEY_MAX_ACTIVE_FUTURES] ?: 3).coerceAtLeast(1),
            maxTradesPerDay = (prefs[KEY_MAX_TRADES_PER_DAY] ?: 2).coerceAtLeast(1),
            cooldownHoursAfterLosses = (prefs[KEY_COOLDOWN_HOURS_AFTER_LOSSES] ?: 2).coerceAtLeast(0),
            consecutiveLossesForCooldown = (prefs[KEY_CONSECUTIVE_LOSSES_FOR_COOLDOWN] ?: 2).coerceAtLeast(1),
            lastRiskLimitSavedAtMillis = (prefs[KEY_LAST_RISK_LIMIT_SAVED_AT] ?: 0L).coerceAtLeast(0L),
            scalpRiskPercent = (prefs[KEY_SCALP_RISK_PERCENT] ?: 1.0).coerceIn(0.1, 100.0),
            scalpLeverage = (prefs[KEY_SCALP_LEVERAGE] ?: 50.0).coerceIn(1.0, 200.0),
            scalpChecklistItems = decodeScalpChecklist(prefs[KEY_SCALP_CHECKLIST_ITEMS]),
            defaultMakerFeePct = (prefs[KEY_DEFAULT_MAKER_FEE_PCT] ?: 0.02).coerceIn(0.0, 5.0),
            defaultTakerFeePct = (prefs[KEY_DEFAULT_TAKER_FEE_PCT] ?: 0.05).coerceIn(0.0, 5.0),
            autoFillFeeOnClose = prefs[KEY_AUTO_FILL_FEE_ON_CLOSE] ?: true,
            appLanguage = lang,
            displayCurrency = curr,
            sessionTimezone = normalizeSessionTimezone(prefs[KEY_SESSION_TIMEZONE]),
            aiCoachStyle = normalizeAiCoachStyle(prefs[KEY_AI_COACH_STYLE])
        )
    }

    suspend fun restoreSettingsBackup(backup: AppSettingsBackup) {
        val normalizedLang = if (backup.appLanguage.equals("ID", ignoreCase = true)) "ID" else "EN"
        val normalizedCurrency = when (backup.displayCurrency.uppercase()) {
            "USDT" -> "USDT"
            "IDR" -> "IDR"
            else -> "USD"
        }
        val sanitizedChecklist = sanitizeScalpChecklist(backup.scalpChecklistItems)
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_RISK_PERCENT] = backup.defaultRiskPercent.coerceIn(0.1, 100.0)
            prefs[KEY_DAILY_LOSS_LIMIT_PCT] = backup.dailyLossLimitPct.coerceIn(0.1, 100.0)
            prefs[KEY_DAILY_PROFIT_LIMIT_PCT] = backup.dailyProfitLimitPct.coerceIn(0.1, 1000.0)
            prefs[KEY_WEEKLY_LOSS_LIMIT_PCT] = backup.weeklyLossLimitPct.coerceIn(0.1, 100.0)
            prefs[KEY_WEEKLY_PROFIT_LIMIT_PCT] = backup.weeklyProfitLimitPct.coerceIn(0.1, 1000.0)
            prefs[KEY_MAX_ACTIVE_FUTURES] = backup.maxActiveFutures.coerceAtLeast(1)
            prefs[KEY_MAX_TRADES_PER_DAY] = backup.maxTradesPerDay.coerceAtLeast(1)
            prefs[KEY_COOLDOWN_HOURS_AFTER_LOSSES] = backup.cooldownHoursAfterLosses.coerceAtLeast(0)
            prefs[KEY_CONSECUTIVE_LOSSES_FOR_COOLDOWN] = backup.consecutiveLossesForCooldown.coerceAtLeast(1)
            prefs[KEY_LAST_RISK_LIMIT_SAVED_AT] = backup.lastRiskLimitSavedAtMillis.coerceAtLeast(0L)

            prefs[KEY_SCALP_RISK_PERCENT] = backup.scalpRiskPercent.coerceIn(0.1, 100.0)
            prefs[KEY_SCALP_LEVERAGE] = backup.scalpLeverage.coerceIn(1.0, 200.0)
            prefs[KEY_SCALP_CHECKLIST_ITEMS] = encodeScalpChecklist(sanitizedChecklist)
            prefs[KEY_DEFAULT_MAKER_FEE_PCT] = backup.defaultMakerFeePct.coerceIn(0.0, 5.0)
            prefs[KEY_DEFAULT_TAKER_FEE_PCT] = backup.defaultTakerFeePct.coerceIn(0.0, 5.0)
            prefs[KEY_AUTO_FILL_FEE_ON_CLOSE] = backup.autoFillFeeOnClose

            prefs[KEY_APP_LANGUAGE] = normalizedLang
            prefs[KEY_DISPLAY_CURRENCY] = normalizedCurrency
            prefs[KEY_SESSION_TIMEZONE] = normalizeSessionTimezone(backup.sessionTimezone)
            prefs[KEY_AI_COACH_STYLE] = normalizeAiCoachStyle(backup.aiCoachStyle)
        }
    }

    suspend fun isSeeded(): Boolean {
        return context.dataStore.data.map { it[KEY_SEEDED] ?: false }.first()
    }

    suspend fun markSeeded() {
        context.dataStore.edit { prefs ->
            prefs[KEY_SEEDED] = true
        }
    }
}
