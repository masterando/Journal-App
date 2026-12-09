package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.MarketType
import com.example.data.PartialExitEntity
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.domain.RiskCalculator
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.str
import com.example.ui.tradeStatusLabel
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun QuickCloseTradeDialog(
    trade: TradeEntity,
    partialExits: List<PartialExitEntity> = emptyList(),
    defaultTakerFeePct: Double = 0.05,
    autoFillFeeOnClose: Boolean = true,
    onCopyImageUri: (Uri, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onConfirmClose: (TradeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val context = LocalContext.current
    val marketType = MarketType.fromString(trade.marketType)
    val side = TradeSide.fromString(trade.side)

    var afterScreenshotPath by remember(trade.id) { mutableStateOf(trade.afterScreenshotPath) }
    val afterPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCopyImageUri(uri) { savedPath ->
                if (savedPath != null) afterScreenshotPath = savedPath
            }
        }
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

    val remainingPercent = remember(partialExits) {
        RiskCalculator.remainingPositionPercent(partialExits)
    }
    val remainingPositionUsdt = remember(calc.positionSizeUsdt, remainingPercent) {
        calc.positionSizeUsdt * (remainingPercent / 100.0)
    }
    val bookedPartialPnl = remember(partialExits) {
        partialExits.sumOf { it.realizedPnlDollar }
    }
    val bookedPartialFees = remember(partialExits) {
        partialExits.sumOf { it.feeDollar }
    }

    val closeStatuses = listOf(TradeStatus.TP, TradeStatus.SL, TradeStatus.BEP, TradeStatus.CLOSE)
    var selectedStatus by remember { mutableStateOf(TradeStatus.TP) }

    val initialExit = trade.takeProfitPrice.takeIf { it > 0.0 } ?: trade.exitPrice.takeIf { it > 0.0 } ?: 0.0
    var exitPriceText by remember {
        mutableStateOf(if (initialExit > 0.0) Formatters.formatPrice(initialExit) else "")
    }
    val initialFeeDollar = remember(trade.id, trade.feeDollar, remainingPositionUsdt, defaultTakerFeePct, autoFillFeeOnClose) {
        when {
            trade.feeDollar != 0.0 -> trade.feeDollar
            autoFillFeeOnClose && remainingPositionUsdt > 0.0 && defaultTakerFeePct > 0.0 ->
                RiskCalculator.estimateRoundTripFeeDollar(
                    positionSizeUsdt = remainingPositionUsdt,
                    takerFeePct = defaultTakerFeePct,
                    portionPercent = 100.0
                )
            else -> 0.0
        }
    }
    var feeText by remember(trade.id) {
        mutableStateOf(
            if (initialFeeDollar > 0.0) String.format(Locale.US, "%.2f", initialFeeDollar) else ""
        )
    }

    val initialSync = remember(trade, partialExits, initialFeeDollar) {
        if (initialExit > 0.0) {
            RiskCalculator.calculatePnlFromExitPrice(
                marketType = marketType,
                side = side,
                entryPrice = trade.entryPrice,
                exitPrice = initialExit,
                positionSizeUsdt = remainingPositionUsdt,
                accountBalance = trade.accountBalanceAtEntry,
                riskAmountDollar = calc.riskAmountDollar,
                feeDollar = initialFeeDollar,
                fundingDollar = trade.fundingDollar
            )
        } else null
    }

    val initialRunnerNet = if (initialSync != null && initialSync.hasValidPositionSize) initialSync.netPnlDollar else 0.0
    val initialCombinedNet = if (initialSync != null && initialSync.hasValidPositionSize) {
        initialRunnerNet + bookedPartialPnl
    } else if (partialExits.isNotEmpty()) {
        bookedPartialPnl
    } else {
        null
    }
    val initialCombinedMetrics = remember(initialCombinedNet, calc) {
        if (initialCombinedNet != null) {
            RiskCalculator.calculateMetricsFromNetPnl(
                netPnlDollar = initialCombinedNet,
                positionSizeUsdt = calc.positionSizeUsdt,
                accountBalance = trade.accountBalanceAtEntry,
                riskAmountDollar = calc.riskAmountDollar
            )
        } else {
            (initialSync?.pnlRMultiple ?: 0.0) to (initialSync?.pnlPercent ?: 0.0)
        }
    }

    var pnlDollarText by remember {
        mutableStateOf(
            if (initialCombinedNet != null) {
                String.format(Locale.US, "%.2f", initialCombinedNet)
            } else ""
        )
    }
    var runnerPnlPreview by remember { mutableDoubleStateOf(initialRunnerNet) }
    var syncedR by remember { mutableDoubleStateOf(initialCombinedMetrics.first) }
    var syncedPct by remember { mutableDoubleStateOf(initialCombinedMetrics.second) }

    var grade by remember { mutableIntStateOf(trade.grade.coerceIn(1, 10)) }
    var lessonLearned by remember { mutableStateOf(trade.lessonLearned) }

    fun syncFromExitAndFee(exitStr: String, feeStr: String) {
        val exitVal = exitStr.toDoubleOrNull() ?: 0.0
        val feeVal = feeStr.toDoubleOrNull() ?: 0.0
        val res = RiskCalculator.calculatePnlFromExitPrice(
            marketType = marketType,
            side = side,
            entryPrice = trade.entryPrice,
            exitPrice = exitVal,
            positionSizeUsdt = remainingPositionUsdt,
            accountBalance = trade.accountBalanceAtEntry,
            riskAmountDollar = calc.riskAmountDollar,
            feeDollar = feeVal,
            fundingDollar = trade.fundingDollar
        )
        if (res != null) {
            if (res.hasValidPositionSize) {
                runnerPnlPreview = res.netPnlDollar
                val combinedNet = res.netPnlDollar + bookedPartialPnl
                pnlDollarText = String.format(Locale.US, "%.2f", combinedNet)
                val (r, pct) = RiskCalculator.calculateMetricsFromNetPnl(
                    netPnlDollar = combinedNet,
                    positionSizeUsdt = calc.positionSizeUsdt,
                    accountBalance = trade.accountBalanceAtEntry,
                    riskAmountDollar = calc.riskAmountDollar
                )
                syncedR = r
                syncedPct = pct
            } else {
                syncedPct = res.pnlPercent
                val manualNet = pnlDollarText.toDoubleOrNull()
                if (manualNet != null) {
                    runnerPnlPreview = manualNet - bookedPartialPnl
                    val (r, _) = RiskCalculator.calculateMetricsFromNetPnl(
                        netPnlDollar = manualNet,
                        positionSizeUsdt = calc.positionSizeUsdt,
                        accountBalance = trade.accountBalanceAtEntry,
                        riskAmountDollar = calc.riskAmountDollar
                    )
                    syncedR = r
                }
            }
        }
    }

    fun syncFromNetPnl(pnlStr: String) {
        val net = pnlStr.toDoubleOrNull()
        if (net != null) {
            runnerPnlPreview = net - bookedPartialPnl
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
                // Sticky Modal Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (id) "Tutup Cepat · ${trade.pair}" else "Quick Close · ${trade.pair}",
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
                                    "${remainingPercent.roundToInt()}% Sisa Posisi · Entry ${Formatters.formatPrice(trade.entryPrice)}"
                                } else {
                                    "${remainingPercent.roundToInt()}% Runner · Entry ${Formatters.formatPrice(trade.entryPrice)}"
                                }
                            } else {
                                if (id) {
                                    "Entry ${Formatters.formatPrice(trade.entryPrice)} · Risiko ${Formatters.formatUsd(calc.riskAmountDollar)}"
                                } else {
                                    "Entry ${Formatters.formatPrice(trade.entryPrice)} · Risk ${Formatters.formatUsd(calc.riskAmountDollar)}"
                                }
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

                // Scrollable Middle Form Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        Text(
                            if (id) "Status Hasil" else "Outcome Status",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            closeStatuses.forEach { st ->
                                FilterPill(
                                    label = tradeStatusLabel(lang, st),
                                    selected = selectedStatus == st,
                                    onClick = {
                                        selectedStatus = st
                                        when (st) {
                                            TradeStatus.TP -> {
                                                if (trade.takeProfitPrice > 0.0) {
                                                    val tpStr = Formatters.formatPrice(trade.takeProfitPrice)
                                                    exitPriceText = tpStr
                                                    syncFromExitAndFee(tpStr, feeText)
                                                }
                                            }
                                            TradeStatus.SL -> {
                                                if (trade.stopLossPrice > 0.0) {
                                                    val slStr = Formatters.formatPrice(trade.stopLossPrice)
                                                    exitPriceText = slStr
                                                    syncFromExitAndFee(slStr, feeText)
                                                }
                                            }
                                            TradeStatus.BEP -> {
                                                val entryStr = if (trade.entryPrice > 0.0) Formatters.formatPrice(trade.entryPrice) else ""
                                                exitPriceText = entryStr
                                                val totalCosts = (feeText.toDoubleOrNull() ?: 0.0) + trade.fundingDollar
                                                val runnerBep = -totalCosts
                                                runnerPnlPreview = runnerBep
                                                val netBep = bookedPartialPnl + runnerBep
                                                pnlDollarText = String.format(Locale.US, "%.2f", netBep)
                                                syncFromNetPnl(pnlDollarText)
                                            }
                                            else -> Unit
                                        }
                                    },
                                    compact = true,
                                    modifier = Modifier.testTag("quick_close_status_${st.name.lowercase()}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = exitPriceText,
                                onValueChange = {
                                    exitPriceText = it
                                    syncFromExitAndFee(it, feeText)
                                },
                                label = { Text(if (id) "Harga Keluar" else "Exit Price", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                                    .weight(1.15f)
                                    .testTag("quick_close_exit_input")
                            )
                            OutlinedTextField(
                                value = feeText,
                                onValueChange = {
                                    feeText = it
                                    syncFromExitAndFee(exitPriceText, it)
                                },
                                label = { Text(if (id) "Biaya ($)" else "Fee ($)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                placeholder = { Text("0.00") },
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
                                    .weight(0.85f)
                                    .testTag("quick_close_fee_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = pnlDollarText,
                                onValueChange = {
                                    pnlDollarText = it
                                    syncFromNetPnl(it)
                                },
                                label = { Text(if (id) "PnL Bersih ($)" else "Net PnL ($)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                placeholder = { Text("0.00") },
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
                                    .weight(1f)
                                    .testTag("quick_close_pnl_input")
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (id) "Metrik Tersinkron" else "Synced Metrics",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                    val netVal = pnlDollarText.toDoubleOrNull() ?: 0.0
                                    val metricColor = when {
                                        netVal > 0.0 -> colors.profit
                                        netVal < 0.0 -> colors.loss
                                        else -> colors.textPrimary
                                    }
                                    Text(
                                        text = "${Formatters.formatR(syncedR)} · ${Formatters.formatPercent(syncedPct, showSign = true)}",
                                        style = MonoTypography.Small.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = metricColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (partialExits.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.profitContainer.copy(alpha = 0.45f),
                                border = BorderStroke(0.7.dp, colors.profit.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_close_partials_breakdown")
                            ) {
                                Text(
                                    text = if (id) {
                                        "Partial Diamankan: ${Formatters.formatUsd(bookedPartialPnl, true)} · Sisa (${remainingPercent.roundToInt()}%): ${Formatters.formatUsd(runnerPnlPreview, true)}"
                                    } else {
                                        "Booked Partials: ${Formatters.formatUsd(bookedPartialPnl, true)} · Runner (${remainingPercent.roundToInt()}%): ${Formatters.formatUsd(runnerPnlPreview, true)}"
                                    },
                                    style = MonoTypography.Tiny.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.profit,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (id) "Nilai Eksekusi" else "Execution Grade", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.goldContainer)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$grade / 10",
                                    style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                            }
                        }
                        Slider(
                            value = grade.toFloat(),
                            onValueChange = { grade = it.roundToInt().coerceIn(1, 10) },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.gold,
                                activeTrackColor = colors.gold
                            ),
                            modifier = Modifier.testTag("quick_close_grade_slider")
                        )

                        OutlinedTextField(
                            value = lessonLearned,
                            onValueChange = { lessonLearned = it },
                            label = { Text(if (id) "Pelajaran (opsional)" else "Lesson Learned (optional)") },
                            placeholder = { Text(if (id) "Poin penting dari eksekusi ini..." else "Key takeaway from this execution...") },
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_close_lesson_input")
                        )

                        val afterFile = remember(afterScreenshotPath) {
                            afterScreenshotPath?.takeIf { it.isNotBlank() }?.let { File(it).takeIf { f -> f.exists() } }
                        }
                        Surface(
                            onClick = {
                                afterPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (afterFile != null) colors.profitContainer.copy(alpha = 0.4f) else colors.surfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (afterFile != null) colors.profit.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("quick_close_attach_after_chart_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (afterFile != null) {
                                    val thumbReq = remember(afterFile, context) {
                                        ImageRequest.Builder(context)
                                            .data(afterFile)
                                            .size(128)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = thumbReq,
                                        contentDescription = if (id) "Thumbnail chart sesudah terlampir" else "Attached after chart thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.profit,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (id) "Chart Sesudah Terlampir" else "After Chart Attached",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { afterScreenshotPath = null },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("quick_close_clear_after_chart_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (id) "Hapus chart sesudah" else "Remove after chart",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = colors.gold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (id) "Lampirkan Chart Sesudah (opsional)" else "Attach After Chart (optional)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                // Sticky Bottom Action Bar
                HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("quick_close_cancel_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f))
                    ) {
                        Text(str("cancel"), color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val finalNetPnl = pnlDollarText.toDoubleOrNull() ?: 0.0
                            val finalExit = exitPriceText.toDoubleOrNull() ?: 0.0
                            val finalFee = (feeText.toDoubleOrNull() ?: 0.0) + bookedPartialFees
                            val (finalR, finalPct) = RiskCalculator.calculateMetricsFromNetPnl(
                                netPnlDollar = finalNetPnl,
                                positionSizeUsdt = calc.positionSizeUsdt,
                                accountBalance = trade.accountBalanceAtEntry,
                                riskAmountDollar = calc.riskAmountDollar
                            )
                            val resolvedPct = if (calc.positionSizeUsdt <= 0.0 && finalExit > 0.0 && trade.entryPrice > 0.0 && finalNetPnl == 0.0) {
                                syncedPct
                            } else {
                                finalPct
                            }
                            onConfirmClose(
                                trade.copy(
                                    status = selectedStatus.name,
                                    exitPrice = finalExit,
                                    feeDollar = finalFee,
                                    pnlDollar = finalNetPnl,
                                    pnlRMultiple = finalR,
                                    pnlPercent = resolvedPct,
                                    grade = grade,
                                    lessonLearned = lessonLearned.trim(),
                                    afterScreenshotPath = afterScreenshotPath,
                                    closeTimeMillis = System.currentTimeMillis()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = colors.background
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(40.dp)
                            .testTag("quick_close_confirm_button")
                    ) {
                        Text(if (id) "Konfirmasi" else "Confirm", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
