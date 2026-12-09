package com.example.domain

import com.example.data.MarketType
import com.example.data.PartialExitEntity
import com.example.data.TradeEntity
import com.example.data.TradeSide
import kotlin.math.abs

data class RiskCalculationResult(
    val riskAmountDollar: Double = 0.0,
    val slDistancePercent: Double = 0.0,
    val positionSizeUsdt: Double = 0.0,
    val positionQtyCoins: Double = 0.0,
    val estimatedMarginDollar: Double = 0.0,
    val riskRewardRatio: Double = 0.0,
    val projectedTpProfitDollar: Double = 0.0,
    val projectedSlLossDollar: Double = 0.0,
    val projectedTpPercent: Double = 0.0,
    val isPriceSetupValid: Boolean = true,
    val validationWarning: String? = null
)

object RiskCalculator {
    fun calculate(
        marketType: MarketType,
        accountBalance: Double,
        riskPercent: Double,
        side: TradeSide,
        entryPrice: Double,
        stopLossPrice: Double,
        takeProfitPrice: Double,
        leverage: Double,
        isBreakevenMoved: Boolean = false
    ): RiskCalculationResult {
        val safeBalance = accountBalance.coerceAtLeast(0.0)
        val safeRiskPct = riskPercent.coerceAtLeast(0.0)
        val safeLeverage = if (marketType == MarketType.SPOT) 1.0 else leverage.coerceAtLeast(1.0)
        val riskAmount = safeBalance * (safeRiskPct / 100.0)

        if (entryPrice <= 0.0 || stopLossPrice <= 0.0) {
            return RiskCalculationResult(
                riskAmountDollar = riskAmount,
                projectedSlLossDollar = -riskAmount
            )
        }

        val slDiff = abs(entryPrice - stopLossPrice)
        val slDistancePct = (slDiff / entryPrice) * 100.0
        val positionSizeUsdt = when {
            slDistancePct > 0.0 -> riskAmount / (slDistancePct / 100.0)
            isBreakevenMoved && riskAmount > 0.0 -> riskAmount * safeLeverage
            else -> 0.0
        }
        val positionQtyCoins = if (entryPrice > 0.0) positionSizeUsdt / entryPrice else 0.0
        val estMargin = if (safeLeverage > 0.0) positionSizeUsdt / safeLeverage else positionSizeUsdt

        val tpDiff = if (takeProfitPrice > 0.0) abs(takeProfitPrice - entryPrice) else 0.0
        val rr = if (slDiff > 0.0 && takeProfitPrice > 0.0) tpDiff / slDiff else 0.0
        val projectedTpDollar = riskAmount * rr
        val projectedTpPct = if (takeProfitPrice > 0.0 && entryPrice > 0.0) (tpDiff / entryPrice) * 100.0 else 0.0

        val warning = when {
            slDiff == 0.0 && !isBreakevenMoved -> "Stop Loss cannot equal Entry Price"
            !isBreakevenMoved && marketType == MarketType.SPOT && stopLossPrice >= entryPrice -> "Spot SL should be below Entry Price"
            marketType == MarketType.SPOT && takeProfitPrice > 0.0 && takeProfitPrice <= entryPrice -> "Spot TP should be above Entry Price"
            !isBreakevenMoved && marketType == MarketType.FUTURE && side == TradeSide.LONG && stopLossPrice >= entryPrice -> "LONG SL should be below Entry"
            marketType == MarketType.FUTURE && side == TradeSide.LONG && takeProfitPrice > 0.0 && takeProfitPrice <= entryPrice -> "LONG TP should be above Entry"
            !isBreakevenMoved && marketType == MarketType.FUTURE && side == TradeSide.SHORT && stopLossPrice <= entryPrice -> "SHORT SL should be above Entry"
            marketType == MarketType.FUTURE && side == TradeSide.SHORT && takeProfitPrice > 0.0 && takeProfitPrice >= entryPrice -> "SHORT TP should be below Entry"
            else -> null
        }

        return RiskCalculationResult(
            riskAmountDollar = riskAmount,
            slDistancePercent = slDistancePct,
            positionSizeUsdt = positionSizeUsdt,
            positionQtyCoins = positionQtyCoins,
            estimatedMarginDollar = estMargin,
            riskRewardRatio = rr,
            projectedTpProfitDollar = projectedTpDollar,
            projectedSlLossDollar = -riskAmount,
            projectedTpPercent = projectedTpPct,
            isPriceSetupValid = warning == null,
            validationWarning = warning
        )
    }

    data class TradePnlSyncResult(
        val grossPnlDollar: Double,
        val netPnlDollar: Double,
        val pnlRMultiple: Double,
        val pnlPercent: Double,
        val hasValidPositionSize: Boolean
    )

