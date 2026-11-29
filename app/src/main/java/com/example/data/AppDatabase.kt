package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountEntity::class,
        CapitalTransactionEntity::class,
        RuleItemEntity::class,
        StrategyEntity::class,
        TradeTagEntity::class,
        TradeEntity::class,
        MtmUpdateEntity::class,
        PartialExitEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun capitalTransactionDao(): CapitalTransactionDao
    abstract fun ruleDao(): RuleDao
    abstract fun strategyDao(): StrategyDao
    abstract fun tradeTagDao(): TradeTagDao
    abstract fun tradeDao(): TradeDao
    abstract fun mtmUpdateDao(): MtmUpdateDao
    abstract fun partialExitDao(): PartialExitDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trades ADD COLUMN exitPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trades ADD COLUMN feeDollar REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trades ADD COLUMN fundingDollar REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trades ADD COLUMN isBreakevenMoved INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mtm_updates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tradeId` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `markPrice` REAL NOT NULL,
                        `unrealizedPnlDollar` REAL NOT NULL,
                        `unrealizedPnlR` REAL NOT NULL,
                        `unrealizedPnlPercent` REAL NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_mtm_updates_tradeId` ON `mtm_updates` (`tradeId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trades ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trade_tags` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `partial_exits` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tradeId` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `closedPercent` REAL NOT NULL,
                        `exitPrice` REAL NOT NULL,
                        `feeDollar` REAL NOT NULL,
                        `realizedPnlDollar` REAL NOT NULL,
                        `realizedPnlR` REAL NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        FOREIGN KEY(`tradeId`) REFERENCES `trades`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_partial_exits_tradeId` ON `partial_exits` (`tradeId`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE strategies ADD COLUMN timeframe TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE strategies ADD COLUMN entryCriteria TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE strategies ADD COLUMN invalidationRules TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE strategies ADD COLUMN managementNotes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE strategies ADD COLUMN exampleChartPath TEXT")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `strategies_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("INSERT INTO `strategies_new` (`id`, `name`) SELECT `id`, `name` FROM `strategies`")
                db.execSQL("DROP TABLE `strategies`")
                db.execSQL("ALTER TABLE `strategies_new` RENAME TO `strategies`")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trades ADD COLUMN afterScreenshotPath TEXT")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN marketType TEXT NOT NULL DEFAULT 'FUTURE'")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tradeledger_db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
