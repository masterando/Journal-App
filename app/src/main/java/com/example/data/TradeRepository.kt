package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class TradeRepository(
    private val db: AppDatabase,
    private val prefs: PreferencesManager
) {
    private val accountDao = db.accountDao()
    private val capitalDao = db.capitalTransactionDao()
    private val ruleDao = db.ruleDao()
    private val strategyDao = db.strategyDao()
    private val tradeTagDao = db.tradeTagDao()
    private val tradeDao = db.tradeDao()
    private val mtmDao = db.mtmUpdateDao()
    private val partialExitDao = db.partialExitDao()

    val accounts: Flow<List<AccountEntity>> = accountDao.observeAll()
    val capitalTransactions: Flow<List<CapitalTransactionEntity>> = capitalDao.observeAll()
    val rules: Flow<List<RuleItemEntity>> = ruleDao.observeAll()
    val strategies: Flow<List<StrategyEntity>> = strategyDao.observeAll()
    val tradeTags: Flow<List<TradeTagEntity>> = tradeTagDao.observeAll()
    val trades: Flow<List<TradeEntity>> = tradeDao.observeAll()
    val mtmUpdates: Flow<List<MtmUpdateEntity>> = mtmDao.observeAll()
    val partialExits: Flow<List<PartialExitEntity>> = partialExitDao.observeAll()
    val customGeminiApiKey: Flow<String> = prefs.customGeminiApiKey
    val appPreferences: Flow<AppPreferences> = prefs.appPreferences
    val isPrivacyMode: Flow<Boolean> = prefs.isPrivacyMode
    val riskGuardrailSettings: Flow<RiskGuardrailSettings> = prefs.riskGuardrailSettings
    val lastRiskLimitSavedAtMillis: Flow<Long> = prefs.lastRiskLimitSavedAtMillis
    val scalpRiskPercent: Flow<Double> = prefs.scalpRiskPercent
    val scalpLeverage: Flow<Double> = prefs.scalpLeverage
    val scalpChecklistItems: Flow<List<String>> = prefs.scalpChecklistItems
    val defaultMakerFeePct: Flow<Double> = prefs.defaultMakerFeePct
    val defaultTakerFeePct: Flow<Double> = prefs.defaultTakerFeePct
    val autoFillFeeOnClose: Flow<Boolean> = prefs.autoFillFeeOnClose
    val aiCoachStyle: Flow<String> = prefs.aiCoachStyle
    val sessionTimezone: Flow<String> = prefs.sessionTimezone
    val appLockEnabled: Flow<Boolean> = prefs.appLockEnabled
    val hasCompletedAuthGate: Flow<Boolean> = prefs.hasCompletedAuthGate
    val autoCloudSyncEnabled: Flow<Boolean> = prefs.autoCloudSyncEnabled
    val lastCloudSyncMillis: Flow<Long> = prefs.lastCloudSyncMillis
    val lastUsedTradeDefaults: Flow<LastUsedTradeDefaults> = prefs.lastUsedTradeDefaults

    suspend fun ensureSeeded() {
        if (tradeTagDao.getAllOnce().isEmpty()) {
            tradeTagDao.insertAll(SeedData.defaultTags.map { TradeTagEntity(name = it) })
        }
        if (ruleDao.getByMarketTypeOnce(MarketType.SPOT.name).isEmpty()) {
            ruleDao.insertAll(
                SeedData.defaultSpotRules.mapIndexed { idx, text ->
                    RuleItemEntity(
                        orderIndex = idx,
                        text = text,
                        isChecked = false,
                        marketType = MarketType.SPOT.name
                    )
                }
            )
        }
        if (prefs.isSeeded()) {
            // Make sure at least one account exists
            if (accountDao.getAllOnce().isEmpty()) {
                accountDao.insert(AccountEntity(name = "Main Account", startingBalance = 10000.0))
            }
            return
        }
        val existingAccounts = accountDao.getAllOnce()
        val mainAccountId = if (existingAccounts.isEmpty()) {
            val id = accountDao.insert(AccountEntity(name = "Main Account", startingBalance = 10000.0))
            accountDao.insert(AccountEntity(name = "Sub Account", startingBalance = 2500.0))
            id
        } else {
            existingAccounts.first().id
        }

        if (ruleDao.getByMarketTypeOnce(MarketType.FUTURE.name).isEmpty()) {
            ruleDao.insertAll(
                SeedData.defaultRules.mapIndexed { idx, text ->
                    RuleItemEntity(
                        orderIndex = idx,
                        text = text,
                        isChecked = false,
                        marketType = MarketType.FUTURE.name
                    )
                }
            )
        }

        if (strategyDao.getAllOnce().isEmpty()) {
            strategyDao.insertAll(SeedData.defaultStrategies.map { StrategyEntity(name = it) })
        }

        if (tradeDao.getAllOnce().isEmpty()) {
            tradeDao.insertAll(SeedData.createDummyTrades(mainAccountId))
        }

        prefs.markSeeded()
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) = prefs.setCustomGeminiApiKey(apiKey)
    suspend fun saveRiskGuardrailSettings(settings: RiskGuardrailSettings) = prefs.saveRiskGuardrailSettings(settings)
    suspend fun setAppLanguage(language: String) = prefs.setAppLanguage(language)
    suspend fun setDisplayCurrency(currency: String) = prefs.setDisplayCurrency(currency)
    suspend fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
    suspend fun setCompactDensityEnabled(enabled: Boolean) = prefs.setCompactDensityEnabled(enabled)
    suspend fun setPrivacyMode(enabled: Boolean) = prefs.setPrivacyMode(enabled)
    suspend fun saveScalpSettings(riskPercent: Double, leverage: Double) =
        prefs.saveScalpSettings(riskPercent, leverage)
    suspend fun saveScalpChecklistItems(items: List<String>) =
        prefs.saveScalpChecklistItems(items)
    suspend fun saveFeeSettings(makerFeePct: Double, takerFeePct: Double, autoFillFeeOnClose: Boolean) =
        prefs.saveFeeSettings(makerFeePct, takerFeePct, autoFillFeeOnClose)
    suspend fun saveAiCoachStyle(style: String) = prefs.saveAiCoachStyle(style)
    suspend fun setSessionTimezone(timezone: String) = prefs.setSessionTimezone(timezone)
    suspend fun setAppLockEnabled(enabled: Boolean) = prefs.setAppLockEnabled(enabled)
    suspend fun setHasCompletedAuthGate(completed: Boolean) = prefs.setHasCompletedAuthGate(completed)
    suspend fun setAutoCloudSyncEnabled(enabled: Boolean) = prefs.setAutoCloudSyncEnabled(enabled)
    suspend fun setLastCloudSyncMillis(timestampMillis: Long) = prefs.setLastCloudSyncMillis(timestampMillis)

    // Rules
    suspend fun toggleRule(rule: RuleItemEntity) = ruleDao.update(rule.copy(isChecked = !rule.isChecked))
    suspend fun updateRuleText(rule: RuleItemEntity, newText: String) = ruleDao.update(rule.copy(text = newText.trim()))
    suspend fun addRule(text: String, marketType: MarketType = MarketType.FUTURE) {
        val marketRules = ruleDao.getByMarketTypeOnce(marketType.name)
        val nextIndex = (marketRules.maxOfOrNull { it.orderIndex } ?: -1) + 1
        ruleDao.insert(
            RuleItemEntity(
                orderIndex = nextIndex,
                text = text.trim(),
                isChecked = false,
                marketType = marketType.name
            )
        )
    }
    suspend fun deleteRule(rule: RuleItemEntity) = ruleDao.delete(rule)
    suspend fun resetChecklist(marketType: MarketType = MarketType.FUTURE) =
        ruleDao.resetChecksForMarket(marketType.name)

    suspend fun moveRuleUp(rule: RuleItemEntity) = moveRule(rule, moveUp = true)
    suspend fun moveRuleDown(rule: RuleItemEntity) = moveRule(rule, moveUp = false)

    private suspend fun moveRule(rule: RuleItemEntity, moveUp: Boolean) {
        val sameMarket = ruleDao.getByMarketTypeOnce(rule.marketType)
        val currentIdx = sameMarket.indexOfFirst { it.id == rule.id }
        if (currentIdx == -1) return
        val targetIdx = if (moveUp) currentIdx - 1 else currentIdx + 1
        if (targetIdx !in sameMarket.indices) return

        val reordered = sameMarket.toMutableList()
        val moving = reordered[currentIdx]
        reordered[currentIdx] = reordered[targetIdx]
        reordered[targetIdx] = moving

        val originalOrderById = sameMarket.associate { it.id to it.orderIndex }
        val changed = reordered.mapIndexedNotNull { idx, item ->
            if (originalOrderById[item.id] != idx) item.copy(orderIndex = idx) else null
        }
        if (changed.isNotEmpty()) {
            ruleDao.updateAll(changed)
        }
    }

    // Accounts & Capital
    suspend fun addAccount(name: String, startingBalance: Double): Long {
        return accountDao.insert(AccountEntity(name = name.trim(), startingBalance = startingBalance))
    }
    suspend fun updateAccount(account: AccountEntity) = accountDao.update(account)
    suspend fun deleteAccount(account: AccountEntity) {
        val all = accountDao.getAllOnce()
        if (all.size <= 1) return // Keep at least 1 account
        capitalDao.deleteByAccountId(account.id)
        mtmDao.deleteByAccountId(account.id)
        partialExitDao.deleteByAccountId(account.id)
        tradeDao.deleteByAccountId(account.id)
        accountDao.delete(account)
    }

    suspend fun addCapitalTransaction(accountId: Long, type: CapitalTxType, amount: Double, note: String) {
        capitalDao.insert(
            CapitalTransactionEntity(
                accountId = accountId,
                type = type.name,
                amount = amount,
                note = note.trim(),
                timestamp = System.currentTimeMillis()
            )
        )
    }
    suspend fun deleteCapitalTransaction(tx: CapitalTransactionEntity) = capitalDao.delete(tx)

    // Strategies
    suspend fun addStrategy(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val exists = strategyDao.getAllOnce().any { it.name.equals(trimmed, ignoreCase = true) }
        if (!exists) strategyDao.insert(StrategyEntity(name = trimmed))
    }
    suspend fun deleteStrategy(strategy: StrategyEntity) {
        if (strategyDao.getAllOnce().size <= 1) return
        strategyDao.delete(strategy)
    }

    // Custom Trade Tags
    suspend fun addTradeTag(name: String) {
        val cleaned = TradeTagCodec.normalize(name)
        if (cleaned.isBlank()) return
        val exists = tradeTagDao.getAllOnce().any { it.name.equals(cleaned, ignoreCase = true) }
        if (!exists) tradeTagDao.insert(TradeTagEntity(name = cleaned))
    }

    suspend fun deleteTradeTag(tag: TradeTagEntity) = tradeTagDao.delete(tag)

    // Trades
    suspend fun getNextTradeNumber(marketType: MarketType): Int {
        return tradeDao.getMaxTradeNumber(marketType.name) + 1
    }

    suspend fun saveTrade(trade: TradeEntity, recordAsLastUsed: Boolean = true): Long {
        val normalizedTags = TradeTagCodec.encode(trade.tagList())
        trade.tagList().forEach { addTradeTag(it) }
        val savedId = if (trade.id == 0L) {
            val number = if (trade.tradeNumber > 0) trade.tradeNumber else getNextTradeNumber(MarketType.fromString(trade.marketType))
            tradeDao.insert(trade.copy(tradeNumber = number, isDummy = false, tags = normalizedTags))
        } else {
            tradeDao.update(trade.copy(isDummy = false, tags = normalizedTags))
            trade.id
        }
        if (recordAsLastUsed) {
            prefs.saveLastUsedTradeDefaults(trade)
        }
        return savedId
    }

    suspend fun deleteTrade(trade: TradeEntity) {
        mtmDao.deleteByTradeId(trade.id)
        partialExitDao.deleteByTradeId(trade.id)
        tradeDao.delete(trade)
    }

    suspend fun clearDummyData() {
        mtmDao.deleteForDummyTrades()
        partialExitDao.deleteForDummyTrades()
        tradeDao.deleteDummyTrades()
    }

    suspend fun getTradeCount(): Int = tradeDao.getAllOnce().size

    suspend fun getReferencedScreenshotPaths(): Set<String> {
        val paths = LinkedHashSet<String>()
        tradeDao.getAllOnce().forEach { trade ->
            trade.screenshotPath?.trim()?.takeIf { it.isNotEmpty() }?.let { paths.add(it) }
            trade.afterScreenshotPath?.trim()?.takeIf { it.isNotEmpty() }?.let { paths.add(it) }
        }
        return paths
    }

    suspend fun resetAllData() {
        mtmDao.deleteAll()
        partialExitDao.deleteAll()
        tradeDao.deleteAll()
        capitalDao.deleteAll()
        accountDao.deleteAll()

        accountDao.insert(AccountEntity(name = "Main Account", startingBalance = 10000.0))

        ruleDao.resetAllChecks()
        if (ruleDao.getByMarketTypeOnce(MarketType.FUTURE.name).isEmpty()) {
            ruleDao.insertAll(
                SeedData.defaultRules.mapIndexed { idx, text ->
                    RuleItemEntity(
                        orderIndex = idx,
                        text = text,
                        isChecked = false,
                        marketType = MarketType.FUTURE.name
                    )
                }
            )
        }
        if (ruleDao.getByMarketTypeOnce(MarketType.SPOT.name).isEmpty()) {
            ruleDao.insertAll(
                SeedData.defaultSpotRules.mapIndexed { idx, text ->
                    RuleItemEntity(
                        orderIndex = idx,
                        text = text,
                        isChecked = false,
                        marketType = MarketType.SPOT.name
                    )
                }
            )
        }
        if (strategyDao.getAllOnce().isEmpty()) {
            strategyDao.insertAll(SeedData.defaultStrategies.map { StrategyEntity(name = it) })
        }
        if (tradeTagDao.getAllOnce().isEmpty()) {
            tradeTagDao.insertAll(SeedData.defaultTags.map { TradeTagEntity(name = it) })
        }
        prefs.markSeeded()
    }

    // Mark-to-Market (MTM) Updates
    suspend fun addMtmUpdate(update: MtmUpdateEntity): Long {
        val freshUpdate = if (update.id != 0L) update.copy(id = 0L) else update
        return mtmDao.insert(freshUpdate)
    }
    suspend fun deleteMtmUpdate(update: MtmUpdateEntity) = mtmDao.delete(update)

    // Partial Take Profit / Scale-Out Exits
    suspend fun addPartialExit(exit: PartialExitEntity): Long = partialExitDao.insert(exit)
    suspend fun deletePartialExit(exit: PartialExitEntity) = partialExitDao.delete(exit)
    suspend fun getPartialExitsForTrade(tradeId: Long): List<PartialExitEntity> = partialExitDao.getByTradeId(tradeId)

    suspend fun getFullBackupPayload(): FullBackupPayload {
        return FullBackupPayload(
            accounts = accountDao.getAllOnce(),
            transactions = capitalDao.getAllOnce(),
            rules = ruleDao.getAllOnce(),
            strategies = strategyDao.getAllOnce(),
            trades = tradeDao.getAllOnce(),
            mtmUpdates = mtmDao.getAllOnce(),
            tradeTags = tradeTagDao.getAllOnce(),
            partialExits = partialExitDao.getAllSnapshot(),
            settings = prefs.exportSettingsBackup()
        )
    }

    suspend fun exportJsonSnapshot(): String {
        return BackupManager.exportToJson(getFullBackupPayload())
    }

    suspend fun exportJsonSnapshotWithCount(): Pair<String, Int> {
        val payload = getFullBackupPayload()
        return BackupManager.exportToJson(payload) to payload.trades.size
    }

    suspend fun exportCsvSnapshot(): String {
        return BackupManager.exportTradesToCsv(tradeDao.getAllOnce(), accountDao.getAllOnce())
    }

    suspend fun restoreFullPayload(payload: FullBackupPayload, replaceEmptyTables: Boolean = true): Int {
        db.withTransaction {
            if (payload.accounts.isNotEmpty()) {
                accountDao.deleteAll()
                payload.accounts.forEach { accountDao.insert(it) }
            } else if (accountDao.getAllOnce().isEmpty()) {
                accountDao.insert(AccountEntity(name = "Main Account", startingBalance = 10000.0))
            }

            if (replaceEmptyTables || payload.transactions.isNotEmpty()) {
                capitalDao.deleteAll()
                payload.transactions.forEach { capitalDao.insert(it) }
            }

            if (replaceEmptyTables || payload.rules.isNotEmpty()) {
                ruleDao.deleteAll()
                if (payload.rules.isNotEmpty()) {
                    ruleDao.insertAll(payload.rules)
                }
            }

            if (replaceEmptyTables || payload.strategies.isNotEmpty()) {
                strategyDao.deleteAll()
                if (payload.strategies.isNotEmpty()) {
                    strategyDao.insertAll(payload.strategies)
                }
            }

            if (replaceEmptyTables || payload.tradeTags.isNotEmpty()) {
                tradeTagDao.deleteAll()
                if (payload.tradeTags.isNotEmpty()) {
                    tradeTagDao.insertAll(payload.tradeTags)
                }
            }

            mtmDao.deleteAll()
            partialExitDao.deleteAll()
            tradeDao.deleteAll()
            if (payload.trades.isNotEmpty()) {
                tradeDao.insertAll(payload.trades)
                payload.trades.flatMap { it.tagList() }.forEach { addTradeTag(it) }
            }
            if (payload.mtmUpdates.isNotEmpty()) {
                mtmDao.insertAll(payload.mtmUpdates)
            }
            if (payload.partialExits.isNotEmpty()) {
                val validTradeIds = tradeDao.getAllOnce().map { it.id }.toSet()
                val validPartials = payload.partialExits.filter { it.tradeId in validTradeIds }
                if (validPartials.isNotEmpty()) {
                    partialExitDao.insertAll(validPartials)
                }
            }
        }
        payload.settings?.let { restoredSettings ->
            prefs.restoreSettingsBackup(restoredSettings)
        }
        return payload.trades.size
    }

    suspend fun importJsonSnapshot(jsonText: String): Int {
        val payload = BackupManager.parseJsonBackup(jsonText)
        return restoreFullPayload(payload, replaceEmptyTables = false)
    }

    suspend fun restoreCloudJsonSnapshot(jsonText: String): Int {
        val payload = BackupManager.parseJsonBackup(jsonText)
        return restoreFullPayload(payload, replaceEmptyTables = true)
    }

    suspend fun importCsvTrades(csvText: String): Int {
        val accounts = accountDao.getAllOnce()
        val defaultId = accounts.firstOrNull()?.id ?: addAccount("Main Account", 10000.0)
        val parsed = BackupManager.parseCsvTrades(csvText, defaultId, accounts)
        if (parsed.isNotEmpty()) {
            tradeDao.insertAll(parsed)
        }
        return parsed.size
    }
}
