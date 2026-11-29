package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.data.AccountEntity
import com.example.data.CapitalTransactionEntity
import com.example.data.CapitalTxType
import com.example.data.MarketFilter
import com.example.data.MarketType
import com.example.data.RiskGuardrailSettings
import com.example.data.RuleCheckStatus
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

@Immutable
data class RiskGuardrailsState(
    val dailyPnlPercent: Double,
    val dailyPnlDollar: Double,
    val weeklyPnlPercent: Double,
    val weeklyPnlDollar: Double,
    val activeFuturesThisMonth: Int,
    val maxActiveFutures: Int = 3,
    val tradesToday: Int,
    val maxTradesPerDay: Int = 2,
    val dailyLossLimitPct: Double = 6.0,
    val dailyProfitLimitPct: Double = 6.0,
    val weeklyLossLimitPct: Double = 10.0,
    val weeklyProfitLimitPct: Double = 10.0,
    val consecutiveLosses: Int = 0,
    val consecutiveLossesForCooldown: Int = 2,
    val cooldownHoursAfterLosses: Int = 2,
    val cooldownEndTimeMillis: Long? = null,
    val cooldownRemainingMillis: Long = 0L,
    val alerts: List<String>
) {
    fun futureBlockReasons(
        isCooldownActive: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<String> = computeBlockReasons(
        includeMaxActiveFutures = true,
        isCooldownActive = isCooldownActive,
        nowMillis = nowMillis
    )

    fun spotBlockReasons(
        isCooldownActive: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<String> = computeBlockReasons(
        includeMaxActiveFutures = false,
        isCooldownActive = isCooldownActive,
        nowMillis = nowMillis
    )

    private fun computeBlockReasons(
        includeMaxActiveFutures: Boolean,
        isCooldownActive: Boolean,
        nowMillis: Long
    ): List<String> {
        val reasons = mutableListOf<String>()
        if (dailyPnlPercent <= -dailyLossLimitPct) {
            reasons.add("Daily Max Loss (-${AnalyticsEngine.formatLimitNumber(dailyLossLimitPct)}%) reached")
        }
        if (dailyPnlPercent >= dailyProfitLimitPct) {
            reasons.add("Daily Max Profit (+${AnalyticsEngine.formatLimitNumber(dailyProfitLimitPct)}%) reached")
        }
        if (weeklyPnlPercent <= -weeklyLossLimitPct) {
            reasons.add("Weekly Max Loss (-${AnalyticsEngine.formatLimitNumber(weeklyLossLimitPct)}%) reached")
        }
        if (weeklyPnlPercent >= weeklyProfitLimitPct) {
            reasons.add("Weekly Max Profit (+${AnalyticsEngine.formatLimitNumber(weeklyProfitLimitPct)}%) reached")
        }
        if (tradesToday >= maxTradesPerDay) {
            reasons.add("Max Trades / Day ($tradesToday/$maxTradesPerDay) reached")
        }
        if (includeMaxActiveFutures && activeFuturesThisMonth >= maxActiveFutures) {
            reasons.add("Max Active Futures ($activeFuturesThisMonth/$maxActiveFutures) reached")
        }
        if (isCooldownActive) {
            val remainingMs = cooldownEndTimeMillis?.let { (it - nowMillis).coerceAtLeast(0L) }
                ?: cooldownRemainingMillis.coerceAtLeast(0L)
            val countdownSuffix = if (remainingMs > 0L) {
                " · ${AnalyticsEngine.formatCooldownRemaining(remainingMs)} left"
            } else {
                ""
            }
            reasons.add("Consecutive-loss Cool-Down active ($consecutiveLosses losses$countdownSuffix)")
        }
        return reasons
    }
}

@Immutable
data class SummaryMetrics(
    val startingBalance: Double,
    val endingBalance: Double,
    val totalGainLoss: Double,
    val percentChange: Double,
    val totalDeposit: Double,
    val totalWithdrawal: Double
)

@Immutable
data class EquityPoint(
    val label: String,
    val timestamp: Long,
    val balance: Double,
    val deltaDollar: Double
)

@Immutable
data class MonthlyGainLossPoint(
    val monthLabel: String,
    val monthKey: String,
    val totalGain: Double,
    val totalLossAbs: Double
)

@Immutable
data class StrategyStat(
    val strategy: String,
    val netPnl: Double,
    val tradeCount: Int,
    val winRate: Double
)

@Immutable
data class TagPerformanceStat(
    val tag: String,
    val netPnl: Double,
    val tradeCount: Int,
    val winRate: Double
)

@Immutable
data class PairStat(
    val pair: String,
    val count: Int,
    val percentage: Double,
    val netPnl: Double
)

@Immutable
data class CategoryPerformanceStat(
    val label: String,
    val tradeCount: Int,
    val winRate: Double,
    val netPnl: Double
)

enum class TradingSession(
    val label: String,
    val utcWindow: String,
    val startUtcHour: Int,
    val endUtcHour: Int
) {
    ASIA("Asia", "00:00–07:59 UTC", 0, 7),
    LONDON("London", "08:00–12:59 UTC", 8, 12),
    NEW_YORK("New York", "13:00–20:59 UTC", 13, 20),
    LATE_OFF_SESSION("Late / Off-Session", "21:00–23:59 UTC", 21, 23);

    companion object {
        fun fromUtcHour(hourUtc: Int): TradingSession = when (hourUtc) {
            in 0..7 -> ASIA
            in 8..12 -> LONDON
            in 13..20 -> NEW_YORK
            else -> LATE_OFF_SESSION
        }
    }
}

@Immutable
data class SessionPerformanceStat(
    val session: TradingSession,
    val label: String,
    val utcWindow: String,
    val tradeCount: Int,
    val winRate: Double,
    val netPnl: Double
)

@Immutable
data class DayPnlCell(
    val dayOfMonth: Int,
    val pnlDollar: Double,
    val tradeCount: Int
)

@Immutable
data class DetailedStatistics(
    // Left Column (Trade Activity)
    val totalTrades: Int,
    val wins: Int,
    val losses: Int,
    val breakevens: Int,
    val openTrades: Int,
    val longTrades: Int,
    val shortTrades: Int,
    val mostUsedStrategy: String,
    val mostUsedPair: String,
    // Right Column (Performance & Risk)
    val avgWin: Double,
    val largestWin: Double,
    val longestWinStreak: Int,
    val avgLoss: Double,
    val largestLoss: Double,
    val longestLoseStreak: Int,
    val maxDrawdownDollar: Double,
    val maxDrawdownPercent: Double,
    val winRatePercent: Double,
    val avgTimeInTradesFormatted: String,
    // Institutional Risk-Adjusted Metrics
    val profitFactor: Double = 0.0,
    val expectancyDollar: Double = 0.0,
    val expectancyR: Double = 0.0,
    val avgRiskRewardRealized: Double = 0.0,
    val longWinRatePercent: Double = 0.0,
    val shortWinRatePercent: Double = 0.0
)

@Immutable
data class RecapAnalytics(
    val summary: SummaryMetrics,
    val equityCurve: List<EquityPoint>,
    val monthlyGainLoss: List<MonthlyGainLossPoint>,
    val strategyBreakdown: List<StrategyStat>,
    val pairBreakdown: List<PairStat>,
    val ruleDisciplineStats: List<CategoryPerformanceStat>,
    val emotionBeforeStats: List<CategoryPerformanceStat>,
    val sessionPerformanceStats: List<SessionPerformanceStat>,
    val statistics: DetailedStatistics,
    val tagBreakdown: List<TagPerformanceStat> = emptyList()
)

object AnalyticsEngine {

    const val RISK_LIMIT_EDIT_LOCK_MILLIS: Long = 24L * 3_600_000L

    fun riskLimitEditLockRemainingMillis(
        lastSavedAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (lastSavedAtMillis <= 0L) return 0L
        return (lastSavedAtMillis + RISK_LIMIT_EDIT_LOCK_MILLIS - nowMillis).coerceAtLeast(0L)
    }

    fun isRiskLimitEditLocked(
        lastSavedAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = riskLimitEditLockRemainingMillis(lastSavedAtMillis, nowMillis) > 0L

    fun formatLockCountdown(remainingMillis: Long): String {
        val safeMillis = remainingMillis.coerceAtLeast(0L)
        if (safeMillis == 0L) return "0m"
        val totalMinutes = ((safeMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h 0m"
            else -> "${minutes}m"
        }
    }

    fun formatCooldownRemaining(remainingMillis: Long): String {
        val totalSec = (remainingMillis.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%dm %02ds", minutes, seconds)
        }
    }

    fun computeAccountCurrentBalance(
        account: AccountEntity,
        transactions: List<CapitalTransactionEntity>,
        trades: List<TradeEntity>
    ): Double {
        val accTxs = transactions.filter { it.accountId == account.id }
        val deposits = accTxs.filter { it.type == CapitalTxType.DEPOSIT.name }.sumOf { it.amount }
        val withdrawals = accTxs.filter { it.type == CapitalTxType.WITHDRAWAL.name }.sumOf { it.amount }
        val realizedPnl = trades.filter {
            it.accountId == account.id && it.status != TradeStatus.RUN.name
        }.sumOf { it.pnlDollar }
        return account.startingBalance + deposits - withdrawals + realizedPnl
    }

    fun computeGuardrails(
        accounts: List<AccountEntity>,
        transactions: List<CapitalTransactionEntity>,
        trades: List<TradeEntity>,
        settings: RiskGuardrailSettings = RiskGuardrailSettings(),
        nowMillis: Long = System.currentTimeMillis()
    ): RiskGuardrailsState {
        val totalBaseEquity = accounts.sumOf { acc ->
            computeAccountCurrentBalance(acc, transactions, trades)
        }.takeIf { it > 0.0 } ?: accounts.sumOf { it.startingBalance }.takeIf { it > 0.0 } ?: 10000.0

        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val startOfDay = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startOfWeek = (now.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis > now.timeInMillis) add(Calendar.WEEK_OF_YEAR, -1)
        }.timeInMillis

        val startOfMonth = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val tradesToday = trades.count { it.openTimeMillis >= startOfDay }
        val activeFuturesThisMonth = trades.count {
            it.marketType == MarketType.FUTURE.name &&
                it.status == TradeStatus.RUN.name &&
                it.openTimeMillis >= startOfMonth
        }

        val dailyClosedPnl = trades.filter {
            it.status != TradeStatus.RUN.name && (it.closeTimeMillis ?: it.openTimeMillis) >= startOfDay
        }.sumOf { it.pnlDollar }

        val weeklyClosedPnl = trades.filter {
            it.status != TradeStatus.RUN.name && (it.closeTimeMillis ?: it.openTimeMillis) >= startOfWeek
        }.sumOf { it.pnlDollar }

        val dailyBase = (totalBaseEquity - dailyClosedPnl).takeIf { it > 0.0 } ?: totalBaseEquity
        val weeklyBase = (totalBaseEquity - weeklyClosedPnl).takeIf { it > 0.0 } ?: totalBaseEquity

        val dailyPct = (dailyClosedPnl / dailyBase) * 100.0
        val weeklyPct = (weeklyClosedPnl / weeklyBase) * 100.0

        val dailyLossLimit = settings.dailyLossLimitPct.coerceAtLeast(0.1)
        val dailyProfitLimit = settings.dailyProfitLimitPct.coerceAtLeast(0.1)
        val weeklyLossLimit = settings.weeklyLossLimitPct.coerceAtLeast(0.1)
        val weeklyProfitLimit = settings.weeklyProfitLimitPct.coerceAtLeast(0.1)
        val maxActiveFutures = settings.maxActiveFutures.coerceAtLeast(1)
        val maxTradesPerDay = settings.maxTradesPerDay.coerceAtLeast(1)

        val alerts = mutableListOf<String>()
        if (dailyPct <= -dailyLossLimit) {
            alerts.add("BREACHED: Daily Max Loss (-${formatLimitNumber(dailyLossLimit)}%) hit. Stop trading today!")
        } else if (dailyPct <= -(dailyLossLimit * 0.7)) {
            alerts.add("WARNING: Approaching Daily Max Loss limit (-${formatLimitNumber(dailyLossLimit)}%).")
        }

        if (dailyPct >= dailyProfitLimit) {
            alerts.add("TARGET HIT: Daily Max Profit (+${formatLimitNumber(dailyProfitLimit)}%) reached. Lock gains and step away!")
        } else if (dailyPct >= dailyProfitLimit * 0.75) {
            alerts.add("NOTICE: Approaching Daily Profit cap (+${formatLimitNumber(dailyProfitLimit)}%).")
        }

        if (weeklyPct <= -weeklyLossLimit) {
            alerts.add("BREACHED: Weekly Max Loss (-${formatLimitNumber(weeklyLossLimit)}%) hit. Pause until next week!")
        } else if (weeklyPct <= -(weeklyLossLimit * 0.7)) {
            alerts.add("WARNING: Approaching Weekly Max Loss (-${formatLimitNumber(weeklyLossLimit)}%).")
        }

        if (weeklyPct >= weeklyProfitLimit) {
            alerts.add("TARGET HIT: Weekly Profit cap (+${formatLimitNumber(weeklyProfitLimit)}%) reached. Take days off!")
        }

        if (activeFuturesThisMonth >= maxActiveFutures) {
            alerts.add("LIMIT REACHED: Max $maxActiveFutures active Futures positions open this month.")
        }
        if (tradesToday >= maxTradesPerDay) {
            alerts.add("LIMIT REACHED: Max $maxTradesPerDay trades per day taken. No more entries today!")
        }

        // Automatic Consecutive-Loss Cool-Down Detection
        val closedTradesDesc = trades
            .filter { it.status != TradeStatus.RUN.name }
            .sortedByDescending { it.closeTimeMillis ?: it.openTimeMillis }

        val consecutiveLosses = closedTradesDesc.takeWhile { isLoss(it) }.size
        val cooldownThreshold = settings.consecutiveLossesForCooldown.coerceAtLeast(1)
        val cooldownHours = settings.cooldownHoursAfterLosses.coerceAtLeast(0)

        var cooldownEndTimeMillis: Long? = null
        var cooldownRemainingMillis = 0L
        if (cooldownHours > 0 && consecutiveLosses >= cooldownThreshold && closedTradesDesc.isNotEmpty()) {
            val latestLossClose = closedTradesDesc.first().closeTimeMillis ?: closedTradesDesc.first().openTimeMillis
            val endMillis = latestLossClose + cooldownHours * 3_600_000L
            val remaining = (endMillis - nowMillis).coerceAtLeast(0L)
            if (remaining > 0L) {
                cooldownEndTimeMillis = endMillis
                cooldownRemainingMillis = remaining
            }
        }

        return RiskGuardrailsState(
            dailyPnlPercent = dailyPct,
            dailyPnlDollar = dailyClosedPnl,
            weeklyPnlPercent = weeklyPct,
            weeklyPnlDollar = weeklyClosedPnl,
            activeFuturesThisMonth = activeFuturesThisMonth,
            maxActiveFutures = maxActiveFutures,
            tradesToday = tradesToday,
            maxTradesPerDay = maxTradesPerDay,
            dailyLossLimitPct = dailyLossLimit,
            dailyProfitLimitPct = dailyProfitLimit,
            weeklyLossLimitPct = weeklyLossLimit,
            weeklyProfitLimitPct = weeklyProfitLimit,
            consecutiveLosses = consecutiveLosses,
            consecutiveLossesForCooldown = cooldownThreshold,
            cooldownHoursAfterLosses = cooldownHours,
            cooldownEndTimeMillis = cooldownEndTimeMillis,
            cooldownRemainingMillis = cooldownRemainingMillis,
            alerts = alerts
        )
    }

    fun computeRecap(
        accounts: List<AccountEntity>,
        transactions: List<CapitalTransactionEntity>,
        allTrades: List<TradeEntity>,
        selectedAccountId: Long?, // null = All Accounts
        marketFilter: MarketFilter,
        startMillis: Long?,
        endMillis: Long?,
        selectedTags: Set<String> = emptySet()
    ): RecapAnalytics {
        val scopedAccounts = if (selectedAccountId == null) accounts else accounts.filter { it.id == selectedAccountId }
        val scopedAccountIds = scopedAccounts.map { it.id }.toSet()
        val isTagFiltered = selectedTags.isNotEmpty()

        val scopedTxsAll = transactions.filter { it.accountId in scopedAccountIds }
        val scopedTradesAll = allTrades.filter { t ->
            t.accountId in scopedAccountIds &&
                when (marketFilter) {
                    MarketFilter.ALL -> true
                    MarketFilter.FUTURE -> t.marketType == MarketType.FUTURE.name
                    MarketFilter.SPOT -> t.marketType == MarketType.SPOT.name
                } &&
                t.hasAnyTag(selectedTags)
        }

        // Balance before startMillis contributes to effective starting balance for filtered period
        val priorPnl = if (startMillis != null) {
            scopedTradesAll.filter { it.status != TradeStatus.RUN.name && (it.closeTimeMillis ?: it.openTimeMillis) < startMillis }
                .sumOf { it.pnlDollar }
        } else 0.0

        val priorDeposits = if (startMillis != null && !isTagFiltered) {
            scopedTxsAll.filter { it.type == CapitalTxType.DEPOSIT.name && it.timestamp < startMillis }.sumOf { it.amount }
        } else 0.0

        val priorWithdrawals = if (startMillis != null && !isTagFiltered) {
            scopedTxsAll.filter { it.type == CapitalTxType.WITHDRAWAL.name && it.timestamp < startMillis }.sumOf { it.amount }
        } else 0.0

        val startingBalance = scopedAccounts.sumOf { it.startingBalance } + priorPnl + priorDeposits - priorWithdrawals

        val filteredTxs = if (isTagFiltered) {
            emptyList()
        } else {
            scopedTxsAll.filter { tx ->
                (startMillis == null || tx.timestamp >= startMillis) &&
                    (endMillis == null || tx.timestamp <= endMillis)
            }
        }
        val totalDeposit = filteredTxs.filter { it.type == CapitalTxType.DEPOSIT.name }.sumOf { it.amount }
        val totalWithdrawal = filteredTxs.filter { it.type == CapitalTxType.WITHDRAWAL.name }.sumOf { it.amount }

        val filteredTrades = scopedTradesAll.filter { t ->
            val refTime = t.openTimeMillis
            (startMillis == null || refTime >= startMillis) &&
                (endMillis == null || refTime <= endMillis)
        }

        val closedTrades = filteredTrades
            .filter { it.status != TradeStatus.RUN.name }
            .sortedBy { it.closeTimeMillis ?: it.openTimeMillis }

        val totalGainLoss = closedTrades.sumOf { it.pnlDollar }
        val endingBalance = startingBalance + totalDeposit - totalWithdrawal + totalGainLoss
        val denom = (startingBalance + totalDeposit).takeIf { it > 0.0 } ?: 1.0
        val percentChange = (totalGainLoss / denom) * 100.0

        val summary = SummaryMetrics(
            startingBalance = startingBalance,
            endingBalance = endingBalance,
            totalGainLoss = totalGainLoss,
            percentChange = percentChange,
            totalDeposit = totalDeposit,
            totalWithdrawal = totalWithdrawal
        )

        // 1. Equity Curve
        val spanDays = if (startMillis != null && endMillis != null) {
            ((endMillis - startMillis) / 86_400_000L).coerceAtLeast(1L)
        } else {
            val minT = closedTrades.minOfOrNull { it.closeTimeMillis ?: it.openTimeMillis } ?: System.currentTimeMillis()
            val maxT = closedTrades.maxOfOrNull { it.closeTimeMillis ?: it.openTimeMillis } ?: System.currentTimeMillis()
            ((maxT - minT) / 86_400_000L).coerceAtLeast(1L)
        }

        val dateFmt = when {
            spanDays <= 45 -> SimpleDateFormat("dd MMM", Locale.US)
            spanDays <= 400 -> SimpleDateFormat("MMM yy", Locale.US)
            else -> SimpleDateFormat("yyyy", Locale.US)
        }

        val equityPoints = mutableListOf<EquityPoint>()
        var runningBalance = startingBalance
        equityPoints.add(EquityPoint("Start", startMillis ?: (closedTrades.firstOrNull()?.openTimeMillis ?: System.currentTimeMillis()), runningBalance, 0.0))

        // Merge closed trades & capital transactions chronologically
        data class LedgerEvent(val time: Long, val delta: Double)
        val events = buildList {
            closedTrades.forEach { add(LedgerEvent(it.closeTimeMillis ?: it.openTimeMillis, it.pnlDollar)) }
            filteredTxs.forEach {
                val signed = if (it.type == CapitalTxType.DEPOSIT.name) it.amount else -it.amount
                add(LedgerEvent(it.timestamp, signed))
            }
        }.sortedBy { it.time }

        events.forEach { ev ->
            runningBalance += ev.delta
            equityPoints.add(
                EquityPoint(
                    label = dateFmt.format(Date(ev.time)),
                    timestamp = ev.time,
                    balance = runningBalance,
                    deltaDollar = ev.delta
                )
            )
        }

        // 2. Monthly Gain vs Loss Grouped Bars
        val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthLabelFmt = SimpleDateFormat("MMM", Locale.US)
        val byMonth = closedTrades.groupBy { monthKeyFmt.format(Date(it.closeTimeMillis ?: it.openTimeMillis)) }
        val monthlyGainLoss = byMonth.entries.sortedBy { it.key }.map { (key, list) ->
            val sampleDate = Date(list.first().closeTimeMillis ?: list.first().openTimeMillis)
            val gain = list.filter { it.pnlDollar > 0.0 }.sumOf { it.pnlDollar }
            val lossAbs = abs(list.filter { it.pnlDollar < 0.0 }.sumOf { it.pnlDollar })
            MonthlyGainLossPoint(
                monthLabel = monthLabelFmt.format(sampleDate),
                monthKey = key,
                totalGain = gain,
                totalLossAbs = lossAbs
            )
        }

        // 3. Strategy Breakdown
        val strategyBreakdown = filteredTrades
            .groupBy { it.strategy.ifBlank { "Unspecified" } }
            .map { (strat, list) ->
                val closed = list.filter { it.status != TradeStatus.RUN.name }
                val w = closed.count { isWin(it) }
                val l = closed.count { isLoss(it) }
                val wr = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else 0.0
                StrategyStat(
                    strategy = strat,
                    netPnl = closed.sumOf { it.pnlDollar },
                    tradeCount = list.size,
                    winRate = wr
                )
            }
            .sortedByDescending { it.netPnl }

        // 3B. Custom Tag Breakdown
        val tagDisplayNames = LinkedHashMap<String, String>()
        val tradesByTagKey = LinkedHashMap<String, MutableList<TradeEntity>>()
        filteredTrades.forEach { trade ->
            trade.tagList().forEach { tagLabel ->
                val key = tagLabel.lowercase(Locale.US)
                tagDisplayNames.putIfAbsent(key, tagLabel)
                tradesByTagKey.getOrPut(key) { mutableListOf() }.add(trade)
            }
        }
        val tagBreakdown = tradesByTagKey.map { (key, list) ->
            val closed = list.filter { it.status != TradeStatus.RUN.name }
            val w = closed.count { isWin(it) }
            val l = closed.count { isLoss(it) }
            val wr = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else 0.0
            TagPerformanceStat(
                tag = tagDisplayNames[key] ?: key,
                netPnl = closed.sumOf { it.pnlDollar },
                tradeCount = list.size,
                winRate = wr
            )
        }.sortedByDescending { it.netPnl }

        // 4. Pair Breakdown
        val totalFilteredCount = filteredTrades.size.coerceAtLeast(1)
        val pairBreakdown = filteredTrades
            .groupBy { it.pair.uppercase(Locale.US).ifBlank { "UNKNOWN" } }
            .map { (pair, list) ->
                PairStat(
                    pair = pair,
                    count = list.size,
                    percentage = (list.size.toDouble() / totalFilteredCount) * 100.0,
                    netPnl = list.filter { it.status != TradeStatus.RUN.name }.sumOf { it.pnlDollar }
                )
            }
            .sortedByDescending { it.count }

        // 5. Rule Discipline & Emotion Before Stats
        val ruleDisciplineStats = RuleCheckStatus.entries.map { status ->
            val matching = closedTrades.filter { RuleCheckStatus.fromString(it.ruleCheck) == status }
            val w = matching.count { isWin(it) }
            val l = matching.count { isLoss(it) }
            CategoryPerformanceStat(
                label = status.label,
                tradeCount = matching.size,
                winRate = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else 0.0,
                netPnl = matching.sumOf { it.pnlDollar }
            )
        }

        val emotionBeforeStats = closedTrades
            .groupBy { it.emotionBefore.ifBlank { "Unspecified" } }
            .map { (emo, matching) ->
                val w = matching.count { isWin(it) }
                val l = matching.count { isLoss(it) }
                CategoryPerformanceStat(
                    label = emo,
                    tradeCount = matching.size,
                    winRate = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else 0.0,
                    netPnl = matching.sumOf { it.pnlDollar }
                )
            }
            .sortedByDescending { it.tradeCount }

        // 5B. Trading Session Performance Breakdown (UTC openTimeMillis)
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val closedBySession = closedTrades.groupBy { trade ->
            utcCal.timeInMillis = trade.openTimeMillis
            TradingSession.fromUtcHour(utcCal.get(Calendar.HOUR_OF_DAY))
        }
        val sessionPerformanceStats = TradingSession.entries.map { session ->
            val matching = closedBySession[session].orEmpty()
            val w = matching.count { isWin(it) }
            val l = matching.count { isLoss(it) }
            SessionPerformanceStat(
                session = session,
                label = session.label,
                utcWindow = session.utcWindow,
                tradeCount = matching.size,
                winRate = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else 0.0,
                netPnl = matching.sumOf { it.pnlDollar }
            )
        }

        // 6. Detailed Statistics (2-Column)
        val winTrades = closedTrades.filter { isWin(it) }
        val lossTrades = closedTrades.filter { isLoss(it) }
        val bepTrades = closedTrades.filter { isBreakeven(it) }
        val openCount = filteredTrades.count { it.status == TradeStatus.RUN.name }
        val longCount = filteredTrades.count { it.side == TradeSide.LONG.name }
        val shortCount = filteredTrades.count { it.side == TradeSide.SHORT.name }

        val mostUsedStrategy = strategyBreakdown.maxByOrNull { it.tradeCount }?.strategy ?: "—"
        val mostUsedPair = pairBreakdown.firstOrNull()?.pair ?: "—"

        val avgWin = if (winTrades.isNotEmpty()) winTrades.map { it.pnlDollar }.average() else 0.0
        val largestWin = winTrades.maxOfOrNull { it.pnlDollar } ?: 0.0
        val avgLoss = if (lossTrades.isNotEmpty()) lossTrades.map { it.pnlDollar }.average() else 0.0
        val largestLoss = lossTrades.minOfOrNull { it.pnlDollar } ?: 0.0

        val grossWinningPnl = winTrades.sumOf { it.pnlDollar.coerceAtLeast(0.0) }
        val grossLosingPnlAbs = abs(lossTrades.sumOf { it.pnlDollar.coerceAtMost(0.0) })
        val profitFactor = when {
            grossLosingPnlAbs > 0.0 -> grossWinningPnl / grossLosingPnlAbs
            grossWinningPnl > 0.0 -> Double.POSITIVE_INFINITY
            else -> 0.0
        }

        val expectancyDollar = if (closedTrades.isNotEmpty()) {
            closedTrades.map { it.pnlDollar }.average()
        } else 0.0

        val expectancyR = if (closedTrades.isNotEmpty()) {
            closedTrades.map { it.pnlRMultiple }.average()
        } else 0.0

        val avgLossAbs = abs(avgLoss)
        val avgRiskRewardRealized = when {
            avgLossAbs > 0.0 -> avgWin / avgLossAbs
            avgWin > 0.0 -> Double.POSITIVE_INFINITY
            else -> 0.0
        }

        val longClosed = closedTrades.filter { it.side == TradeSide.LONG.name }
        val longWins = longClosed.count { isWin(it) }
        val longLosses = longClosed.count { isLoss(it) }
        val longWinRatePercent = if (longWins + longLosses > 0) {
            (longWins.toDouble() / (longWins + longLosses)) * 100.0
        } else 0.0

        val shortClosed = closedTrades.filter { it.side == TradeSide.SHORT.name }
        val shortWins = shortClosed.count { isWin(it) }
        val shortLosses = shortClosed.count { isLoss(it) }
        val shortWinRatePercent = if (shortWins + shortLosses > 0) {
            (shortWins.toDouble() / (shortWins + shortLosses)) * 100.0
        } else 0.0

        var maxWinStreak = 0
        var curWinStreak = 0
        var maxLoseStreak = 0
        var curLoseStreak = 0
        closedTrades.forEach { t ->
            when {
                isWin(t) -> {
                    curWinStreak++
                    curLoseStreak = 0
                    if (curWinStreak > maxWinStreak) maxWinStreak = curWinStreak
                }
                isLoss(t) -> {
                    curLoseStreak++
                    curWinStreak = 0
                    if (curLoseStreak > maxLoseStreak) maxLoseStreak = curLoseStreak
                }
                else -> {
                    curWinStreak = 0
                    curLoseStreak = 0
                }
            }
        }

        // Max Drawdown from peak equity
        var peakEquity = startingBalance.coerceAtLeast(1.0)
        var equityCursor = startingBalance
        var maxDdDollar = 0.0
        var maxDdPct = 0.0
        closedTrades.forEach { t ->
            equityCursor += t.pnlDollar
            if (equityCursor > peakEquity) {
                peakEquity = equityCursor
            }
            val ddDollar = peakEquity - equityCursor
            val ddPct = if (peakEquity > 0.0) (ddDollar / peakEquity) * 100.0 else 0.0
            if (ddDollar > maxDdDollar) maxDdDollar = ddDollar
            if (ddPct > maxDdPct) maxDdPct = ddPct
        }

        val winRate = if (winTrades.size + lossTrades.size > 0) {
            (winTrades.size.toDouble() / (winTrades.size + lossTrades.size)) * 100.0
        } else 0.0

        val durations = closedTrades.mapNotNull { t ->
            val close = t.closeTimeMillis
            if (close != null && close > t.openTimeMillis) close - t.openTimeMillis else null
        }
        val avgDurationMs = if (durations.isNotEmpty()) durations.average().toLong() else 0L

        val statistics = DetailedStatistics(
            totalTrades = filteredTrades.size,
            wins = winTrades.size,
            losses = lossTrades.size,
            breakevens = bepTrades.size,
            openTrades = openCount,
            longTrades = longCount,
            shortTrades = shortCount,
            mostUsedStrategy = mostUsedStrategy,
            mostUsedPair = mostUsedPair,
            avgWin = avgWin,
            largestWin = largestWin,
            longestWinStreak = maxWinStreak,
            avgLoss = avgLoss,
            largestLoss = largestLoss,
            longestLoseStreak = maxLoseStreak,
            maxDrawdownDollar = maxDdDollar,
            maxDrawdownPercent = maxDdPct,
            winRatePercent = winRate,
            avgTimeInTradesFormatted = formatDuration(avgDurationMs),
            profitFactor = profitFactor,
            expectancyDollar = expectancyDollar,
            expectancyR = expectancyR,
            avgRiskRewardRealized = avgRiskRewardRealized,
            longWinRatePercent = longWinRatePercent,
            shortWinRatePercent = shortWinRatePercent
        )

        return RecapAnalytics(
            summary = summary,
            equityCurve = equityPoints,
            monthlyGainLoss = monthlyGainLoss,
            strategyBreakdown = strategyBreakdown,
            pairBreakdown = pairBreakdown,
            ruleDisciplineStats = ruleDisciplineStats,
            emotionBeforeStats = emotionBeforeStats,
            sessionPerformanceStats = sessionPerformanceStats,
            statistics = statistics,
            tagBreakdown = tagBreakdown
        )
    }

    fun computeCalendarHeatmap(
        trades: List<TradeEntity>,
        selectedAccountId: Long?,
        marketFilter: MarketFilter,
        year: Int,
        monthZeroBased: Int,
        selectedTags: Set<String> = emptySet()
    ): Map<Int, DayPnlCell> {
        val cal = Calendar.getInstance()
        val map = mutableMapOf<Int, MutableList<TradeEntity>>()
        trades.forEach { t ->
            if (t.status == TradeStatus.RUN.name) return@forEach
            if (selectedAccountId != null && t.accountId != selectedAccountId) return@forEach
            val marketMatch = when (marketFilter) {
                MarketFilter.ALL -> true
                MarketFilter.FUTURE -> t.marketType == MarketType.FUTURE.name
                MarketFilter.SPOT -> t.marketType == MarketType.SPOT.name
            }
            if (!marketMatch) return@forEach
            if (!t.hasAnyTag(selectedTags)) return@forEach

            cal.timeInMillis = t.closeTimeMillis ?: t.openTimeMillis
            if (cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased) {
                val day = cal.get(Calendar.DAY_OF_MONTH)
                map.getOrPut(day) { mutableListOf() }.add(t)
            }
        }
        return map.mapValues { (day, list) ->
            DayPnlCell(
                dayOfMonth = day,
                pnlDollar = list.sumOf { it.pnlDollar },
                tradeCount = list.size
            )
        }
    }

    private fun isWin(t: TradeEntity): Boolean =
        t.status == TradeStatus.TP.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar > 0.0)

    private fun isLoss(t: TradeEntity): Boolean =
        t.status == TradeStatus.SL.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar < 0.0)

    private fun isBreakeven(t: TradeEntity): Boolean =
        t.status == TradeStatus.BEP.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar == 0.0)

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "—"
        val totalMinutes = durationMs / 60_000L
        val days = totalMinutes / (60 * 24)
        val hours = (totalMinutes % (60 * 24)) / 60
        val mins = totalMinutes % 60
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }

    fun formatCountdown(remainingMs: Long): String {
        val totalSeconds = (remainingMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val mins = (totalSeconds % 3600L) / 60L
        val secs = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    }

    fun formatLimitNumber(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }
}
