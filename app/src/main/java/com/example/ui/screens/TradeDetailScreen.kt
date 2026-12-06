package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.MarketType
import com.example.data.MtmUpdateEntity
import com.example.data.PartialExitEntity
import com.example.data.RuleCheckStatus
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.domain.AnalyticsEngine
import com.example.domain.RiskCalculator
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.components.MtmProgressSection
import com.example.ui.components.RuleCheckBadge
import com.example.ui.components.SideBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TradeTagChip
import com.example.ui.components.TradingCard
import com.example.ui.components.pressScale
import com.example.ui.disciplineCategoryLabel
import com.example.ui.formatAccountDisplayName
import com.example.ui.isIndonesian
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeDetailScreen(
    trade: TradeEntity,
    accountName: String,
    mtmUpdates: List<MtmUpdateEntity>,
    precomputedLatestMtm: MtmUpdateEntity?,
    partialExits: List<PartialExitEntity> = emptyList(),
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveSlToBep: () -> Unit,
    onQuickClose: () -> Unit,
    onLogMtm: () -> Unit,
    onPartialExit: () -> Unit = {},
    onDeletePartialExit: (PartialExitEntity) -> Unit = {},
    onAiReview: () -> Unit,
    onImageClick: (String) -> Unit,
    onCopyImageUri: (Uri, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onUpdateAfterScreenshot: (String?) -> Unit = {},
    topPadding: Dp = 12.dp,
    bottomPadding: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val isPrivacyMode = LocalPrivacyMode.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val marketType = remember(trade.marketType) { MarketType.fromString(trade.marketType) }
    val side = remember(trade.side) { TradeSide.fromString(trade.side) }
    val status = remember(trade.status) { TradeStatus.fromString(trade.status) }
    val ruleCheck = remember(trade.ruleCheck) { RuleCheckStatus.fromString(trade.ruleCheck) }
    val tags = remember(trade.tags) { trade.tagList() }
    val latestMtm = precomputedLatestMtm ?: remember(mtmUpdates) {
        mtmUpdates.maxWithOrNull(compareBy<MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
    }

    val calc = remember(trade) {
        RiskCalculator.calculate(
            marketType = marketType,
            accountBalance = trade.accountBalanceAtEntry,
            riskPercent = trade.riskPercent,
            side = side,
            entryPrice = trade.entryPrice,
            stopLossPrice = trade.stopLossPrice,
            takeProfitPrice = trade.takeProfitPrice,
            leverage = trade.leverage
        )
    }

    val pnlColor = when {
        status == TradeStatus.RUN && latestMtm != null -> when {
            latestMtm.unrealizedPnlDollar > 0.0 -> colors.profit
            latestMtm.unrealizedPnlDollar < 0.0 -> colors.loss
            else -> colors.gold
        }
        status == TradeStatus.RUN -> colors.gold
        trade.pnlDollar > 0.0 -> colors.profit
        trade.pnlDollar < 0.0 -> colors.loss
        else -> colors.textSecondary
    }

    val accentColor = when (status) {
        TradeStatus.RUN -> colors.gold
        TradeStatus.TP -> colors.profit
        TradeStatus.SL -> colors.loss
        TradeStatus.BEP -> colors.textMuted
        TradeStatus.CLOSE -> when {
            trade.pnlDollar > 0.0 -> colors.profit
            trade.pnlDollar < 0.0 -> colors.loss
            else -> colors.textMuted
        }
    }

    val openDateText = remember(trade.openTimeMillis) {
        Formatters.formatDateTime(trade.openTimeMillis)
    }
    val closeDateText = remember(trade.closeTimeMillis, lang) {
        trade.closeTimeMillis?.let { Formatters.formatDateTime(it) } ?: if (id) "Masih Terbuka" else "Still Open"
    }
    val durationText = remember(trade.openTimeMillis, trade.closeTimeMillis, lang) {
        trade.closeTimeMillis?.let { AnalyticsEngine.formatDuration(it - trade.openTimeMillis) } ?: if (id) "Aktif" else "Active"
    }

    val beforeFile = remember(trade.screenshotPath) {
        trade.screenshotPath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }
        }
    }
    val beforeRequest = remember(beforeFile, context) {
        beforeFile?.let { file ->
            ImageRequest.Builder(context)
                .data(file)
                .size(640)
                .build()
        }
    }

    val afterFile = remember(trade.afterScreenshotPath) {
        trade.afterScreenshotPath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }
        }
    }
    val afterRequest = remember(afterFile, context) {
        afterFile?.let { file ->
            ImageRequest.Builder(context)
                .data(file)
                .size(640)
                .build()
        }
    }

    var chartCompareMode by remember(trade.id) { mutableIntStateOf(0) } // 0 = Before, 1 = After, 2 = Split
    val afterPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCopyImageUri(uri) { savedPath ->
                if (savedPath != null) {
                    onUpdateAfterScreenshot(savedPath)
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("trade_detail_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Detail Header Row
        item(key = "detail_header", contentType = "detail_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("trade_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (id) "Kembali ke daftar trade" else "Back to trades",
                            tint = colors.textPrimary
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "#${trade.tradeNumber}",
                                style = MonoTypography.Tiny.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = colors.textMuted.copy(alpha = 0.65f),
                                maxLines = 1
                            )
                            Text(
                                text = trade.pair.ifBlank { "PAIR" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (marketType == MarketType.FUTURE) {
                                SideBadge(side = side, leverage = trade.leverage)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.profitContainer)
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "SPOT",
                                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                        color = colors.profit,
                                        maxLines = 1
                                    )
                                }
                            }
                            StatusBadge(status = status)
                            AnimatedVisibility(
                                visible = trade.isBreakevenMoved,
                                enter = scaleIn(
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                ) + fadeIn(),
                                exit = fadeOut()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.profitContainer)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "SL @ BEP",
                                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                        color = colors.profit,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_trade_${trade.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (id) "Ubah trade" else "Edit trade",
                            tint = colors.gold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_trade_${trade.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = if (id) "Hapus trade" else "Delete trade",
                            tint = colors.loss,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Hero PnL / Active Card
        item(key = "detail_hero_pnl", contentType = "detail_hero_pnl") {
            TradingCard(
                borderColor = if (status == TradeStatus.RUN) colors.gold.copy(alpha = 0.45f) else null,
                leadingAccentColor = accentColor,
                contentPadding = PaddingValues(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
            ) {
                val heroCaption = when {
                    status == TradeStatus.RUN && latestMtm != null -> {
                        if (latestMtm.markPrice > 0.0) {
                            if (id) "MTM Belum Terealisasi · Mark ${Formatters.formatPrice(latestMtm.markPrice)}" else "Unrealized MTM · Mark ${Formatters.formatPrice(latestMtm.markPrice)}"
                        } else {
                            if (id) "Mark-to-Market Belum Terealisasi" else "Unrealized Mark-to-Market"
                        }
                    }
                    status == TradeStatus.RUN -> if (id) "Posisi Terbuka Aktif" else "Active Open Position"
                    else -> if (id) "PnL Bersih Terealisasi" else "Realized Net PnL"
                }

                val heroPrimary = when {
                    status == TradeStatus.RUN && latestMtm != null -> {
                        Formatters.formatUsd(latestMtm.unrealizedPnlDollar, showSign = true, masked = isPrivacyMode)
                    }
                    status == TradeStatus.RUN -> str("open")
                    else -> Formatters.formatUsd(trade.pnlDollar, showSign = true, masked = isPrivacyMode)
                }

                val heroSecondary = when {
                    status == TradeStatus.RUN && latestMtm != null -> {
                        "${Formatters.formatR(latestMtm.unrealizedPnlR)} · ${Formatters.formatPercent(latestMtm.unrealizedPnlPercent, showSign = true)}"
                    }
                    status == TradeStatus.RUN && calc.riskRewardRatio > 0.0 -> {
                        String.format(Locale.US, "Target 1:%.2fR", calc.riskRewardRatio)
                    }
                    status == TradeStatus.RUN -> str("no_mtm_logged")
                    marketType == MarketType.FUTURE -> {
                        "${Formatters.formatR(trade.pnlRMultiple)} · ${Formatters.formatPercent(trade.pnlPercent, showSign = true)}"
                    }
                    else -> Formatters.formatPercent(trade.pnlPercent, showSign = true)
                }

                Text(
                    text = heroCaption,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = heroPrimary,
                        style = MonoTypography.Large.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                        color = pnlColor,
                        maxLines = 1
                    )
                    Text(
                        text = heroSecondary,
                        style = MonoTypography.Small.copy(fontWeight = FontWeight.SemiBold),
                        color = pnlColor.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }

                if (status == TradeStatus.RUN) {
                    Spacer(Modifier.height(14.dp))
                    val mtmSource = remember { MutableInteractionSource() }
                    val partialSource = remember { MutableInteractionSource() }
                    val bepSource = remember { MutableInteractionSource() }
                    val closeSource = remember { MutableInteractionSource() }
                    val remainingPct = remember(partialExits) {
                        RiskCalculator.remainingPositionPercent(partialExits)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Row 1: Update MTM | Partial TP
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onLogMtm,
                                interactionSource = mtmSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .pressScale(interactionSource = mtmSource)
                                    .testTag("log_mtm_${trade.id}"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.gold)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShowChart,
                                    contentDescription = if (id) "Perbarui MTM" else "Update MTM",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (id) "Perbarui MTM" else "Update MTM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPartialExit()
                                },
                                enabled = remainingPct > 0.1,
                                interactionSource = partialSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .pressScale(interactionSource = partialSource)
                                    .testTag("partial_tp_${trade.id}"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, colors.profit.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.profit,
                                    disabledContentColor = colors.profit.copy(alpha = 0.45f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CallSplit,
                                    contentDescription = if (id) "TP Parsial" else "Partial TP",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (id) "TP Parsial" else "Partial TP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Row 2: SL to BEP | Quick Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveSlToBep()
                                },
                                enabled = !trade.isBreakevenMoved && trade.entryPrice > 0.0,
                                interactionSource = bepSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .pressScale(interactionSource = bepSource)
                                    .testTag("move_sl_bep_${trade.id}"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (trade.isBreakevenMoved) colors.profit.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.7f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.profit,
                                    disabledContentColor = colors.profit.copy(alpha = 0.65f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = if (id) "Geser SL ke BEP" else "Move SL to BEP",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (trade.isBreakevenMoved) str("bep_done") else if (id) "SL ke BEP" else "SL to BEP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQuickClose()
                                },
                                interactionSource = closeSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .pressScale(interactionSource = closeSource)
                                    .testTag("quick_close_${trade.id}"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = colors.background
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = if (id) "Tutup Cepat" else "Quick Close",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (id) "Tutup Cepat" else "Quick Close",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2b. Scale-Out / Partial Exits Bento Card (when partial exits exist)
        if (partialExits.isNotEmpty()) {
            item(key = "detail_partial_exits", contentType = "detail_partial_exits") {
                val sortedPartials = remember(partialExits) {
                    partialExits.sortedWith(compareBy<PartialExitEntity> { it.timestampMillis }.thenBy { it.id })
                }
                val bookedPct = remember(partialExits) {
                    partialExits.sumOf { it.closedPercent }.coerceIn(0.0, 100.0)
                }
                val remainingPct = remember(bookedPct) {
                    (100.0 - bookedPct).coerceIn(0.0, 100.0)
                }
                val totalBookedPnl = remember(partialExits) {
                    partialExits.sumOf { it.realizedPnlDollar }
                }
                val bookedFraction = (bookedPct / 100.0).toFloat().coerceIn(0f, 1f)
                val totalPnlColor = when {
                    totalBookedPnl > 0.0 -> colors.profit
                    totalBookedPnl < 0.0 -> colors.loss
                    else -> colors.textPrimary
                }

                TradingCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("trade_detail_partial_exits_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (id) "Scale-Out / Exit Parsial" else "Scale-Out / Partial Exits",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (totalBookedPnl >= 0.0) colors.profitContainer else colors.lossContainer
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = Formatters.formatUsd(totalBookedPnl, showSign = true, masked = isPrivacyMode),
                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                color = totalPnlColor,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Remaining-size progress bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (id) {
                                "${bookedPct.roundToInt()}% Diamankan · ${remainingPct.roundToInt()}% Sisa"
                            } else {
                                "${bookedPct.roundToInt()}% Booked · ${remainingPct.roundToInt()}% Runner"
                            },
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${sortedPartials.size} ${if (id) "exit" else if (sortedPartials.size == 1) "exit" else "exits"}",
                            style = MonoTypography.Tiny,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bookedFraction)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.profit)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sortedPartials.forEach { exit ->
                            val exitColor = when {
                                exit.realizedPnlDollar > 0.0 -> colors.profit
                                exit.realizedPnlDollar < 0.0 -> colors.loss
                                else -> colors.textPrimary
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(colors.profitContainer)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = exit.label,
                                                    style = MonoTypography.Tiny.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = colors.profit,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = "${exit.closedPercent.roundToInt()}% @ ${Formatters.formatPrice(exit.exitPrice)}",
                                                style = MonoTypography.Small.copy(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = buildString {
                                                append(Formatters.formatDateTime(exit.timestampMillis))
                                                if (exit.feeDollar > 0.0) {
                                                    append(if (id) " · Biaya " else " · Fee ")
                                                    append(Formatters.formatUsd(exit.feeDollar, masked = isPrivacyMode))
                                                }
                                            },
                                            style = MonoTypography.Tiny,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (exit.note.isNotBlank()) {
                                            Text(
                                                text = exit.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.formatUsd(exit.realizedPnlDollar, showSign = true, masked = isPrivacyMode),
                                            style = MonoTypography.Small.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = exitColor,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = Formatters.formatR(exit.realizedPnlR),
                                            style = MonoTypography.Tiny,
                                            color = exitColor.copy(alpha = 0.85f),
                                            maxLines = 1
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDeletePartialExit(exit) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_partial_exit_${exit.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = if (id) "Hapus exit parsial" else "Delete partial exit",
                                            tint = colors.loss.copy(alpha = 0.85f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Setup & Execution Metrics Card
        item(key = "detail_metrics", contentType = "detail_metrics") {
            TradingCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = if (id) "Metrik Setup & Eksekusi" else "Setup & Execution Metrics",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.gold
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricCell("Entry", Formatters.formatPrice(trade.entryPrice), Modifier.weight(1f))
                    DetailMetricCell("Stop Loss", Formatters.formatPrice(trade.stopLossPrice), Modifier.weight(1f))
                    DetailMetricCell("Take Profit", Formatters.formatPrice(trade.takeProfitPrice), Modifier.weight(1f))
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricCell(if (id) "Ukuran Posisi" else "Pos. Size", Formatters.formatUsd(calc.positionSizeUsdt, masked = isPrivacyMode), Modifier.weight(1f))
                    DetailMetricCell(
                        "${if (id) "Risiko" else "Risk"} (${AnalyticsEngine.formatLimitNumber(trade.riskPercent)}%)",
                        Formatters.formatUsd(calc.riskAmountDollar, masked = isPrivacyMode),
                        Modifier.weight(1f)
                    )
                    DetailMetricCell(if (id) "Durasi" else "Duration", durationText, Modifier.weight(1f))
                }

                if (trade.exitPrice > 0.0 || trade.feeDollar != 0.0 || trade.fundingDollar != 0.0) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricCell(
                            if (id) "Harga Exit" else "Exit Price",
                            if (trade.exitPrice > 0.0) Formatters.formatPrice(trade.exitPrice) else "—",
                            Modifier.weight(1f)
                        )
                        DetailMetricCell(
                            if (id) "Biaya Trade" else "Trading Fee",
                            Formatters.formatUsd(trade.feeDollar, masked = isPrivacyMode),
                            Modifier.weight(1f)
                        )
                        DetailMetricCell(
                            "Funding",
                            Formatters.formatUsd(trade.fundingDollar, showSign = trade.fundingDollar != 0.0, masked = isPrivacyMode),
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4. MTM Progress Card (when MTM updates exist)
        if (mtmUpdates.isNotEmpty()) {
            item(key = "detail_mtm_progress", contentType = "detail_mtm_progress") {
                MtmProgressSection(
                    trade = trade,
                    updates = mtmUpdates,
                    chartHeightDp = 148
                )
            }
        }

        // 5. Strategy, Psychology & Review Card
        item(key = "detail_strategy_psychology", contentType = "detail_strategy_psychology") {
            TradingCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = if (id) "Strategi, Psikologi & Ulasan" else "Strategy, Psychology & Review",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.gold
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCell(str("strategy"), trade.strategy.ifBlank { "—" }, Modifier.weight(1f))
                    DetailMetricCell(if (id) "Akun" else "Account", formatAccountDisplayName(lang, accountName), Modifier.weight(1f))
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCell(if (id) "Tanggal Buka" else "Open Date", openDateText, Modifier.weight(1f))
                    DetailMetricCell(if (id) "Tanggal Tutup" else "Close Date", closeDateText, Modifier.weight(1f))
                }

                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = str("tags"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("trade_detail_tags")
                    ) {
                        tags.forEach { tag ->
                            TradeTagChip(label = tag, highlighted = true)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RuleCheckBadge(status = ruleCheck)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.goldContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = strFmt("grade_fmt", trade.grade),
                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                color = colors.gold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCell(
                        if (id) "Emosi Sebelum" else "Emotion Before",
                        trade.emotionBefore.ifBlank { "—" }.let { if (it == "—") it else disciplineCategoryLabel(lang, it) },
                        Modifier.weight(1f)
                    )
                    DetailMetricCell(
                        if (id) "Emosi Sesudah" else "Emotion After",
                        trade.emotionAfter.ifBlank { "—" }.let { if (it == "—") it else disciplineCategoryLabel(lang, it) },
                        Modifier.weight(1f)
                    )
                }

                if (trade.reasonBefore.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    DetailNoteBlock(
                        title = if (id) "Alasan Sebelum / Tesis Pra-Trade" else "Reason Before / Pre-Trade Thesis",
                        body = trade.reasonBefore
                    )
                }

                if (trade.lessonLearned.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    DetailNoteBlock(
                        title = if (id) "Pelajaran yang Dipetik" else "Lesson Learned",
                        body = trade.lessonLearned
                    )
                }
            }
        }

        // 6. Chart Media & Before/After Comparison Card
        item(key = "detail_chart_media", contentType = "detail_chart_media") {
            val hasBefore = beforeFile != null && beforeRequest != null
            val hasAfter = afterFile != null && afterRequest != null
            val hasBothCharts = hasBefore && hasAfter

            TradingCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (id) "Chart & Bukti" else "Chart & Evidence",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.gold
                    )
                    Surface(
                        onClick = {
                            afterPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .testTag("detail_add_after_chart_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = if (hasAfter) {
                                    if (id) "Ganti Chart Sesudah" else "Replace After Chart"
                                } else {
                                    if (id) "Tambah Chart Sesudah" else "Add After Chart"
                                },
                                tint = colors.gold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (hasAfter) {
                                    if (id) "Ganti Sesudah" else "Replace After"
                                } else {
                                    if (id) "+ Chart Sesudah" else "+ Add After Chart"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (trade.chartLink.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            runCatching {
                                val normalized = if (trade.chartLink.startsWith("http", ignoreCase = true)) {
                                    trade.chartLink
                                } else {
                                    "https://${trade.chartLink}"
                                }
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = trade.chartLink,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = if (id) "Buka tautan chart" else "Open chart link",
                                tint = colors.gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (hasBothCharts) {
                    Spacer(Modifier.height(12.dp))
                    // Compact 3-way segmented toggle: Before | After | Split
                    val compareTabs = if (id) listOf("Sebelum", "Sesudah", "Pisah") else listOf("Before", "After", "Split")
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            compareTabs.forEachIndexed { idx, label ->
                                val selected = chartCompareMode == idx
                                Surface(
                                    onClick = { chartCompareMode = idx },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) colors.goldContainer else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .testTag("chart_compare_tab_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp
                                            ),
                                            color = if (selected) colors.gold else colors.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (chartCompareMode == 2) {
                        // Split side-by-side 2-column preview
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChartPreviewTile(
                                request = beforeRequest!!,
                                badgeText = if (id) "SEBELUM" else "BEFORE",
                                badgeAccent = colors.gold,
                                compact = true,
                                onClick = { onImageClick(trade.screenshotPath!!) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(172.dp)
                                    .testTag("trade_detail_split_before")
                            )
                            ChartPreviewTile(
                                request = afterRequest!!,
                                badgeText = if (id) "SESUDAH" else "AFTER",
                                badgeAccent = colors.profit,
                                compact = true,
                                onClick = { onImageClick(trade.afterScreenshotPath!!) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(172.dp)
                                    .testTag("trade_detail_split_after")
                            )
                        }
                    } else {
                        // Smooth Crossfade between Before & After
                        Crossfade(
                            targetState = chartCompareMode,
                            animationSpec = tween(durationMillis = 220),
                            label = "before_after_chart_crossfade"
                        ) { mode ->
                            if (mode == 0) {
                                ChartPreviewTile(
                                    request = beforeRequest!!,
                                    badgeText = if (id) "SEBELUM · ENTRY" else "BEFORE · ENTRY",
                                    badgeAccent = colors.gold,
                                    compact = false,
                                    onClick = { onImageClick(trade.screenshotPath!!) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .testTag("trade_detail_screenshot")
                                )
                            } else {
                                ChartPreviewTile(
                                    request = afterRequest!!,
                                    badgeText = if (id) "SESUDAH · EXIT" else "AFTER · EXIT",
                                    badgeAccent = colors.profit,
                                    compact = false,
                                    onClick = { onImageClick(trade.afterScreenshotPath!!) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .testTag("trade_detail_after_screenshot")
                                )
                            }
                        }
                    }
                } else if (hasBefore) {
                    Spacer(Modifier.height(10.dp))
                    ChartPreviewTile(
                        request = beforeRequest!!,
                        badgeText = if (id) "SEBELUM · ENTRY" else "BEFORE · ENTRY",
                        badgeAccent = colors.gold,
                        compact = false,
                        onClick = { onImageClick(trade.screenshotPath!!) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .testTag("trade_detail_screenshot")
                    )
                } else if (hasAfter) {
                    Spacer(Modifier.height(10.dp))
                    ChartPreviewTile(
                        request = afterRequest!!,
                        badgeText = if (id) "SESUDAH · EXIT" else "AFTER · EXIT",
                        badgeAccent = colors.profit,
                        compact = false,
                        onClick = { onImageClick(trade.afterScreenshotPath!!) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .testTag("trade_detail_after_screenshot")
                    )
                } else if (trade.chartLink.isBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (id) {
                            "Belum ada screenshot chart. Ketuk + Chart Sesudah untuk membandingkan eksekusi exit Anda."
                        } else {
                            "No chart screenshots attached yet. Tap + Add After Chart to compare your exit execution."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        // 7. Full-width AI Trade Review Button
        item(key = "detail_ai_review", contentType = "detail_ai_review") {
            val aiSource = remember { MutableInteractionSource() }
            Button(
                onClick = onAiReview,
                interactionSource = aiSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .pressScale(interactionSource = aiSource)
                    .testTag("ai_review_trade_${trade.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.gold,
                    contentColor = colors.background
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = if (id) "Ulasan Trade AI" else "AI Trade Review",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (id) "Ulasan Trade AI" else "AI Trade Review",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DetailMetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalTradingColors.current
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = colors.textSecondary,
            maxLines = 2
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MonoTypography.Small.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 2
        )
    }
}

@Composable
private fun DetailNoteBlock(title: String, body: String) {
    val colors = LocalTradingColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceElevated)
            .padding(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun ChartPreviewTile(
    request: ImageRequest,
    badgeText: String,
    badgeAccent: Color,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = request,
            contentDescription = if (id) "Ketuk untuk memperbesar screenshot chart" else "Tap to zoom chart screenshot",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle top-left pill badge ("BEFORE · ENTRY" / "AFTER · EXIT")
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = colors.background.copy(alpha = 0.84f),
            border = BorderStroke(0.75.dp, badgeAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(if (compact) 6.dp else 10.dp)
        ) {
            Text(
                text = badgeText,
                style = MonoTypography.Tiny.copy(
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = badgeAccent,
                maxLines = 1,
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 9.dp,
                    vertical = if (compact) 3.dp else 4.dp
                )
            )
        }
        // Bottom-right zoom badge
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.background.copy(alpha = 0.82f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(if (compact) 6.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 6.dp else 10.dp,
                    vertical = if (compact) 4.dp else 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomIn,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
                if (!compact) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (id) "Ketuk untuk zoom" else "Tap to zoom",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}
