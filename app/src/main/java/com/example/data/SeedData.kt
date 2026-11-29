package com.example.data

import java.util.Calendar

object SeedData {
    val defaultRules = listOf(
        "Analyze BTC before any other coin (Correlation)",
        "Risk-to-Reward (R:R) approximately 1:3",
        "Not stressed / calm mindset",
        "Stop Loss (SL) placed at structural Low/High",
        "Do not cut position without a valid reason",
        "Do not trade when Funding Rate is high",
        "Multi-timeframe check: Daily, 4H, 1H, 15M",
        "Entry at POI inside Fibonacci area (Limit Order)",
        "Max 3 active Futures positions (Per Month)"
    )

    val defaultSpotRules = listOf(
        "Analyze BTC trend & dominance before buying (Correlation)",
        "Daily / 4H key support or high-timeframe POI confirmed",
        "Calm, patient mindset — no chasing green candles or FOMO",
        "Clear invalidation / Stop Loss level defined before entry",
        "Proper Spot position sizing & tranche plan (no over-allocation)"
    )

    val defaultStrategies = listOf(
        "Retracement",
        "Golden Ratio FIB",
        "Breakout",
        "Deviation",
        "Order Block"
    )

    val defaultTags = listOf(
        "Trend Following",
        "Mean Reversion",
        "Liquidity Sweep",
        "Breakout",
        "High Conviction",
        "Scalp"
    )

