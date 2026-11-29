package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAllOnce(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface CapitalTransactionDao {
    @Query("SELECT * FROM capital_transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<CapitalTransactionEntity>>

    @Query("SELECT * FROM capital_transactions ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<CapitalTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: CapitalTransactionEntity): Long

    @Delete
    suspend fun delete(tx: CapitalTransactionEntity)

    @Query("DELETE FROM capital_transactions WHERE accountId = :accountId")
    suspend fun deleteByAccountId(accountId: Long)

    @Query("DELETE FROM capital_transactions")
    suspend fun deleteAll()
}

@Dao
interface RuleDao {
    @Query("SELECT * FROM rules ORDER BY orderIndex ASC, id ASC")
    fun observeAll(): Flow<List<RuleItemEntity>>

    @Query("SELECT * FROM rules ORDER BY orderIndex ASC, id ASC")
    suspend fun getAllOnce(): List<RuleItemEntity>

    @Query("SELECT * FROM rules WHERE marketType = :marketType ORDER BY orderIndex ASC, id ASC")
    suspend fun getByMarketTypeOnce(marketType: String): List<RuleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: RuleItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<RuleItemEntity>)

    @Update
    suspend fun update(rule: RuleItemEntity)

    @Update
    suspend fun updateAll(rules: List<RuleItemEntity>)

    @Delete
    suspend fun delete(rule: RuleItemEntity)

    @Query("UPDATE rules SET isChecked = 0")
    suspend fun resetAllChecks()

    @Query("UPDATE rules SET isChecked = 0 WHERE marketType = :marketType")
    suspend fun resetChecksForMarket(marketType: String)

    @Query("DELETE FROM rules")
    suspend fun deleteAll()
}

@Dao
interface StrategyDao {
    @Query("SELECT * FROM strategies ORDER BY id ASC")
    fun observeAll(): Flow<List<StrategyEntity>>

    @Query("SELECT * FROM strategies ORDER BY id ASC")
    suspend fun getAllOnce(): List<StrategyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(strategy: StrategyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(strategies: List<StrategyEntity>)

    @Delete
    suspend fun delete(strategy: StrategyEntity)

    @Query("DELETE FROM strategies")
    suspend fun deleteAll()
}

@Dao
interface TradeTagDao {
    @Query("SELECT * FROM trade_tags ORDER BY id ASC")
    fun observeAll(): Flow<List<TradeTagEntity>>

    @Query("SELECT * FROM trade_tags ORDER BY id ASC")
    suspend fun getAllOnce(): List<TradeTagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TradeTagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TradeTagEntity>)

    @Delete
    suspend fun delete(tag: TradeTagEntity)

    @Query("DELETE FROM trade_tags")
    suspend fun deleteAll()
}

@Dao
interface TradeDao {
    @Query("SELECT * FROM trades ORDER BY openTimeMillis DESC, id DESC")
    fun observeAll(): Flow<List<TradeEntity>>

    @Query("SELECT * FROM trades ORDER BY openTimeMillis DESC, id DESC")
    suspend fun getAllOnce(): List<TradeEntity>

    @Query("SELECT COALESCE(MAX(tradeNumber), 0) FROM trades WHERE marketType = :marketType")
    suspend fun getMaxTradeNumber(marketType: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trade: TradeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trades: List<TradeEntity>)

    @Update
    suspend fun update(trade: TradeEntity)

    @Delete
    suspend fun delete(trade: TradeEntity)

    @Query("DELETE FROM trades WHERE isDummy = 1")
    suspend fun deleteDummyTrades()

    @Query("DELETE FROM trades WHERE accountId = :accountId")
    suspend fun deleteByAccountId(accountId: Long)

    @Query("DELETE FROM trades")
    suspend fun deleteAll()
}

@Dao
interface MtmUpdateDao {
    @Query("SELECT * FROM mtm_updates ORDER BY timestampMillis ASC, id ASC")
    fun observeAll(): Flow<List<MtmUpdateEntity>>

    @Query("SELECT * FROM mtm_updates ORDER BY timestampMillis ASC, id ASC")
    suspend fun getAllOnce(): List<MtmUpdateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(update: MtmUpdateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(updates: List<MtmUpdateEntity>)

    @Delete
    suspend fun delete(update: MtmUpdateEntity)

    @Query("DELETE FROM mtm_updates WHERE tradeId = :tradeId")
    suspend fun deleteByTradeId(tradeId: Long)

    @Query("DELETE FROM mtm_updates WHERE tradeId IN (SELECT id FROM trades WHERE accountId = :accountId)")
    suspend fun deleteByAccountId(accountId: Long)

    @Query("DELETE FROM mtm_updates WHERE tradeId IN (SELECT id FROM trades WHERE isDummy = 1)")
    suspend fun deleteForDummyTrades()

    @Query("DELETE FROM mtm_updates")
    suspend fun deleteAll()
}

@Dao
interface PartialExitDao {
    @Query("SELECT * FROM partial_exits ORDER BY timestampMillis ASC, id ASC")
    fun observeAll(): Flow<List<PartialExitEntity>>

    @Query("SELECT * FROM partial_exits ORDER BY timestampMillis ASC, id ASC")
    suspend fun getAllSnapshot(): List<PartialExitEntity>

    @Query("SELECT * FROM partial_exits WHERE tradeId = :tradeId ORDER BY timestampMillis ASC, id ASC")
    suspend fun getByTradeId(tradeId: Long): List<PartialExitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exit: PartialExitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exits: List<PartialExitEntity>)

    @Delete
    suspend fun delete(exit: PartialExitEntity)

    @Query("DELETE FROM partial_exits WHERE tradeId = :tradeId")
    suspend fun deleteByTradeId(tradeId: Long)

    @Query("DELETE FROM partial_exits WHERE tradeId IN (SELECT id FROM trades WHERE accountId = :accountId)")
    suspend fun deleteByAccountId(accountId: Long)

    @Query("DELETE FROM partial_exits WHERE tradeId IN (SELECT id FROM trades WHERE isDummy = 1)")
    suspend fun deleteForDummyTrades()

    @Query("DELETE FROM partial_exits")
    suspend fun deleteAll()
}
