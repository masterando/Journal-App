package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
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
import com.example.ui.components.ManualMtmDialog
import com.example.ui.components.MtmProgressSection
import com.example.ui.components.RuleCheckBadge
import com.example.ui.components.SideBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.pressScale
import com.example.ui.disciplineCategoryLabel
import com.example.ui.formatAccountDisplayName
import com.example.ui.isIndonesian
import com.example.ui.ruleCheckLabel
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val HeroSurfaceColor = Color(0xFF1A1A20)
private val CardSurfaceColor = Color(0xFF141419)
private val SegmentedContainerColor = Color(0xFF141418)
private val ActivePillColor = Color(0xFFF4F4F5)
private val ActivePillTextColor = Color(0xFF09090B)
private val MutedMetaColor = Color(0xFFA1A1AA)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeDetailScreen(
    trade: TradeEntity,
    allTrades: List<TradeEntity> = listOf(trade),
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
    isSyncingMtm: Boolean = false,
    onSyncLiveMtm: (() -> Unit)? = null,
    pendingManualMtmTrade: TradeEntity? = null,
    onSubmitManualMtm: (TradeEntity, Double) -> Unit = { _, _ -> },
    onDismissManualMtm: () -> Unit = {},
    onPartialExit: () -> Unit = {},
    onDeletePartialExit: (PartialExitEntity) -> Unit = {},
    onAiReview: () -> Unit,
    onImageClick: (String) -> Unit,
    onCopyImageUri: (Uri, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onUpdateBeforeScreenshot: (String?) -> Unit = {},
    onUpdateAfterScreenshot: (String?) -> Unit = {},
    topPadding: Dp = 12.dp,
    bottomPadding: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val liveTrade = remember(allTrades, trade) {
        allTrades.firstOrNull { it.id == trade.id } ?: trade
    }
    var showDeleteConfirmation by remember(liveTrade.id) { mutableStateOf(false) }

    BackHandler {
        if (showDeleteConfirmation) {
            showDeleteConfirmation = false
        } else {
            onBack()
        }
    }

    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val isPrivacyMode = LocalPrivacyMode.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val marketType = remember(liveTrade.marketType) { MarketType.fromString(liveTrade.marketType) }
    val side = remember(liveTrade.side) { TradeSide.fromString(liveTrade.side) }
    val status = remember(liveTrade.status) { TradeStatus.fromString(liveTrade.status) }
    val ruleCheck = remember(liveTrade.ruleCheck) { RuleCheckStatus.fromString(liveTrade.ruleCheck) }
    val tags = remember(liveTrade.tags) { liveTrade.tagList() }
    val latestMtm = remember(precomputedLatestMtm, mtmUpdates) {
        val computed = mtmUpdates.maxWithOrNull(compareBy<MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
        when {
            computed == null -> precomputedLatestMtm
            precomputedLatestMtm == null -> computed
            computed.timestampMillis > precomputedLatestMtm.timestampMillis -> computed
            computed.timestampMillis == precomputedLatestMtm.timestampMillis && computed.id >= precomputedLatestMtm.id -> computed
            else -> precomputedLatestMtm
        }
    }

    val calc = remember(liveTrade) {
        RiskCalculator.calculate(
            marketType = marketType,
            accountBalance = liveTrade.accountBalanceAtEntry,
            riskPercent = liveTrade.riskPercent,
            side = side,
            entryPrice = liveTrade.entryPrice,
            stopLossPrice = liveTrade.stopLossPrice,
            takeProfitPrice = liveTrade.takeProfitPrice,
            leverage = liveTrade.leverage,
            isBreakevenMoved = liveTrade.isBreakevenMoved
        )
    }

    val pnlColor = when {
        status == TradeStatus.RUN && latestMtm != null -> when {
            latestMtm.unrealizedPnlDollar > 0.0 -> colors.profit
            latestMtm.unrealizedPnlDollar < 0.0 -> colors.loss
            else -> colors.gold
        }
        status == TradeStatus.RUN -> colors.gold
        liveTrade.pnlDollar > 0.0 -> colors.profit
        liveTrade.pnlDollar < 0.0 -> colors.loss
        else -> colors.textSecondary
    }

    val openDateText = remember(liveTrade.openTimeMillis) {
        Formatters.formatDateTime(liveTrade.openTimeMillis)
    }
    val closeDateText = remember(liveTrade.closeTimeMillis, lang) {
        liveTrade.closeTimeMillis?.let { Formatters.formatDateTime(it) } ?: if (id) "Masih Terbuka" else "Still Open"
    }
    val durationText = remember(liveTrade.openTimeMillis, liveTrade.closeTimeMillis, lang) {
        liveTrade.closeTimeMillis?.let { AnalyticsEngine.formatDuration(it - liveTrade.openTimeMillis) } ?: if (id) "Aktif" else "Active"
    }

    val beforeFile = remember(liveTrade.screenshotPath) {
        liveTrade.screenshotPath?.takeIf { it.isNotBlank() }?.let { path ->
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

    val afterFile = remember(liveTrade.afterScreenshotPath) {
        liveTrade.afterScreenshotPath?.takeIf { it.isNotBlank() }?.let { path ->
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

    var selectedDetailTab by remember(liveTrade.id) { mutableIntStateOf(0) } // 0 = Metrics, 1 = Chart, 2 = Review
    var chartCompareMode by remember(liveTrade.id) { mutableIntStateOf(0) } // 0 = Before, 1 = After, 2 = Split
    val beforePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCopyImageUri(uri) { savedPath ->
                if (savedPath != null) {
                    onUpdateBeforeScreenshot(savedPath)
                }
            }
        }
    }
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("trade_detail_screen")
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Unified Hero Card (Pair, Badges, PnL, Compact Metadata & RUN Actions)
        item(key = "detail_hero_card", contentType = "detail_hero_card") {
            val heroPrimary = when {
                status == TradeStatus.RUN && latestMtm != null -> {
                    Formatters.formatUsd(latestMtm.unrealizedPnlDollar, showSign = true, masked = isPrivacyMode)
                }
                status == TradeStatus.RUN -> str("open")
                else -> Formatters.formatUsd(liveTrade.pnlDollar, showSign = true, masked = isPrivacyMode)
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
                    "${Formatters.formatR(liveTrade.pnlRMultiple)} · ${Formatters.formatPercent(liveTrade.pnlPercent, showSign = true)}"
                }
                else -> Formatters.formatPercent(liveTrade.pnlPercent, showSign = true)
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = HeroSurfaceColor,
                border = BorderStroke(
                    1.dp,
                    if (status == TradeStatus.RUN) colors.gold.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Top Row: Left identity + badges | Right PnL readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "#${liveTrade.tradeNumber}",
                                    style = MonoTypography.Tiny.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MutedMetaColor.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                                Text(
                                    text = liveTrade.pair.ifBlank { "PAIR" },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (marketType == MarketType.FUTURE) {
                                    SideBadge(side = side, leverage = liveTrade.leverage)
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
                                    visible = liveTrade.isBreakevenMoved,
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

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = heroPrimary,
                                style = MonoTypography.Large.copy(
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = pnlColor,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = heroSecondary,
                                style = MonoTypography.Small.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = pnlColor.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Compact Muted Metadata Row
                    val metaParts = buildList {
                        add(formatAccountDisplayName(lang, accountName))
                        if (liveTrade.strategy.isNotBlank()) {
                            add(liveTrade.strategy.trim())
                        }
                        add("RULE: ${ruleCheckLabel(lang, ruleCheck)}")
                        add(openDateText)
                    }
                    val metadataLine = metaParts.joinToString(" · ")
                    if (tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$metadataLine ·",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                                color = MutedMetaColor
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.testTag("trade_detail_tags")
                            ) {
                                tags.forEach { tag ->
                                    Text(
                                        text = if (tag.startsWith("#")) tag else "#$tag",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 17.sp
                                        ),
                                        color = Color(0xFFD4D4D8),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = metadataLine,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                            color = MutedMetaColor
                        )
                    }

                    // RUN Quick Actions: compact single-row left-aligned action strip
                    if (status == TradeStatus.RUN) {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(12.dp))

                        val mtmSource = remember { MutableInteractionSource() }
                        val partialSource = remember { MutableInteractionSource() }
                        val bepSource = remember { MutableInteractionSource() }
                        val closeSource = remember { MutableInteractionSource() }
                        val remainingPct = remember(partialExits) {
                            RiskCalculator.remainingPositionPercent(partialExits)
                        }
                        val partialEnabled = remainingPct > 0.1
                        val bepEnabled = liveTrade.entryPrice > 0.0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. MTM (1-tap live sync)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.gold.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .pressScale(interactionSource = mtmSource)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        interactionSource = mtmSource,
                                        indication = androidx.compose.foundation.LocalIndication.current,
                                        enabled = !isSyncingMtm,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        (onSyncLiveMtm ?: onLogMtm).invoke()
                                    }
                                    .semantics {
                                        contentDescription = if (id) "Sinkronkan MTM langsung" else "Sync live MTM"
                                    }
                                    .testTag("log_mtm_${liveTrade.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSyncingMtm) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.6.dp,
                                            color = colors.gold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.ShowChart,
                                            contentDescription = null,
                                            tint = colors.gold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "MTM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.gold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 2. Partial
                            val partialTint = if (partialEnabled) colors.profit else colors.profit.copy(alpha = 0.40f)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.profit.copy(alpha = if (partialEnabled) 0.10f else 0.04f),
                                border = BorderStroke(1.dp, colors.profit.copy(alpha = if (partialEnabled) 0.50f else 0.22f)),
                                modifier = Modifier
                                    .pressScale(interactionSource = partialSource)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        interactionSource = partialSource,
                                        indication = androidx.compose.foundation.LocalIndication.current,
                                        enabled = partialEnabled,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPartialExit()
                                    }
                                    .semantics {
                                        contentDescription = if (id) "TP Parsial" else "Partial TP"
                                    }
                                    .testTag("partial_tp_${liveTrade.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CallSplit,
                                        contentDescription = null,
                                        tint = partialTint,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (id) "Parsial" else "Partial",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = partialTint,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 3. BEP / BEP ✓
                            val bepTint = if (liveTrade.isBreakevenMoved) colors.profit else colors.textPrimary
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (liveTrade.isBreakevenMoved) colors.profit.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(
                                    1.dp,
                                    if (liveTrade.isBreakevenMoved) colors.profit.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .pressScale(interactionSource = bepSource)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        interactionSource = bepSource,
                                        indication = androidx.compose.foundation.LocalIndication.current,
                                        enabled = bepEnabled,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveSlToBep()
                                    }
                                    .semantics {
                                        contentDescription = if (liveTrade.isBreakevenMoved) {
                                            if (id) "Kembalikan SL awal" else "Restore original SL"
                                        } else {
                                            if (id) "Geser SL ke BEP" else "Move SL to BEP"
                                        }
                                    }
                                    .testTag("move_sl_bep_${liveTrade.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = if (liveTrade.isBreakevenMoved) colors.profit else colors.profit.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (liveTrade.isBreakevenMoved) "BEP ✓" else "BEP",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = bepTint,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 4. Close
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.gold,
                                border = BorderStroke(1.dp, colors.gold),
                                modifier = Modifier
                                    .pressScale(interactionSource = closeSource)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        interactionSource = closeSource,
                                        indication = androidx.compose.foundation.LocalIndication.current,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickClose()
                                    }
                                    .semantics {
                                        contentDescription = if (id) "Tutup Cepat" else "Quick Close"
                                    }
                                    .testTag("quick_close_${liveTrade.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.background,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (id) "Tutup" else "Close",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.background,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Single-Row Compact Sub-Tabs [ Metrics | Chart | Review ] + Boxed [ AI | Edit | Delete ] Action Pill
        item(key = "detail_subtabs", contentType = "detail_subtabs") {
            val tabLabels = if (id) {
                listOf("Metrik", "Chart", "Ulasan")
            } else {
                listOf("Metrics", "Chart", "Review")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Compact Segmented Pill Toggle
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SegmentedContainerColor,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .wrapContentWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabLabels.forEachIndexed { idx, label ->
                            val selected = selectedDetailTab == idx
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) ActivePillColor else Color.Transparent,
                                animationSpec = tween(durationMillis = 140),
                                label = "detail_subtab_bg_$idx"
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (selected) ActivePillTextColor else MutedMetaColor,
                                animationSpec = tween(durationMillis = 140),
                                label = "detail_subtab_text_$idx"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(pillBg)
                                    .clickable(role = Role.Tab) { selectedDetailTab = idx }
                                    .padding(horizontal = 12.dp)
                                    .testTag("detail_subtab_$idx")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = pillText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Right: Boxed [ AI | Edit | Delete ] Action Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF141418),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val aiDesc = if (id) "Ulasan Trade AI" else "AI Trade Review"
                        val editDesc = if (id) "Ubah trade" else "Edit trade"
                        val deleteDesc = if (id) "Hapus trade" else "Delete trade"

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 38.dp, height = 38.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onAiReview)
                                .semantics { contentDescription = aiDesc }
                                .testTag("ai_review_trade_${liveTrade.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 38.dp, height = 38.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onEdit)
                                .semantics { contentDescription = editDesc }
                                .testTag("edit_trade_${liveTrade.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 38.dp, height = 38.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { showDeleteConfirmation = true }
                                .semantics { contentDescription = deleteDesc }
                                .testTag("delete_trade_${liveTrade.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = colors.loss.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Tab Content
        when (selectedDetailTab) {
            0 -> {
                // METRICS TAB: Setup & Execution Metrics 2x4 Grid
                item(key = "detail_metrics", contentType = "detail_metrics") {
                    val isBepActive = liveTrade.isBreakevenMoved && liveTrade.entryPrice > 0.0
                    val entryText = if (liveTrade.entryPrice > 0.0) Formatters.formatPrice(liveTrade.entryPrice) else "—"
                    val slText = when {
                        isBepActive -> "${Formatters.formatPrice(liveTrade.entryPrice)} (BEP)"
                        liveTrade.stopLossPrice > 0.0 -> Formatters.formatPrice(liveTrade.stopLossPrice)
                        else -> "—"
                    }
                    val tpText = if (liveTrade.takeProfitPrice > 0.0) Formatters.formatPrice(liveTrade.takeProfitPrice) else "—"
                    val exitOrMarkText = when {
                        liveTrade.exitPrice > 0.0 -> Formatters.formatPrice(liveTrade.exitPrice)
                        status == TradeStatus.RUN && (latestMtm?.markPrice ?: 0.0) > 0.0 -> {
                            "${Formatters.formatPrice(latestMtm!!.markPrice)} (MTM)"
                        }
                        else -> "—"
                    }
                    val feeFundingText = "${
                        Formatters.formatUsd(liveTrade.feeDollar, masked = isPrivacyMode)
                    } / ${
                        Formatters.formatUsd(
                            liveTrade.fundingDollar,
                            showSign = liveTrade.fundingDollar != 0.0,
                            masked = isPrivacyMode
                        )
                    }"

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurfaceColor,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 380.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 380.dp)
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (id) "Metrik Setup & Eksekusi" else "Setup & Execution Metrics",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.gold
                            )

                            // Row 1: Entry | Stop Loss
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                DetailMetricCell(
                                    label = "Entry",
                                    value = entryText,
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                                DetailMetricCell(
                                    label = "Stop Loss",
                                    value = slText,
                                    modifier = Modifier.weight(1f),
                                    valueColor = if (isBepActive) colors.profit else null,
                                    valueFontSize = 16.sp
                                )
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                            // Row 2: Take Profit | Exit / Mark
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                DetailMetricCell(
                                    label = "Take Profit",
                                    value = tpText,
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                                DetailMetricCell(
                                    label = if (id) "Exit / Mark" else "Exit / Mark",
                                    value = exitOrMarkText,
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                            // Row 3: Pos. Size | Risk (%)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                DetailMetricCell(
                                    label = if (id) "Ukuran Posisi" else "Pos. Size",
                                    value = Formatters.formatUsd(calc.positionSizeUsdt, masked = isPrivacyMode),
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                                DetailMetricCell(
                                    label = "${if (id) "Risiko" else "Risk"} (${AnalyticsEngine.formatLimitNumber(liveTrade.riskPercent)}%)",
                                    value = Formatters.formatUsd(calc.riskAmountDollar, masked = isPrivacyMode),
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                            // Row 4: Duration | Fee / Funding
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                DetailMetricCell(
                                    label = if (id) "Durasi" else "Duration",
                                    value = durationText,
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                                DetailMetricCell(
                                    label = if (id) "Biaya / Funding" else "Fee / Funding",
                                    value = feeFundingText,
                                    modifier = Modifier.weight(1f),
                                    valueFontSize = 16.sp
                                )
                            }
                        }
                    }
                }

                // MTM Progress (only when RUN or snapshots exist)
                if (status == TradeStatus.RUN || mtmUpdates.isNotEmpty()) {
                    item(key = "detail_mtm_progress", contentType = "detail_mtm_progress") {
                        MtmProgressSection(
                            trade = liveTrade,
                            updates = mtmUpdates,
                            chartHeightDp = 192,
                            modifier = Modifier.heightIn(min = 190.dp)
                        )
                    }
                }

                // Scale-Out / Partial Exits (only when partial exits exist)
                if (partialExits.isNotEmpty()) {
                    item(key = "detail_partial_exits", contentType = "detail_partial_exits") {
                        PartialExitsCard(
                            partialExits = partialExits,
                            isIndonesian = id,
                            isPrivacyMode = isPrivacyMode,
                            onDeletePartialExit = onDeletePartialExit
                        )
                    }
                }
            }

            1 -> {
                // CHART TAB: Vertical Before Chart -> After Chart + Comparison Viewer
                val hasBefore = beforeFile != null && beforeRequest != null
                val hasAfter = afterFile != null && afterRequest != null
                val hasBothCharts = hasBefore && hasAfter

                item(key = "detail_chart_media", contentType = "detail_chart_media") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurfaceColor,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // 1. Top Section: Before Chart
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (id) "Chart Sebelum" else "Before Chart",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                if (hasBefore) {
                                    Surface(
                                        onClick = {
                                            beforePhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = HeroSurfaceColor,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .testTag("detail_add_before_chart_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddPhotoAlternate,
                                                contentDescription = if (id) "Ganti Chart Sebelum" else "Replace Before Chart",
                                                tint = colors.gold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (id) "Ganti" else "Replace",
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
                            }

                            Spacer(Modifier.height(10.dp))

                            if (hasBefore) {
                                ChartPreviewTile(
                                    request = beforeRequest!!,
                                    badgeText = if (id) "SEBELUM · ENTRY" else "BEFORE · ENTRY",
                                    badgeAccent = colors.gold,
                                    compact = false,
                                    onClick = { onImageClick(liveTrade.screenshotPath!!) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(216.dp)
                                        .testTag("trade_detail_screenshot")
                                )
                            } else {
                                Surface(
                                    onClick = {
                                        beforePhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = HeroSurfaceColor,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 112.dp)
                                        .testTag("detail_add_before_chart_button")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = if (id) "Tambah Chart Sebelum" else "Add Before Chart",
                                            tint = colors.gold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = if (id) "Tambah Chart Sebelum" else "Add Before Chart",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (id) {
                                                "Ketuk untuk mengunggah screenshot setup entry"
                                            } else {
                                                "Tap to upload entry setup screenshot"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedMetaColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.07f)
                            )
                            Spacer(Modifier.height(16.dp))

                            // 2. Bottom Section: After Chart
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (id) "Chart Sesudah" else "After Chart",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.profit
                                )
                                if (hasAfter) {
                                    Surface(
                                        onClick = {
                                            afterPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = HeroSurfaceColor,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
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
                                                contentDescription = if (id) "Ganti Chart Sesudah" else "Replace After Chart",
                                                tint = colors.profit,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (id) "Ganti" else "Replace",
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
                            }

                            Spacer(Modifier.height(10.dp))

                            if (hasAfter) {
                                ChartPreviewTile(
                                    request = afterRequest!!,
                                    badgeText = if (id) "SESUDAH · EXIT" else "AFTER · EXIT",
                                    badgeAccent = colors.profit,
                                    compact = false,
                                    onClick = { onImageClick(liveTrade.afterScreenshotPath!!) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(216.dp)
                                        .testTag("trade_detail_after_screenshot")
                                )
                            } else {
                                Surface(
                                    onClick = {
                                        afterPhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = HeroSurfaceColor,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 112.dp)
                                        .testTag("detail_add_after_chart_button")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = if (id) "Tambah Chart Sesudah" else "Add After Chart",
                                            tint = colors.profit,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = if (id) "Tambah Chart Sesudah" else "Add After Chart",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (id) {
                                                "Ketuk untuk mengunggah screenshot hasil exit"
                                            } else {
                                                "Tap to upload exit chart screenshot"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedMetaColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (hasBothCharts) {
                    item(key = "detail_chart_comparison", contentType = "detail_chart_comparison") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CardSurfaceColor,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = if (id) "Perbandingan Chart" else "Chart Comparison",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                Spacer(Modifier.height(12.dp))
                                val compareTabs = if (id) listOf("Sebelum", "Sesudah", "Pisah") else listOf("Before", "After", "Split")
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = HeroSurfaceColor,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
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
                                                        color = if (selected) colors.gold else MutedMetaColor,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                if (chartCompareMode == 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ChartPreviewTile(
                                            request = beforeRequest!!,
                                            badgeText = if (id) "SEBELUM" else "BEFORE",
                                            badgeAccent = colors.gold,
                                            compact = true,
                                            onClick = { onImageClick(liveTrade.screenshotPath!!) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(184.dp)
                                                .testTag("trade_detail_split_before")
                                        )
                                        ChartPreviewTile(
                                            request = afterRequest!!,
                                            badgeText = if (id) "SESUDAH" else "AFTER",
                                            badgeAccent = colors.profit,
                                            compact = true,
                                            onClick = { onImageClick(liveTrade.afterScreenshotPath!!) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(184.dp)
                                                .testTag("trade_detail_split_after")
                                        )
                                    }
                                } else {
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
                                                onClick = { onImageClick(liveTrade.screenshotPath!!) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(220.dp)
                                                    .testTag("compare_chart_before_preview")
                                            )
                                        } else {
                                            ChartPreviewTile(
                                                request = afterRequest!!,
                                                badgeText = if (id) "SESUDAH · EXIT" else "AFTER · EXIT",
                                                badgeAccent = colors.profit,
                                                compact = false,
                                                onClick = { onImageClick(liveTrade.afterScreenshotPath!!) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(220.dp)
                                                    .testTag("compare_chart_after_preview")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // REVIEW TAB: Stretched Psychology & Review Card (AI action is in the top pill)
                item(key = "detail_review", contentType = "detail_review") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurfaceColor,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 380.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 380.dp)
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (id) "Psikologi & Ulasan" else "Psychology & Review",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.gold
                                    )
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
                                                text = strFmt("grade_fmt", liveTrade.grade),
                                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                                color = colors.gold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RuleCheckBadge(status = ruleCheck)
                                }
                            }

                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.06f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            // Before Execution
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (id) "Sebelum Eksekusi" else "Before Execution",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                DetailNoteBlock(
                                    title = if (id) "Tesis Pra-Trade" else "Pre-Trade Thesis",
                                    body = liveTrade.reasonBefore.ifBlank { "—" },
                                    minHeight = 76.dp
                                )
                                DetailMetricCell(
                                    label = if (id) "Emosi Sebelum" else "Emotion Before",
                                    value = liveTrade.emotionBefore.ifBlank { "—" }.let {
                                        if (it == "—") it else disciplineCategoryLabel(lang, it)
                                    }
                                )
                            }

                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.06f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            // Post-Trade Review
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (id) "Ulasan Pasca-Trade" else "Post-Trade Review",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                DetailNoteBlock(
                                    title = if (id) "Pelajaran yang Dipetik" else "Lesson Learned",
                                    body = liveTrade.lessonLearned.ifBlank { "—" },
                                    minHeight = 76.dp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DetailMetricCell(
                                        label = if (id) "Emosi Sesudah" else "Emotion After",
                                        value = liveTrade.emotionAfter.ifBlank { "—" }.let {
                                            if (it == "—") it else disciplineCategoryLabel(lang, it)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    DetailMetricCell(
                                        label = if (id) "Tanggal Tutup" else "Close Date",
                                        value = closeDateText,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = showDeleteConfirmation,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        val backdropInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }
        val pairLabel = liveTrade.pair.ifBlank { "PAIR" }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null
                ) { showDeleteConfirmation = false }
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 330.dp)
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null
                    ) {}
                    .testTag("confirm_delete_trade_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(0.8.dp, colors.border),
                shadowElevation = 16.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.lossContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = colors.loss,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = if (id) "Hapus Trade?" else "Delete Trade?",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = if (id) {
                            "Ini akan menghapus $pairLabel secara permanen beserta snapshot MTM dan riwayat exit parsialnya."
                        } else {
                            "This will permanently remove $pairLabel along with its MTM snapshots and partial exit history."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteConfirmation = false },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.8.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("cancel_delete_trade_button")
                        ) {
                            Text(
                                text = if (id) "Batal" else "Cancel",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = {
                                showDeleteConfirmation = false
                                onDelete()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.loss,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("confirm_delete_trade_button")
                        ) {
                            Text(
                                text = if (id) "Hapus" else "Delete",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingManualMtmTrade != null) {
        ManualMtmDialog(
            trade = pendingManualMtmTrade,
            partialExits = partialExits,
            onSaveMtm = { markPrice -> onSubmitManualMtm(pendingManualMtmTrade, markPrice) },
            onDismiss = onDismissManualMtm
        )
    }
    }
}

@Composable
private fun PartialExitsCard(
    partialExits: List<PartialExitEntity>,
    isIndonesian: Boolean,
    isPrivacyMode: Boolean,
    onDeletePartialExit: (PartialExitEntity) -> Unit
) {
    val colors = LocalTradingColors.current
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

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardSurfaceColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trade_detail_partial_exits_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isIndonesian) "Scale-Out / Exit Parsial" else "Scale-Out / Partial Exits",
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
                        .background(if (totalBookedPnl >= 0.0) colors.profitContainer else colors.lossContainer)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isIndonesian) {
                        "${bookedPct.roundToInt()}% Diamankan · ${remainingPct.roundToInt()}% Sisa"
                    } else {
                        "${bookedPct.roundToInt()}% Booked · ${remainingPct.roundToInt()}% Runner"
                    },
                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${sortedPartials.size} ${if (isIndonesian) "exit" else if (sortedPartials.size == 1) "exit" else "exits"}",
                    style = MonoTypography.Tiny,
                    color = MutedMetaColor,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(HeroSurfaceColor)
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
                        color = HeroSurfaceColor,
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
                                            append(if (isIndonesian) " · Biaya " else " · Fee ")
                                            append(Formatters.formatUsd(exit.feeDollar, masked = isPrivacyMode))
                                        }
                                    },
                                    style = MonoTypography.Tiny,
                                    color = MutedMetaColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (exit.note.isNotBlank()) {
                                    Text(
                                        text = exit.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedMetaColor,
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
                                    contentDescription = if (isIndonesian) "Hapus exit parsial" else "Delete partial exit",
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

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    subValue: String? = null,
    valueFontSize: TextUnit = 13.sp
) {
    val colors = LocalTradingColors.current
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MutedMetaColor,
            maxLines = 2
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MonoTypography.Small.copy(fontSize = valueFontSize, fontWeight = FontWeight.SemiBold),
            color = valueColor ?: colors.textPrimary,
            maxLines = 2
        )
        if (!subValue.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subValue,
                style = MonoTypography.Tiny.copy(fontSize = 10.sp),
                color = MutedMetaColor.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailNoteBlock(
    title: String,
    body: String,
    minHeight: Dp = Dp.Unspecified
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (minHeight != Dp.Unspecified) Modifier.heightIn(min = minHeight) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(HeroSurfaceColor)
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MutedMetaColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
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
            .background(HeroSurfaceColor)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = request,
            contentDescription = if (id) "Ketuk untuk memperbesar screenshot chart" else "Tap to zoom chart screenshot",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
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