    fun createDummyTrades(mainAccountId: Long): List<TradeEntity> {
        val now = System.currentTimeMillis()
        fun offsetDate(monthsAgo: Int, daysOffset: Int, hour: Int = 10): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            cal.add(Calendar.MONTH, -monthsAgo)
            cal.add(Calendar.DAY_OF_MONTH, daysOffset)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, 15)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            // Keep timestamps not in the future
            return minOf(cal.timeInMillis, now - 3600_000L)
        }

        val t1Open = offsetDate(monthsAgo = 3, daysOffset = -2, hour = 9)
        val t1Close = t1Open + 18L * 3600_000L // 18h

        val t2Open = offsetDate(monthsAgo = 2, daysOffset = 1, hour = 14)
        val t2Close = t2Open + 6L * 3600_000L // 6h

        val t3Open = offsetDate(monthsAgo = 1, daysOffset = -3, hour = 11)
        val t3Close = t3Open + 28L * 3600_000L // 1d 4h

        val t4Open = offsetDate(monthsAgo = 0, daysOffset = -5, hour = 8)
        val t4Close = t4Open + 15L * 3600_000L // 15h

        val t5Open = now - 3L * 3600_000L // Opened 3 hours ago today (counts toward Daily + Active Futures limit!)

        val t6Open = offsetDate(monthsAgo = 0, daysOffset = -9, hour = 13)
        val t6Close = t6Open + 52L * 3600_000L // 2d 4h

        return listOf(
            // #1 Future - BTCUSDT.P Win (+3.0R, +$600)
            TradeEntity(
                tradeNumber = 1,
                marketType = MarketType.FUTURE.name,
                accountId = mainAccountId,
                openTimeMillis = t1Open,
                closeTimeMillis = t1Close,
                pair = "BTCUSDT.P",
                side = TradeSide.LONG.name,
                strategy = "Golden Ratio FIB",
                accountBalanceAtEntry = 10000.0,
                riskPercent = 2.0,
                entryPrice = 62400.0,
                stopLossPrice = 61152.0,
                takeProfitPrice = 66144.0,
                leverage = 5.0,
                reasonBefore = "4H bullish structure intact, limit order filled cleanly at 0.618 Golden Ratio POI with low funding.",
                emotionBefore = "Calm",
                ruleCheck = RuleCheckStatus.FULL.name,
                status = TradeStatus.TP.name,
                pnlDollar = 600.0,
                pnlRMultiple = 3.0,
                pnlPercent = 6.0,
                emotionAfter = "Satisfied",
                grade = 9,
                lessonLearned = "Patience waiting for the limit fill at 0.618 delivered a stress-free 3R target.",
                chartLink = "https://www.tradingview.com/chart/",
                isDummy = true,
                tags = "Trend Following,High Conviction"
            ),
            // #2 Future - ETHUSDT.P Loss (-1.0R, -$212)
            TradeEntity(
                tradeNumber = 2,
                marketType = MarketType.FUTURE.name,
                accountId = mainAccountId,
                openTimeMillis = t2Open,
                closeTimeMillis = t2Close,
                pair = "ETHUSDT.P",
                side = TradeSide.SHORT.name,
                strategy = "Retracement",
                accountBalanceAtEntry = 10600.0,
                riskPercent = 2.0,
                entryPrice = 3180.0,
                stopLossPrice = 3243.6,
                takeProfitPrice = 2989.2,
                leverage = 5.0,
                reasonBefore = "Shorting mid-range resistance after sharp bounce; BTC looked slightly strong on 1H.",
                emotionBefore = "FOMO",
                ruleCheck = RuleCheckStatus.PARTIAL.name,
                status = TradeStatus.SL.name,
                pnlDollar = -212.0,
                pnlRMultiple = -1.0,
                pnlPercent = -2.0,
                emotionAfter = "Slightly Disappointed",
                grade = 5,
                lessonLearned = "Never short an altcoin when BTC correlation is still printing higher lows.",
                chartLink = "https://www.tradingview.com/chart/",
                isDummy = true,
                tags = "Mean Reversion"
            ),
            // #3 Future - 1000PEPE Win (+3.2R, +$665)
            TradeEntity(
                tradeNumber = 3,
                marketType = MarketType.FUTURE.name,
                accountId = mainAccountId,
                openTimeMillis = t3Open,
                closeTimeMillis = t3Close,
                pair = "1000PEPE",
                side = TradeSide.LONG.name,
                strategy = "Deviation",
                accountBalanceAtEntry = 10388.0,
                riskPercent = 2.0,
                entryPrice = 0.01120,
                stopLossPrice = 0.01085,
                takeProfitPrice = 0.01232,
                leverage = 5.0,
                reasonBefore = "Range low liquidity sweep and reclaim on 1H + 15M MSS confirmation while BTC held daily support.",
                emotionBefore = "Calm",
                ruleCheck = RuleCheckStatus.FULL.name,
                status = TradeStatus.TP.name,
                pnlDollar = 665.0,
                pnlRMultiple = 3.2,
                pnlPercent = 6.4,
                emotionAfter = "Satisfied",
                grade = 9,
                lessonLearned = "Range deviations with strict 2% sizing compound equity rapidly without stress.",
                chartLink = "https://www.tradingview.com/chart/",
                isDummy = true,
                tags = "Mean Reversion,Liquidity Sweep"
            ),
            // #4 Future - HYPE Win (+2.8R, +$619)
            TradeEntity(
                tradeNumber = 4,
                marketType = MarketType.FUTURE.name,
                accountId = mainAccountId,
                openTimeMillis = t4Open,
                closeTimeMillis = t4Close,
                pair = "HYPE",
                side = TradeSide.LONG.name,
                strategy = "Golden Ratio FIB",
                accountBalanceAtEntry = 11053.0,
                riskPercent = 2.0,
                entryPrice = 24.50,
                stopLossPrice = 23.60,
                takeProfitPrice = 27.02,
                leverage = 5.0,
                reasonBefore = "Strong relative strength leader pulling back into 4H Order Block overlapping 0.65 Fibonacci.",
                emotionBefore = "Calm",
                ruleCheck = RuleCheckStatus.FULL.name,
                status = TradeStatus.TP.name,
                pnlDollar = 619.0,
                pnlRMultiple = 2.8,
                pnlPercent = 5.6,
                emotionAfter = "Neutral",
                grade = 8,
                lessonLearned = "Trading top relative-strength altcoins on 4H pullbacks offers clean follow-through.",
                chartLink = "https://www.tradingview.com/chart/",
                isDummy = true,
                tags = "Trend Following,High Conviction"
            ),
            // #5 Future - XMR Active Open (RUN) today!
            TradeEntity(
                tradeNumber = 5,
                marketType = MarketType.FUTURE.name,
                accountId = mainAccountId,
                openTimeMillis = t5Open,
                closeTimeMillis = null,
                pair = "XMR",
                side = TradeSide.SHORT.name,
                strategy = "Retracement",
                accountBalanceAtEntry = 11672.0,
                riskPercent = 2.0,
                entryPrice = 178.40,
                stopLossPrice = 183.75,
                takeProfitPrice = 162.35,
                leverage = 5.0,
                reasonBefore = "Daily bearish retest of broken supply zone with negative CVD divergence on 15M.",
                emotionBefore = "Calm",
                ruleCheck = RuleCheckStatus.FULL.name,
                status = TradeStatus.RUN.name,
                pnlDollar = 0.0,
                pnlRMultiple = 0.0,
                pnlPercent = 0.0,
                emotionAfter = "",
                grade = 8,
                lessonLearned = "",
                chartLink = "https://www.tradingview.com/chart/",
                isDummy = true,
                tags = "Trend Following"
            ),
            // #1 Spot - ETH Win (+11.8%, +$460)
            TradeEntity(
                tradeNumber = 1,
                marketType = MarketType.SPOT.name,
                accountId = mainAccountId,
                openTimeMillis = t6Open,
                closeTimeMillis = t6Close,
                pair = "ETH",
                side = TradeSide.LONG.name,
                strategy = "Retracement",
                accountBalanceAtEntry = 11053.0,
                riskPercent = 2.0,
                entryPrice = 2940.0,
                stopLossPrice = 2780.0,
                takeProfitPrice = 3287.0,
                leverage = 1.0,
                reasonBefore = "Spot swing accumulation at weekly demand zone with invalidation below prior swing low.",
                emotionBefore = "Calm",
                ruleCheck = RuleCheckStatus.FULL.name,
                status = TradeStatus.TP.name,
                pnlDollar = 460.0,
                pnlRMultiple = 2.1,
                pnlPercent = 11.8,
                emotionAfter = "Satisfied",
                grade = 9,
                lessonLearned = "Spot swing entries remove liquidation risk and let multi-day theses play out cleanly.",
                chartLink = "https://www.tradingview.com/chart/",
                isDummy = true,
                tags = "Trend Following,High Conviction"
            )
        )
    }
}
