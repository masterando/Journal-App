package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MarketType
import com.example.data.RuleItemEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.RiskGuardrailsState
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.components.clearFocusOnTapOutside
import com.example.ui.marketTypeLabel
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.tr
import com.example.ui.trFmt
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import kotlinx.coroutines.delay
import kotlin.math.abs

sealed interface RuleEditorRequest {
    data class Add(val marketType: MarketType) : RuleEditorRequest
    data class Edit(val rule: RuleItemEntity) : RuleEditorRequest
}

@Composable
fun RulesScreen(
    rules: List<RuleItemEntity>,
    guardrails: RiskGuardrailsState,
    onToggleRule: (RuleItemEntity) -> Unit,
    onAddRule: (String, MarketType) -> Unit,
    onEditRule: (RuleItemEntity, String) -> Unit,
    onDeleteRule: (RuleItemEntity) -> Unit,
    onResetChecklist: (MarketType) -> Unit,
    onMoveRuleUp: (RuleItemEntity) -> Unit = {},
    onMoveRuleDown: (RuleItemEntity) -> Unit = {},
    onStartTradeFromChecklist: (MarketType) -> Unit = {},
    onOpenRiskGuardrailsSettings: () -> Unit = {},
    onRequestAddRule: ((MarketType) -> Unit)? = null,
    onRequestEditRule: ((RuleItemEntity) -> Unit)? = null,
    topPadding: Dp = 10.dp,
    bottomPadding: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    var localRuleEditorRequest by remember { mutableStateOf<RuleEditorRequest?>(null) }
    var pinnedRulesExpanded by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var selectedChecklistMarket by remember { mutableStateOf(MarketType.FUTURE) }

    val activeMarketRules = remember(rules, selectedChecklistMarket) {
        rules
            .filter { it.marketType.equals(selectedChecklistMarket.name, ignoreCase = true) }
            .sortedWith(compareBy<RuleItemEntity> { it.orderIndex }.thenBy { it.id })
    }
    val checkedCount = remember(activeMarketRules) { activeMarketRules.count { it.isChecked } }
    val allChecked = activeMarketRules.isNotEmpty() && checkedCount == activeMarketRules.size
    var previousAllChecked by remember(selectedChecklistMarket) { mutableStateOf(allChecked) }

    LaunchedEffect(allChecked, selectedChecklistMarket) {
        if (allChecked && !previousAllChecked) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        previousAllChecked = allChecked
    }

    var isCooldownActive by remember(guardrails.cooldownEndTimeMillis, guardrails.cooldownRemainingMillis) {
        mutableStateOf(
            (guardrails.cooldownEndTimeMillis?.let { it - System.currentTimeMillis() }
                ?: guardrails.cooldownRemainingMillis) > 0L
        )
    }

    LaunchedEffect(guardrails.cooldownEndTimeMillis) {
        val endMs = guardrails.cooldownEndTimeMillis
        if (endMs == null) {
            isCooldownActive = false
            return@LaunchedEffect
        }
        val remaining = endMs - System.currentTimeMillis()
        if (remaining <= 0L) {
            isCooldownActive = false
        } else {
            isCooldownActive = true
            delay(remaining)
            isCooldownActive = false
        }
    }

    val activeAlertCount = remember(guardrails.alerts, isCooldownActive) {
        guardrails.alerts.size + if (isCooldownActive) 1 else 0
    }
    val dailyBoundsLabel = remember(guardrails.dailyLossLimitPct, guardrails.dailyProfitLimitPct) {
        formatCompactLimitBadge(guardrails.dailyLossLimitPct, guardrails.dailyProfitLimitPct)
    }
    val weeklyBoundsLabel = remember(guardrails.weeklyLossLimitPct, guardrails.weeklyProfitLimitPct) {
        formatCompactLimitBadge(guardrails.weeklyLossLimitPct, guardrails.weeklyProfitLimitPct)
    }
    val checklistMarketOptions = remember { listOf(MarketType.FUTURE, MarketType.SPOT) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. COLLAPSIBLE PINNED WARNING BANNER (clean neutral surface + subtle coral border)
        item(key = "pinned_warning_banner", contentType = "pinned_warning_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { pinnedRulesExpanded = !pinnedRulesExpanded }
                    .testTag("pinned_rules_banner"),
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.loss.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 32.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = colors.loss,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = str("discipline_protocol"),
                                style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                color = colors.loss,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            val pinnedChevronRotation by animateFloatAsState(
                                targetValue = if (pinnedRulesExpanded) 180f else 0f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "pinned_rules_chevron_rotation"
                            )
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (pinnedRulesExpanded) "Collapse pinned rules" else "Expand pinned rules",
                                tint = colors.loss,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = pinnedChevronRotation }
                            )
                        }
                        AnimatedVisibility(
                            visible = pinnedRulesExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WarningBullet(str("rule_bullet_1"))
                                WarningBullet(str("rule_bullet_2"))
                                WarningBullet(strFmt("rule_bullet_3", guardrails.maxTradesPerDay))
                            }
                        }
                    }
                }
            }
        }

        // 1B. LIVE CONSECUTIVE-LOSS COOL-DOWN COUNTDOWN BANNER
        if (isCooldownActive) {
            item(key = "cooldown_countdown_banner", contentType = "cooldown_countdown_banner") {
                CooldownCountdownBanner(
                    consecutiveLosses = guardrails.consecutiveLosses,
                    cooldownEndTimeMillis = guardrails.cooldownEndTimeMillis,
                    initialRemainingMillis = guardrails.cooldownRemainingMillis
                )
            }
        }

        // 2. LIVE RISK GUARDRAILS — 2x2 BENTO SQUARE TILES
        item(key = "live_risk_guardrails", contentType = "live_risk_guardrails") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = str("risk_limit"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (activeAlertCount == 0) colors.profitContainer else colors.lossContainer,
                        border = BorderStroke(
                            0.8.dp,
                            if (activeAlertCount == 0) colors.profit.copy(alpha = 0.35f) else colors.loss.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (activeAlertCount == 0) str("safe") else "$activeAlertCount ${str("alert")}",
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                            color = if (activeAlertCount == 0) colors.profit else colors.loss,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }

                if (guardrails.alerts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        guardrails.alerts.forEach { alert ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.lossContainer)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = colors.loss, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = alert,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.loss
                                )
                            }
                        }
                    }
                }

                // Unified 2x2 Neutral Obsidian Risk Limit Container
                val openRiskGuardrails = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenRiskGuardrailsSettings()
                }
                val gridDividerColor = Color.White.copy(alpha = 0.08f)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1A1A20),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            GuardrailPercentTile(
                                title = str("daily_pnl"),
                                boundsLabel = dailyBoundsLabel,
                                currentPercent = guardrails.dailyPnlPercent,
                                currentDollar = guardrails.dailyPnlDollar,
                                lossLimitPercent = guardrails.dailyLossLimitPct,
                                profitLimitPercent = guardrails.dailyProfitLimitPct,
                                onClick = openRiskGuardrails,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("risk_limit_tile_daily_pnl")
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = gridDividerColor
                            )
                            GuardrailPercentTile(
                                title = str("weekly_pnl"),
                                boundsLabel = weeklyBoundsLabel,
                                currentPercent = guardrails.weeklyPnlPercent,
                                currentDollar = guardrails.weeklyPnlDollar,
                                lossLimitPercent = guardrails.weeklyLossLimitPct,
                                profitLimitPercent = guardrails.weeklyProfitLimitPct,
                                onClick = openRiskGuardrails,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("risk_limit_tile_weekly_pnl")
                            )
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = gridDividerColor
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            GuardrailCountBar(
                                title = str("active_futures"),
                                current = guardrails.activeFuturesThisMonth,
                                max = guardrails.maxActiveFutures,
                                onClick = openRiskGuardrails,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("risk_limit_tile_active_futures")
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = gridDividerColor
                            )
                            GuardrailCountBar(
                                title = str("trades_today"),
                                current = guardrails.tradesToday,
                                max = guardrails.maxTradesPerDay,
                                onClick = openRiskGuardrails,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("risk_limit_tile_trades_today")
                            )
                        }
                    }
                }
            }
        }

        // 3. SINGLE-CARD MINIMAL PRE-TRADE CHECKLIST
        item(key = "pre_trade_checklist_card", contentType = "pre_trade_checklist_card") {
            val checklistProgress by animateFloatAsState(
                targetValue = if (activeMarketRules.isEmpty()) 0f else checkedCount.toFloat() / activeMarketRules.size.toFloat(),
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                label = "checklist_progress"
            )
            val progressBarColor by animateColorAsState(
                targetValue = if (allChecked) colors.profit else colors.gold,
                animationSpec = tween(durationMillis = 240),
                label = "checklist_progress_color"
            )
            val statusPillBg by animateColorAsState(
                targetValue = if (allChecked) colors.profitContainer else colors.surfaceElevated,
                label = "checklist_status_bg"
            )
            val statusPillFg by animateColorAsState(
                targetValue = if (allChecked) colors.profit else colors.textSecondary,
                label = "checklist_status_fg"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("pre_trade_checklist_card"),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (allChecked) colors.profit.copy(alpha = 0.35f) else colors.border
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header: Row 1 (Title + Status Pill), Row 2 (Compact Future | Spot Toggle + Actions)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = str("pre_trade_checklist"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusPillBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (allChecked) {
                                        Icon(
                                            imageVector = Icons.Default.VerifiedUser,
                                            contentDescription = null,
                                            tint = colors.profit,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = if (allChecked) strFmt("ready_fmt", checkedCount, activeMarketRules.size) else "$checkedCount/${activeMarketRules.size}",
                                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                        color = statusPillFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Compact Future | Spot Segmented Toggle
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .height(30.dp)
                                    .testTag("checklist_market_toggle")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .wrapContentWidth()
                                        .fillMaxHeight()
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    checklistMarketOptions.forEach { market ->
                                        val isSelected = selectedChecklistMarket == market
                                        Surface(
                                            onClick = {
                                                if (!isSelected) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedChecklistMarket = market
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) colors.gold else Color.Transparent,
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .testTag("checklist_market_tab_${market.name.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = market.label,
                                                    style = MonoTypography.Tiny.copy(
                                                        fontSize = 11.sp,
                                                        lineHeight = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) colors.onAccent else colors.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { isEditMode = !isEditMode },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isEditMode) colors.goldContainer else colors.surfaceElevated,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isEditMode) colors.gold.copy(alpha = 0.65f) else colors.border
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .testTag("edit_checklist_mode_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = if (isEditMode) "Done editing rules" else "Edit rules",
                                            tint = if (isEditMode) colors.gold else colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onResetChecklist(selectedChecklistMarket) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(0.8.dp, colors.border),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .testTag("reset_checklist_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = stringResource(R.string.cd_reset_checklist),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (onRequestAddRule != null) {
                                            onRequestAddRule(selectedChecklistMarket)
                                        } else {
                                            localRuleEditorRequest = RuleEditorRequest.Add(selectedChecklistMarket)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(36.dp)
                                        .testTag("add_rule_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.gold,
                                        contentColor = colors.onAccent
                                    ),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.cd_add_rule),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = str("add"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Thin 3.dp animated progress bar right below the toggle
                    LinearProgressIndicator(
                        progress = { checklistProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = progressBarColor,
                        trackColor = colors.surfaceElevated,
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(Modifier.height(6.dp))

                    if (activeMarketRules.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strFmt("no_rules_configured_sub", marketTypeLabel(LocalAppLanguage.current, selectedChecklistMarket)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        activeMarketRules.forEachIndexed { index, rule ->
                            RuleChecklistRow(
                                rule = rule,
                                isEditMode = isEditMode,
                                canMoveUp = index > 0,
                                canMoveDown = index < activeMarketRules.lastIndex,
                                onMoveUp = { onMoveRuleUp(rule) },
                                onMoveDown = { onMoveRuleDown(rule) },
                                onToggle = { onToggleRule(rule) },
                                onEdit = {
                                    if (onRequestEditRule != null) {
                                        onRequestEditRule(rule)
                                    } else {
                                        localRuleEditorRequest = RuleEditorRequest.Edit(rule)
                                    }
                                },
                                onDelete = { onDeleteRule(rule) }
                            )
                            if (index < activeMarketRules.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.border,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                        if (!allChecked) {
                            Spacer(Modifier.height(4.dp))
                        }

                        val primaryMarket = selectedChecklistMarket
                        val secondaryMarket = if (selectedChecklistMarket == MarketType.FUTURE) {
                            MarketType.SPOT
                        } else {
                            MarketType.FUTURE
                        }

                        AnimatedVisibility(
                            visible = allChecked,
                            enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                            ) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.border
                                )
                                Spacer(Modifier.height(12.dp))
                                if (activeAlertCount == 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onStartTradeFromChecklist(primaryMarket)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("checklist_log_${primaryMarket.name.lowercase()}_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.profit,
                                                contentColor = Color(0xFF09090B)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                        ) {
                                            Text(
                                                text = strFmt("all_rules_passed_log", marketTypeLabel(LocalAppLanguage.current, primaryMarket)) + " →",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onStartTradeFromChecklist(secondaryMarket)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.surfaceElevated,
                                            border = BorderStroke(0.8.dp, colors.border),
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("checklist_log_${secondaryMarket.name.lowercase()}_button")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = marketTypeLabel(LocalAppLanguage.current, secondaryMarket),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 12.5.sp
                                                    ),
                                                    color = colors.textPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.lossContainer)
                                            .padding(10.dp)
                                            .testTag("checklist_risk_alert_warning"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = "Risk Limit alert active",
                                            tint = colors.loss,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = str("checklist_passed_risk_alert"),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.loss
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    localRuleEditorRequest?.let { request ->
        RuleEditorOverlay(
            request = request,
            onConfirmAdd = { text, marketType ->
                onAddRule(text, marketType)
                localRuleEditorRequest = null
            },
            onConfirmEdit = { rule, text ->
                onEditRule(rule, text)
                localRuleEditorRequest = null
            },
            onDismiss = { localRuleEditorRequest = null }
        )
    }
}

@Composable
fun RuleEditorOverlay(
    request: RuleEditorRequest,
    onConfirmAdd: (String, MarketType) -> Unit,
    onConfirmEdit: (RuleItemEntity, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    val initialText = when (request) {
        is RuleEditorRequest.Add -> ""
        is RuleEditorRequest.Edit -> request.rule.text
    }
    val stateKey = when (request) {
        is RuleEditorRequest.Add -> "add_${request.marketType.name}"
        is RuleEditorRequest.Edit -> "edit_${request.rule.id}"
    }
    var ruleText by remember(stateKey) { mutableStateOf(initialText) }

    val lang = LocalAppLanguage.current
    val title = when (request) {
        is RuleEditorRequest.Add -> strFmt("add_market_rule_fmt", marketTypeLabel(lang, request.marketType))
        is RuleEditorRequest.Edit -> str("edit_rule")
    }
    val confirmLabel = when (request) {
        is RuleEditorRequest.Add -> str("add_rule")
        is RuleEditorRequest.Edit -> str("save")
    }
    val placeholderText = str("rule_placeholder")

    val submitRule: () -> Unit = {
        val trimmed = ruleText.trim()
        if (trimmed.isNotEmpty()) {
            focusManager.clearFocus()
            keyboardController?.hide()
            when (request) {
                is RuleEditorRequest.Add -> onConfirmAdd(trimmed, request.marketType)
                is RuleEditorRequest.Edit -> onConfirmEdit(request.rule, trimmed)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null
            ) {
                focusManager.clearFocus()
                keyboardController?.hide()
                onDismiss()
            }
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("rule_editor_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null
                ) {}
                .clearFocusOnTapOutside()
                .testTag("rule_editor_card"),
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("rule_editor_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = str("rule_description"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textMuted
                    )
                    TextField(
                        value = ruleText,
                        onValueChange = { ruleText = it },
                        placeholder = {
                            Text(
                                text = placeholderText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            disabledContainerColor = colors.surfaceElevated,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            cursorColor = colors.textPrimary,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rule_editor_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("rule_editor_cancel_button")
                    ) {
                        Text(
                            text = str("cancel"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = submitRule,
                        enabled = ruleText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF5F5F7),
                            contentColor = Color(0xFF0A0A0C),
                            disabledContainerColor = colors.surfaceElevated,
                            disabledContentColor = colors.textMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("rule_editor_confirm_button")
                    ) {
                        Text(
                            text = confirmLabel,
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
private fun CooldownCountdownBanner(
    consecutiveLosses: Int,
    cooldownEndTimeMillis: Long?,
    initialRemainingMillis: Long
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cooldown_countdown_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.5.dp, colors.loss)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            colors.lossContainer,
                            colors.lossContainer.copy(alpha = 0.55f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.loss.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Cool-down timer active",
                        tint = colors.loss,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = str("cooldown_active"),
                        style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                        color = colors.loss,
                        maxLines = 2
                    )
                    val lang = LocalAppLanguage.current
                    val cooldownSubText = remember(consecutiveLosses, lang) {
                        if (lang == "ID") {
                            "$consecutiveLosses rugi beruntun terdeteksi. Menjauh dari chart hingga timer selesai."
                        } else {
                            "$consecutiveLosses consecutive losses detected. Step away from charts until timer ends."
                        }
                    }
                    Text(
                        text = cooldownSubText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        maxLines = 3
                    )
                }
                CooldownTimerBadge(
                    cooldownEndTimeMillis = cooldownEndTimeMillis,
                    initialRemainingMillis = initialRemainingMillis
                )
            }
        }
    }
}

@Composable
private fun CooldownTimerBadge(
    cooldownEndTimeMillis: Long?,
    initialRemainingMillis: Long
) {
    val colors = LocalTradingColors.current
    var liveRemainingMs by remember(cooldownEndTimeMillis, initialRemainingMillis) {
        mutableLongStateOf(
            cooldownEndTimeMillis?.let { (it - System.currentTimeMillis()).coerceAtLeast(0L) }
                ?: initialRemainingMillis
        )
    }

    LaunchedEffect(cooldownEndTimeMillis) {
        val endMs = cooldownEndTimeMillis
        if (endMs == null) {
            liveRemainingMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val remaining = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
            liveRemainingMs = remaining
            if (remaining <= 0L) break
            delay(1000L)
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.background.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, colors.loss.copy(alpha = 0.65f))
    ) {
        Text(
            text = AnalyticsEngine.formatCountdown(liveRemainingMs),
            style = MonoTypography.Medium.copy(fontWeight = FontWeight.Bold),
            color = colors.loss,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("cooldown_timer_text"),
            maxLines = 1
        )
    }
}

@Composable
private fun RuleChecklistRow(
    rule: RuleItemEntity,
    isEditMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    var checkPopped by remember(rule.id) { mutableStateOf(false) }
    var initialized by remember(rule.id) { mutableStateOf(false) }

    LaunchedEffect(rule.isChecked) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        checkPopped = true
        delay(110L)
        checkPopped = false
    }

    val checkScale by animateFloatAsState(
        targetValue = if (checkPopped) 1.2f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "rule_check_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(
                start = 16.dp,
                end = if (isEditMode) 6.dp else 16.dp,
                top = 12.dp,
                bottom = 12.dp
            )
            .testTag("rule_item_${rule.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
                .clip(CircleShape)
                .background(if (rule.isChecked) colors.profit else colors.surfaceElevated)
                .then(
                    if (!rule.isChecked) {
                        Modifier.border(1.dp, colors.border, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (rule.isChecked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Checked",
                    tint = colors.onAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = rule.text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (rule.isChecked) FontWeight.Medium else FontWeight.Normal,
                textDecoration = if (rule.isChecked) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (rule.isChecked) colors.textMuted else colors.textPrimary,
            modifier = Modifier.weight(1f)
        )

        AnimatedVisibility(
            visible = isEditMode,
            enter = fadeIn(tween(180)) + expandHorizontally(tween(200)),
            exit = fadeOut(tween(150)) + shrinkHorizontally(tween(180))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveUp()
                    },
                    enabled = canMoveUp,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("move_rule_up_${rule.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Move rule up",
                        tint = if (canMoveUp) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveDown()
                    },
                    enabled = canMoveDown,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("move_rule_down_${rule.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Move rule down",
                        tint = if (canMoveDown) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit rule",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete rule",
                        tint = colors.loss.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WarningBullet(text: String) {
    val colors = LocalTradingColors.current
    Row(verticalAlignment = Alignment.Top) {
        Text("•", color = colors.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary
        )
    }
}

private fun formatCompactLimitBadge(lossLimitPct: Double, profitLimitPct: Double): String {
    val lossStr = AnalyticsEngine.formatLimitNumber(lossLimitPct)
    val profitStr = AnalyticsEngine.formatLimitNumber(profitLimitPct)
    return if (lossStr == profitStr) "±$lossStr%" else "-$lossStr/+$profitStr%"
}

@Composable
private fun GuardrailPercentTile(
    title: String,
    boundsLabel: String,
    currentPercent: Double,
    currentDollar: Double,
    lossLimitPercent: Double,
    profitLimitPercent: Double,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val displayCurrency = Formatters.displayCurrency
    val idrRate = Formatters.idrRate
    val interactionSource = remember { MutableInteractionSource() }
    val isLoss = currentPercent < 0.0
    val activeLimit = remember(isLoss, lossLimitPercent, profitLimitPercent) {
        (if (isLoss) lossLimitPercent else profitLimitPercent).coerceAtLeast(0.1)
    }
    val ratio = remember(currentPercent, activeLimit) {
        (abs(currentPercent) / activeLimit).toFloat().coerceIn(0f, 1f)
    }
    val isApproachingOrBreached = isLoss && ratio >= 0.7f
    val isBreached = isLoss && ratio >= 1f
    val percentText = remember(currentPercent) {
        Formatters.formatPercent(currentPercent, showSign = true)
    }
    val dollarText = remember(currentDollar, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatUsd(currentDollar, showSign = true, masked = isPrivacyMode)
    }
    val barColor = when {
        isApproachingOrBreached -> colors.loss
        isLoss -> colors.loss.copy(alpha = 0.85f)
        !isLoss && ratio >= 1f -> colors.gold
        currentPercent > 0.0 -> colors.profit
        else -> colors.textMuted
    }
    val valueColor = when {
        currentPercent > 0.0 -> colors.profit
        currentPercent < 0.0 -> colors.loss
        else -> colors.textPrimary
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.defaultMinSize(minHeight = 122.dp),
        color = if (isBreached) colors.loss.copy(alpha = 0.08f) else Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Uppercase muted label on left + limit bounds & status indicator on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MonoTypography.Tiny.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = boundsLabel,
                        style = MonoTypography.Tiny.copy(fontSize = 10.sp),
                        color = colors.textMuted.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (isApproachingOrBreached) colors.lossContainer else colors.profitContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isApproachingOrBreached) Icons.Default.PriorityHigh else Icons.Default.Check,
                            contentDescription = if (isApproachingOrBreached) "Limit warning" else "Within limit",
                            tint = if (isApproachingOrBreached) colors.loss else colors.profit,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            // Middle: Large bold metric + dollar sub-readout
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = percentText,
                    style = MonoTypography.Large.copy(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dollarText,
                    style = MonoTypography.Tiny.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            // Bottom: Thin progress bar
            val animatedRatio by animateFloatAsState(
                targetValue = ratio,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                label = "guardrail_pct_progress"
            )
            LinearProgressIndicator(
                progress = { animatedRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = barColor,
                trackColor = colors.surfaceElevated,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun GuardrailCountBar(
    title: String,
    current: Int,
    max: Int,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val interactionSource = remember { MutableInteractionSource() }
    val ratio = remember(current, max) {
        (current.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)
    }
    val isBreached = current >= max
    val countText = remember(current, max) { "$current / $max" }
    val remainingText = remember(current, max, isBreached, lang) {
        if (isBreached) tr(lang, "limit_reached") else trFmt(lang, "remaining_fmt", (max - current).coerceAtLeast(0))
    }
    val tint = when {
        isBreached -> colors.loss
        current == max - 1 -> colors.gold
        else -> colors.profit
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.defaultMinSize(minHeight = 122.dp),
        color = if (isBreached) colors.loss.copy(alpha = 0.08f) else Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Uppercase muted label on left + circular check/alert indicator on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MonoTypography.Tiny.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isBreached) colors.lossContainer else colors.profitContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isBreached) Icons.Default.PriorityHigh else Icons.Default.Check,
                        contentDescription = if (isBreached) "Max reached" else "Within limit",
                        tint = if (isBreached) colors.loss else colors.profit,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            // Middle: Large bold metric + remaining count
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = countText,
                    style = MonoTypography.Large.copy(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            // Bottom: Thin progress bar
            val animatedRatio by animateFloatAsState(
                targetValue = ratio,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                label = "guardrail_count_progress"
            )
            LinearProgressIndicator(
                progress = { animatedRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = tint,
                trackColor = colors.surfaceElevated,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
