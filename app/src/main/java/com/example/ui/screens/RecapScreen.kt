package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.draw.clip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountEntity
import com.example.data.DateRangePreset
import com.example.data.MarketFilter
import com.example.data.MarketType
import com.example.data.MtmUpdateEntity
import com.example.data.TradeEntity
import com.example.data.TradeStatus
import com.example.domain.AnalyticsEngine
import com.example.domain.DetailedStatistics
import com.example.domain.RecapAnalytics
import com.example.domain.SummaryMetrics
import com.example.ui.AiReviewUiState
import com.example.ui.Formatters
import com.example.ui.JournalViewModel
import com.example.ui.LocalPrivacyMode
import com.example.ui.RecapFilterState
import com.example.ui.components.AccountBalanceChartCard
import com.example.ui.components.CompactDropdownItem
import com.example.ui.components.CompactDropdownMenu
import com.example.ui.components.DateOnlyPickerDialog
import com.example.ui.components.DisciplinePsychologyChartCard
import com.example.ui.components.ExecutionGradePnlChartCard
import com.example.ui.components.GainLossGroupedBarChartCard
import com.example.ui.components.MonthlyPnlCalendarHeatmapCard
import com.example.ui.components.PairBreakdownDonutChartCard
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.SessionPerformanceChartCard
import com.example.ui.components.StrategyBreakdownChartCard
import com.example.ui.components.TagBreakdownChartCard
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun RecapScreen(
    analytics: RecapAnalytics,
    allTrades: List<TradeEntity>,
    accounts: List<AccountEntity>,
    availableTags: List<String> = emptyList(),
    filter: RecapFilterState,
    portfolioAiReviewState: AiReviewUiState,
    onOpenAiCoach: () -> Unit,
    onUpdateFilter: ((RecapFilterState) -> RecapFilterState) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenManageCapital: () -> Unit,
    mtmUpdatesByTradeId: Map<Long, List<MtmUpdateEntity>> = emptyMap(),
    sessionTimezone: String = Formatters.sessionTimezone,
    topPadding: Dp = 10.dp,
    bottomPadding: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    var showFiltersExpanded by remember { mutableStateOf(false) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var marketMenuExpanded by remember { mutableStateOf(false) }
    var dateMenuExpanded by remember { mutableStateOf(false) }
    var tagsMenuExpanded by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var selectedSectionTab by remember { mutableIntStateOf(0) }

    val nowCal = remember { Calendar.getInstance() }
    var calYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var calMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }

    val heatmapCells = remember(allTrades, filter.accountId, filter.marketFilter, filter.selectedTags, calYear, calMonth) {
        AnalyticsEngine.computeCalendarHeatmap(
            trades = allTrades,
            selectedAccountId = filter.accountId,
            marketFilter = filter.marketFilter,
            year = calYear,
            monthZeroBased = calMonth,
            selectedTags = filter.selectedTags
        )
    }

    val filteredClosedTrades = remember(allTrades, accounts, filter) {
        val scopedAccountIds = if (filter.accountId == null) {
            accounts.map { it.id }.toSet()
        } else {
            setOf(filter.accountId)
        }
        val (startMs, endMs) = JournalViewModel.resolveDateBounds(
            filter.datePreset,
            filter.customStartMillis,
            filter.customEndMillis
        )
        allTrades.filter { t ->
            t.status != TradeStatus.RUN.name &&
                t.accountId in scopedAccountIds &&
                when (filter.marketFilter) {
                    MarketFilter.ALL -> true
                    MarketFilter.FUTURE -> t.marketType == MarketType.FUTURE.name
                    MarketFilter.SPOT -> t.marketType == MarketType.SPOT.name
                } &&
                t.hasAnyTag(filter.selectedTags) &&
                (startMs == null || t.openTimeMillis >= startMs) &&
                (endMs == null || t.openTimeMillis <= endMs)
        }
    }

    val mergedTagOptions = remember(availableTags, filter.selectedTags) {
        val seen = LinkedHashSet<String>()
        val list = mutableListOf<String>()
        (availableTags + filter.selectedTags).forEach { tag ->
            val trimmed = tag.trim()
            if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase(Locale.US))) {
                list.add(trimmed)
            }
        }
        list
    }

    fun toggleTagFilter(tag: String) {
        onUpdateFilter { current ->
            val existing = current.selectedTags.firstOrNull { it.equals(tag, ignoreCase = true) }
            val nextTags = if (existing != null) {
                current.selectedTags - existing
            } else {
                current.selectedTags + tag
            }
            current.copy(selectedTags = nextTags)
        }
    }

    val sectionTabs = remember { listOf("Overview", "Analytics", "Psychology") }
    val selectedAccountName = remember(filter.accountId, accounts) {
        filter.accountId?.let { id -> accounts.firstOrNull { it.id == id }?.name } ?: "All Accounts"
    }

    val activeFilterCount = remember(filter) {
        (if (filter.accountId != null) 1 else 0) +
            (if (filter.marketFilter != MarketFilter.ALL) 1 else 0) +
            (if (filter.datePreset != DateRangePreset.ALL_TIME) 1 else 0) +
            (if (filter.selectedTags.isNotEmpty()) 1 else 0)
    }
    val hasActiveFilters = activeFilterCount > 0

    val activeFilterSummary = remember(filter, selectedAccountName) {
        buildList {
            if (filter.accountId != null) add(selectedAccountName)
            if (filter.marketFilter != MarketFilter.ALL) add(filter.marketFilter.label)
            if (filter.datePreset != DateRangePreset.ALL_TIME) add(filter.datePreset.label)
            if (filter.selectedTags.isNotEmpty()) {
                val tagText = if (filter.selectedTags.size == 1) {
                    "#${filter.selectedTags.first()}"
                } else {
                    "${filter.selectedTags.size} tags"
                }
                add(tagText)
            }
        }.joinToString(" · ")
    }

    fun resetAllFilters() {
        onUpdateFilter {
            it.copy(
                accountId = null,
                marketFilter = MarketFilter.ALL,
                datePreset = DateRangePreset.ALL_TIME,
                customStartMillis = null,
                customEndMillis = null,
                selectedTags = emptySet()
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. SINGLE COMPACT CONTROL ROW + ACTIVE SUMMARY STRIP + EXPANDABLE FILTER PANEL
        item(key = "recap_filters", contentType = "recap_filters") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedTabBar(
                        options = sectionTabs,
                        selectedIndex = selectedSectionTab,
                        onSelect = { selectedSectionTab = it },
                        tagPrefix = "recap_tab",
                        modifier = Modifier.weight(1f)
                    )

                    // Filter Toggle Icon Button with Active Count Badge Dot
                    Box {
                        val filterHighlighted = showFiltersExpanded || hasActiveFilters
                        Surface(
                            onClick = { showFiltersExpanded = !showFiltersExpanded },
                            shape = RoundedCornerShape(12.dp),
                            color = if (showFiltersExpanded) colors.surfaceElevated else colors.surface,
                            border = BorderStroke(
                                0.8.dp,
                                if (filterHighlighted) colors.textPrimary else colors.border
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("recap_toggle_filters_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Toggle filters",
                                    tint = if (filterHighlighted) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (hasActiveFilters) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(colors.textPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeFilterCount.toString(),
                                    style = MonoTypography.Tiny.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.onAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Active Filter Summary Strip (visible only when panel collapsed & ≥1 filter active)
                AnimatedVisibility(
                    visible = !showFiltersExpanded && hasActiveFilters,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = activeFilterSummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { resetAllFilters() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("recap_reset_filters_button")
                        )
                    }
                }

                // Expandable Filter Panel inside a clean Bento Card
                AnimatedVisibility(
                    visible = showFiltersExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(0.8.dp, colors.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Panel Header + Reset All Action
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "FILTERS",
                                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textMuted
                                )
                                if (hasActiveFilters) {
                                    Text(
                                        text = "Reset All",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { resetAllFilters() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("recap_reset_all_filters_button")
                                    )
                                }
                            }

                            val density = LocalDensity.current
                            var accountAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var marketAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var dateAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var tagsAnchorWidthPx by remember { mutableIntStateOf(0) }

                            // Account Dropdown
                            Box(modifier = Modifier.fillMaxWidth()) {
                                val accountFiltered = filter.accountId != null
                                Surface(
                                    onClick = { accountMenuExpanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .onGloballyPositioned { accountAnchorWidthPx = it.size.width },
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (accountFiltered) colors.gold.copy(alpha = 0.55f) else colors.border
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = selectedAccountName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (accountFiltered) colors.gold else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = if (accountFiltered) colors.gold else colors.textSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                CompactDropdownMenu(
                                    expanded = accountMenuExpanded,
                                    onDismissRequest = { accountMenuExpanded = false },
                                    anchorWidthDp = with(density) { accountAnchorWidthPx.toDp() },
                                    matchExactWidth = true
                                ) {
                                    CompactDropdownItem(
                                        label = "All Accounts",
                                        selected = filter.accountId == null,
                                        onClick = {
                                            onUpdateFilter { it.copy(accountId = null) }
                                            accountMenuExpanded = false
                                        }
                                    )
                                    accounts.forEach { acc ->
                                        CompactDropdownItem(
                                            label = acc.name,
                                            selected = filter.accountId == acc.id,
                                            onClick = {
                                                onUpdateFilter { it.copy(accountId = acc.id) }
                                                accountMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // 3 Equal-Width Compact Dropdown Pills (Market | Date Range | Tags)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Pill 1 — Market Dropdown
                                val marketActive = filter.marketFilter != MarketFilter.ALL
                                Box(modifier = Modifier.weight(1f)) {
                                    CompactFilterDropdownPill(
                                        label = filter.marketFilter.label,
                                        highlighted = marketActive,
                                        onClick = { marketMenuExpanded = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { marketAnchorWidthPx = it.size.width }
                                    )
                                    CompactDropdownMenu(
                                        expanded = marketMenuExpanded,
                                        onDismissRequest = { marketMenuExpanded = false },
                                        anchorWidthDp = with(density) { marketAnchorWidthPx.toDp() }
                                    ) {
                                        MarketFilter.entries.forEach { mf ->
                                            CompactDropdownItem(
                                                label = mf.label,
                                                selected = filter.marketFilter == mf,
                                                onClick = {
                                                    onUpdateFilter { it.copy(marketFilter = mf) }
                                                    marketMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Pill 2 — Date Range Dropdown
                                val dateActive = filter.datePreset != DateRangePreset.ALL_TIME
                                Box(modifier = Modifier.weight(1f)) {
                                    CompactFilterDropdownPill(
                                        label = filter.datePreset.label,
                                        highlighted = dateActive,
                                        onClick = { dateMenuExpanded = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { dateAnchorWidthPx = it.size.width }
                                    )
                                    CompactDropdownMenu(
                                        expanded = dateMenuExpanded,
                                        onDismissRequest = { dateMenuExpanded = false },
                                        anchorWidthDp = with(density) { dateAnchorWidthPx.toDp() }
                                    ) {
                                        DateRangePreset.entries.forEach { preset ->
                                            CompactDropdownItem(
                                                label = preset.label,
                                                selected = filter.datePreset == preset,
                                                onClick = {
                                                    onUpdateFilter {
                                                        if (preset == DateRangePreset.CUSTOM && it.customStartMillis == null) {
                                                            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -3) }
                                                            it.copy(
                                                                datePreset = preset,
                                                                customStartMillis = cal.timeInMillis,
                                                                customEndMillis = System.currentTimeMillis()
                                                            )
                                                        } else {
                                                            it.copy(datePreset = preset)
                                                        }
                                                    }
                                                    dateMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Pill 3 — Custom Tags Multi-Select Dropdown
                                val tagsActive = filter.selectedTags.isNotEmpty()
                                val tagsLabel = when (filter.selectedTags.size) {
                                    0 -> "Tags"
                                    1 -> "#${filter.selectedTags.first()}"
                                    else -> "Tags (${filter.selectedTags.size})"
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    CompactFilterDropdownPill(
                                        label = tagsLabel,
                                        highlighted = tagsActive,
                                        leadingIcon = Icons.Default.LocalOffer,
                                        onClick = { tagsMenuExpanded = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { tagsAnchorWidthPx = it.size.width }
                                    )
                                    CompactDropdownMenu(
                                        expanded = tagsMenuExpanded,
                                        onDismissRequest = { tagsMenuExpanded = false },
                                        anchorWidthDp = with(density) { tagsAnchorWidthPx.toDp() }
                                    ) {
                                        CompactDropdownItem(
                                            label = "All Tags",
                                            selected = !tagsActive,
                                            onClick = {
                                                onUpdateFilter { it.copy(selectedTags = emptySet()) }
                                                tagsMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("recap_tag_filter_all")
                                        )
                                        HorizontalDivider(color = colors.border, thickness = 0.6.dp)
                                        if (mergedTagOptions.isEmpty()) {
                                            CompactDropdownItem(
                                                label = "No tags yet",
                                                selected = false,
                                                enabled = false,
                                                onClick = {}
                                            )
                                        } else {
                                            mergedTagOptions.forEachIndexed { idx, tag ->
                                                val isSelected = filter.selectedTags.any { it.equals(tag, ignoreCase = true) }
                                                CompactDropdownItem(
                                                    label = "#$tag",
                                                    selected = isSelected,
                                                    onClick = { toggleTagFilter(tag) },
                                                    modifier = Modifier.testTag("recap_tag_filter_$idx")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Custom Start / End Date Pickers (only visible when Custom preset active)
                            AnimatedVisibility(
                                visible = filter.datePreset == DateRangePreset.CUSTOM,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DateRangeChip(
                                        label = "Start Date",
                                        value = filter.customStartMillis?.let { Formatters.formatShortDate(it) } ?: "Select",
                                        onClick = { showStartDatePicker = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    DateRangeChip(
                                        label = "End Date",
                                        value = filter.customEndMillis?.let { Formatters.formatShortDate(it) } ?: "Select",
                                        onClick = { showEndDatePicker = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "recap_section_content", contentType = "recap_section_content") {
            Crossfade(
                targetState = selectedSectionTab,
                animationSpec = tween(durationMillis = 160),
                label = "recap_section_crossfade"
            ) { tab ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (tab) {
                        0 -> {
                            // OVERVIEW: Hero Bento Summary + 2x2 Bento Tile Grid, Equity Curve (with AI Coach trigger), Statistics
                            RecapSummaryCard(
                                summary = analytics.summary,
                                stats = analytics.statistics,
                                selectedTags = filter.selectedTags
                            )

                            AccountBalanceChartCard(
                                points = analytics.equityCurve,
                                onOpenAiCoach = onOpenAiCoach,
                                isAiLoading = portfolioAiReviewState is AiReviewUiState.Loading
                            )

                            StatisticsTwoColumnCard(stats = analytics.statistics)
                        }

                        1 -> {
                            // ANALYTICS: Monthly Gain vs Loss, Strategy Breakdown, Custom Tag Breakdown, Pair Donut, Session Performance
                            GainLossGroupedBarChartCard(
                                data = analytics.monthlyGainLoss,
                                closedTrades = filteredClosedTrades,
                                mtmUpdatesByTradeId = mtmUpdatesByTradeId
                            )

                            StrategyBreakdownChartCard(strategies = analytics.strategyBreakdown)

                            TagBreakdownChartCard(
                                tags = analytics.tagBreakdown,
                                selectedTags = filter.selectedTags,
                                onToggleTag = ::toggleTagFilter
                            )

                            PairBreakdownDonutChartCard(pairs = analytics.pairBreakdown)

                            SessionPerformanceChartCard(
                                sessions = analytics.sessionPerformanceStats,
                                closedTrades = filteredClosedTrades,
                                sessionTimezone = sessionTimezone
                            )
                        }

                        else -> {
                            // PSYCHOLOGY: Discipline & Psychology Breakdown, Execution Grade vs. PnL, Monthly PnL Calendar Heatmap
                            DisciplinePsychologyChartCard(
                                ruleStats = analytics.ruleDisciplineStats,
                                emotionStats = analytics.emotionBeforeStats
                            )

                            ExecutionGradePnlChartCard(
                                closedTrades = filteredClosedTrades
                            )

                            MonthlyPnlCalendarHeatmapCard(
                                year = calYear,
                                monthZeroBased = calMonth,
                                dayCells = heatmapCells,
                                onPrevMonth = {
                                    if (calMonth == 0) {
                                        calMonth = 11
                                        calYear -= 1
                                    } else {
                                        calMonth -= 1
                                    }
                                },
                                onNextMonth = {
                                    if (calMonth == 11) {
                                        calMonth = 0
                                        calYear += 1
                                    } else {
                                        calMonth += 1
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStartDatePicker) {
        DateOnlyPickerDialog(
            initialMillis = filter.customStartMillis ?: System.currentTimeMillis(),
            onConfirm = { picked -> onUpdateFilter { it.copy(customStartMillis = picked) } },
            onDismiss = { showStartDatePicker = false }
        )
    }

    if (showEndDatePicker) {
        DateOnlyPickerDialog(
            initialMillis = filter.customEndMillis ?: System.currentTimeMillis(),
            onConfirm = { picked ->
                val endOfDay = picked + 86_399_000L
                onUpdateFilter { it.copy(customEndMillis = endOfDay) }
            },
            onDismiss = { showEndDatePicker = false }
        )
    }
}

@Composable
private fun RecapSummaryCard(
    summary: SummaryMetrics,
    stats: DetailedStatistics,
    selectedTags: Set<String> = emptySet()
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val gainColor = if (summary.totalGainLoss >= 0) colors.profit else colors.loss

    val animatedEndingBalance by animateFloatAsState(
        targetValue = summary.endingBalance.toFloat(),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "recap_ending_balance_roll"
    )
    val animatedTotalGainLoss by animateFloatAsState(
        targetValue = summary.totalGainLoss.toFloat(),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "recap_total_gain_loss_roll"
    )
    val displayEndingBalance = if (animatedEndingBalance == summary.endingBalance.toFloat()) {
        summary.endingBalance
    } else {
        animatedEndingBalance.toDouble()
    }
    val displayTotalGainLoss = if (animatedTotalGainLoss == summary.totalGainLoss.toFloat()) {
        summary.totalGainLoss
    } else {
        animatedTotalGainLoss.toDouble()
    }

    val pfText = if (stats.profitFactor.isInfinite()) "∞" else String.format(Locale.US, "%.2f", stats.profitFactor)
    val pfColor = when {
        stats.profitFactor.isInfinite() || stats.profitFactor >= 1.5 -> colors.profit
        stats.profitFactor >= 1.0 -> colors.gold
        stats.profitFactor > 0.0 -> colors.loss
        else -> colors.textSecondary
    }
    val winRateColor = if (stats.winRatePercent >= 50.0) colors.profit else colors.gold

    val gridDividerColor = Color.White.copy(alpha = 0.08f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1A1A20),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top section: Ending Balance + % pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedTags.isNotEmpty()) "TAG-FILTERED BALANCE" else "ENDING BALANCE",
                        style = MonoTypography.Tiny.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = colors.gold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (summary.percentChange >= 0) colors.profitContainer else colors.lossContainer
                    ) {
                        Text(
                            text = Formatters.formatPercent(summary.percentChange, showSign = true),
                            style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                            color = gainColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }

                if (selectedTags.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.goldContainer,
                        border = BorderStroke(0.75.dp, colors.gold.copy(alpha = 0.40f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Filtered: ${selectedTags.joinToString(", ") { "#$it" }}",
                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = Formatters.formatUsd(displayEndingBalance, masked = isPrivacyMode),
                    style = MonoTypography.Large.copy(fontSize = 31.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (summary.totalDeposit > 0.0 || summary.totalWithdrawal > 0.0) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dep ${Formatters.formatCompactUsd(summary.totalDeposit, masked = isPrivacyMode)}",
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Medium),
                            color = colors.profit
                        )
                        Text("·", style = MonoTypography.Tiny, color = colors.textMuted)
                        Text(
                            text = "Wd ${Formatters.formatCompactUsd(summary.totalWithdrawal, masked = isPrivacyMode)}",
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Medium),
                            color = colors.loss
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = gridDividerColor
            )

            // Middle Row: Starting Balance | Total Gain/Loss
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                RecapBentoMetricTile(
                    label = "STARTING BALANCE",
                    value = Formatters.formatUsd(summary.startingBalance, masked = isPrivacyMode),
                    valueColor = colors.textPrimary,
                    subtitle = "${stats.totalTrades} total trades",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    thickness = 1.dp,
                    color = gridDividerColor
                )
                RecapBentoMetricTile(
                    label = "TOTAL GAIN / LOSS",
                    value = Formatters.formatUsd(displayTotalGainLoss, showSign = true, masked = isPrivacyMode),
                    valueColor = gainColor,
                    subtitle = Formatters.formatPercent(summary.percentChange, showSign = true),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = gridDividerColor
            )

            // Bottom Row: Win Rate | Profit Factor
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                RecapBentoMetricTile(
                    label = "WIN RATE",
                    value = String.format(Locale.US, "%.1f%%", stats.winRatePercent),
                    valueColor = winRateColor,
                    subtitle = "${stats.wins}W · ${stats.losses}L · ${stats.breakevens}BE",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    thickness = 1.dp,
                    color = gridDividerColor
                )
                RecapBentoMetricTile(
                    label = "PROFIT FACTOR",
                    value = pfText,
                    valueColor = pfColor,
                    subtitle = "Exp ${Formatters.formatR(stats.expectancyR)}",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun RecapBentoMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 104.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MonoTypography.Tiny.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            ),
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MonoTypography.Large.copy(
                fontSize = 21.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactFilterDropdownPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val colors = LocalTradingColors.current
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) colors.goldContainer else colors.surfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) colors.gold.copy(alpha = 0.65f) else colors.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (highlighted) colors.gold else colors.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (highlighted) colors.gold else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (highlighted) colors.gold else colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DateRangeChip(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 52.dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 2)
                Text(value, style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary, maxLines = 2)
            }
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = colors.gold, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun StatisticsTwoColumnCard(stats: DetailedStatistics) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current

    val animProgress = remember(stats) { Animatable(0f) }
    LaunchedEffect(stats) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        )
    }

    val rrBadgeText = when {
        stats.avgRiskRewardRealized.isInfinite() -> "R:R 1:∞"
        else -> "R:R 1:${String.format(Locale.US, "%.2f", stats.avgRiskRewardRealized)}"
    }
    val expColor = when {
        stats.expectancyDollar > 0.0 -> colors.profit
        stats.expectancyDollar < 0.0 -> colors.loss
        else -> colors.textSecondary
    }
    val ddColor = if (stats.maxDrawdownDollar > 0.0 || stats.maxDrawdownPercent > 0.0) {
        colors.loss
    } else {
        colors.textSecondary
    }
    val ddDollarSigned = if (stats.maxDrawdownDollar > 0.0) -abs(stats.maxDrawdownDollar) else 0.0

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(0.8.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("statistics_bento_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECTION A — Trade Outcome Ratio Bar
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STATISTICS",
                        style = MonoTypography.Small.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = colors.gold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(0.8.dp, colors.border.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${stats.totalTrades} Trades · ${stats.openTrades} Open",
                            style = MonoTypography.Tiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // 8.dp rounded segmented horizontal outcome bar with 2.dp gaps
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = colors.surfaceElevated,
                        size = size,
                        cornerRadius = corner
                    )

                    val segments = buildList {
                        if (stats.wins > 0) add(stats.wins to colors.profit)
                        if (stats.breakevens > 0) add(stats.breakevens to colors.textMuted)
                        if (stats.losses > 0) add(stats.losses to colors.loss)
                    }
                    val totalClosed = stats.wins + stats.breakevens + stats.losses
                    if (totalClosed > 0 && segments.isNotEmpty()) {
                        val gapPx = 2.dp.toPx()
                        val totalGap = gapPx * (segments.size - 1)
                        val usableWidth = (size.width - totalGap).coerceAtLeast(0f)
                        val progress = animProgress.value
                        var cursorX = 0f
                        segments.forEach { (count, segColor) ->
                            val targetW = usableWidth * (count.toFloat() / totalClosed.toFloat())
                            val animatedW = (targetW * progress).coerceAtLeast(0f)
                            if (animatedW > 0f) {
                                drawRoundRect(
                                    color = segColor,
                                    topLeft = Offset(cursorX, 0f),
                                    size = Size(animatedW, size.height),
                                    cornerRadius = corner
                                )
                            }
                            cursorX += animatedW + gapPx
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutcomeInlineCounter(
                        dotColor = colors.profit,
                        text = "${stats.wins} Wins",
                        textColor = colors.profit
                    )
                    OutcomeInlineCounter(
                        dotColor = colors.textMuted,
                        text = "${stats.breakevens} BEP",
                        textColor = colors.textSecondary
                    )
                    OutcomeInlineCounter(
                        dotColor = colors.loss,
                        text = "${stats.losses} Losses",
                        textColor = colors.loss
                    )
                }
            }

            // SECTION B — Win vs. Loss Magnitude (Visual Comparison)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1) Avg Win vs. Avg Loss
                    MagnitudeComparisonRow(
                        leftLabel = "Avg Win",
                        leftValue = Formatters.formatUsd(stats.avgWin, showSign = true, masked = isPrivacyMode),
                        rightLabel = "Avg Loss",
                        rightValue = Formatters.formatUsd(stats.avgLoss, masked = isPrivacyMode),
                        centerBadge = rrBadgeText,
                        winMagnitude = abs(stats.avgWin),
                        lossMagnitude = abs(stats.avgLoss),
                        progressProvider = { animProgress.value }
                    )

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = colors.border.copy(alpha = 0.55f)
                    )

                    // 2) Best vs. Worst Trade
                    MagnitudeComparisonRow(
                        leftLabel = "Largest Win",
                        leftValue = Formatters.formatUsd(stats.largestWin, showSign = true, masked = isPrivacyMode),
                        rightLabel = "Largest Loss",
                        rightValue = Formatters.formatUsd(stats.largestLoss, masked = isPrivacyMode),
                        centerBadge = null,
                        winMagnitude = abs(stats.largestWin),
                        lossMagnitude = abs(stats.largestLoss),
                        progressProvider = { animProgress.value }
                    )
                }
            }

            // SECTION C — Long vs. Short Split (2 Equal Mini-Tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DirectionSplitTile(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "LONG",
                    tradeCount = stats.longTrades,
                    winRatePercent = stats.longWinRatePercent,
                    accentColor = colors.profit,
                    progressProvider = { animProgress.value },
                    modifier = Modifier.weight(1f)
                )
                DirectionSplitTile(
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    label = "SHORT",
                    tradeCount = stats.shortTrades,
                    winRatePercent = stats.shortWinRatePercent,
                    accentColor = colors.loss,
                    progressProvider = { animProgress.value },
                    modifier = Modifier.weight(1f)
                )
            }

            // SECTION D — Key Highlights Grid (3 rows x 2 compact mini-tiles)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Row 1: Expectancy | Max Drawdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightMiniTile(
                        label = "Expectancy",
                        value = "${Formatters.formatUsd(stats.expectancyDollar, showSign = true, masked = isPrivacyMode)} · ${Formatters.formatR(stats.expectancyR)}",
                        valueColor = expColor,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightMiniTile(
                        label = "Max Drawdown",
                        value = "${String.format(Locale.US, "%.1f%%", stats.maxDrawdownPercent)} · ${Formatters.formatCompactUsd(ddDollarSigned, masked = isPrivacyMode)}",
                        valueColor = ddColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: Best / Worst Streak | Avg. Hold Time
                val streakAnnotated = remember(stats.longestWinStreak, stats.longestLoseStreak, colors.profit, colors.loss, colors.textMuted) {
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.profit, fontWeight = FontWeight.Bold)) {
                            append("${stats.longestWinStreak}W")
                        }
                        withStyle(SpanStyle(color = colors.textMuted, fontWeight = FontWeight.Medium)) {
                            append(" / ")
                        }
                        withStyle(SpanStyle(color = colors.loss, fontWeight = FontWeight.Bold)) {
                            append("${stats.longestLoseStreak}L")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightAnnotatedMiniTile(
                        label = "Best / Worst Streak",
                        value = streakAnnotated,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightMiniTile(
                        label = "Avg. Hold Time",
                        value = stats.avgTimeInTradesFormatted,
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: Top Strategy | Top Pair
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightMiniTile(
                        label = "Top Strategy",
                        value = stats.mostUsedStrategy,
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightMiniTile(
                        label = "Top Pair",
                        value = stats.mostUsedPair,
                        valueColor = colors.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun OutcomeInlineCounter(
    dotColor: Color,
    text: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MonoTypography.Tiny.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MagnitudeComparisonRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
    centerBadge: String?,
    winMagnitude: Double,
    lossMagnitude: Double,
    progressProvider: () -> Float
) {
    val colors = LocalTradingColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = leftValue,
                    style = MonoTypography.Small.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.profit,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (centerBadge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surface,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = centerBadge,
                        style = MonoTypography.Tiny.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = rightValue,
                    style = MonoTypography.Small.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.loss,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Thin dual-color proportional split bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp))
        ) {
            val corner = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = colors.surface,
                size = size,
                cornerRadius = corner
            )
            val total = winMagnitude + lossMagnitude
            if (total > 0.0) {
                val progress = progressProvider()
                val gapPx = if (winMagnitude > 0.0 && lossMagnitude > 0.0) 2.dp.toPx() else 0f
                val usableW = (size.width - gapPx).coerceAtLeast(0f)
                val winW = (usableW * (winMagnitude / total).toFloat() * progress).coerceAtLeast(0f)
                val lossW = (usableW * (lossMagnitude / total).toFloat() * progress).coerceAtLeast(0f)

                if (winW > 0f) {
                    drawRoundRect(
                        color = colors.profit,
                        topLeft = Offset(0f, 0f),
                        size = Size(winW, size.height),
                        cornerRadius = corner
                    )
                }
                if (lossW > 0f) {
                    drawRoundRect(
                        color = colors.loss,
                        topLeft = Offset(size.width - lossW, 0f),
                        size = Size(lossW, size.height),
                        cornerRadius = corner
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectionSplitTile(
    icon: ImageVector,
    label: String,
    tradeCount: Int,
    winRatePercent: Double,
    accentColor: Color,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = label,
                        style = MonoTypography.Tiny.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor,
                        maxLines = 1
                    )
                }
                Text(
                    text = "$tradeCount trades",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            Text(
                text = "${String.format(Locale.US, "%.1f%%", winRatePercent)} WR",
                style = MonoTypography.Small.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary,
                maxLines = 1
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            ) {
                val corner = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = colors.surface,
                    size = size,
                    cornerRadius = corner
                )
                val fraction = (winRatePercent / 100.0).toFloat().coerceIn(0f, 1f) * progressProvider()
                val barW = size.width * fraction
                if (barW > 0f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(0f, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = corner
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightMiniTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MonoTypography.Tiny.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HighlightAnnotatedMiniTile(
    label: String,
    value: AnnotatedString,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MonoTypography.Tiny.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