    fun calculatePnlFromExitPrice(
        marketType: MarketType,
        side: TradeSide,
        entryPrice: Double,
        exitPrice: Double,
        positionSizeUsdt: Double,
        accountBalance: Double,
        riskAmountDollar: Double,
        feeDollar: Double,
        fundingDollar: Double
    ): TradePnlSyncResult? {
        if (entryPrice <= 0.0 || exitPrice <= 0.0) return null
        val effectiveSide = if (marketType == MarketType.SPOT) TradeSide.LONG else side
        val priceMoveRatio = if (effectiveSide == TradeSide.SHORT) {
            (entryPrice - exitPrice) / entryPrice
        } else {
            (exitPrice - entryPrice) / entryPrice
        }
        val totalCosts = feeDollar + fundingDollar
        return if (positionSizeUsdt > 0.0) {
            val grossPnl = positionSizeUsdt * priceMoveRatio
            val netPnl = grossPnl - totalCosts
            val rMultiple = if (riskAmountDollar > 0.0) netPnl / riskAmountDollar else 0.0
            val pnlPct = (netPnl / positionSizeUsdt) * 100.0
            TradePnlSyncResult(
                grossPnlDollar = grossPnl,
                netPnlDollar = netPnl,
                pnlRMultiple = rMultiple,
                pnlPercent = pnlPct,
                hasValidPositionSize = true
            )
        } else {
            val netPnl = -totalCosts
            val rMultiple = if (riskAmountDollar > 0.0 && totalCosts != 0.0) netPnl / riskAmountDollar else 0.0
            val pnlPct = priceMoveRatio * 100.0
            TradePnlSyncResult(
                grossPnlDollar = 0.0,
                netPnlDollar = netPnl,
                pnlRMultiple = rMultiple,
                pnlPercent = pnlPct,
                hasValidPositionSize = false
            )
        }
    }

    fun calculateMetricsFromNetPnl(
        netPnlDollar: Double,
        positionSizeUsdt: Double,
        accountBalance: Double,
        riskAmountDollar: Double
    ): Pair<Double, Double> {
        val rMultiple = if (riskAmountDollar > 0.0) netPnlDollar / riskAmountDollar else 0.0
        val denom = when {
            positionSizeUsdt > 0.0 -> positionSizeUsdt
            accountBalance > 0.0 -> accountBalance
            else -> 0.0
        }
        val pnlPct = if (denom > 0.0) (netPnlDollar / denom) * 100.0 else 0.0
        return rMultiple to pnlPct
    }

    data class PartialExitPnlResult(
        val grossPnlDollar: Double,
        val realizedPnlDollar: Double,
        val realizedPnlR: Double,
        val realizedPnlPercent: Double,
        val slicePositionUsdt: Double,
        val hasValidPositionSize: Boolean
    )

    fun remainingPositionPercent(partialExits: List<PartialExitEntity>): Double =
        (100.0 - partialExits.sumOf { it.closedPercent }).coerceIn(0.0, 100.0)

    fun remainingPositionFraction(partialExits: List<PartialExitEntity>): Double =
        (remainingPositionPercent(partialExits) / 100.0).coerceIn(0.0, 1.0)

    fun estimateRoundTripFeeDollar(
        positionSizeUsdt: Double,
        takerFeePct: Double,
        portionPercent: Double = 100.0
    ): Double {
        if (positionSizeUsdt <= 0.0 || takerFeePct <= 0.0 || portionPercent <= 0.0) return 0.0
        val portionFraction = portionPercent.coerceIn(0.0, 100.0) / 100.0
        return positionSizeUsdt * ((takerFeePct / 100.0) * 2.0) * portionFraction
    }

    fun calculatePartialExitPnl(
        trade: TradeEntity,
        closedPercent: Double,
        exitPrice: Double,
        feeDollar: Double = 0.0
    ): PartialExitPnlResult? {
        val safePct = closedPercent.coerceIn(0.0, 100.0)
        if (trade.entryPrice <= 0.0 || exitPrice <= 0.0 || safePct <= 0.0) return null
        val marketType = MarketType.fromString(trade.marketType)
        val side = TradeSide.fromString(trade.side)
        val calc = calculate(
            marketType = marketType,
            accountBalance = trade.accountBalanceAtEntry,
            riskPercent = trade.riskPercent,
            side = side,
            entryPrice = trade.entryPrice,
            stopLossPrice = trade.stopLossPrice,
            takeProfitPrice = trade.takeProfitPrice,
            leverage = trade.leverage,
            isBreakevenMoved = trade.isBreakevenMoved
        )
        val slicePositionUsdt = calc.positionSizeUsdt * (safePct / 100.0)
        val sync = calculatePnlFromExitPrice(
            marketType = marketType,
            side = side,
            entryPrice = trade.entryPrice,
            exitPrice = exitPrice,
            positionSizeUsdt = slicePositionUsdt,
            accountBalance = trade.accountBalanceAtEntry,
            riskAmountDollar = calc.riskAmountDollar,
            feeDollar = feeDollar,
            fundingDollar = 0.0
        ) ?: return null
        return PartialExitPnlResult(
            grossPnlDollar = sync.grossPnlDollar,
            realizedPnlDollar = sync.netPnlDollar,
            realizedPnlR = sync.pnlRMultiple,
            realizedPnlPercent = sync.pnlPercent,
            slicePositionUsdt = slicePositionUsdt,
            hasValidPositionSize = sync.hasValidPositionSize
        )
    }

