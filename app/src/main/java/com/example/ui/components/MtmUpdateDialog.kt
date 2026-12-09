package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MarketType
import com.example.data.MtmUpdateEntity
import com.example.data.PartialExitEntity
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.domain.LivePriceResult
import com.example.domain.RiskCalculator
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.str
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MtmUpdateDialog(
    trade: TradeEntity,
    updates: List<MtmUpdateEntity>,
    partialExits: List<PartialExitEntity> = emptyList(),
    onAddMtmUpdate: (MtmUpdateEntity) -> Unit,
    onDeleteMtmUpdate: (MtmUpdateEntity) -> Unit,
    onFetchLivePrice: ((Result<LivePriceResult>) -> Unit) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val marketType = MarketType.fromString(trade.marketType)
    val side = TradeSide.fromString(trade.side)
    val remainingPercent = remember(partialExits) {
        RiskCalculator.remainingPositionPercent(partialExits)
    }
    val remainingFraction = remember(partialExits) {
        RiskCalculator.remainingPositionFraction(partialExits)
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
            leverage = trade.leverage,
            isBreakevenMoved = trade.isBreakevenMoved
        )
    }

    val sortedDescending = remember(updates) {
        updates.sortedWith(compareByDescending<MtmUpdateEntity> { it.timestampMillis }.thenByDescending { it.id })
    }
    val latestMark = sortedDescending.firstOrNull()?.markPrice?.takeIf { it > 0.0 }

    var markPriceText by remember(trade.id) { mutableStateOf("") }
    var unrealizedPnlText by remember(trade.id) { mutableStateOf("") }
    var syncedR by remember(trade.id) { mutableDoubleStateOf(0.0) }
    var syncedPct by remember(trade.id) { mutableDoubleStateOf(0.0) }
    var slToTpProgress by remember(trade.id) { mutableStateOf<Float?>(null) }
    var noteText by remember(trade.id) { mutableStateOf("") }
    var isFetchingLivePrice by remember(trade.id) { mutableStateOf(false) }
    var livePriceError by remember(trade.id) { mutableStateOf<String?>(null) }

    fun syncFromMarkPrice(priceStr: String) {
        val markVal = priceStr.toDoubleOrNull() ?: 0.0
        val res = RiskCalculator.calculateMarkToMarket(
            trade = trade,
            markPrice = markVal,
            remainingFraction = remainingFraction
        )
        if (res != null) {
            slToTpProgress = res.slToTpProgressFraction
            if (res.hasValidPositionSize) {
                unrealizedPnlText = String.format(Locale.US, "%.2f", res.unrealizedPnlDollar)
                syncedR = res.unrealizedPnlR
                syncedPct = res.unrealizedPnlPercent
            } else {
                syncedPct = res.unrealizedPnlPercent
                val manualNet = unrealizedPnlText.toDoubleOrNull()
                if (manualNet != null) {
                    val (r, _) = RiskCalculator.calculateMetricsFromNetPnl(
                        netPnlDollar = manualNet,
                        positionSizeUsdt = calc.positionSizeUsdt,
                        accountBalance = trade.accountBalanceAtEntry,
                        riskAmountDollar = calc.riskAmountDollar
                    )
                    syncedR = r
                }
            }
        } else {
            slToTpProgress = null
        }
    }

    fun syncFromUnrealizedPnl(pnlStr: String) {
        val net = pnlStr.toDoubleOrNull()
        if (net != null) {
            val (r, pct) = RiskCalculator.calculateMetricsFromNetPnl(
                netPnlDollar = net,
                positionSizeUsdt = calc.positionSizeUsdt,
                accountBalance = trade.accountBalanceAtEntry,
                riskAmountDollar = calc.riskAmountDollar
            )
            syncedR = r
            syncedPct = pct
        }
    }

    val parsedMark = markPriceText.toDoubleOrNull() ?: 0.0
    val parsedPnl = unrealizedPnlText.toDoubleOrNull()
    val canSubmit = parsedMark > 0.0 || parsedPnl != null

    BackHandler(onBack = onDismiss)
    ClearFocusOnKeyboardDismiss()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        val modalMaxHeight = minOf(460.dp, maxHeight)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .heightIn(max = modalMaxHeight)
                .clearFocusOnTapOutside(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.border),
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Sticky Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mark-to-Market · ${trade.pair}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (partialExits.isNotEmpty()) {
                                if (id) {
                                    "${remainingPercent.roundToInt()}% Sisa · Entry ${Formatters.formatPrice(trade.entryPrice)} · TP ${Formatters.formatPrice(trade.takeProfitPrice)}"
                                } else {
                                    "${remainingPercent.roundToInt()}% Runner · Entry ${Formatters.formatPrice(trade.entryPrice)} · TP ${Formatters.formatPrice(trade.takeProfitPrice)}"
                                }
                            } else {
                                "Entry ${Formatters.formatPrice(trade.entryPrice)} · SL ${Formatters.formatPrice(trade.stopLossPrice)} · TP ${Formatters.formatPrice(trade.takeProfitPrice)}"
                            },
                            style = MonoTypography.Tiny,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = str("close"),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))

                // Scrollable Middle Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        // Interactive MTM Progress Curve (when >= 1 update exists)
                        if (updates.isNotEmpty()) {
                            MtmProgressSection(
                                trade = trade,
                                updates = updates,
                                chartHeightDp = 144
                            )
                        }

                        // New MTM Snapshot Input Block (borderless surfaceElevated)
                        TradingCard(
                            containerColor = colors.surfaceElevated,
                            showBorder = false
                        ) {
                            Text(
                                text = if (id) "Catat Update PnL Mengambang" else "Log Unrealized PnL Update",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (id) {
                                    "Masukkan Harga Mark untuk hitung PnL mengambang otomatis, atau ketik PnL ($) langsung."
                                } else {
                                    "Enter current Mark Price to auto-calculate floating PnL, or type Unrealized PnL ($) directly."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (id) "Harga Mark" else "Mark Price",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            onClick = {
                                                if (!isFetchingLivePrice) {
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                    isFetchingLivePrice = true
                                                    livePriceError = null
                                                    onFetchLivePrice { result ->
                                                        isFetchingLivePrice = false
                                                        result.onSuccess { live ->
                                                            val formatted = Formatters.formatPrice(live.price)
                                                            markPriceText = formatted
                                                            syncFromMarkPrice(formatted)
                                                            if (noteText.isBlank()) {
                                                                noteText = "Live · ${live.source}"
                                                            }
                                                        }.onFailure { err ->
                                                            livePriceError = err.localizedMessage
                                                                ?: if (id) "Gagal mengambil harga live" else "Could not fetch live price"
                                                        }
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.surface,
                                            border = BorderStroke(0.8.dp, colors.border),
                                            modifier = Modifier.testTag("mtm_sync_live_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (isFetchingLivePrice) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(12.dp),
                                                        strokeWidth = 1.6.dp,
                                                        color = colors.gold
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Sync,
                                                        contentDescription = if (id) "Sinkron harga live" else "Sync live price",
                                                        tint = colors.gold,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "Live",
                                                    style = MonoTypography.Tiny.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = colors.textPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = markPriceText,
                                        onValueChange = {
                                            markPriceText = it
                                            livePriceError = null
                                            syncFromMarkPrice(it)
                                        },
                                        placeholder = { Text(Formatters.formatPrice(latestMark ?: trade.entryPrice), maxLines = 1) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                            }
                                        ),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mtm_mark_price_input")
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = if (id) "Mengambang ($)" else "Unrealized ($)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = unrealizedPnlText,
                                        onValueChange = {
                                            unrealizedPnlText = it
                                            syncFromUnrealizedPnl(it)
                                        },
                                        placeholder = { Text("0.00", maxLines = 1) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                            }
                                        ),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mtm_unrealized_pnl_input")
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = !livePriceError.isNullOrBlank(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Text(
                                    text = livePriceError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .testTag("mtm_live_price_error")
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            // Live Synced Metrics Preview (borderless surface inside elevated block)
                            val previewPnl = parsedPnl ?: 0.0
                            val previewColor = when {
                                previewPnl > 0.0 -> colors.profit
                                previewPnl < 0.0 -> colors.loss
                                else -> colors.textPrimary
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (id) "Estimasi Floating" else "Floating Estimate",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "${Formatters.formatUsd(previewPnl, true)} · ${Formatters.formatR(syncedR)} · ${Formatters.formatPercent(syncedPct, true)}",
                                            style = MonoTypography.Small.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = previewColor,
                                            textAlign = TextAlign.End,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // Visual SL -> TP Progress Gauge when Mark Price sits in range
                                    val latestLoggedProgress = remember(trade, latestMark, remainingFraction) {
                                        latestMark?.let {
                                            RiskCalculator.calculateMarkToMarket(
                                                trade = trade,
                                                markPrice = it,
                                                remainingFraction = remainingFraction
                                            )?.slToTpProgressFraction
                                        }
                                    }
                                    val activeSlToTpProgress = slToTpProgress ?: latestLoggedProgress
                                    val gaugePnl = if (slToTpProgress != null) {
                                        previewPnl
                                    } else {
                                        sortedDescending.firstOrNull()?.unrealizedPnlDollar ?: 0.0
                                    }
                                    val animatedSlToTp by animateFloatAsState(
                                        targetValue = (activeSlToTpProgress ?: 0f).coerceIn(0f, 1f),
                                        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                                        label = "mtm_sl_to_tp_progress"
                                    )
                                    val gaugeFillColor by animateColorAsState(
                                        targetValue = if (gaugePnl >= 0.0) colors.profit else colors.loss,
                                        animationSpec = tween(durationMillis = 250),
                                        label = "mtm_sl_to_tp_color"
                                    )
                                    val trackColor = colors.surfaceElevated

                                    AnimatedVisibility(
                                        visible = activeSlToTpProgress != null,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("SL", style = MonoTypography.Tiny, color = colors.loss)
                                                Text(
                                                    text = if (id) {
                                                        "${(animatedSlToTp * 100f).roundToInt()}% menuju TP"
                                                    } else {
                                                        "${(animatedSlToTp * 100f).roundToInt()}% toward TP"
                                                    },
                                                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.gold
                                                )
                                                Text("TP", style = MonoTypography.Tiny, color = colors.profit)
                                            }
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .drawBehind {
                                                        drawRect(color = trackColor)
                                                        val fillW = size.width * animatedSlToTp.coerceIn(0.02f, 1f)
                                                        val corner = size.height / 2f
                                                        drawRoundRect(
                                                            color = gaugeFillColor,
                                                            size = Size(fillW, size.height),
                                                            cornerRadius = CornerRadius(corner, corner)
                                                        )
                                                    }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text(if (id) "Catatan Progres (opsional)" else "Progress Note (optional)") },
                                placeholder = { Text(if (id) "mis., Tembus resistance lokal, hold ke TP" else "e.g., Broke local resistance, holding for TP") },
                                maxLines = 2,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mtm_note_input")
                            )
                        }

                        // MTM History Timeline (borderless surfaceElevated rows)
                        if (sortedDescending.isNotEmpty()) {
                            Text(
                                text = if (id) "Riwayat MTM (${sortedDescending.size})" else "MTM History (${sortedDescending.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sortedDescending.forEach { item ->
                                    val itemColor = when {
                                        item.unrealizedPnlDollar > 0.0 -> colors.profit
                                        item.unrealizedPnlDollar < 0.0 -> colors.loss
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
                                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = Formatters.formatUsd(item.unrealizedPnlDollar, showSign = true),
                                                        style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                                        color = itemColor,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "${Formatters.formatR(item.unrealizedPnlR)} · ${Formatters.formatPercent(item.unrealizedPnlPercent, true)}",
                                                        style = MonoTypography.Tiny,
                                                        color = itemColor.copy(alpha = 0.85f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                val metaLine = buildString {
                                                    append(Formatters.formatDateTime(item.timestampMillis))
                                                    if (item.markPrice > 0.0) {
                                                        append(" · Mark ")
                                                        append(Formatters.formatPrice(item.markPrice))
                                                    }
                                                }
                                                Text(
                                                    text = metaLine,
                                                    style = MonoTypography.Tiny,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (item.note.isNotBlank()) {
                                                    Text(
                                                        text = item.note,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.textPrimary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeleteMtmUpdate(item) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("delete_mtm_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = if (id) "Hapus snapshot MTM" else "Delete MTM snapshot",
                                                    tint = colors.loss.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                // Sticky Bottom Primary Action Bar
                HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val finalMark = parsedMark.coerceAtLeast(0.0)
                            val finalPnl = parsedPnl ?: 0.0
                            val (finalR, finalPct) = RiskCalculator.calculateMetricsFromNetPnl(
                                netPnlDollar = finalPnl,
                                positionSizeUsdt = calc.positionSizeUsdt,
                                accountBalance = trade.accountBalanceAtEntry,
                                riskAmountDollar = calc.riskAmountDollar
                            )
                            val resolvedPct = if (calc.positionSizeUsdt <= 0.0 && finalMark > 0.0 && finalPnl == 0.0) {
                                syncedPct
                            } else {
                                finalPct
                            }
                            onAddMtmUpdate(
                                MtmUpdateEntity(
                                    tradeId = trade.id,
                                    timestampMillis = System.currentTimeMillis(),
                                    markPrice = finalMark,
                                    unrealizedPnlDollar = finalPnl,
                                    unrealizedPnlR = finalR,
                                    unrealizedPnlPercent = resolvedPct,
                                    note = noteText.trim()
                                )
                            )
                            markPriceText = ""
                            unrealizedPnlText = ""
                            syncedR = 0.0
                            syncedPct = 0.0
                            slToTpProgress = null
                            noteText = ""
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = colors.background
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("mtm_save_button")
                    ) {
                        Text(
                            text = if (id) "Catat MTM" else "Log MTM",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
