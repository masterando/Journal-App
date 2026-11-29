package com.example.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class AppSettingsBackup(
    val defaultRiskPercent: Double = 1.0,
    val dailyLossLimitPct: Double = 6.0,
    val dailyProfitLimitPct: Double = 6.0,
    val weeklyLossLimitPct: Double = 10.0,
    val weeklyProfitLimitPct: Double = 10.0,
    val maxActiveFutures: Int = 3,
    val maxTradesPerDay: Int = 2,
    val cooldownHoursAfterLosses: Int = 2,
    val consecutiveLossesForCooldown: Int = 2,
    val lastRiskLimitSavedAtMillis: Long = 0L,
    val scalpRiskPercent: Double = 1.0,
    val scalpLeverage: Double = 50.0,
    val scalpChecklistItems: List<String> = PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS,
    val defaultMakerFeePct: Double = 0.02,
    val defaultTakerFeePct: Double = 0.05,
    val autoFillFeeOnClose: Boolean = true,
    val appLanguage: String = "EN",
    val displayCurrency: String = "USD",
    val sessionTimezone: String = "LOCAL",
    val aiCoachStyle: String = "BALANCED"
)

data class FullBackupPayload(
    val accounts: List<AccountEntity>,
    val transactions: List<CapitalTransactionEntity>,
    val rules: List<RuleItemEntity>,
    val strategies: List<StrategyEntity>,
    val trades: List<TradeEntity>,
    val mtmUpdates: List<MtmUpdateEntity> = emptyList(),
    val tradeTags: List<TradeTagEntity> = emptyList(),
    val partialExits: List<PartialExitEntity> = emptyList(),
    val settings: AppSettingsBackup? = null
)

data class ZipImportResult(
    val payload: FullBackupPayload,
    val screenshotCount: Int
)

data class LocalStorageSummary(
    val totalTradesCount: Int = 0,
    val screenshotFileCount: Int = 0,
    val screenshotsBytes: Long = 0L,
    val databaseBytes: Long = 0L
) {
    val totalBytes: Long get() = screenshotsBytes + databaseBytes
}

data class CleanupScreenshotsResult(
    val deletedCount: Int,
    val freedBytes: Long
)

object BackupManager {

    private const val ZIP_BACKUP_JSON_ENTRY = "backup.json"
    private const val ZIP_SCREENSHOTS_PREFIX = "screenshots/"
    private const val MAX_JSON_BYTES = 50 * 1024 * 1024 // 50 MB safety cap

