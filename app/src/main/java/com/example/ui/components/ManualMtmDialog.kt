package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MarketType
import com.example.data.PartialExitEntity
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.domain.RiskCalculator
import com.example.ui.Formatters
import com.example.ui.LocalPrivacyMode
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography

private val ObsidianDialogBg = Color(0xFF0B0B0E)
private val ObsidianDialogCardBg = Color(0xFF121217)
private val ObsidianDialogInputBg = Color(0xFF09090B)
private val ObsidianDialogBorder = Color.White.copy(alpha = 0.08f)
private val ObsidianDialogDivider = Color.White.copy(alpha = 0.06f)
private val ObsidianCrispWhite = Color(0xFFF4F4F5)
private val ObsidianDarkText = Color(0xFF09090B)
private val ObsidianMutedText = Color(0xFFA1A1AA)

@Composable
fun ManualMtmDialog(
    trade: TradeEntity,
    partialExits: List<PartialExitEntity> = emptyList(),
    onSaveMtm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val marketType = remember(trade.marketType) { MarketType.fromString(trade.marketType) }
    val side = remember(trade.side) { TradeSide.fromString(trade.side) }

    var markPriceText by remember(trade.id) { mutableStateOf("") }
    var isInputFocused by remember(trade.id) { mutableStateOf(false) }

    val parsedMarkPrice = remember(markPriceText) {
        markPriceText.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    }

    val remainingFraction = remember(partialExits) {
        RiskCalculator.remainingPositionFraction(partialExits)
    }

    val mtmPreview = remember(trade, parsedMarkPrice, remainingFraction) {
        parsedMarkPrice?.let { price ->
            RiskCalculator.calculateMarkToMarket(
                trade = trade,
                markPrice = price,
                remainingFraction = remainingFraction
            )
        }
    }

    val canSubmit = parsedMarkPrice != null && mtmPreview != null

    val sidePillLabel = if (marketType == MarketType.SPOT) "SPOT" else side.name
    val sidePillAccent = when {
        marketType == MarketType.SPOT -> colors.gold
        side == TradeSide.LONG -> colors.profit
        else -> colors.loss
    }

    val previewValueColor = when {
        mtmPreview == null -> ObsidianMutedText
        mtmPreview.unrealizedPnlDollar > 0.0 -> colors.profit
        mtmPreview.unrealizedPnlDollar < 0.0 -> colors.loss
        else -> ObsidianCrispWhite
    }

    fun submitIfValid() {
        val validPrice = parsedMarkPrice ?: return
        if (mtmPreview == null) return
        focusManager.clearFocus()
        keyboardController?.hide()
        onSaveMtm(validPrice)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianDialogBg,
                border = BorderStroke(1.dp, ObsidianDialogBorder),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .clearFocusOnTapOutside()
                    .testTag("manual_mtm_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header: Pair + Side Pill + Close X
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = trade.pair,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ObsidianCrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = sidePillAccent.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, sidePillAccent.copy(alpha = 0.40f))
                            ) {
                                Text(
                                    text = sidePillLabel,
                                    style = MonoTypography.Tiny.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = sidePillAccent,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("manual_mtm_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = ObsidianMutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = ObsidianDialogDivider)

                    // Explanation & Entry reference
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Not found on Binance. Enter mark price manually.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            color = ObsidianMutedText
                        )
                        if (trade.entryPrice > 0.0) {
                            Text(
                                text = "Entry ${Formatters.formatPrice(trade.entryPrice)}",
                                style = MonoTypography.Tiny.copy(fontSize = 11.5.sp),
                                color = colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }

                    // Numeric Mark Price Input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Mark Price",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = ObsidianMutedText
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianDialogInputBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isInputFocused) {
                                    Color.White.copy(alpha = 0.35f)
                                } else {
                                    ObsidianDialogBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            val inputTextStyle = MonoTypography.Small.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ObsidianCrispWhite
                            )
                            BasicTextField(
                                value = markPriceText,
                                onValueChange = { raw ->
                                    if (raw.isEmpty() || raw.matches(Regex("^[0-9]*[.,]?[0-9]*$"))) {
                                        markPriceText = raw
                                    }
                                },
                                singleLine = true,
                                textStyle = inputTextStyle,
                                cursorBrush = SolidColor(ObsidianCrispWhite),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { submitIfValid() }
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onFocusChanged { isInputFocused = it.isFocused }
                                    .testTag("manual_mtm_price_input"),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (markPriceText.isEmpty()) {
                                            Text(
                                                text = if (trade.entryPrice > 0.0) {
                                                    Formatters.formatPrice(trade.entryPrice)
                                                } else {
                                                    "0.00"
                                                },
                                                style = inputTextStyle.copy(color = Color(0xFF52525B)),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }
                    }

                    // Live RiskCalculator.calculateMarkToMarket PnL / R Preview
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianDialogCardBg,
                        border = BorderStroke(1.dp, ObsidianDialogDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_mtm_preview_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Unrealized PnL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = ObsidianMutedText
                                )
                                Text(
                                    text = mtmPreview?.let {
                                        Formatters.formatUsd(
                                            it.unrealizedPnlDollar,
                                            showSign = true,
                                            masked = isPrivacyMode
                                        )
                                    } ?: "—",
                                    style = MonoTypography.Small.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = previewValueColor,
                                    maxLines = 1
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "R-Multiple",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = ObsidianMutedText,
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = mtmPreview?.let {
                                        "${Formatters.formatR(it.unrealizedPnlR)} · ${
                                            Formatters.formatPercent(
                                                it.unrealizedPnlPercent,
                                                showSign = true
                                            )
                                        }"
                                    } ?: "—",
                                    style = MonoTypography.Small.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = previewValueColor,
                                    textAlign = TextAlign.End,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Footer Buttons: Cancel / Save MTM
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF141418),
                                contentColor = ObsidianCrispWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("manual_mtm_cancel_button")
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { submitIfValid() },
                            enabled = canSubmit,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianCrispWhite,
                                contentColor = ObsidianDarkText,
                                disabledContainerColor = Color(0xFF1E1E24),
                                disabledContentColor = Color(0xFF71717A)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("manual_mtm_save_button")
                        ) {
                            Text(
                                text = "Save MTM",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
