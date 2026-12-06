package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.ui.AiReviewUiState
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import com.example.ui.tradeStatusLabel
import kotlinx.coroutines.delay

@Composable
fun PortfolioAiCoachFullScreenDialog(
    reviewState: AiReviewUiState,
    closedTradesCount: Int,
    onAnalyze: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val clipboardManager = LocalClipboardManager.current
    val hasClosedTrades = closedTradesCount > 0

    BackHandler(onBack = onDismiss)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("recap_ai_fullscreen_dialog"),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("recap_ai_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (id) "Tutup Ulasan AI Coach" else "Close AI Coach Review",
                            tint = colors.textPrimary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.goldContainer,
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.35f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Coach",
                                tint = colors.gold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (id) "Ulasan AI Coach" else "AI Coach Review",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (reviewState is AiReviewUiState.Success) {
                                reviewState.modelDisplayLabel
                            } else {
                                "Gemini 4 Hydrogen"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (reviewState is AiReviewUiState.Success) {
                        var copiedFeedback by remember(reviewState.generatedAtMillis) { mutableStateOf(false) }
                        LaunchedEffect(copiedFeedback) {
                            if (copiedFeedback) {
                                delay(1500L)
                                copiedFeedback = false
                            }
                        }

                        Surface(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(reviewState.text))
                                copiedFeedback = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (copiedFeedback) colors.profitContainer else colors.surfaceElevated,
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = if (copiedFeedback) colors.profit.copy(alpha = 0.45f) else colors.border
                            ),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(40.dp)
                                .testTag("recap_ai_copy_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (copiedFeedback) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = if (copiedFeedback) {
                                        if (id) "Disalin" else "Copied"
                                    } else {
                                        if (id) "Salin ulasan AI" else "Copy AI review"
                                    },
                                    tint = if (copiedFeedback) colors.profit else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = colors.border)

                // Middle Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!hasClosedTrades) {
                        TradingCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = colors.gold.copy(alpha = 0.25f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.goldContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.gold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (id) "Belum Ada Trade Selesai" else "No Closed Trades Yet",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (id) "Tutup minimal 1 trade untuk menjalankan analisis AI" else "Close at least 1 trade to run AI analysis",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        when (reviewState) {
                            is AiReviewUiState.Idle,
                            is AiReviewUiState.Loading -> {
                                AiShimmerLoadingCard(
                                    title = if (id) "Menganalisis performa & psikologi trading..." else "Analyzing trading performance & psychology...",
                                    subtitle = if (id) "Mengaudit win rate, strategi, disiplin rule & catatan trade" else "Auditing win rate, strategies, rule discipline & trade notes"
                                )
                            }

                            is AiReviewUiState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.lossContainer,
                                    border = BorderStroke(0.8.dp, colors.loss.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ErrorOutline,
                                                contentDescription = if (id) "Galat" else "Error",
                                                tint = colors.loss,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = if (id) "Analisis Tidak Tersedia" else "Analysis Unavailable",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary
                                            )
                                        }
                                        Text(
                                            text = reviewState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }

                            is AiReviewUiState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = colors.surface,
                                    border = BorderStroke(0.8.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        FormattedAiReviewText(text = reviewState.text)

                                        HorizontalDivider(
                                            thickness = 0.6.dp,
                                            color = colors.border
                                        )

                                        Text(
                                            text = if (id) {
                                                "Diperbarui ${Formatters.formatDateTime(reviewState.generatedAtMillis)}"
                                            } else {
                                                "Updated ${Formatters.formatDateTime(reviewState.generatedAtMillis)}"
                                            },
                                            style = MonoTypography.Tiny,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sticky Bottom Action Bar
                val showStickyAction = hasClosedTrades &&
                    (reviewState is AiReviewUiState.Success || reviewState is AiReviewUiState.Error)
                if (showStickyAction) {
                    val isError = reviewState is AiReviewUiState.Error
                    HorizontalDivider(thickness = 0.6.dp, color = colors.border)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface)
                            .imePadding()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Button(
                            onClick = onAnalyze,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag(if (isError) "recap_ai_retry_button" else "recap_ai_regenerate_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.background
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isError) {
                                    if (id) "Ulangi Analisis" else "Retry Analysis"
                                } else {
                                    if (id) "Buat Ulang Analisis" else "Regenerate Analysis"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
}

@Composable
fun AiCoachPortfolioCard(
    reviewState: AiReviewUiState,
    closedTradesCount: Int,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val clipboardManager = LocalClipboardManager.current
    val hasClosedTrades = closedTradesCount > 0

    TradingCard(
        modifier = modifier.testTag("recap_ai_coach_card"),
        borderColor = colors.gold.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.goldContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Coach",
                    tint = colors.gold,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (id) "Ulasan AI Coach" else "AI Coach Review",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasClosedTrades) {
                        if (id) {
                            "Gemini 4 Hydrogen · Mengevaluasi hingga 25 trade selesai terakhir"
                        } else {
                            "Gemini 4 Hydrogen · Evaluates up to 25 recent closed trades"
                        }
                    } else {
                        if (id) {
                            "Tutup minimal 1 trade untuk membuka coaching portofolio AI"
                        } else {
                            "Close at least 1 trade to unlock AI portfolio coaching"
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        when (reviewState) {
            is AiReviewUiState.Idle -> {
                Button(
                    onClick = onAnalyze,
                    enabled = hasClosedTrades,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("recap_ai_analyze_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.gold,
                        contentColor = colors.background,
                        disabledContainerColor = colors.surfaceElevated,
                        disabledContentColor = colors.textMuted
                    )
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (id) "Analisis dengan AI" else "Analyze with AI",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            is AiReviewUiState.Loading -> {
                AiShimmerLoadingCard(
                    title = if (id) "Menganalisis performa & psikologi trading..." else "Analyzing trading performance & psychology...",
                    subtitle = if (id) "Mengaudit win rate, strategi, disiplin rule & catatan trade" else "Auditing win rate, strategies, rule discipline & trade notes"
                )
            }

            is AiReviewUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.lossContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = if (id) "Galat" else "Error",
                                tint = colors.loss,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = reviewState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = onAnalyze,
                            enabled = hasClosedTrades,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("recap_ai_retry_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.background
                            )
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (id) "Ulangi Analisis" else "Retry Analysis", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            is AiReviewUiState.Success -> {
                var expandedReview by remember(reviewState.generatedAtMillis) { mutableStateOf(false) }
                var copiedFeedback by remember(reviewState.generatedAtMillis) { mutableStateOf(false) }

                LaunchedEffect(copiedFeedback) {
                    if (copiedFeedback) {
                        delay(1500L)
                        copiedFeedback = false
                    }
                }

                val parsedLineCount = remember(reviewState.text) {
                    reviewState.text.replace("\r\n", "\n")
                        .split("\n")
                        .count { it.trim().isNotEmpty() }
                }
                val isCollapsible = parsedLineCount > 6 || reviewState.text.length > 360

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormattedAiReviewText(
                            text = reviewState.text,
                            maxLinesToShow = if (!expandedReview && isCollapsible) 6 else null
                        )

                        if (isCollapsible) {
                            TextButton(
                                onClick = { expandedReview = !expandedReview },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("recap_ai_toggle_expand_button")
                            ) {
                                Text(
                                    text = if (expandedReview) {
                                        if (id) "Tutup" else "Collapse"
                                    } else {
                                        if (id) "Lihat Ulasan Lengkap" else "Show Full Review"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (expandedReview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandedReview) {
                                        if (id) "Ciutkan ulasan" else "Collapse review"
                                    } else {
                                        if (id) "Lihat ulasan lengkap" else "Show full review"
                                    },
                                    tint = colors.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.65f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (id) {
                                    "Diperbarui ${Formatters.formatDateTime(reviewState.generatedAtMillis)}"
                                } else {
                                    "Updated ${Formatters.formatDateTime(reviewState.generatedAtMillis)}"
                                },
                                style = MonoTypography.Tiny,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Surface(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(reviewState.text))
                                    copiedFeedback = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (copiedFeedback) colors.profitContainer else colors.surface,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("recap_ai_copy_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (copiedFeedback) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (copiedFeedback) {
                                            if (id) "Disalin" else "Copied"
                                        } else {
                                            if (id) "Salin ulasan AI" else "Copy AI review"
                                        },
                                        tint = if (copiedFeedback) colors.profit else colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onAnalyze,
                                enabled = hasClosedTrades,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("recap_ai_regenerate_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (id) "Buat Ulang" else "Regenerate",
                                    color = colors.gold,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1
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
fun SingleTradeAiReviewDialog(
    trade: TradeEntity,
    reviewState: AiReviewUiState,
    onRetryOrRegenerate: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val clipboardManager = LocalClipboardManager.current
    val side = TradeSide.fromString(trade.side)
    val status = TradeStatus.fromString(trade.status)

    BackHandler(onBack = onDismiss)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val modalMaxHeight = (maxHeight * 0.82f).coerceAtLeast(320.dp)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = modalMaxHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = colors.surface
        ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Centered Top Drag-Handle Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.border)
                        )
                    }

                    // Sticky Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = if (id) "Ulasan Trade AI" else "AI Trade Review",
                            tint = colors.gold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (id) "Ulasan Trade AI · ${trade.pair}" else "AI Trade Review · ${trade.pair}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val pnlSummary = if (status == TradeStatus.RUN) {
                                "${side.label} · ${if (id) "TERBUKA" else "OPEN"} · ${trade.strategy}"
                            } else {
                                "${side.label} · ${tradeStatusLabel(lang, status)} · ${Formatters.formatUsd(trade.pnlDollar, true)} (${Formatters.formatR(trade.pnlRMultiple)})"
                            }
                            Text(
                                text = pnlSummary,
                                style = MonoTypography.Tiny,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = if (id) "Tutup" else "Close", tint = colors.textSecondary)
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))

                    // Scrollable Middle Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (reviewState) {
                            is AiReviewUiState.Idle,
                            is AiReviewUiState.Loading -> {
                                AiShimmerLoadingCard(
                                    title = if (id) "Mengaudit setup, risk/reward & psikologi trade..." else "Auditing setup, risk/reward & trade psychology...",
                                    subtitle = if (!trade.screenshotPath.isNullOrBlank()) {
                                        if (id) "Termasuk evaluasi screenshot chart yang terlampir" else "Includes evaluation of attached chart screenshot"
                                    } else {
                                        null
                                    },
                                    highlightSubtitle = !trade.screenshotPath.isNullOrBlank()
                                )
                            }

                            is AiReviewUiState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.lossContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = if (id) "Galat" else "Error",
                                            tint = colors.loss,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = reviewState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            is AiReviewUiState.Success -> {
                                if (reviewState.includedChartImage) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.goldContainer)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = null,
                                            tint = colors.gold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (id) "Screenshot chart dianalisis oleh Gemini Vision" else "Chart screenshot analyzed by Gemini Vision",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.gold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FormattedAiReviewText(text = reviewState.text)
                                    }
                                }

                                Text(
                                    text = if (id) {
                                        "Dibuat ${Formatters.formatDateTime(reviewState.generatedAtMillis)} · ${reviewState.modelDisplayLabel}"
                                    } else {
                                        "Generated ${Formatters.formatDateTime(reviewState.generatedAtMillis)} · ${reviewState.modelDisplayLabel}"
                                    },
                                    style = MonoTypography.Tiny,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }

                    // Sticky Footer Action Bar
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f))
                        ) {
                            Text(if (id) "Tutup" else "Close", color = colors.textPrimary, maxLines = 1)
                        }
                        if (reviewState is AiReviewUiState.Success) {
                            var copiedSingle by remember(reviewState.generatedAtMillis) { mutableStateOf(false) }
                            LaunchedEffect(copiedSingle) {
                                if (copiedSingle) {
                                    delay(1500L)
                                    copiedSingle = false
                                }
                            }
                            Surface(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(reviewState.text))
                                    copiedSingle = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (copiedSingle) colors.profitContainer else colors.surfaceElevated,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("single_trade_ai_copy_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (copiedSingle) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (copiedSingle) {
                                            if (id) "Disalin" else "Copied"
                                        } else {
                                            if (id) "Salin ulasan AI" else "Copy AI review"
                                        },
                                        tint = if (copiedSingle) colors.profit else colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (reviewState is AiReviewUiState.Error || reviewState is AiReviewUiState.Success) {
                            Button(
                                onClick = onRetryOrRegenerate,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("single_trade_ai_regenerate_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = colors.background
                                )
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (reviewState is AiReviewUiState.Error) {
                                        if (id) "Coba Lagi" else "Retry"
                                    } else {
                                        if (id) "Buat Ulang" else "Regenerate"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
    }
}

private val SHIMMER_BAR_FRACTIONS = listOf(1.0f, 0.88f, 0.94f, 0.65f)

@Composable
private fun AiShimmerLoadingCard(
    title: String,
    subtitle: String?,
    highlightSubtitle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "ai_shimmer_loading")

    val sparkleScale = infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_sparkle_scale"
    )
    val sparkleAlpha = infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_sparkle_alpha"
    )
    val shimmerProgress = infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ai_shimmer_progress"
    )

    val shimmerBase = colors.surfaceElevated
    val shimmerHighlight = colors.goldContainer

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.background.copy(alpha = 0.55f),
        border = BorderStroke(0.5.dp, colors.gold.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.goldContainer,
                    modifier = Modifier
                        .size(36.dp)
                        .graphicsLayer {
                            scaleX = sparkleScale.value
                            scaleY = sparkleScale.value
                            alpha = sparkleAlpha.value
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Analyzing",
                            tint = colors.gold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (highlightSubtitle) colors.gold else colors.textSecondary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SHIMMER_BAR_FRACTIONS.forEach { widthFraction ->
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth(widthFraction)
                            .height(11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .drawBehind {
                                val w = size.width.coerceAtLeast(1f)
                                val band = w * 0.55f
                                val startX = (w + band) * shimmerProgress.value - band
                                val brush = Brush.linearGradient(
                                    colors = listOf(shimmerBase, shimmerHighlight, shimmerBase),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + band, 0f)
                                )
                                drawRect(brush = brush)
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun FormattedAiReviewText(
    text: String,
    modifier: Modifier = Modifier,
    maxLinesToShow: Int? = null
) {
    val colors = LocalTradingColors.current
    val lines = remember(text) {
        text.replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
    val visibleLines = if (maxLinesToShow != null) lines.take(maxLinesToShow) else lines
    val clampLongParagraph = maxLinesToShow != null && lines.size <= maxLinesToShow

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        visibleLines.forEach { rawLine ->
            val withoutHeadingPrefix = rawLine
                .replace(Regex("^#{1,6}\\s+"), "")
                .trim()

            val isSectionHeader = rawLine.startsWith("#") ||
                Regex("^\\*{0,2}[1-4][).]\\s+.*").matches(rawLine) ||
                (rawLine.startsWith("**") && rawLine.endsWith("**") && rawLine.length <= 72)

            val bulletMatch = if (!isSectionHeader) {
                Regex("^([-*•])\\s+(.*)$").matchEntire(rawLine)
            } else {
                null
            }

            when {
                isSectionHeader -> {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = remember(withoutHeadingPrefix) { parseInlineMarkdown(withoutHeadingPrefix) },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.gold
                    )
                }
                bulletMatch != null -> {
                    val bulletBody = bulletMatch.groupValues[2].trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.gold
                        )
                        Text(
                            text = remember(bulletBody) { parseInlineMarkdown(bulletBody) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            maxLines = if (clampLongParagraph) 2 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    Text(
                        text = remember(withoutHeadingPrefix) { parseInlineMarkdown(withoutHeadingPrefix) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        maxLines = if (clampLongParagraph) 2 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private val INLINE_MARKDOWN_REGEX = Regex(
    "\\*\\*\\*(.+?)\\*\\*\\*|\\*\\*(.+?)\\*\\*|\\*([^\\s*](?:[^*]*?[^\\s*])?)\\*"
)
private val INLINE_ITALIC_REGEX = Regex(
    "\\*([^\\s*](?:[^*]*?[^\\s*])?)\\*"
)

internal fun parseInlineMarkdown(input: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in INLINE_MARKDOWN_REGEX.findAll(input)) {
        if (match.range.first > cursor) {
            append(input.substring(cursor, match.range.first).replace("**", ""))
        }
        val boldItalic = match.groups[1]?.value
        val bold = match.groups[2]?.value
        val italic = match.groups[3]?.value
        when {
            boldItalic != null -> withStyle(
                SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
            ) {
                append(boldItalic.replace("*", ""))
            }
            bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                var boldCursor = 0
                for (innerMatch in INLINE_ITALIC_REGEX.findAll(bold)) {
                    if (innerMatch.range.first > boldCursor) {
                        append(bold.substring(boldCursor, innerMatch.range.first))
                    }
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(innerMatch.groupValues[1])
                    }
                    boldCursor = innerMatch.range.last + 1
                }
                if (boldCursor < bold.length) {
                    append(bold.substring(boldCursor))
                }
            }
            italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(italic)
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        append(input.substring(cursor).replace("**", ""))
    }
}