    fun copyImageToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "screenshots")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "chart_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun exportToJson(payload: FullBackupPayload): String {
        val root = JSONObject()
        root.put("version", 9)
        root.put("exportedAt", System.currentTimeMillis())

        val accountsArr = JSONArray()
        payload.accounts.forEach { acc ->
            accountsArr.put(JSONObject().apply {
                put("id", acc.id)
                put("name", acc.name)
                put("startingBalance", acc.startingBalance)
                put("createdAt", acc.createdAt)
            })
        }
        root.put("accounts", accountsArr)

        val txArr = JSONArray()
        payload.transactions.forEach { tx ->
            txArr.put(JSONObject().apply {
                put("id", tx.id)
                put("accountId", tx.accountId)
                put("type", tx.type)
                put("amount", tx.amount)
                put("note", tx.note)
                put("timestamp", tx.timestamp)
            })
        }
        root.put("capitalTransactions", txArr)

        val rulesArr = JSONArray()
        payload.rules.forEach { rule ->
            rulesArr.put(JSONObject().apply {
                put("id", rule.id)
                put("orderIndex", rule.orderIndex)
                put("text", rule.text)
                put("isChecked", rule.isChecked)
                put("marketType", rule.marketType)
            })
        }
        root.put("rules", rulesArr)

        val stratArr = JSONArray()
        payload.strategies.forEach { s ->
            stratArr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
            })
        }
        root.put("strategies", stratArr)

        val tagsArr = JSONArray()
        payload.tradeTags.forEach { tag ->
            tagsArr.put(JSONObject().apply {
                put("id", tag.id)
                put("name", tag.name)
            })
        }
        root.put("tradeTags", tagsArr)

        val tradesArr = JSONArray()
        payload.trades.forEach { t ->
            tradesArr.put(JSONObject().apply {
                put("id", t.id)
                put("tradeNumber", t.tradeNumber)
                put("marketType", t.marketType)
                put("accountId", t.accountId)
                put("openTimeMillis", t.openTimeMillis)
                if (t.closeTimeMillis != null) put("closeTimeMillis", t.closeTimeMillis) else put("closeTimeMillis", JSONObject.NULL)
                put("pair", t.pair)
                put("side", t.side)
                put("strategy", t.strategy)
                put("accountBalanceAtEntry", t.accountBalanceAtEntry)
                put("riskPercent", t.riskPercent)
                put("entryPrice", t.entryPrice)
                put("stopLossPrice", t.stopLossPrice)
                put("takeProfitPrice", t.takeProfitPrice)
                put("exitPrice", t.exitPrice)
                put("feeDollar", t.feeDollar)
                put("fundingDollar", t.fundingDollar)
                put("isBreakevenMoved", t.isBreakevenMoved)
                put("leverage", t.leverage)
                put("reasonBefore", t.reasonBefore)
                put("emotionBefore", t.emotionBefore)
                put("ruleCheck", t.ruleCheck)
                put("status", t.status)
                put("pnlDollar", t.pnlDollar)
                put("pnlRMultiple", t.pnlRMultiple)
                put("pnlPercent", t.pnlPercent)
                put("emotionAfter", t.emotionAfter)
                put("grade", t.grade)
                put("lessonLearned", t.lessonLearned)
                put("screenshotPath", t.screenshotPath ?: "")
                put("afterScreenshotPath", t.afterScreenshotPath ?: "")
                put("chartLink", t.chartLink)
                put("isDummy", t.isDummy)
                put("tags", t.tags)
            })
        }
        root.put("trades", tradesArr)

        val mtmArr = JSONArray()
        payload.mtmUpdates.forEach { m ->
            mtmArr.put(JSONObject().apply {
                put("id", m.id)
                put("tradeId", m.tradeId)
                put("timestampMillis", m.timestampMillis)
                put("markPrice", m.markPrice)
                put("unrealizedPnlDollar", m.unrealizedPnlDollar)
                put("unrealizedPnlR", m.unrealizedPnlR)
                put("unrealizedPnlPercent", m.unrealizedPnlPercent)
                put("note", m.note)
            })
        }
        root.put("mtmUpdates", mtmArr)

        val partialArr = JSONArray()
        payload.partialExits.forEach { p ->
            partialArr.put(JSONObject().apply {
                put("id", p.id)
                put("tradeId", p.tradeId)
                put("label", p.label)
                put("closedPercent", p.closedPercent)
                put("exitPrice", p.exitPrice)
                put("feeDollar", p.feeDollar)
                put("realizedPnlDollar", p.realizedPnlDollar)
                put("realizedPnlR", p.realizedPnlR)
                put("timestampMillis", p.timestampMillis)
                put("note", p.note)
            })
        }
        root.put("partialExits", partialArr)

        payload.settings?.let { s ->
            val settingsObj = JSONObject().apply {
                put("defaultRiskPercent", s.defaultRiskPercent)
                put("dailyLossLimitPct", s.dailyLossLimitPct)
                put("dailyProfitLimitPct", s.dailyProfitLimitPct)
                put("weeklyLossLimitPct", s.weeklyLossLimitPct)
                put("weeklyProfitLimitPct", s.weeklyProfitLimitPct)
                put("maxActiveFutures", s.maxActiveFutures)
                put("maxTradesPerDay", s.maxTradesPerDay)
                put("cooldownHoursAfterLosses", s.cooldownHoursAfterLosses)
                put("consecutiveLossesForCooldown", s.consecutiveLossesForCooldown)
                put("lastRiskLimitSavedAtMillis", s.lastRiskLimitSavedAtMillis)
                put("scalpRiskPercent", s.scalpRiskPercent)
                put("scalpLeverage", s.scalpLeverage)
                val scalpChecklistArr = JSONArray()
                s.scalpChecklistItems
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { scalpChecklistArr.put(it) }
                put("scalpChecklistItems", scalpChecklistArr)
                put("defaultMakerFeePct", s.defaultMakerFeePct)
                put("defaultTakerFeePct", s.defaultTakerFeePct)
                put("autoFillFeeOnClose", s.autoFillFeeOnClose)
                put("appLanguage", s.appLanguage)
                put("displayCurrency", s.displayCurrency)
                put("sessionTimezone", s.sessionTimezone)
                put("aiCoachStyle", s.aiCoachStyle)
            }
            root.put("settings", settingsObj)
        }
        return root.toString(2)
    }

    fun parseJsonBackup(jsonText: String): FullBackupPayload {
        val root = JSONObject(jsonText)

        val accounts = mutableListOf<AccountEntity>()
        val accArr = root.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accArr.length()) {
            val o = accArr.getJSONObject(i)
            accounts.add(
                AccountEntity(
                    id = o.optLong("id", (i + 1).toLong()),
                    name = o.optString("name", "Main Account"),
                    startingBalance = o.optDouble("startingBalance", 10000.0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val txs = mutableListOf<CapitalTransactionEntity>()
        val txArr = root.optJSONArray("capitalTransactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            txs.add(
                CapitalTransactionEntity(
                    id = o.optLong("id", 0L),
                    accountId = o.optLong("accountId", accounts.firstOrNull()?.id ?: 1L),
                    type = o.optString("type", CapitalTxType.DEPOSIT.name),
                    amount = o.optDouble("amount", 0.0),
                    note = o.optString("note", ""),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }

        val rules = mutableListOf<RuleItemEntity>()
        val rulesArr = root.optJSONArray("rules") ?: JSONArray()
        for (i in 0 until rulesArr.length()) {
            val o = rulesArr.getJSONObject(i)
            val parsedMarket = MarketType.fromString(o.optString("marketType", MarketType.FUTURE.name)).name
            rules.add(
                RuleItemEntity(
                    id = o.optLong("id", 0L),
                    orderIndex = o.optInt("orderIndex", i),
                    text = o.optString("text", ""),
                    isChecked = o.optBoolean("isChecked", false),
                    marketType = parsedMarket
                )
            )
        }

        val strategies = mutableListOf<StrategyEntity>()
        val stratArr = root.optJSONArray("strategies") ?: JSONArray()
        for (i in 0 until stratArr.length()) {
            val o = stratArr.getJSONObject(i)
            strategies.add(
                StrategyEntity(
                    id = o.optLong("id", 0L),
                    name = o.optString("name", "Retracement")
                )
            )
        }

        val tradeTags = mutableListOf<TradeTagEntity>()
        val tagsArr = root.optJSONArray("tradeTags") ?: root.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagsArr.length()) {
            val o = tagsArr.getJSONObject(i)
            val tagName = TradeTagCodec.normalize(o.optString("name", ""))
            if (tagName.isNotEmpty()) {
                tradeTags.add(
                    TradeTagEntity(
                        id = o.optLong("id", 0L),
                        name = tagName
                    )
                )
            }
        }

        val trades = mutableListOf<TradeEntity>()
        val tradesArr = root.optJSONArray("trades") ?: JSONArray()
        for (i in 0 until tradesArr.length()) {
            val o = tradesArr.getJSONObject(i)
            val closeMillis = if (o.isNull("closeTimeMillis")) null else o.optLong("closeTimeMillis", 0L).takeIf { it > 0L }
            trades.add(
                TradeEntity(
                    id = o.optLong("id", 0L),
                    tradeNumber = o.optInt("tradeNumber", i + 1),
                    marketType = o.optString("marketType", MarketType.FUTURE.name),
                    accountId = o.optLong("accountId", accounts.firstOrNull()?.id ?: 1L),
                    openTimeMillis = o.optLong("openTimeMillis", System.currentTimeMillis()),
                    closeTimeMillis = closeMillis,
                    pair = o.optString("pair", "BTCUSDT.P"),
                    side = o.optString("side", TradeSide.LONG.name),
                    strategy = o.optString("strategy", "Retracement"),
                    accountBalanceAtEntry = o.optDouble("accountBalanceAtEntry", 10000.0),
                    riskPercent = o.optDouble("riskPercent", 2.0),
                    entryPrice = o.optDouble("entryPrice", 0.0),
                    stopLossPrice = o.optDouble("stopLossPrice", 0.0),
                    takeProfitPrice = o.optDouble("takeProfitPrice", 0.0),
                    exitPrice = o.optDouble("exitPrice", 0.0),
                    feeDollar = o.optDouble("feeDollar", 0.0),
                    fundingDollar = o.optDouble("fundingDollar", 0.0),
                    isBreakevenMoved = o.optBoolean("isBreakevenMoved", false),
                    leverage = o.optDouble("leverage", 5.0),
                    reasonBefore = o.optString("reasonBefore", ""),
                    emotionBefore = o.optString("emotionBefore", "Calm"),
                    ruleCheck = RuleCheckStatus.fromString(o.optString("ruleCheck", RuleCheckStatus.FULL.name)).name,
                    status = o.optString("status", TradeStatus.RUN.name),
                    pnlDollar = o.optDouble("pnlDollar", 0.0),
                    pnlRMultiple = o.optDouble("pnlRMultiple", 0.0),
                    pnlPercent = o.optDouble("pnlPercent", 0.0),
                    emotionAfter = o.optString("emotionAfter", ""),
                    grade = o.optInt("grade", 7).coerceIn(1, 10),
                    lessonLearned = o.optString("lessonLearned", ""),
                    screenshotPath = o.optString("screenshotPath", "").ifBlank { null },
                    afterScreenshotPath = o.optString("afterScreenshotPath", "").ifBlank { null },
                    chartLink = o.optString("chartLink", ""),
                    isDummy = o.optBoolean("isDummy", false),
                    tags = TradeTagCodec.encode(TradeTagCodec.decode(o.optString("tags", "")))
                )
            )
        }

        val mtmUpdates = mutableListOf<MtmUpdateEntity>()
        val mtmArr = root.optJSONArray("mtmUpdates") ?: JSONArray()
        for (i in 0 until mtmArr.length()) {
            val o = mtmArr.getJSONObject(i)
            mtmUpdates.add(
                MtmUpdateEntity(
                    id = o.optLong("id", 0L),
                    tradeId = o.optLong("tradeId", 0L),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                    markPrice = o.optDouble("markPrice", 0.0),
                    unrealizedPnlDollar = o.optDouble("unrealizedPnlDollar", 0.0),
                    unrealizedPnlR = o.optDouble("unrealizedPnlR", 0.0),
                    unrealizedPnlPercent = o.optDouble("unrealizedPnlPercent", 0.0),
                    note = o.optString("note", "")
                )
            )
        }

        val partialExits = mutableListOf<PartialExitEntity>()
        val partialArr = root.optJSONArray("partialExits") ?: JSONArray()
        for (i in 0 until partialArr.length()) {
            val o = partialArr.getJSONObject(i)
            val tradeId = o.optLong("tradeId", 0L)
            if (tradeId > 0L) {
                partialExits.add(
                    PartialExitEntity(
                        id = o.optLong("id", 0L),
                        tradeId = tradeId,
                        label = o.optString("label", "TP1").ifBlank { "TP1" },
                        closedPercent = o.optDouble("closedPercent", 0.0).coerceIn(0.0, 100.0),
                        exitPrice = o.optDouble("exitPrice", 0.0),
                        feeDollar = o.optDouble("feeDollar", 0.0),
                        realizedPnlDollar = o.optDouble("realizedPnlDollar", 0.0),
                        realizedPnlR = o.optDouble("realizedPnlR", 0.0),
                        timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                        note = o.optString("note", "")
                    )
                )
            }
        }

        val settingsObj = root.optJSONObject("settings") ?: root.optJSONObject("appSettings")
        val parsedSettings = settingsObj?.let { obj ->
            val checklistArr = obj.optJSONArray("scalpChecklistItems")
            val parsedItems = mutableListOf<String>()
            if (checklistArr != null) {
                for (i in 0 until checklistArr.length()) {
                    val item = checklistArr.optString(i, "").trim()
                    if (item.isNotEmpty()) {
                        parsedItems.add(item)
                    }
                }
            }
            AppSettingsBackup(
                defaultRiskPercent = obj.optDouble("defaultRiskPercent", 1.0).coerceIn(0.1, 100.0),
                dailyLossLimitPct = obj.optDouble("dailyLossLimitPct", 6.0).coerceIn(0.1, 100.0),
                dailyProfitLimitPct = obj.optDouble("dailyProfitLimitPct", 6.0).coerceIn(0.1, 1000.0),
                weeklyLossLimitPct = obj.optDouble("weeklyLossLimitPct", 10.0).coerceIn(0.1, 100.0),
                weeklyProfitLimitPct = obj.optDouble("weeklyProfitLimitPct", 10.0).coerceIn(0.1, 1000.0),
                maxActiveFutures = obj.optInt("maxActiveFutures", 3).coerceAtLeast(1),
                maxTradesPerDay = obj.optInt("maxTradesPerDay", 2).coerceAtLeast(1),
                cooldownHoursAfterLosses = obj.optInt("cooldownHoursAfterLosses", 2).coerceAtLeast(0),
                consecutiveLossesForCooldown = obj.optInt("consecutiveLossesForCooldown", 2).coerceAtLeast(1),
                lastRiskLimitSavedAtMillis = obj.optLong("lastRiskLimitSavedAtMillis", 0L).coerceAtLeast(0L),
                scalpRiskPercent = obj.optDouble("scalpRiskPercent", 1.0).coerceIn(0.1, 100.0),
                scalpLeverage = obj.optDouble("scalpLeverage", 50.0).coerceIn(1.0, 200.0),
                scalpChecklistItems = parsedItems.ifEmpty { PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS },
                defaultMakerFeePct = obj.optDouble("defaultMakerFeePct", 0.02).coerceIn(0.0, 5.0),
                defaultTakerFeePct = obj.optDouble("defaultTakerFeePct", 0.05).coerceIn(0.0, 5.0),
                autoFillFeeOnClose = obj.optBoolean("autoFillFeeOnClose", true),
                appLanguage = obj.optString("appLanguage", "EN").ifBlank { "EN" },
                displayCurrency = obj.optString("displayCurrency", "USD").ifBlank { "USD" },
                sessionTimezone = obj.optString("sessionTimezone", "LOCAL").ifBlank { "LOCAL" },
                aiCoachStyle = obj.optString("aiCoachStyle", "BALANCED").ifBlank { "BALANCED" }
            )
        }

        return FullBackupPayload(
            accounts = accounts,
            transactions = txs,
            rules = rules,
            strategies = strategies,
            trades = trades,
            mtmUpdates = mtmUpdates,
            tradeTags = tradeTags,
            partialExits = partialExits,
            settings = parsedSettings
        )
    }

    /**
     * Packages backup.json (with relative screenshot filenames under screenshots/)
     * and all referenced local screenshot files into a ZIP archive.
     *
     * @return number of unique screenshot files packaged into the archive.
     */
    fun exportToZip(payload: FullBackupPayload, outputStream: OutputStream): Int {
        val sourceToRelativePath = LinkedHashMap<String, String>()
        val usedFileNames = HashSet<String>()
        val filesToPackage = mutableListOf<Pair<File, String>>()

        fun packageImagePath(rawPath: String?, fallbackName: String): String? {
            val cleaned = rawPath?.trim().orEmpty()
            if (cleaned.isBlank()) return null
            val sourceFile = File(cleaned)
            if (!sourceFile.exists() || !sourceFile.isFile) return null
            val canonicalKey = runCatching { sourceFile.canonicalPath }.getOrDefault(sourceFile.absolutePath)
            return sourceToRelativePath.getOrPut(canonicalKey) {
                val safeBase = sanitizeScreenshotFileName(
                    sourceFile.name.ifBlank { fallbackName }
                )
                val uniqueName = allocateUniqueFileName(safeBase, usedFileNames)
                val entryPath = "$ZIP_SCREENSHOTS_PREFIX$uniqueName"
                filesToPackage.add(sourceFile to entryPath)
                entryPath
            }
        }

        val portableTrades = payload.trades.map { trade ->
            trade.copy(
                screenshotPath = packageImagePath(trade.screenshotPath, "chart_${trade.id}.jpg"),
                afterScreenshotPath = packageImagePath(trade.afterScreenshotPath, "chart_after_${trade.id}.jpg")
            )
        }

        val portablePayload = payload.copy(trades = portableTrades)
        val jsonBytes = exportToJson(portablePayload).toByteArray(Charsets.UTF_8)

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            zos.putNextEntry(ZipEntry(ZIP_BACKUP_JSON_ENTRY))
            zos.write(jsonBytes)
            zos.closeEntry()

            filesToPackage.forEach { (file, entryPath) ->
                zos.putNextEntry(ZipEntry(entryPath))
                file.inputStream().use { input ->
                    input.copyTo(zos)
                }
                zos.closeEntry()
            }
            zos.flush()
        }

        return filesToPackage.size
    }

    /**
     * Extracts screenshots/ from a full backup ZIP into [screenshotsDir] (with Zip Slip protection),
     * parses backup.json, and remaps each trade's screenshotPath to its new local file path.
     */
    fun importFromZip(inputStream: InputStream, screenshotsDir: File): ZipImportResult {
        if (!screenshotsDir.exists()) {
            screenshotsDir.mkdirs()
        }
        val canonicalScreenshotsDir = screenshotsDir.canonicalFile

        var backupJsonText: String? = null
        val extractedPaths = mutableMapOf<String, String>()
        var extractedCount = 0

        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normalized = entry.name.replace('\\', '/').trimStart('/')
                    val segments = normalized.split('/')
                    val hasTraversal = segments.any { it == ".." || it.isBlank() }

                    if (!hasTraversal) {
                        when {
                            normalized == ZIP_BACKUP_JSON_ENTRY -> {
                                val baos = ByteArrayOutputStream()
                                val buffer = ByteArray(8192)
                                var totalBytes = 0
                                while (true) {
                                    val read = zis.read(buffer)
                                    if (read == -1) break
                                    totalBytes += read
                                    if (totalBytes > MAX_JSON_BYTES) {
                                        error("backup.json exceeds maximum supported size")
                                    }
                                    baos.write(buffer, 0, read)
                                }
                                backupJsonText = baos.toString(Charsets.UTF_8.name())
                            }

                            normalized.startsWith(ZIP_SCREENSHOTS_PREFIX) && segments.size == 2 -> {
                                val fileName = sanitizeScreenshotFileName(segments[1])
                                if (fileName.isNotBlank() && fileName != "." && fileName != "..") {
                                    val destFile = File(canonicalScreenshotsDir, fileName).canonicalFile
                                    if (destFile.parentFile == canonicalScreenshotsDir) {
                                        FileOutputStream(destFile).use { fos ->
                                            val buffer = ByteArray(8192)
                                            while (true) {
                                                val read = zis.read(buffer)
                                                if (read == -1) break
                                                fos.write(buffer, 0, read)
                                            }
                                        }
                                        extractedPaths["$ZIP_SCREENSHOTS_PREFIX$fileName"] = destFile.absolutePath
                                        extractedPaths[fileName] = destFile.absolutePath
                                        extractedCount++
                                    }
                                }
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val json = backupJsonText
            ?: throw IllegalArgumentException("Invalid backup ZIP: backup.json was not found")
        val parsed = parseJsonBackup(json)

        fun remapImagePath(rawPath: String?): String? {
            val cleaned = rawPath?.trim().orEmpty()
            if (cleaned.isBlank()) return null
            val normalizedRef = cleaned.replace('\\', '/').trimStart('/')
            val baseName = sanitizeScreenshotFileName(normalizedRef.substringAfterLast('/'))
            return extractedPaths[normalizedRef]
                ?: extractedPaths["$ZIP_SCREENSHOTS_PREFIX$baseName"]
                ?: extractedPaths[baseName]
        }

        val remappedTrades = parsed.trades.map { trade ->
            trade.copy(
                screenshotPath = remapImagePath(trade.screenshotPath),
                afterScreenshotPath = remapImagePath(trade.afterScreenshotPath)
            )
        }

        return ZipImportResult(
            payload = parsed.copy(trades = remappedTrades),
            screenshotCount = extractedCount
        )
    }

    private fun sanitizeScreenshotFileName(rawName: String): String {
        val base = rawName.replace('\\', '/').substringAfterLast('/')
        val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (cleaned.isBlank() || cleaned == "." || cleaned == "..") "chart.jpg" else cleaned
    }

    private fun allocateUniqueFileName(desiredName: String, usedNames: MutableSet<String>): String {
        if (usedNames.add(desiredName)) return desiredName
        val dotIdx = desiredName.lastIndexOf('.')
        val stem = if (dotIdx > 0) desiredName.substring(0, dotIdx) else desiredName
        val ext = if (dotIdx > 0) desiredName.substring(dotIdx) else ""
        var counter = 1
        while (true) {
            val candidate = "${stem}_${counter}${ext}"
            if (usedNames.add(candidate)) return candidate
            counter++
        }
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else value
    }

    fun exportTradesToCsv(trades: List<TradeEntity>, accounts: List<AccountEntity>): String {
        val accMap = accounts.associateBy { it.id }
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine(
            "TradeNumber,MarketType,Account,OpenDateTime,CloseDateTime,Pair,Side,Strategy,AccountBalance,RiskPercent,EntryPrice,StopLoss,TakeProfit,Leverage,ReasonBefore,EmotionBefore,RuleCheck,Status,PnLDollar,PnLRMultiple,PnLPercent,EmotionAfter,Grade,LessonLearned,ChartLink,ExitPrice,FeeDollar,FundingDollar,IsBreakevenMoved,Tags"
        )
        trades.forEach { t ->
            val accName = accMap[t.accountId]?.name ?: "Main Account"
            val openStr = df.format(Date(t.openTimeMillis))
            val closeStr = t.closeTimeMillis?.let { df.format(Date(it)) } ?: ""
            val cols = listOf(
                t.tradeNumber.toString(),
                t.marketType,
                accName,
                openStr,
                closeStr,
                t.pair,
                t.side,
                t.strategy,
                t.accountBalanceAtEntry.toString(),
                t.riskPercent.toString(),
                t.entryPrice.toString(),
                t.stopLossPrice.toString(),
                t.takeProfitPrice.toString(),
                t.leverage.toString(),
                t.reasonBefore,
                t.emotionBefore,
                t.ruleCheck,
                t.status,
                t.pnlDollar.toString(),
                t.pnlRMultiple.toString(),
                t.pnlPercent.toString(),
                t.emotionAfter,
                t.grade.toString(),
                t.lessonLearned,
                t.chartLink,
                t.exitPrice.toString(),
                t.feeDollar.toString(),
                t.fundingDollar.toString(),
                t.isBreakevenMoved.toString(),
                t.tags
            )
            sb.appendLine(cols.joinToString(",") { csvEscape(it) })
        }
        return sb.toString()
    }

    fun parseCsvTrades(csvText: String, defaultAccountId: Long, accounts: List<AccountEntity>): List<TradeEntity> {
        val lines = parseCsvRows(csvText)
        if (lines.size <= 1) return emptyList()
        val accByName = accounts.associateBy { it.name.lowercase(Locale.US) }
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val result = mutableListOf<TradeEntity>()

        for (i in 1 until lines.size) {
            val cols = lines[i]
            if (cols.size < 18) continue
            fun col(idx: Int): String = cols.getOrNull(idx)?.trim() ?: ""
            val openMs = runCatching { df.parse(col(3))?.time }.getOrNull() ?: System.currentTimeMillis()
            val closeMs = col(4).takeIf { it.isNotBlank() }?.let { runCatching { df.parse(it)?.time }.getOrNull() }
            val accId = accByName[col(2).lowercase(Locale.US)]?.id ?: defaultAccountId

            result.add(
                TradeEntity(
                    tradeNumber = col(0).toIntOrNull() ?: i,
                    marketType = MarketType.fromString(col(1)).name,
                    accountId = accId,
                    openTimeMillis = openMs,
                    closeTimeMillis = closeMs,
                    pair = col(5).ifBlank { "BTCUSDT.P" },
                    side = TradeSide.fromString(col(6)).name,
                    strategy = col(7).ifBlank { "Retracement" },
                    accountBalanceAtEntry = col(8).toDoubleOrNull() ?: 10000.0,
                    riskPercent = col(9).toDoubleOrNull() ?: 2.0,
                    entryPrice = col(10).toDoubleOrNull() ?: 0.0,
                    stopLossPrice = col(11).toDoubleOrNull() ?: 0.0,
                    takeProfitPrice = col(12).toDoubleOrNull() ?: 0.0,
                    exitPrice = col(25).toDoubleOrNull() ?: 0.0,
                    feeDollar = col(26).toDoubleOrNull() ?: 0.0,
                    fundingDollar = col(27).toDoubleOrNull() ?: 0.0,
                    isBreakevenMoved = col(28).equals("true", ignoreCase = true) || col(28) == "1",
                    leverage = col(13).toDoubleOrNull() ?: 5.0,
                    reasonBefore = col(14),
                    emotionBefore = col(15).ifBlank { "Calm" },
                    ruleCheck = RuleCheckStatus.fromString(col(16)).name,
                    status = TradeStatus.fromString(col(17)).name,
                    pnlDollar = col(18).toDoubleOrNull() ?: 0.0,
                    pnlRMultiple = col(19).toDoubleOrNull() ?: 0.0,
                    pnlPercent = col(20).toDoubleOrNull() ?: 0.0,
                    emotionAfter = col(21),
                    grade = (col(22).toIntOrNull() ?: 7).coerceIn(1, 10),
                    lessonLearned = col(23),
                    chartLink = col(24),
                    isDummy = false,
                    tags = TradeTagCodec.encode(TradeTagCodec.decode(col(29)))
                )
            )
        }
        return result
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> { /* skip */ }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(c)
                }
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    fun formatStorageBytes(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        if (safeBytes == 0L) return "0 KB"
        val mbThreshold = 1024L * 1024L
        return if (safeBytes >= mbThreshold) {
            val mb = safeBytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.2f MB", mb)
        } else {
            val kb = ((safeBytes + 1023L) / 1024L).coerceAtLeast(1L)
            "$kb KB"
        }
    }

    fun computeStorageSummary(context: Context, totalTradesCount: Int): LocalStorageSummary {
        val screenshotsDir = File(context.filesDir, "screenshots")
        var screenshotCount = 0
        var screenshotsBytes = 0L
        if (screenshotsDir.exists() && screenshotsDir.isDirectory) {
            screenshotsDir.listFiles().orEmpty().forEach { file ->
                if (file.isFile) {
                    screenshotCount++
                    screenshotsBytes += file.length().coerceAtLeast(0L)
                }
            }
        }

        val dbFile = context.getDatabasePath("tradeledger_db")
        val dbFiles = listOf(
            dbFile,
            File("${dbFile.path}-wal"),
            File("${dbFile.path}-shm")
        )
        val dbBytes = dbFiles.sumOf { file ->
            if (file.exists() && file.isFile) file.length().coerceAtLeast(0L) else 0L
        }

        return LocalStorageSummary(
            totalTradesCount = totalTradesCount.coerceAtLeast(0),
            screenshotFileCount = screenshotCount,
            screenshotsBytes = screenshotsBytes,
            databaseBytes = dbBytes
        )
    }

    fun clearUnusedScreenshots(
        screenshotsDir: File,
        referencedPaths: Collection<String>
    ): CleanupScreenshotsResult {
        if (!screenshotsDir.exists() || !screenshotsDir.isDirectory) {
            return CleanupScreenshotsResult(deletedCount = 0, freedBytes = 0L)
        }
        val canonicalDir = runCatching { screenshotsDir.canonicalFile }.getOrDefault(screenshotsDir.absoluteFile)
        val referencedCanonicalPaths = HashSet<String>()
        val referencedNames = HashSet<String>()

        referencedPaths.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty()) {
                val refFile = File(trimmed)
                val canonical = runCatching { refFile.canonicalPath }.getOrDefault(refFile.absolutePath)
                referencedCanonicalPaths.add(canonical)
                if (refFile.name.isNotBlank()) {
                    referencedNames.add(refFile.name)
                }
            }
        }

        var deletedCount = 0
        var freedBytes = 0L
        screenshotsDir.listFiles().orEmpty().forEach { file ->
            if (!file.isFile) return@forEach
            val canonicalFile = runCatching { file.canonicalFile }.getOrDefault(file.absoluteFile)
            if (canonicalFile.parentFile != canonicalDir) return@forEach
            val isReferenced = canonicalFile.path in referencedCanonicalPaths || file.name in referencedNames
            if (!isReferenced) {
                val size = file.length().coerceAtLeast(0L)
                if (file.delete()) {
                    deletedCount++
                    freedBytes += size
                }
            }
        }
        return CleanupScreenshotsResult(deletedCount = deletedCount, freedBytes = freedBytes)
    }

    fun clearAllScreenshots(screenshotsDir: File): CleanupScreenshotsResult {
        return clearUnusedScreenshots(screenshotsDir = screenshotsDir, referencedPaths = emptySet())
    }
}
