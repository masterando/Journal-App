package com.example

import com.example.data.AccountEntity
import com.example.data.MarketFilter
import com.example.data.MarketType
import com.example.data.RiskGuardrailSettings
import com.example.data.RuleCheckStatus
import com.example.data.SeedData
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.domain.AnalyticsEngine
import com.example.domain.RiskCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun riskCalculator_computes2PercentFuturesSizingAccurately() {
        val res = RiskCalculator.calculate(
            marketType = MarketType.FUTURE,
            accountBalance = 10000.0,
            riskPercent = 2.0,
            side = TradeSide.LONG,
            entryPrice = 100.0,
            stopLossPrice = 98.0,
            takeProfitPrice = 106.0,
            leverage = 5.0
        )
        assertEquals(200.0, res.riskAmountDollar, 0.01)
        assertEquals(2.0, res.slDistancePercent, 0.01)
        assertEquals(10000.0, res.positionSizeUsdt, 0.01)
        assertEquals(100.0, res.positionQtyCoins, 0.01)
        assertEquals(2000.0, res.estimatedMarginDollar, 0.01)
        assertEquals(3.0, res.riskRewardRatio, 0.01)
        assertEquals(600.0, res.projectedTpProfitDollar, 0.01)
        assertEquals(-200.0, res.projectedSlLossDollar, 0.01)
        assertTrue(res.isPriceSetupValid)
    }

    @Test
    fun analyticsEngine_computesRecapSummaryAndStatsFromDummyTrades() {
        val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
        val trades = SeedData.createDummyTrades(1L)
        val recap = AnalyticsEngine.computeRecap(
            accounts = listOf(acc),
            transactions = emptyList(),
            allTrades = trades,
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            startMillis = null,
            endMillis = null
        )
        assertEquals(6, recap.statistics.totalTrades)
        assertEquals(4, recap.statistics.wins)
        assertEquals(1, recap.statistics.losses)
        assertEquals(1, recap.statistics.openTrades)
        assertEquals(80.0, recap.statistics.winRatePercent, 0.01)
        assertTrue(recap.summary.endingBalance > 12000.0)
        assertTrue(recap.monthlyGainLoss.isNotEmpty())
        assertTrue(recap.pairBreakdown.isNotEmpty())
    }

    @Test
    fun computeGuardrails_respectsCustomSettingsAndConsecutiveLossCooldown() {
        val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
        val now = 1_760_000_000_000L
        val thirtyMinMs = 30 * 60_000L
        val oneHourMs = 60 * 60_000L

        val trades = listOf(
            TradeEntity(
                id = 1L,
                accountId = 1L,
                marketType = MarketType.FUTURE.name,
                openTimeMillis = now - 3 * oneHourMs,
                closeTimeMillis = now - 2 * oneHourMs,
                pair = "BTCUSDT",
                status = TradeStatus.TP.name,
                pnlDollar = 250.0
            ),
            TradeEntity(
                id = 2L,
                accountId = 1L,
                marketType = MarketType.FUTURE.name,
                openTimeMillis = now - 90 * 60_000L,
                closeTimeMillis = now - oneHourMs,
                pair = "ETHUSDT",
                status = TradeStatus.SL.name,
                pnlDollar = -200.0
            ),
            TradeEntity(
                id = 3L,
                accountId = 1L,
                marketType = MarketType.FUTURE.name,
                openTimeMillis = now - 45 * 60_000L,
                closeTimeMillis = now - thirtyMinMs,
                pair = "SOLUSDT",
                status = TradeStatus.CLOSE.name,
                pnlDollar = -300.0
            )
        )

        val customSettings = RiskGuardrailSettings(
            defaultRiskPercent = 1.0,
            dailyLossLimitPct = 2.0,
            dailyProfitLimitPct = 4.0,
            weeklyLossLimitPct = 5.0,
            weeklyProfitLimitPct = 8.0,
            maxActiveFutures = 2,
            maxTradesPerDay = 2,
            cooldownHoursAfterLosses = 2,
            consecutiveLossesForCooldown = 2
        )

        val state = AnalyticsEngine.computeGuardrails(
            accounts = listOf(acc),
            transactions = emptyList(),
            trades = trades,
            settings = customSettings,
            nowMillis = now
        )

        assertEquals(2, state.consecutiveLosses)
        assertEquals(90 * 60_000L, state.cooldownRemainingMillis)
        assertEquals(now + 90 * 60_000L, state.cooldownEndTimeMillis)
        assertEquals("01:30:00", AnalyticsEngine.formatCountdown(state.cooldownRemainingMillis))
        assertEquals(2.0, state.dailyLossLimitPct, 0.001)
        assertEquals(4.0, state.dailyProfitLimitPct, 0.001)
        assertEquals(2, state.maxTradesPerDay)
        assertTrue(state.alerts.any { it.contains("Daily Max Loss (-2%)") })
        assertTrue(state.alerts.any { it.contains("Max 2 trades per day") })

        // Verify cool-down expires once 2 hours pass after latest loss
        val expiredState = AnalyticsEngine.computeGuardrails(
            accounts = listOf(acc),
            transactions = emptyList(),
            trades = trades,
            settings = customSettings,
            nowMillis = now + 2 * oneHourMs
        )
        assertEquals(0L, expiredState.cooldownRemainingMillis)
        assertNull(expiredState.cooldownEndTimeMillis)
    }

    @Test
    fun riskCalculator_syncsExitPriceFeesFundingAndManualNetPnlAccurately() {
        val calc = RiskCalculator.calculate(
            marketType = MarketType.FUTURE,
            accountBalance = 10000.0,
            riskPercent = 2.0,
            side = TradeSide.LONG,
            entryPrice = 100.0,
            stopLossPrice = 98.0,
            takeProfitPrice = 106.0,
            leverage = 5.0
        )

        // Exit at 106 -> Gross PnL = +600, Fee = 12, Funding = 8 -> Net PnL = +580
        val sync = RiskCalculator.calculatePnlFromExitPrice(
            marketType = MarketType.FUTURE,
            side = TradeSide.LONG,
            entryPrice = 100.0,
            exitPrice = 106.0,
            positionSizeUsdt = calc.positionSizeUsdt,
            accountBalance = 10000.0,
            riskAmountDollar = calc.riskAmountDollar,
            feeDollar = 12.0,
            fundingDollar = 8.0
        )!!
        assertEquals(600.0, sync.grossPnlDollar, 0.01)
        assertEquals(580.0, sync.netPnlDollar, 0.01)
        assertEquals(2.9, sync.pnlRMultiple, 0.01)
        assertEquals(5.8, sync.pnlPercent, 0.01)

        // Manual Net PnL = -210 -> R = -1.05, PnL % = -2.10%
        val (manualR, manualPct) = RiskCalculator.calculateMetricsFromNetPnl(
            netPnlDollar = -210.0,
            positionSizeUsdt = calc.positionSizeUsdt,
            accountBalance = 10000.0,
            riskAmountDollar = calc.riskAmountDollar
        )
        assertEquals(-1.05, manualR, 0.01)
        assertEquals(-2.1, manualPct, 0.01)
    }

    @Test
    fun backupManager_csvRoundTripAndLegacyBackwardCompatibility() {
        val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
        val trade = TradeEntity(
            id = 1L,
            tradeNumber = 1,
            marketType = MarketType.FUTURE.name,
            accountId = 1L,
            pair = "BTCUSDT.P",
            side = TradeSide.SHORT.name,
            entryPrice = 60000.0,
            stopLossPrice = 60000.0,
            takeProfitPrice = 57000.0,
            exitPrice = 57500.0,
            feeDollar = 6.5,
            fundingDollar = -2.0,
            isBreakevenMoved = true,
            status = TradeStatus.TP.name,
            pnlDollar = 412.25
        )
        val csv = com.example.data.BackupManager.exportTradesToCsv(listOf(trade), listOf(acc))
        val parsed = com.example.data.BackupManager.parseCsvTrades(csv, 1L, listOf(acc))
        assertEquals(1, parsed.size)
        assertEquals(57500.0, parsed.first().exitPrice, 0.001)
        assertEquals(6.5, parsed.first().feeDollar, 0.001)
        assertEquals(-2.0, parsed.first().fundingDollar, 0.001)
        assertTrue(parsed.first().isBreakevenMoved)

        // Legacy 25-column CSV without the 4 new columns should parse with safe defaults
        val legacyCsv = """
            TradeNumber,MarketType,Account,OpenDateTime,CloseDateTime,Pair,Side,Strategy,AccountBalance,RiskPercent,EntryPrice,StopLoss,TakeProfit,Leverage,ReasonBefore,EmotionBefore,RuleCheck,Status,PnLDollar,PnLRMultiple,PnLPercent,EmotionAfter,Grade,LessonLearned,ChartLink
            1,FUTURE,Main Account,2026-10-01 10:00,2026-10-01 12:00,ETHUSDT.P,LONG,Breakout,10000,1.0,2500,2450,2650,5,Setup,Calm,FULL,TP,300,3.0,6.0,Satisfied,9,Good,
        """.trimIndent()
        val legacyParsed = com.example.data.BackupManager.parseCsvTrades(legacyCsv, 1L, listOf(acc))
        assertEquals(1, legacyParsed.size)
        assertEquals(0.0, legacyParsed.first().exitPrice, 0.001)
        assertEquals(0.0, legacyParsed.first().feeDollar, 0.001)
        assertEquals(0.0, legacyParsed.first().fundingDollar, 0.001)
        assertEquals(false, legacyParsed.first().isBreakevenMoved)
    }

    @Test
    fun analyticsEngine_computesInstitutionalMetricsAndUtcSessions() {
        val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
        fun utcMillis(hour: Int, minute: Int = 15): Long {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            cal.set(2026, java.util.Calendar.NOVEMBER, 10, hour, minute, 0)
            cal.set(java.util.Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        val trades = listOf(
            // Asia (02:15 UTC) — LONG win (+600, +3R)
            TradeEntity(
                id = 1L, accountId = 1L, marketType = MarketType.FUTURE.name,
                openTimeMillis = utcMillis(2), closeTimeMillis = utcMillis(4),
                pair = "BTCUSDT.P", side = TradeSide.LONG.name, status = TradeStatus.TP.name,
                pnlDollar = 600.0, pnlRMultiple = 3.0
            ),
            // London (09:15 UTC) — LONG loss (-200, -1R)
            TradeEntity(
                id = 2L, accountId = 1L, marketType = MarketType.FUTURE.name,
                openTimeMillis = utcMillis(9), closeTimeMillis = utcMillis(10),
                pair = "ETHUSDT.P", side = TradeSide.LONG.name, status = TradeStatus.SL.name,
                pnlDollar = -200.0, pnlRMultiple = -1.0
            ),
            // New York (15:15 UTC) — SHORT win (+400, +2R)
            TradeEntity(
                id = 3L, accountId = 1L, marketType = MarketType.FUTURE.name,
                openTimeMillis = utcMillis(15), closeTimeMillis = utcMillis(17),
                pair = "SOLUSDT.P", side = TradeSide.SHORT.name, status = TradeStatus.TP.name,
                pnlDollar = 400.0, pnlRMultiple = 2.0
            ),
            // Late/Off-Session (22:15 UTC) — SHORT win (+200, +1R)
            TradeEntity(
                id = 4L, accountId = 1L, marketType = MarketType.FUTURE.name,
                openTimeMillis = utcMillis(22), closeTimeMillis = utcMillis(23),
                pair = "BTCUSDT.P", side = TradeSide.SHORT.name, status = TradeStatus.TP.name,
                pnlDollar = 200.0, pnlRMultiple = 1.0
            )
        )

        val recap = AnalyticsEngine.computeRecap(
            accounts = listOf(acc),
            transactions = emptyList(),
            allTrades = trades,
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            startMillis = null,
            endMillis = null
        )

        val st = recap.statistics
        // Winning PnL = 1200, Losing PnL = 200 -> Profit Factor = 6.0
        assertEquals(6.0, st.profitFactor, 0.01)
        // Net PnL = 1000 across 4 closed trades -> Expectancy $ = 250.0
        assertEquals(250.0, st.expectancyDollar, 0.01)
        // Sum R = 5.0 across 4 closed trades -> Expectancy R = 1.25
        assertEquals(1.25, st.expectancyR, 0.01)
        // Avg Win = 400, Avg Loss = -200 -> Realized R:R = 2.0
        assertEquals(2.0, st.avgRiskRewardRealized, 0.01)
        // Long: 1W/1L -> 50%, Short: 2W/0L -> 100%
        assertEquals(50.0, st.longWinRatePercent, 0.01)
        assertEquals(100.0, st.shortWinRatePercent, 0.01)

        // Verify 4 UTC session buckets
        val bySession = recap.sessionPerformanceStats.associateBy { it.session }
        assertEquals(1, bySession[com.example.domain.TradingSession.ASIA]?.tradeCount)
        assertEquals(600.0, bySession[com.example.domain.TradingSession.ASIA]!!.netPnl, 0.01)
        assertEquals(100.0, bySession[com.example.domain.TradingSession.ASIA]!!.winRate, 0.01)

        assertEquals(1, bySession[com.example.domain.TradingSession.LONDON]?.tradeCount)
        assertEquals(-200.0, bySession[com.example.domain.TradingSession.LONDON]!!.netPnl, 0.01)
        assertEquals(0.0, bySession[com.example.domain.TradingSession.LONDON]!!.winRate, 0.01)

        assertEquals(1, bySession[com.example.domain.TradingSession.NEW_YORK]?.tradeCount)
        assertEquals(400.0, bySession[com.example.domain.TradingSession.NEW_YORK]!!.netPnl, 0.01)

        assertEquals(1, bySession[com.example.domain.TradingSession.LATE_OFF_SESSION]?.tradeCount)
        assertEquals(200.0, bySession[com.example.domain.TradingSession.LATE_OFF_SESSION]!!.netPnl, 0.01)

        // Verify 0-loss case handles profitFactor & realized R:R safely without NaN/crash
        val noLossRecap = AnalyticsEngine.computeRecap(
            accounts = listOf(acc),
            transactions = emptyList(),
            allTrades = trades.filter { it.status == TradeStatus.TP.name },
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            startMillis = null,
            endMillis = null
        )
        assertTrue(noLossRecap.statistics.profitFactor.isInfinite())
        assertTrue(noLossRecap.statistics.avgRiskRewardRealized.isInfinite())
    }

    @Test
    fun riskCalculator_computesMarkToMarketAndMfeMaeStats() {
        val openLong = TradeEntity(
            id = 42L,
            marketType = MarketType.FUTURE.name,
            accountId = 1L,
            pair = "BTCUSDT.P",
            side = TradeSide.LONG.name,
            accountBalanceAtEntry = 10000.0,
            riskPercent = 2.0,
            entryPrice = 100.0,
            stopLossPrice = 98.0,
            takeProfitPrice = 106.0,
            leverage = 5.0,
            feeDollar = 5.0,
            fundingDollar = 5.0,
            status = TradeStatus.RUN.name
        )

        // Mark at 103.0: +3% move on $10,000 position = +$300 gross - $10 costs = +$290 net (+1.45R), progress = (103-98)/(106-98) = 0.625
        val mtmUp = RiskCalculator.calculateMarkToMarket(openLong, markPrice = 103.0)!!
        assertEquals(300.0, mtmUp.grossPnlDollar, 0.01)
        assertEquals(290.0, mtmUp.unrealizedPnlDollar, 0.01)
        assertEquals(1.45, mtmUp.unrealizedPnlR, 0.01)
        assertEquals(2.9, mtmUp.unrealizedPnlPercent, 0.01)
        assertEquals(0.625f, mtmUp.slToTpProgressFraction!!, 0.001f)

        // SHORT trade MTM: entry 200, SL 204, TP 188, mark 194 -> favorable +3% move
        val openShort = openLong.copy(
            id = 43L,
            side = TradeSide.SHORT.name,
            entryPrice = 200.0,
            stopLossPrice = 204.0,
            takeProfitPrice = 188.0,
            feeDollar = 0.0,
            fundingDollar = 0.0
        )
        val mtmShort = RiskCalculator.calculateMarkToMarket(openShort, markPrice = 194.0)!!
        assertEquals(300.0, mtmShort.unrealizedPnlDollar, 0.01)
        assertEquals(1.5, mtmShort.unrealizedPnlR, 0.01)
        assertEquals(0.625f, mtmShort.slToTpProgressFraction!!, 0.001f)

        // MFE / MAE stats over chronological snapshots
        val updates = listOf(
            com.example.data.MtmUpdateEntity(id = 1L, tradeId = 42L, timestampMillis = 1000L, markPrice = 99.0, unrealizedPnlDollar = -100.0, unrealizedPnlR = -0.5),
            com.example.data.MtmUpdateEntity(id = 2L, tradeId = 42L, timestampMillis = 2000L, markPrice = 104.0, unrealizedPnlDollar = 400.0, unrealizedPnlR = 2.0),
            com.example.data.MtmUpdateEntity(id = 3L, tradeId = 42L, timestampMillis = 3000L, markPrice = 102.5, unrealizedPnlDollar = 250.0, unrealizedPnlR = 1.25)
        )
        val stats = RiskCalculator.computeMtmStats(updates)
        assertEquals(3, stats.updateCount)
        assertEquals(250.0, stats.latest!!.unrealizedPnlDollar, 0.01)
        assertEquals(400.0, stats.peakMfeDollar, 0.01)
        assertEquals(2.0, stats.peakMfeR, 0.01)
        assertEquals(-100.0, stats.maxMaeDollar, 0.01)
        assertEquals(-0.5, stats.maxMaeR, 0.01)
    }

    @Test
    fun aiTradeCoachService_resolvesApiKeysBuildsStructuredPromptsAndHandlesErrors() {
        // Key resolution: custom overrides BuildConfig; placeholder ignored
        assertEquals(
            "custom-key-123",
            com.example.domain.AiTradeCoachService.resolveEffectiveApiKey("  custom-key-123 ", "built-in-key")
        )
        assertEquals(
            "built-in-key",
            com.example.domain.AiTradeCoachService.resolveEffectiveApiKey("", "built-in-key")
        )
        assertEquals(
            "",
            com.example.domain.AiTradeCoachService.resolveEffectiveApiKey("", "MY_GEMINI_API_KEY")
        )

        // Portfolio prompt contains all 4 required Indonesian sections and trade details
        val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
        val dummyTrades = SeedData.createDummyTrades(1L)
        val recap = AnalyticsEngine.computeRecap(
            accounts = listOf(acc),
            transactions = emptyList(),
            allTrades = dummyTrades,
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            startMillis = null,
            endMillis = null
        )
        val closedTrades = dummyTrades.filter { it.status != TradeStatus.RUN.name }
        val portfolioPrompt = com.example.domain.AiTradeCoachService.buildPortfolioPrompt(recap, closedTrades)
        assertTrue(portfolioPrompt.contains("1) Ringkasan Performa"))
        assertTrue(portfolioPrompt.contains("2) Pola Kekuatan (Edge)"))
        assertTrue(portfolioPrompt.contains("3) Pola Kebocoran & Psikologi (Leaks)"))
        assertTrue(portfolioPrompt.contains("4) 3 Action Plan Konkret"))
        assertTrue(portfolioPrompt.contains("BTCUSDT.P"))

        // Single-trade prompt contains all 3 required Indonesian sections and vision instruction when chart exists
        val singlePrompt = com.example.domain.AiTradeCoachService.buildSingleTradePrompt(
            trade = closedTrades.first(),
            hasChartImage = true
        )
        assertTrue(singlePrompt.contains("1) Evaluasi Setup & Risk/Reward"))
        assertTrue(singlePrompt.contains("2) Disiplin & Psikologi"))
        assertTrue(singlePrompt.contains("3) 1 Perbaikan Utama untuk Trade Berikutnya"))
        assertTrue(singlePrompt.contains("Screenshot chart trade dilampirkan"))

        // Error message formatting for common HTTP status codes
        assertTrue(com.example.domain.AiTradeCoachService.parseGeminiErrorMessage(429, "").contains("429"))
        assertTrue(com.example.domain.AiTradeCoachService.parseGeminiErrorMessage(403, "").contains("403"))
        assertTrue(portfolioPrompt.contains("Rule: Checked"))
        assertTrue(singlePrompt.contains("Rule Check: Checked"))
    }

    @Test
    fun ruleCheckStatus_usesNewDisplayLabelsAndParsesLegacyValues() {
        assertEquals("Checked", RuleCheckStatus.FULL.label)
        assertEquals("Some", RuleCheckStatus.PARTIAL.label)
        assertEquals("Not Checked", RuleCheckStatus.NOT_CHECKED.label)

        // New labels (case-insensitive)
        assertEquals(RuleCheckStatus.FULL, RuleCheckStatus.fromString("Checked"))
        assertEquals(RuleCheckStatus.FULL, RuleCheckStatus.fromString("checked"))
        assertEquals(RuleCheckStatus.PARTIAL, RuleCheckStatus.fromString("Some"))
        assertEquals(RuleCheckStatus.PARTIAL, RuleCheckStatus.fromString("SOME"))
        assertEquals(RuleCheckStatus.NOT_CHECKED, RuleCheckStatus.fromString("Not Checked"))

        // Legacy Room & backup strings
        assertEquals(RuleCheckStatus.FULL, RuleCheckStatus.fromString("FULL"))
        assertEquals(RuleCheckStatus.PARTIAL, RuleCheckStatus.fromString("PARTIAL"))
        assertEquals(RuleCheckStatus.NOT_CHECKED, RuleCheckStatus.fromString("NOT_CHECKED"))
        assertEquals(RuleCheckStatus.NOT_CHECKED, RuleCheckStatus.fromString("NOT CHECKED"))
    }

    @Test
    fun customTags_codecAnalyticsFilteringAndCsvRoundTrip() {
        // 1. Codec normalization & case-insensitive deduplication
        val encoded = com.example.data.TradeTagCodec.encode(
            listOf("  Trend Following ", "trend following", "Mean, Reversion", "", "   ")
        )
        assertEquals("Trend Following,Mean Reversion", encoded)
        assertEquals(listOf("Trend Following", "Mean Reversion"), com.example.data.TradeTagCodec.decode(encoded))

        val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 15, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val baseTime = cal.timeInMillis

        val trades = listOf(
            TradeEntity(
                id = 1L,
                tradeNumber = 1,
                accountId = 1L,
                marketType = MarketType.FUTURE.name,
                openTimeMillis = baseTime,
                closeTimeMillis = baseTime + 3_600_000L,
                pair = "BTCUSDT.P",
                side = TradeSide.LONG.name,
                status = TradeStatus.TP.name,
                pnlDollar = 500.0,
                pnlRMultiple = 2.5,
                tags = "Trend Following,High Conviction"
            ),
            TradeEntity(
                id = 2L,
                tradeNumber = 2,
                accountId = 1L,
                marketType = MarketType.FUTURE.name,
                openTimeMillis = baseTime + 7_200_000L,
                closeTimeMillis = baseTime + 10_800_000L,
                pair = "ETHUSDT.P",
                side = TradeSide.SHORT.name,
                status = TradeStatus.SL.name,
                pnlDollar = -150.0,
                pnlRMultiple = -1.0,
                tags = "Mean Reversion"
            ),
            TradeEntity(
                id = 3L,
                tradeNumber = 3,
                accountId = 1L,
                marketType = MarketType.FUTURE.name,
                openTimeMillis = baseTime + 14_400_000L,
                closeTimeMillis = baseTime + 18_000_000L,
                pair = "SOLUSDT.P",
                side = TradeSide.LONG.name,
                status = TradeStatus.TP.name,
                pnlDollar = 300.0,
                pnlRMultiple = 1.5,
                tags = "Mean Reversion,Trend Following"
            )
        )

        assertTrue(trades[0].hasTag("trend following"))
        assertTrue(trades[1].hasAnyTag(setOf("Trend Following", "Mean Reversion")))

        // 2. Unfiltered recap produces accurate tagBreakdown
        val allRecap = AnalyticsEngine.computeRecap(
            accounts = listOf(acc),
            transactions = emptyList(),
            allTrades = trades,
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            startMillis = null,
            endMillis = null
        )
        assertEquals(3, allRecap.statistics.totalTrades)
        assertEquals(650.0, allRecap.summary.totalGainLoss, 0.01)
        val byTag = allRecap.tagBreakdown.associateBy { it.tag }
        assertEquals(800.0, byTag["Trend Following"]!!.netPnl, 0.01)
        assertEquals(2, byTag["Trend Following"]!!.tradeCount)
        assertEquals(100.0, byTag["Trend Following"]!!.winRate, 0.01)
        assertEquals(150.0, byTag["Mean Reversion"]!!.netPnl, 0.01)
        assertEquals(2, byTag["Mean Reversion"]!!.tradeCount)
        assertEquals(50.0, byTag["Mean Reversion"]!!.winRate, 0.01)

        // 3. Single-tag filter isolates PnL, metrics, and charts for "Mean Reversion"
        val mrRecap = AnalyticsEngine.computeRecap(
            accounts = listOf(acc),
            transactions = emptyList(),
            allTrades = trades,
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            startMillis = null,
            endMillis = null,
            selectedTags = setOf("Mean Reversion")
        )
        assertEquals(2, mrRecap.statistics.totalTrades)
        assertEquals(1, mrRecap.statistics.wins)
        assertEquals(1, mrRecap.statistics.losses)
        assertEquals(50.0, mrRecap.statistics.winRatePercent, 0.01)
        assertEquals(150.0, mrRecap.summary.totalGainLoss, 0.01)
        assertEquals(2, mrRecap.pairBreakdown.size)

        // 4. Calendar heatmap respects tag filter
        val heatmap = AnalyticsEngine.computeCalendarHeatmap(
            trades = trades,
            year = 2026,
            monthZeroBased = java.util.Calendar.NOVEMBER,
            selectedAccountId = 1L,
            marketFilter = MarketFilter.ALL,
            selectedTags = setOf("Trend Following")
        )
        assertEquals(800.0, heatmap[15]!!.pnlDollar, 0.01)
        assertEquals(2, heatmap[15]!!.tradeCount)

        // 5. CSV export/import preserves custom tags
        val csv = com.example.data.BackupManager.exportTradesToCsv(listOf(trades.first()), listOf(acc))
        val parsed = com.example.data.BackupManager.parseCsvTrades(csv, 1L, listOf(acc))
        assertEquals(1, parsed.size)
        assertEquals("Trend Following,High Conviction", parsed.first().tags)
    }

    @Test
    fun aiMarkdownParser_rendersBoldItalicAndNestedSpansWithoutRawAsterisks() {
        val parsed = com.example.ui.components.parseInlineMarkdown(
            "**Entry *candle* setup:** Strong *chart* breakout with 2 * 1% risk."
        )
        assertEquals("Entry candle setup: Strong chart breakout with 2 * 1% risk.", parsed.text)
        assertTrue(parsed.spanStyles.any { it.item.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold })
        assertTrue(parsed.spanStyles.any { it.item.fontStyle == androidx.compose.ui.text.font.FontStyle.Italic })
    }

    @Test
    fun scalpRuleCheckStatus_mapsStrictlyFromPreScalpChecklistCount() {
        assertEquals(
            RuleCheckStatus.NOT_CHECKED,
            com.example.ui.components.resolveScalpRuleCheckStatus(false, false, false)
        )
        assertEquals(
            RuleCheckStatus.PARTIAL,
            com.example.ui.components.resolveScalpRuleCheckStatus(true, false, false)
        )
        assertEquals(
            RuleCheckStatus.PARTIAL,
            com.example.ui.components.resolveScalpRuleCheckStatus(true, true, false)
        )
        assertEquals(
            RuleCheckStatus.FULL,
            com.example.ui.components.resolveScalpRuleCheckStatus(true, true, true)
        )
    }

    @Test
    fun feeSettingsAndAiCoachStyle_calculationsAndSystemInstructionsWorkCorrectly() {
        // Round-trip taker fee: $10,000 position * ((0.05 / 100) * 2) = $10.00
        assertEquals(
            10.0,
            RiskCalculator.estimateRoundTripFeeDollar(
                positionSizeUsdt = 10000.0,
                takerFeePct = 0.05,
                portionPercent = 100.0
            ),
            0.0001
        )
        // Partial exit 50% -> $5.00, 25% -> $2.50
        assertEquals(
            5.0,
            RiskCalculator.estimateRoundTripFeeDollar(10000.0, 0.05, 50.0),
            0.0001
        )
        assertEquals(
            2.5,
            RiskCalculator.estimateRoundTripFeeDollar(10000.0, 0.05, 25.0),
            0.0001
        )
        assertEquals(0.0, RiskCalculator.estimateRoundTripFeeDollar(0.0, 0.05, 100.0), 0.0001)

        // Fee percentage formatting preserves decimal precision cleanly
        assertEquals("0.02", com.example.ui.screens.formatFeePercent(0.02))
        assertEquals("0.05", com.example.ui.screens.formatFeePercent(0.05))
        assertEquals("0.075", com.example.ui.screens.formatFeePercent(0.075))
        assertEquals("0", com.example.ui.screens.formatFeePercent(0.0))

        // AI Coach Style normalization & system instructions
        assertEquals("STRICT", com.example.domain.AiTradeCoachService.normalizeCoachStyle("strict"))
        assertEquals("CONCISE", com.example.domain.AiTradeCoachService.normalizeCoachStyle("CONCISE"))
        assertEquals("BALANCED", com.example.domain.AiTradeCoachService.normalizeCoachStyle("unknown"))

        val strictSys = com.example.domain.AiTradeCoachService.buildSystemInstruction("STRICT", "EN")
        val balancedSys = com.example.domain.AiTradeCoachService.buildSystemInstruction("BALANCED", "EN")
        val conciseSys = com.example.domain.AiTradeCoachService.buildSystemInstruction("CONCISE", "EN")

        assertTrue(strictSys.contains("brutally honest", ignoreCase = true))
        assertTrue(balancedSys.contains("objective, constructive", ignoreCase = true))
        assertTrue(conciseSys.contains("4–5 punchy bullet points", ignoreCase = true))
    }

    @Test
    fun sessionTimezoneFormatting_convertsUtcWindowsToLocalWibAccurately() {
        val wib = java.util.TimeZone.getTimeZone("Asia/Jakarta")
        assertEquals("WIB", com.example.ui.Formatters.sessionTimezoneBadge("LOCAL", wib))
        assertEquals("UTC", com.example.ui.Formatters.sessionTimezoneBadge("UTC", wib))
        assertEquals("Local (WIB)", com.example.ui.Formatters.sessionTimezoneDisplayLabel("LOCAL", wib))
        assertEquals("UTC", com.example.ui.Formatters.sessionTimezoneDisplayLabel("UTC", wib))

        // UTC mode preserves canonical UTC windows
        assertEquals("00:00–07:59 UTC", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.ASIA, "UTC", wib))
        assertEquals("08:00–12:59 UTC", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.LONDON, "UTC", wib))
        assertEquals("13:00–20:59 UTC", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.NEW_YORK, "UTC", wib))
        assertEquals("21:00–23:59 UTC", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.LATE_OFF_SESSION, "UTC", wib))

        // LOCAL mode on UTC+7 (Asia/Jakarta -> WIB) shifts windows cleanly across midnight
        assertEquals("07:00–14:59 WIB", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.ASIA, "LOCAL", wib))
        assertEquals("15:00–19:59 WIB", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.LONDON, "LOCAL", wib))
        assertEquals("20:00–03:59 WIB", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.NEW_YORK, "LOCAL", wib))
        assertEquals("04:00–06:59 WIB", com.example.ui.Formatters.formatSessionWindow(com.example.domain.TradingSession.LATE_OFF_SESSION, "LOCAL", wib))
    }

    @Test
    fun storageFormattingAndOrphanedScreenshotCleanup_deletesOnlyUnreferencedFiles() {
        assertEquals("0 KB", com.example.data.BackupManager.formatStorageBytes(0L))
        assertEquals("1 KB", com.example.data.BackupManager.formatStorageBytes(512L))
        assertEquals("250 KB", com.example.data.BackupManager.formatStorageBytes(250L * 1024L))
        assertEquals("1.50 MB", com.example.data.BackupManager.formatStorageBytes((1.5 * 1024 * 1024).toLong()))

        val tempDir = java.nio.file.Files.createTempDirectory("tradeledger_screenshots_test").toFile()
        try {
            val keptBefore = java.io.File(tempDir, "chart_before_1.jpg").apply { writeBytes(ByteArray(2048) { 1 }) }
            val keptAfter = java.io.File(tempDir, "chart_after_1.jpg").apply { writeBytes(ByteArray(1024) { 2 }) }
            val orphan1 = java.io.File(tempDir, "chart_orphan_1.jpg").apply { writeBytes(ByteArray(4096) { 3 }) }
            val orphan2 = java.io.File(tempDir, "chart_orphan_2.jpg").apply { writeBytes(ByteArray(3072) { 4 }) }

            val cleanup = com.example.data.BackupManager.clearUnusedScreenshots(
                screenshotsDir = tempDir,
                referencedPaths = setOf(keptBefore.absolutePath, keptAfter.absolutePath)
            )
            assertEquals(2, cleanup.deletedCount)
            assertEquals(7168L, cleanup.freedBytes)
            assertTrue(keptBefore.exists())
            assertTrue(keptAfter.exists())
            assertTrue(!orphan1.exists())
            assertTrue(!orphan2.exists())

            val clearAll = com.example.data.BackupManager.clearAllScreenshots(tempDir)
            assertEquals(2, clearAll.deletedCount)
            assertEquals(3072L, clearAll.freedBytes)
            assertEquals(0, tempDir.listFiles().orEmpty().size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun riskLimitHardLocksAnd24hEditCooldown_enforceMarketSpecificRules() {
        val now = 1_760_000_000_000L

        // 1. Approaching warnings ONLY must NOT lock Future or Spot
        val approachingState = com.example.domain.RiskGuardrailsState(
            dailyPnlPercent = -4.5,
            dailyPnlDollar = -450.0,
            weeklyPnlPercent = -7.5,
            weeklyPnlDollar = -750.0,
            activeFuturesThisMonth = 2,
            maxActiveFutures = 3,
            tradesToday = 1,
            maxTradesPerDay = 2,
            dailyLossLimitPct = 6.0,
            dailyProfitLimitPct = 6.0,
            weeklyLossLimitPct = 10.0,
            weeklyProfitLimitPct = 10.0,
            alerts = listOf("WARNING: Approaching Daily Max Loss limit (-6%).")
        )
        assertTrue(approachingState.futureBlockReasons(isCooldownActive = false, nowMillis = now).isEmpty())
        assertTrue(approachingState.spotBlockReasons(isCooldownActive = false, nowMillis = now).isEmpty())

        // 2. Max Active Futures blocks ONLY Future, NOT Spot
        val maxFuturesState = approachingState.copy(activeFuturesThisMonth = 3, maxActiveFutures = 3)
        val futReasons = maxFuturesState.futureBlockReasons(isCooldownActive = false, nowMillis = now)
        val spotReasons = maxFuturesState.spotBlockReasons(isCooldownActive = false, nowMillis = now)
        assertEquals(1, futReasons.size)
        assertTrue(futReasons.first().contains("Max Active Futures"))
        assertTrue(spotReasons.isEmpty())

        // 3. Daily/Weekly breaches, Max Trades/Day, and Cool-Down block both Future & Spot
        val breachedState = approachingState.copy(
            dailyPnlPercent = -6.0,
            weeklyPnlPercent = 10.5,
            tradesToday = 2,
            maxTradesPerDay = 2,
            consecutiveLosses = 2,
            cooldownEndTimeMillis = now + 90L * 60_000L,
            cooldownRemainingMillis = 90L * 60_000L
        )
        val bothFuture = breachedState.futureBlockReasons(isCooldownActive = true, nowMillis = now)
        val bothSpot = breachedState.spotBlockReasons(isCooldownActive = true, nowMillis = now)
        assertEquals(4, bothFuture.size)
        assertEquals(4, bothSpot.size)
        assertTrue(bothSpot.any { it.contains("Daily Max Loss") })
        assertTrue(bothSpot.any { it.contains("Weekly Max Profit") })
        assertTrue(bothSpot.any { it.contains("Max Trades / Day") })
        assertTrue(bothSpot.any { it.contains("Cool-Down") && it.contains("1h 30m 00s") })

        // 4. 24-hour Risk Limit edit lock
        assertTrue(!AnalyticsEngine.isRiskLimitEditLocked(0L, nowMillis = now))
        assertTrue(AnalyticsEngine.isRiskLimitEditLocked(now - 3_600_000L, nowMillis = now))
        assertEquals(
            "23h 0m",
            AnalyticsEngine.formatLockCountdown(
                AnalyticsEngine.riskLimitEditLockRemainingMillis(now - 3_600_000L, nowMillis = now)
            )
        )
        assertTrue(!AnalyticsEngine.isRiskLimitEditLocked(now - AnalyticsEngine.RISK_LIMIT_EDIT_LOCK_MILLIS, nowMillis = now))
    }

    @Test
    fun riskCalculator_bepPreservesSizingAndFallbackForLegacySlEqualsEntry() {
        // 1. Trade with BEP active and original SL preserved (stopLossPrice = 98.0, entry = 100.0)
        val preservedBepTrade = TradeEntity(
            id = 701L,
            marketType = MarketType.FUTURE.name,
            accountId = 1L,
            pair = "ETHUSDT.P",
            side = TradeSide.LONG.name,
            accountBalanceAtEntry = 10000.0,
            riskPercent = 2.0,
            entryPrice = 100.0,
            stopLossPrice = 98.0,
            takeProfitPrice = 106.0,
            leverage = 5.0,
            isBreakevenMoved = true,
            status = TradeStatus.RUN.name
        )

        val preservedCalc = RiskCalculator.calculate(
            marketType = MarketType.FUTURE,
            accountBalance = preservedBepTrade.accountBalanceAtEntry,
            riskPercent = preservedBepTrade.riskPercent,
            side = TradeSide.LONG,
            entryPrice = preservedBepTrade.entryPrice,
            stopLossPrice = preservedBepTrade.stopLossPrice,
            takeProfitPrice = preservedBepTrade.takeProfitPrice,
            leverage = preservedBepTrade.leverage,
            isBreakevenMoved = preservedBepTrade.isBreakevenMoved
        )
        assertEquals(10000.0, preservedCalc.positionSizeUsdt, 0.01)
        assertEquals(200.0, preservedCalc.riskAmountDollar, 0.01)

        val preservedMtm = RiskCalculator.calculateMarkToMarket(preservedBepTrade, markPrice = 103.0)!!
        assertTrue(preservedMtm.hasValidPositionSize)
        assertEquals(300.0, preservedMtm.unrealizedPnlDollar, 0.01)
        assertEquals(0.5f, preservedMtm.slToTpProgressFraction!!, 0.001f)

        val preservedPartial = RiskCalculator.calculatePartialExitPnl(
            trade = preservedBepTrade,
            closedPercent = 50.0,
            exitPrice = 104.0
        )!!
        assertTrue(preservedPartial.hasValidPositionSize)
        assertEquals(200.0, preservedPartial.realizedPnlDollar, 0.01)

        // 2. Legacy BEP trade already persisted with stopLossPrice == entryPrice
        val legacyBepTrade = preservedBepTrade.copy(
            id = 702L,
            stopLossPrice = 100.0,
            isBreakevenMoved = true
        )
        val legacyCalc = RiskCalculator.calculate(
            marketType = MarketType.FUTURE,
            accountBalance = legacyBepTrade.accountBalanceAtEntry,
            riskPercent = legacyBepTrade.riskPercent,
            side = TradeSide.LONG,
            entryPrice = legacyBepTrade.entryPrice,
            stopLossPrice = legacyBepTrade.stopLossPrice,
            takeProfitPrice = legacyBepTrade.takeProfitPrice,
            leverage = legacyBepTrade.leverage,
            isBreakevenMoved = legacyBepTrade.isBreakevenMoved
        )
        // Fallback positionSizeUsdt = riskAmount ($200) * leverage (5x) = $1,000
        assertEquals(1000.0, legacyCalc.positionSizeUsdt, 0.01)
        assertEquals(10.0, legacyCalc.positionQtyCoins, 0.001)
        assertEquals(200.0, legacyCalc.estimatedMarginDollar, 0.01)
        assertTrue(legacyCalc.isPriceSetupValid)

        val legacyMtm = RiskCalculator.calculateMarkToMarket(legacyBepTrade, markPrice = 105.0)!!
        assertTrue(legacyMtm.hasValidPositionSize)
        assertEquals(50.0, legacyMtm.unrealizedPnlDollar, 0.01)

        val legacyPartial = RiskCalculator.calculatePartialExitPnl(
            trade = legacyBepTrade,
            closedPercent = 50.0,
            exitPrice = 105.0
        )!!
        assertTrue(legacyPartial.hasValidPositionSize)
        assertEquals(25.0, legacyPartial.realizedPnlDollar, 0.01)
    }
}
