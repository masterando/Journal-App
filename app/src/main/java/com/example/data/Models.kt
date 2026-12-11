package com.example.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MarketType(val label: String) {
    FUTURE("Future"),
    SPOT("Spot");

    companion object {
        fun fromString(value: String): MarketType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FUTURE
    }
}

enum class TradeSide(val label: String) {
    LONG("LONG"),
    SHORT("SHORT");

    companion object {
        fun fromString(value: String): TradeSide =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LONG
    }
}

enum class RuleCheckStatus(val label: String) {
    FULL("Checked"),
    PARTIAL("Some"),
    NOT_CHECKED("Not Checked");

    companion object {
        fun fromString(value: String): RuleCheckStatus {
            val normalized = value.trim()
            return entries.firstOrNull {
                it.name.equals(normalized, ignoreCase = true) ||
                    it.label.equals(normalized, ignoreCase = true)
            } ?: when {
                normalized.equals("NOT CHECKED", ignoreCase = true) -> NOT_CHECKED
                else -> NOT_CHECKED
            }
        }
    }
}

enum class TradeStatus(val label: String) {
    RUN("RUN"),
    TP("TP"),
    SL("SL"),
    BEP("BEP"),
    CLOSE("CLOSE");

    companion object {
        fun fromString(value: String): TradeStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: RUN
    }
}

enum class CapitalTxType(val label: String) {
    DEPOSIT("Deposit"),
    WITHDRAWAL("Withdrawal");

    companion object {
        fun fromString(value: String): CapitalTxType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class DateRangePreset(val label: String) {
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time"),
    CUSTOM("Custom")
}

enum class MarketFilter(val label: String) {
    ALL("All"),
    FUTURE("Future"),
    SPOT("Spot")
}

@Immutable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val startingBalance: Double = 10000.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "capital_transactions")
data class CapitalTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val type: String, // DEPOSIT or WITHDRAWAL
    val amount: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "rules")
data class RuleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderIndex: Int = 0,
    val text: String,
    val isChecked: Boolean = false,
    val marketType: String = MarketType.FUTURE.name
)

@Immutable
@Entity(tableName = "strategies")
data class StrategyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String
)

@Immutable
@Entity(tableName = "trade_tags")
data class TradeTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String
)

@Immutable
@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tradeNumber: Int = 1,
    val marketType: String = MarketType.FUTURE.name,
    val accountId: Long = 1L,
    val openTimeMillis: Long = System.currentTimeMillis(),
    val closeTimeMillis: Long? = null,
    val pair: String = "",
    val side: String = TradeSide.LONG.name,
    val strategy: String = "Retracement",
    val accountBalanceAtEntry: Double = 10000.0,
    val riskPercent: Double = 2.0,
    val entryPrice: Double = 0.0,
    val stopLossPrice: Double = 0.0,
    val takeProfitPrice: Double = 0.0,
    val exitPrice: Double = 0.0,
    val feeDollar: Double = 0.0,
    val fundingDollar: Double = 0.0,
    val isBreakevenMoved: Boolean = false,
    val leverage: Double = 5.0,
    val reasonBefore: String = "",
    val emotionBefore: String = "Calm",
    val ruleCheck: String = RuleCheckStatus.FULL.name,
    val status: String = TradeStatus.RUN.name,
    val pnlDollar: Double = 0.0,
    val pnlRMultiple: Double = 0.0,
    val pnlPercent: Double = 0.0,
    val emotionAfter: String = "",
    val grade: Int = 7,
    val lessonLearned: String = "",
    val screenshotPath: String? = null,
    val afterScreenshotPath: String? = null,
    val chartLink: String = "",
    val isDummy: Boolean = false,
    val tags: String = ""
) {
    fun tagList(): List<String> = TradeTagCodec.decode(tags)

    fun hasTag(tag: String): Boolean {
        val target = tag.trim()
        if (target.isEmpty()) return false
        return tagList().any { it.equals(target, ignoreCase = true) }
    }

    fun hasAnyTag(selectedTags: Set<String>): Boolean {
        if (selectedTags.isEmpty()) return true
        val tradeTags = tagList()
        if (tradeTags.isEmpty()) return false
        return tradeTags.any { tradeTag ->
            selectedTags.any { selected -> tradeTag.equals(selected, ignoreCase = true) }
        }
    }
}

object TradeTagCodec {
    fun normalize(raw: String): String = raw.replace(",", " ").trim().replace(Regex("\\s+"), " ")

    fun decode(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        raw.split(",").forEach { part ->
            val cleaned = normalize(part)
            if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase())) {
                result.add(cleaned)
            }
        }
        return result
    }

    fun encode(tags: Collection<String>): String {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        tags.forEach { raw ->
            val cleaned = normalize(raw)
            if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase())) {
                result.add(cleaned)
            }
        }
        return result.joinToString(",")
    }
}

@Immutable
@Entity(
    tableName = "mtm_updates",
    indices = [androidx.room.Index(value = ["tradeId"])]
)
data class MtmUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tradeId: Long,
    val timestampMillis: Long = System.currentTimeMillis(),
    val markPrice: Double = 0.0,
    val unrealizedPnlDollar: Double = 0.0,
    val unrealizedPnlR: Double = 0.0,
    val unrealizedPnlPercent: Double = 0.0,
    val note: String = ""
)

@Immutable
@Entity(
    tableName = "partial_exits",
    foreignKeys = [
        ForeignKey(
            entity = TradeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tradeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tradeId"])]
)
data class PartialExitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tradeId: Long,
    val label: String = "TP1",
    val closedPercent: Double,
    val exitPrice: Double,
    val feeDollar: Double = 0.0,
    val realizedPnlDollar: Double,
    val realizedPnlR: Double,
    val timestampMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

val EmotionBeforePresets = listOf("Calm", "FOMO", "Hesitant", "Greedy", "Fearful")
val EmotionAfterPresets = listOf("Disciplined", "Satisfied", "Neutral", "Relieved", "Frustrated", "Regret")
