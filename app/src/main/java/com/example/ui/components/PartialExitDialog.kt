package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MarketType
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
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PartialExitDialog(
    trade: TradeEntity,
    existingPartials: List<PartialExitEntity>,
    defaultTakerFeePct: Double = 0.05,
    autoFillFeeOnClose: Boolean = true,
    onFetchLivePrice: ((Result<LivePriceResult>) -> Unit) -> Unit = {},
    onConfirmPartialExit: (PartialExitEntity, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val remainingPercent = remember(existingPartials) {
        RiskCalculator.remainingPositionPercent(existingPartials)
    }

    val baseCalc = remember(trade) {
        RiskCalculator.calculate(
            marketType = MarketType.fromString(trade.marketType),
            accountBalance = trade.accountBalanceAtEntry,
            riskPercent = trade.riskPercent,
            side = TradeSide.fromString(trade.side),
            entryPrice = trade.entryPrice,
            stopLossPrice = trade.stopLossPrice,
            takeProfitPrice = trade.takeProfitPrice,
            leverage = trade.leverage,
            isBreakevenMoved = trade.isBreakevenMoved
        )
    }

    val defaultLabel = remember(existingPartials.size) {
        when (existingPartials.size) {
            0 -> "TP1"
            1 -> "TP2"
            else -> "Runner"
        }
    }
    var selectedLabel by remember(trade.id) { mutableStateOf(defaultLabel) }

    val defaultClosePct = remember(remainingPercent) {
        when {
            remainingPercent >= 50.0 -> 50.0
            remainingPercent >= 25.0 -> 25.0
            else -> remainingPercent
        }
    }
    var closedPercentText by remember(trade.id) {
        mutableStateOf(formatCleanPercent(defaultClosePct))
    }
    var exitPriceText by remember(trade.id) {
        mutableStateOf(
            if (trade.takeProfitPrice > 0.0) Formatters.formatPrice(trade.takeProfitPrice) else ""
        )
    }
    val initialEstimatedFee = remember(trade.id, baseCalc.positionSizeUsdt, defaultTakerFeePct, autoFillFeeOnClose, defaultClosePct) {
        if (autoFillFeeOnClose && baseCalc.positionSizeUsdt > 0.0 && defaultTakerFeePct > 0.0 && defaultClosePct > 0.0) {
            RiskCalculator.estimateRoundTripFeeDollar(
                positionSizeUsdt = baseCalc.positionSizeUsdt,
                takerFeePct = defaultTakerFeePct,
                portionPercent = defaultClosePct
            )
        } else 0.0
    }
    var feeText by remember(trade.id) {
        mutableStateOf(
            if (initialEstimatedFee > 0.0) String.format(Locale.US, "%.2f", initialEstimatedFee) else ""
        )
    }
    var hasManuallyEditedFee by remember(trade.id) { mutableStateOf(false) }

    fun updateClosedPercentAndAutoFee(nextPercentText: String) {
        closedPercentText = nextPercentText
        if (autoFillFeeOnClose && !hasManuallyEditedFee && baseCalc.positionSizeUsdt > 0.0 && defaultTakerFeePct > 0.0) {
            val nextPct = nextPercentText.toDoubleOrNull()?.coerceIn(0.0, remainingPercent) ?: 0.0
            val est = RiskCalculator.estimateRoundTripFeeDollar(
                positionSizeUsdt = baseCalc.positionSizeUsdt,
                takerFeePct = defaultTakerFeePct,
                portionPercent = nextPct
            )
            feeText = if (est > 0.0) String.format(Locale.US, "%.2f", est) else ""
        }
    }

    var noteText by remember(trade.id) { mutableStateOf("") }
    var moveSlToBep by remember(trade.id, trade.isBreakevenMoved) {
        mutableStateOf(!trade.isBreakevenMoved && trade.entryPrice > 0.0 && existingPartials.isEmpty())
    }
    var isFetchingLivePrice by remember(trade.id) { mutableStateOf(false) }
    var livePriceError by remember(trade.id) { mutableStateOf<String?>(null) }

    val parsedPercent = closedPercentText.toDoubleOrNull() ?: 0.0
    val parsedExitPrice = exitPriceText.toDoubleOrNull() ?: 0.0
    val parsedFee = (feeText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    val percentExceedsRemaining = parsedPercent > remainingPercent + 0.05
    val willAutoClose = remainingPercent > 0.0 && parsedPercent >= remainingPercent - 0.1 && !percentExceedsRemaining

    val preview = remember(trade, parsedPercent, parsedExitPrice, parsedFee) {
        if (parsedPercent > 0.0 && parsedExitPrice > 0.0) {
            RiskCalculator.calculatePartialExitPnl(
                trade = trade,
                closedPercent = parsedPercent.coerceAtMost(remainingPercent),
                exitPrice = parsedExitPrice,
                feeDollar = parsedFee
            )
        } else {
            null
        }
    }

    val canSubmit = parsedPercent > 0.0 &&
        !percentExceedsRemaining &&
        parsedExitPrice > 0.0 &&
        remainingPercent > 0.05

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
        val modalMaxHeight = minOf(500.dp, maxHeight)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .heightIn(max = modalMaxHeight)
                .clearFocusOnTapOutside()
                .testTag("partial_exit_dialog"),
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
                        imageVector = Icons.Default.CallSplit,
                        contentDescription = null,
                        tint = colors.profit,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (id) "TP Parsial · ${trade.pair}" else "Partial TP · ${trade.pair}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (id) {
                                "Tersisa: ${remainingPercent.roundToInt()}% terbuka · Entry ${Formatters.formatPrice(trade.entryPrice)}"
                            } else {
                                "Remaining: ${remainingPercent.roundToInt()}% open · Entry ${Formatters.formatPrice(trade.entryPrice)}"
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

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Custom Target Label
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = { selectedLabel = it },
                        label = {
                            Text(
                                text = if (id) "Label Target" else "Target Label",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = {
                            Text(
                                text = if (id) "mis. TP1, Scalp Exit" else "e.g. TP1, Scalp Exit",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.textPrimary.copy(alpha = 0.85f),
                            unfocusedBorderColor = colors.border.copy(alpha = 0.65f),
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedLabelColor = colors.textSecondary,
                            unfocusedLabelColor = colors.textSecondary,
                            focusedPlaceholderColor = colors.textMuted,
                            unfocusedPlaceholderColor = colors.textMuted,
                            cursorColor = colors.textPrimary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partial_label_input")
                    )

                    // Size Presets + Custom %
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (id) "Ukuran Posisi yang Diamankan (%)" else "Position Size to Book (%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val sizePresets = listOf(25.0 to "25%", 50.0 to "50%", 75.0 to "75%")
                            sizePresets.forEach { (pctValue, label) ->
                                val enabled = pctValue <= remainingPercent + 0.05
                                val isSelected = abs(parsedPercent - pctValue) < 0.05
                                PartialSizePill(
                                    label = label,
                                    selected = isSelected,
                                    enabled = enabled,
                                    onClick = { updateClosedPercentAndAutoFee(formatCleanPercent(pctValue)) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("partial_size_${pctValue.toInt()}")
                                )
                            }
                            val isAllSelected = remainingPercent > 0.0 && abs(parsedPercent - remainingPercent) < 0.05
                            PartialSizePill(
                                label = str("all"),
                                selected = isAllSelected,
                                enabled = remainingPercent > 0.05,
                                onClick = { updateClosedPercentAndAutoFee(formatCleanPercent(remainingPercent)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("partial_size_all")
                            )
                        }
                        BentoInputField(
                            label = "",
                            value = closedPercentText,
                            onValueChange = { updateClosedPercentAndAutoFee(it) },
                            placeholder = if (id) {
                                "% Kustom (maks ${formatCleanPercent(remainingPercent)})"
                            } else {
                                "Custom % (max ${formatCleanPercent(remainingPercent)})"
                            },
                            isError = percentExceedsRemaining,
                            errorText = if (percentExceedsRemaining) {
                                if (id) {
                                    "Maks ${formatCleanPercent(remainingPercent)}% tersisa"
                                } else {
                                    "Max ${formatCleanPercent(remainingPercent)}% remaining"
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            fieldModifier = Modifier.testTag("partial_size_input")
                        )
                    }

                    // Exit Price (with Live sync pill) + Fee ($)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (id) "Harga Keluar" else "Exit Price",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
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
                                                    exitPriceText = Formatters.formatPrice(live.price)
                                                }.onFailure { err ->
                                                    livePriceError = err.localizedMessage
                                                        ?: if (id) "Gagal mengambil harga live" else "Could not fetch live price"
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(0.8.dp, colors.border),
                                    modifier = Modifier.testTag("partial_sync_live_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isFetchingLivePrice) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(11.dp),
                                                strokeWidth = 1.5.dp,
                                                color = colors.gold
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Sync,
                                                contentDescription = if (id) "Sinkron harga live" else "Sync live price",
                                                tint = colors.gold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = if (id) "Live" else "Live",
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
                            BentoInputField(
                                label = "",
                                value = exitPriceText,
                                onValueChange = {
                                    exitPriceText = it
                                    livePriceError = null
                                },
                                placeholder = Formatters.formatPrice(trade.takeProfitPrice.takeIf { it > 0.0 } ?: trade.entryPrice),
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
                                fieldModifier = Modifier.testTag("partial_exit_price_input")
                            )
                        }

                        Column(modifier = Modifier.weight(0.8f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (id) "Biaya ($)" else "Fee ($)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            BentoInputField(
                                label = "",
                                value = feeText,
                                onValueChange = {
                                    hasManuallyEditedFee = true
                                    feeText = it
                                },
                                placeholder = "0.00",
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
                                fieldModifier = Modifier.testTag("partial_fee_input")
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
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Live Booked Partial PnL Preview Pill
                    val previewPnl = preview?.realizedPnlDollar ?: 0.0
                    val previewR = preview?.realizedPnlR ?: 0.0
                    val previewTint = when {
                        preview == null -> colors.textSecondary
                        previewPnl > 0.0 -> colors.profit
                        previewPnl < 0.0 -> colors.loss
                        else -> colors.textPrimary
                    }
                    val previewBg = when {
                        preview == null -> colors.surfaceElevated
                        previewPnl > 0.0 -> colors.profitContainer.copy(alpha = 0.55f)
                        previewPnl < 0.0 -> colors.lossContainer.copy(alpha = 0.55f)
                        else -> colors.surfaceElevated
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = previewBg,
                        border = BorderStroke(
                            0.7.dp,
                            if (preview != null) previewTint.copy(alpha = 0.32f) else colors.border.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partial_pnl_preview")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (id) "PnL Parsial Diamankan" else "Booked Partial PnL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (preview != null) {
                                        "${Formatters.formatUsd(previewPnl, true)} · ${Formatters.formatR(previewR)}"
                                    } else {
                                        "—"
                                    },
                                    style = MonoTypography.Small.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = previewTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (willAutoClose) {
                                Text(
                                    text = if (id) {
                                        "Mengamankan sisa ${remainingPercent.roundToInt()}% & menutup trade otomatis"
                                    } else {
                                        "Books remaining ${remainingPercent.roundToInt()}% and auto-closes trade"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = colors.gold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Compact Toggle Row: Move SL to BEP after booking
                    val canToggleBep = !trade.isBreakevenMoved && trade.entryPrice > 0.0 && !willAutoClose
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canToggleBep) { moveSlToBep = !moveSlToBep }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (moveSlToBep && canToggleBep) colors.profit else colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (trade.isBreakevenMoved) {
                                        if (id) "SL sudah di BEP" else "SL already at BEP"
                                    } else {
                                        if (id) "Pindahkan SL ke BEP setelah book" else "Move SL to BEP after booking"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                    color = if (canToggleBep) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = if (trade.isBreakevenMoved) true else (moveSlToBep && canToggleBep),
                                onCheckedChange = { if (canToggleBep) moveSlToBep = it },
                                enabled = canToggleBep,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.background,
                                    checkedTrackColor = colors.profit,
                                    uncheckedThumbColor = colors.textSecondary,
                                    uncheckedTrackColor = colors.surface
                                ),
                                modifier = Modifier
                                    .scale(0.8f)
                                    .testTag("partial_move_sl_bep_switch")
                            )
                        }
                    }

                    // Optional Note
                    BentoInputField(
                        label = str("note_optional"),
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = if (id) "mis., Ambil sebagian di area supply lokal" else "e.g., Trimmed at local supply",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        fieldModifier = Modifier.testTag("partial_note_input")
                    )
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
                            .testTag("partial_exit_cancel_button"),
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
                            val clampedPct = parsedPercent.coerceIn(0.01, remainingPercent)
                            val finalCalc = RiskCalculator.calculatePartialExitPnl(
                                trade = trade,
                                closedPercent = clampedPct,
                                exitPrice = parsedExitPrice,
                                feeDollar = parsedFee
                            )
                            val entity = PartialExitEntity(
                                tradeId = trade.id,
                                label = selectedLabel.trim().ifBlank { defaultLabel },
                                closedPercent = clampedPct,
                                exitPrice = parsedExitPrice,
                                feeDollar = parsedFee,
                                realizedPnlDollar = finalCalc?.realizedPnlDollar ?: 0.0,
                                realizedPnlR = finalCalc?.realizedPnlR ?: 0.0,
                                timestampMillis = System.currentTimeMillis(),
                                note = noteText.trim()
                            )
                            onConfirmPartialExit(entity, moveSlToBep && !trade.isBreakevenMoved && !willAutoClose)
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.profit,
                            contentColor = colors.background
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(40.dp)
                            .testTag("partial_exit_confirm_button")
                    ) {
                        Text(
                            text = if (willAutoClose) {
                                if (id) "Book & Tutup" else "Book & Close"
                            } else {
                                if (id) "Amankan TP" else "Book TP"
                            },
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

@Composable
private fun PartialSizePill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = when {
            !enabled -> colors.surfaceElevated.copy(alpha = 0.45f)
            selected -> colors.profitContainer
            else -> colors.surfaceElevated
        },
        border = BorderStroke(
            width = 0.8.dp,
            color = when {
                !enabled -> colors.border.copy(alpha = 0.25f)
                selected -> colors.profit.copy(alpha = 0.65f)
                else -> colors.border.copy(alpha = 0.65f)
            }
        ),
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MonoTypography.Tiny.copy(
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = when {
                    !enabled -> colors.textMuted.copy(alpha = 0.45f)
                    selected -> colors.profit
                    else -> colors.textPrimary
                },
                maxLines = 1
            )
        }
    }
}

private fun formatCleanPercent(value: Double): String {
    val rounded = value.roundToInt().toDouble()
    return if (abs(value - rounded) < 0.05) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
