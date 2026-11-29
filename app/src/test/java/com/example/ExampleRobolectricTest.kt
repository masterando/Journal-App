package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountEntity
import com.example.data.BackupManager
import com.example.data.FullBackupPayload
import com.example.data.MarketType
import com.example.data.RuleItemEntity
import com.example.data.StrategyEntity
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Journal App", appName)
  }

  @Test
  fun backupManager_zipExportAndImportRoundTripWithScreenshotsAndZipSlipProtection() {
    val tempRoot = Files.createTempDirectory("journal_zip_test").toFile()
    try {
      val sourceDir = File(tempRoot, "src_shots").apply { mkdirs() }
      val restoreDir = File(tempRoot, "restored_shots")
      val chartBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3, 4, 5)
      val chartFile = File(sourceDir, "chart_btc.jpg").apply { writeBytes(chartBytes) }

      val acc = AccountEntity(id = 1L, name = "Main Account", startingBalance = 10000.0)
      val tradeWithChart = TradeEntity(
        id = 10L,
        tradeNumber = 1,
        marketType = MarketType.FUTURE.name,
        accountId = 1L,
        pair = "BTCUSDT.P",
        side = TradeSide.LONG.name,
        status = TradeStatus.TP.name,
        pnlDollar = 350.0,
        exitPrice = 96500.0,
        feeDollar = 4.2,
        fundingDollar = 1.1,
        isBreakevenMoved = true,
        screenshotPath = chartFile.absolutePath
      )
      val tradeWithMissingChart = TradeEntity(
        id = 11L,
        tradeNumber = 2,
        marketType = MarketType.SPOT.name,
        accountId = 1L,
        pair = "ETHUSDT",
        side = TradeSide.LONG.name,
        status = TradeStatus.RUN.name,
        screenshotPath = File(sourceDir, "does_not_exist.jpg").absolutePath
      )

      val payload = FullBackupPayload(
        accounts = listOf(acc),
        transactions = emptyList(),
        rules = listOf(RuleItemEntity(id = 1L, orderIndex = 0, text = "Check HTF", isChecked = true)),
        strategies = listOf(StrategyEntity(id = 1L, name = "Retracement")),
        trades = listOf(tradeWithChart, tradeWithMissingChart)
      )

      val zipBuffer = ByteArrayOutputStream()
      val packagedCount = BackupManager.exportToZip(payload, zipBuffer)
      assertEquals(1, packagedCount)

      // Inspect ZIP entries directly to verify relative path stored in backup.json and screenshots/ entry exists
      val entries = mutableMapOf<String, ByteArray>()
      ZipInputStream(ByteArrayInputStream(zipBuffer.toByteArray())).use { zis ->
        var e = zis.nextEntry
        while (e != null) {
          entries[e.name] = zis.readBytes()
          zis.closeEntry()
          e = zis.nextEntry
        }
      }
      assertTrue(entries.containsKey("backup.json"))
      assertTrue(entries.containsKey("screenshots/chart_btc.jpg"))
      val exportedJson = String(entries["backup.json"]!!, Charsets.UTF_8)
      assertTrue(exportedJson.contains("screenshots/chart_btc.jpg"))
      assertTrue(!exportedJson.contains(sourceDir.absolutePath))

      // Create a modified ZIP containing a malicious Zip Slip entry alongside valid entries
      val hardenedZip = ByteArrayOutputStream()
      ZipOutputStream(hardenedZip).use { zos ->
        entries.forEach { (name, bytes) ->
          zos.putNextEntry(ZipEntry(name))
          zos.write(bytes)
          zos.closeEntry()
        }
        zos.putNextEntry(ZipEntry("screenshots/../../evil.txt"))
        zos.write("malicious".toByteArray())
        zos.closeEntry()
      }

      val importResult = BackupManager.importFromZip(
        ByteArrayInputStream(hardenedZip.toByteArray()),
        restoreDir
      )
      assertEquals(1, importResult.screenshotCount)
      assertEquals(2, importResult.payload.trades.size)

      val restoredTrade = importResult.payload.trades.first { it.id == 10L }
      val restoredFile = File(restoredTrade.screenshotPath!!)
      assertTrue(restoredFile.exists())
      assertEquals(restoreDir.canonicalFile, restoredFile.parentFile?.canonicalFile)
      assertTrue(restoredFile.readBytes().contentEquals(chartBytes))

      val restoredMissing = importResult.payload.trades.first { it.id == 11L }
      assertNull(restoredMissing.screenshotPath)

      // Confirm Zip Slip payload was never written outside restoreDir
      assertTrue(!File(tempRoot, "evil.txt").exists())
    } finally {
      tempRoot.deleteRecursively()
    }
  }
}