    data class MtmCalculationResult(
        val markPrice: Double,
        val grossPnlDollar: Double,
        val unrealizedPnlDollar: Double,
        val unrealizedPnlR: Double,
        val unrealizedPnlPercent: Double,
        val hasValidPositionSize: Boolean,
        val slToTpProgressFraction: Float? // 0f = SL, 1f = TP, null if SL/TP missing
    )

    data class MtmProgressStats(
        val latest: com.example.data.MtmUpdateEntity?,
        val peakMfeDollar: Double,
        val maxMaeDollar: Double,
        val peakMfeR: Double,
        val maxMaeR: Double,
        val updateCount: Int
    )

    fun calculateMarkToMarket(
        trade: TradeEntity,
        markPrice: Double,
        feeDollar: Double = trade.feeDollar,
        fundingDollar: Double = trade.fundingDollar,
        remainingFraction: Double = 1.0
    ): MtmCalculationResult? {
        if (trade.entryPrice <= 0.0 || markPrice <= 0.0) return null
        val marketType = MarketType.fromString(trade.marketType)
        val side = TradeSide.fromString(trade.side)
        val safeRemaining = remainingFraction.coerceIn(0.0, 1.0)
        val calc = calculate(
            marketType = marketType,
            accountBalance = trade.accountBalanceAtEntry,
            riskPercent = trade.riskPercent,
            side = side,
            entryPrice = trade.entryPrice,
            stopLossPrice = trade.stopLossPrice,
            takeProfitPrice = trade.takeProfitPrice,
            leverage = trade.leverage,
            isBreakevenMoved = trade.isBreakevenMoved
        )
        val effectivePositionSize = calc.positionSizeUsdt * safeRemaining
        val sync = calculatePnlFromExitPrice(
            marketType = marketType,
            side = side,
            entryPrice = trade.entryPrice,
            exitPrice = markPrice,
            positionSizeUsdt = effectivePositionSize,
            accountBalance = trade.accountBalanceAtEntry,
            riskAmountDollar = calc.riskAmountDollar,
            feeDollar = feeDollar,
            fundingDollar = fundingDollar
        ) ?: return null

        val effectiveSl = if (trade.isBreakevenMoved && trade.entryPrice > 0.0) trade.entryPrice else trade.stopLossPrice
        val progress = if (effectiveSl > 0.0 && trade.takeProfitPrice > 0.0 && trade.takeProfitPrice != effectiveSl) {
            val raw = (markPrice - effectiveSl) / (trade.takeProfitPrice - effectiveSl)
            raw.toFloat().coerceIn(0f, 1f)
        } else {
            null
        }

        return MtmCalculationResult(
            markPrice = markPrice,
            grossPnlDollar = sync.grossPnlDollar,
            unrealizedPnlDollar = sync.netPnlDollar,
            unrealizedPnlR = sync.pnlRMultiple,
            unrealizedPnlPercent = sync.pnlPercent,
            hasValidPositionSize = sync.hasValidPositionSize,
            slToTpProgressFraction = progress
        )
    }

    fun computeMtmStats(updates: List<com.example.data.MtmUpdateEntity>): MtmProgressStats {
        if (updates.isEmpty()) {
            return MtmProgressStats(
                latest = null,
                peakMfeDollar = 0.0,
                maxMaeDollar = 0.0,
                peakMfeR = 0.0,
                maxMaeR = 0.0,
                updateCount = 0
            )
        }
        val sorted = updates.sortedWith(compareBy<com.example.data.MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
        val peakDollar = sorted.maxOf { it.unrealizedPnlDollar }.coerceAtLeast(0.0)
        val troughDollar = sorted.minOf { it.unrealizedPnlDollar }.coerceAtMost(0.0)
        val peakR = sorted.maxOf { it.unrealizedPnlR }.coerceAtLeast(0.0)
        val troughR = sorted.minOf { it.unrealizedPnlR }.coerceAtMost(0.0)
        return MtmProgressStats(
            latest = sorted.last(),
            peakMfeDollar = peakDollar,
            maxMaeDollar = troughDollar,
            peakMfeR = peakR,
            maxMaeR = troughR,
            updateCount = sorted.size
        )
    }
}
