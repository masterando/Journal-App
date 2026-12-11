package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.Role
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
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.RecapFilterState
import com.example.ui.datePresetLabel
import com.example.ui.formatAccountDisplayName
import com.example.ui.marketFilterLabel
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.tr
import com.example.ui.trFmt
import com.example.ui.components.AccountBalanceChartCard
import com.example.ui.components.CompactDropdownItem
import com.example.ui.components.CompactDropdownMenu
import com.example.ui.components.DateOnlyPickerDialog
import com.example.ui.components.DisciplinePsychologyChartCard
import com.example.ui.components.ExecutionGradePnlChartCard
import com.example.ui.components.GainLossGroupedBarChartCard
import com.example.ui.components.MonthlyPnlCalendarHeatmapCard
import com.example.ui.components.PairBreakdownDonutChartCard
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
    val lang = LocalAppLanguage.current
    val memoizedAnalytics = remember(analytics) { analytics }
    val memoizedTrades = remember(allTrades) { allTrades }
    val memoizedAccounts = remember(accounts) { accounts }
    val memoizedMtmByTradeId = remember(mtmUpdatesByTradeId) { mtmUpdatesByTradeId }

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

    val heatmapCells = remember(
        memoizedTrades,
        filter.accountId,
        filter.marketFilter,
        filter.selectedTags,
        calYear,
        calMonth
    ) {
        AnalyticsEngine.computeCalendarHeatmap(
            trades = memoizedTrades,
            selectedAccountId = filter.accountId,
            marketFilter = filter.marketFilter,
            year = calYear,
            monthZeroBased = calMonth,
            selectedTags = filter.selectedTags
        )
    }

    val filteredClosedTrades = remember(memoizedTrades, memoizedAccounts, filter) {
        val scopedAccountIds = if (filter.accountId == null) {
            memoizedAccounts.map { it.id }.toSet()
        } else {
            setOf(filter.accountId)
        }
        val (startMs, endMs) = JournalViewModel.resolveDateBounds(
            filter.datePreset,
            filter.customStartMillis,
            filter.customEndMillis
        )
        memoizedTrades.filter { t ->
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

    val toggleTagFilter = remember(onUpdateFilter) {
        { tag: String ->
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
    }

    val sectionTabs = remember(lang) {
        listOf(
            tr(lang, "recap_overview"),
            tr(lang, "recap_analytics"),
            tr(lang, "recap_psychology")
        )
    }
    val accountDisplayNamesById = remember(memoizedAccounts, lang) {
        memoizedAccounts.associate { it.id to formatAccountDisplayName(lang, it.name) }
    }
    val selectedAccountName = remember(filter.accountId, accountDisplayNamesById, lang) {
        filter.accountId?.let { id -> accountDisplayNamesById[id] } ?: tr(lang, "all_accounts")
    }

    val activeFilterCount = remember(filter) {
        (if (filter.accountId != null) 1 else 0) +
            (if (filter.marketFilter != MarketFilter.ALL) 1 else 0) +
            (if (filter.datePreset != DateRangePreset.ALL_TIME) 1 else 0) +
            (if (filter.selectedTags.isNotEmpty()) 1 else 0)
    }
    val hasActiveFilters = activeFilterCount > 0

    val activeFilterSummary = remember(filter, selectedAccountName, lang) {
        buildList {
            if (filter.accountId != null) add(selectedAccountName)
            if (filter.marketFilter != MarketFilter.ALL) add(marketFilterLabel(lang, filter.marketFilter))
            if (filter.datePreset != DateRangePreset.ALL_TIME) add(datePresetLabel(lang, filter.datePreset))
            if (filter.selectedTags.isNotEmpty()) {
                val tagText = if (filter.selectedTags.size == 1) {
                    "#${filter.selectedTags.first()}"
                } else {
                    "${filter.selectedTags.size} ${tr(lang, "tags").lowercase(Locale.US)}"
                }
                add(tagText)
            }
        }.joinToString(" · ")
    }

    val resetAllFilters = remember(onUpdateFilter) {
        {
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
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. SLIM COMPACT SUB-TAB BAR + FILTER ICON + SINGLE-ROW EXPANDABLE FILTER PILLS
        item(key = "recap_filters", contentType = "recap_filters") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactRecapTabBar(
                        options = sectionTabs,
                        selectedIndex = selectedSectionTab,
                        onSelect = { selectedSectionTab = it },
                        tagPrefix = "recap_tab",
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .wrapContentWidth()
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
                                .size(36.dp)
                                .testTag("recap_toggle_filters_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Toggle filters",
                                    tint = if (filterHighlighted) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.size(17.dp)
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
                            text = str("reset"),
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

                // Single-Row Slim Filters directly below the tab bar (no outer card or header)
                AnimatedVisibility(
                    visible = showFiltersExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val density = LocalDensity.current
                        var accountAnchorWidthPx by remember { mutableIntStateOf(0) }
                        var marketAnchorWidthPx by remember { mutableIntStateOf(0) }
                        var dateAnchorWidthPx by remember { mutableIntStateOf(0) }
                        var tagsAnchorWidthPx by remember { mutableIntStateOf(0) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Pill 1 — Account Dropdown
                            val accountFiltered = filter.accountId != null
                            Box {
                                CompactFilterDropdownPill(
                                    label = selectedAccountName,
                                    highlighted = accountFiltered,
                                    onClick = { accountMenuExpanded = true },
                                    modifier = Modifier.onGloballyPositioned { accountAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = accountMenuExpanded,
                                    onDismissRequest = { accountMenuExpanded = false },
                                    anchorWidthDp = with(density) { accountAnchorWidthPx.toDp() }
                                ) {
                                    CompactDropdownItem(
                                        label = str("all_accounts"),
                                        selected = filter.accountId == null,
                                        onClick = {
                                            onUpdateFilter { it.copy(accountId = null) }
                                            accountMenuExpanded = false
                                        }
                                    )
                                    memoizedAccounts.forEach { acc ->
                                        CompactDropdownItem(
                                            label = accountDisplayNamesById[acc.id] ?: acc.name,
                                            selected = filter.accountId == acc.id,
                                            onClick = {
                                                onUpdateFilter { it.copy(accountId = acc.id) }
                                                accountMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Pill 2 — Market Dropdown
                            val marketActive = filter.marketFilter != MarketFilter.ALL
                            Box {
                                CompactFilterDropdownPill(
                                    label = marketFilterLabel(lang, filter.marketFilter),
                                    highlighted = marketActive,
                                    onClick = { marketMenuExpanded = true },
                                    modifier = Modifier.onGloballyPositioned { marketAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = marketMenuExpanded,
                                    onDismissRequest = { marketMenuExpanded = false },
                                    anchorWidthDp = with(density) { marketAnchorWidthPx.toDp() }
                                ) {
                                    MarketFilter.entries.forEach { mf ->
                                        CompactDropdownItem(
                                            label = marketFilterLabel(lang, mf),
                                            selected = filter.marketFilter == mf,
                                            onClick = {
                                                onUpdateFilter { it.copy(marketFilter = mf) }
                                                marketMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Pill 3 — Time (Date Range) Dropdown
                            val dateActive = filter.datePreset != DateRangePreset.ALL_TIME
                            Box {
                                CompactFilterDropdownPill(
                                    label = datePresetLabel(lang, filter.datePreset),
                                    highlighted = dateActive,
                                    onClick = { dateMenuExpanded = true },
                                    modifier = Modifier.onGloballyPositioned { dateAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = dateMenuExpanded,
                                    onDismissRequest = { dateMenuExpanded = false },
                                    anchorWidthDp = with(density) { dateAnchorWidthPx.toDp() }
                                ) {
                                    DateRangePreset.entries.forEach { preset ->
                                        CompactDropdownItem(
                                            label = datePresetLabel(lang, preset),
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

                            // Pill 4 — Custom Tags Multi-Select Dropdown
                            val tagsActive = filter.selectedTags.isNotEmpty()
                            val tagsLabel = when (filter.selectedTags.size) {
                                0 -> str("tags")
                                1 -> "#${filter.selectedTags.first()}"
                                else -> "${str("tags")} (${filter.selectedTags.size})"
                            }
                            Box {
                                CompactFilterDropdownPill(
                                    label = tagsLabel,
                                    highlighted = tagsActive,
                                    leadingIcon = Icons.Default.LocalOffer,
                                    onClick = { tagsMenuExpanded = true },
                                    modifier = Modifier.onGloballyPositioned { tagsAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = tagsMenuExpanded,
                                    onDismissRequest = { tagsMenuExpanded = false },
                                    anchorWidthDp = with(density) { tagsAnchorWidthPx.toDp() }
                                ) {
                                    CompactDropdownItem(
                                        label = str("all_tags"),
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
                                            label = str("no_tags_yet"),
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

                            if (hasActiveFilters) {
                                Surface(
                                    onClick = { resetAllFilters() },
                                    modifier = Modifier
                                        .height(33.dp)
                                        .testTag("recap_reset_all_filters_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surface,
                                    border = BorderStroke(0.8.dp, colors.border)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = str("reset"),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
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
                                    label = str("start_date"),
                                    value = filter.customStartMillis?.let { Formatters.formatShortDate(it) } ?: str("select"),
                                    onClick = { showStartDatePicker = true },
                                    modifier = Modifier.weight(1f)
                                )
                                DateRangeChip(
                                    label = str("end_date"),
                                    value = filter.customEndMillis?.let { Formatters.formatShortDate(it) } ?: str("select"),
                                    onClick = { showEndDatePicker = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "recap_section_content", contentType = "recap_section_content") {
            Crossfade(
                targetState = selectedSectionTab,
                animationSpec = tween(durationMillis = 140),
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
                                summary = memoizedAnalytics.summary,
                                stats = memoizedAnalytics.statistics,
                                selectedTags = filter.selectedTags
                            )

                            AccountBalanceChartCard(
                                points = memoizedAnalytics.equityCurve,
                                onOpenAiCoach = onOpenAiCoach,
                                isAiLoading = portfolioAiReviewState is AiReviewUiState.Loading
                            )

                            StatisticsTwoColumnCard(stats = memoizedAnalytics.statistics)
                        }

                        1 -> {
                            // ANALYTICS: Monthly Gain vs Loss, Strategy Breakdown, Custom Tag Breakdown, Pair Donut, Session Performance
                            GainLossGroupedBarChartCard(
                                data = memoizedAnalytics.monthlyGainLoss,
                                closedTrades = filteredClosedTrades,
                                mtmUpdatesByTradeId = memoizedMtmByTradeId
                            )

                            StrategyBreakdownChartCard(strategies = memoizedAnalytics.strategyBreakdown)

                            TagBreakdownChartCard(
                                tags = memoizedAnalytics.tagBreakdown,
                                selectedTags = filter.selectedTags,
                                onToggleTag = toggleTagFilter
                            )

                            PairBreakdownDonutChartCard(pairs = memoizedAnalytics.pairBreakdown)

                            SessionPerformanceChartCard(
                                sessions = memoizedAnalytics.sessionPerformanceStats,
                                closedTrades = filteredClosedTrades,
                                sessionTimezone = sessionTimezone
                            )
                        }

                        else -> {
                            // PSYCHOLOGY: Discipline & Psychology Breakdown, Execution Grade vs. PnL, Monthly PnL Calendar Heatmap
                            DisciplinePsychologyChartCard(
                                ruleStats = memoizedAnalytics.ruleDisciplineStats,
                                emotionStats = memoizedAnalytics.emotionBeforeStats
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
    val displayCurrency = Formatters.displayCurrency
    val idrRate = Formatters.idrRate
    val lang = LocalAppLanguage.current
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
    val isEndingSettled = animatedEndingBalance == summary.endingBalance.toFloat()
    val isGainLossSettled = animatedTotalGainLoss == summary.totalGainLoss.toFloat()

    val settledEndingBalanceText = remember(summary.endingBalance, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatUsd(summary.endingBalance, masked = isPrivacyMode)
    }
    val settledGainLossText = remember(summary.totalGainLoss, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatCompactKpiMoney(
            usdAmount = summary.totalGainLoss,
            displayCurrency = displayCurrency,
            signed = true,
            masked = isPrivacyMode
        )
    }
    val endingBalanceText = if (isEndingSettled) {
        settledEndingBalanceText
    } else {
        Formatters.formatUsd(animatedEndingBalance.toDouble(), masked = isPrivacyMode)
    }
    val gainLossText = if (isGainLossSettled) {
        settledGainLossText
    } else {
        Formatters.formatCompactKpiMoney(
            usdAmount = animatedTotalGainLoss.toDouble(),
            displayCurrency = displayCurrency,
            signed = true,
            masked = isPrivacyMode
        )
    }

    val percentChangeText = remember(summary.percentChange) {
        Formatters.formatPercent(summary.percentChange, showSign = true)
    }
    val filteredTagsText = remember(selectedTags, lang) {
        if (selectedTags.isNotEmpty()) {
            trFmt(lang, "filtered_fmt", selectedTags.joinToString(", ") { "#$it" })
        } else {
            ""
        }
    }
    val depositText = remember(summary.totalDeposit, displayCurrency, idrRate, isPrivacyMode, lang) {
        "${tr(lang, "dep")} ${Formatters.formatCompactUsd(summary.totalDeposit, masked = isPrivacyMode)}"
    }
    val withdrawalText = remember(summary.totalWithdrawal, displayCurrency, idrRate, isPrivacyMode, lang) {
        "${tr(lang, "wd")} ${Formatters.formatCompactUsd(summary.totalWithdrawal, masked = isPrivacyMode)}"
    }
    val startingBalanceText = remember(summary.startingBalance, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatCompactKpiMoney(
            usdAmount = summary.startingBalance,
            displayCurrency = displayCurrency,
            signed = false,
            masked = isPrivacyMode
        )
    }
    val totalTradesSubtitle = remember(stats.totalTrades, lang) {
        trFmt(lang, "total_trades_fmt", stats.totalTrades)
    }
    val winRateText = remember(stats.winRatePercent) {
        String.format(Locale.US, "%.1f%%", stats.winRatePercent)
    }
    val winLossSubtitle = remember(stats.wins, stats.losses, stats.breakevens, lang) {
        val winCode = tr(lang, "win_short")
        val lossCode = tr(lang, "loss_short")
        "${stats.wins}$winCode · ${stats.losses}$lossCode · ${stats.breakevens}BE"
    }
    val pfText = remember(stats.profitFactor) {
        if (stats.profitFactor.isInfinite()) "∞" else String.format(Locale.US, "%.2f", stats.profitFactor)
    }
    val expectancySubText = remember(stats.expectancyR) {
        "Exp ${Formatters.formatR(stats.expectancyR)}"
    }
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
                        text = if (selectedTags.isNotEmpty()) str("tag_filtered_balance") else str("ending_balance"),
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
                            text = percentChangeText,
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
                                text = filteredTagsText,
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
                    text = endingBalanceText,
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
                            text = depositText,
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Medium),
                            color = colors.profit
                        )
                        Text("·", style = MonoTypography.Tiny, color = colors.textMuted)
                        Text(
                            text = withdrawalText,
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
                    label = str("starting_balance"),
                    value = startingBalanceText,
                    valueColor = colors.textPrimary,
                    subtitle = totalTradesSubtitle,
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
                    label = str("total_gain_loss"),
                    value = gainLossText,
                    valueColor = gainColor,
                    subtitle = percentChangeText,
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
                    label = str("win_rate"),
                    value = winRateText,
                    valueColor = winRateColor,
                    subtitle = winLossSubtitle,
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
                    label = str("profit_factor"),
                    value = pfText,
                    valueColor = pfColor,
                    subtitle = expectancySubText,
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
private fun CompactRecapTabBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(50),
        color = colors.surfaceElevated,
        border = BorderStroke(0.8.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.gold else Color.Transparent,
                    animationSpec = tween(durationMillis = 140),
                    label = "recap_compact_tab_bg_$index"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                    animationSpec = tween(durationMillis = 140),
                    label = "recap_compact_tab_fg_$index"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(bgColor)
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = 12.dp)
                        .testTag("${tagPrefix}_$index")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false
                    )
                }
            }
        }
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
        modifier = modifier.height(33.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) colors.goldContainer else colors.surfaceElevated,
        border = BorderStroke(
            width = 0.9.dp,
            color = if (highlighted) colors.gold.copy(alpha = 0.65f) else colors.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 10.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (highlighted) colors.gold else colors.textMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (highlighted) colors.gold else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (highlighted) colors.gold else colors.textSecondary,
                modifier = Modifier.size(16.dp)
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
    val displayCurrency = Formatters.displayCurrency
    val idrRate = Formatters.idrRate
    val lang = LocalAppLanguage.current

    val animProgress = remember(stats) { Animatable(0f) }
    LaunchedEffect(stats) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        )
    }

    val rrBadgeText = remember(stats.avgRiskRewardRealized) {
        when {
            stats.avgRiskRewardRealized.isInfinite() -> "R:R 1:∞"
            else -> "R:R 1:${String.format(Locale.US, "%.2f", stats.avgRiskRewardRealized)}"
        }
    }
    val outcomeSegments = remember(stats.wins, stats.breakevens, stats.losses, colors.profit, colors.textMuted, colors.loss) {
        buildList {
            if (stats.wins > 0) add(stats.wins to colors.profit)
            if (stats.breakevens > 0) add(stats.breakevens to colors.textMuted)
            if (stats.losses > 0) add(stats.losses to colors.loss)
        }
    }
    val totalClosedOutcomes = remember(stats.wins, stats.breakevens, stats.losses) {
        stats.wins + stats.breakevens + stats.losses
    }
    val winsCounterText = remember(stats.wins, lang) { "${stats.wins} ${tr(lang, "wins")}" }
    val bepCounterText = remember(stats.breakevens, lang) { "${stats.breakevens} ${tr(lang, "bep_label")}" }
    val lossesCounterText = remember(stats.losses, lang) { "${stats.losses} ${tr(lang, "losses")}" }

    val avgWinText = remember(stats.avgWin, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatUsd(stats.avgWin, showSign = true, masked = isPrivacyMode)
    }
    val avgLossText = remember(stats.avgLoss, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatUsd(stats.avgLoss, masked = isPrivacyMode)
    }
    val largestWinText = remember(stats.largestWin, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatUsd(stats.largestWin, showSign = true, masked = isPrivacyMode)
    }
    val largestLossText = remember(stats.largestLoss, displayCurrency, idrRate, isPrivacyMode) {
        Formatters.formatUsd(stats.largestLoss, masked = isPrivacyMode)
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
    val expectancyValueText = remember(stats.expectancyDollar, stats.expectancyR, displayCurrency, idrRate, isPrivacyMode) {
        "${Formatters.formatUsd(stats.expectancyDollar, showSign = true, masked = isPrivacyMode)} · ${Formatters.formatR(stats.expectancyR)}"
    }
    val maxDrawdownValueText = remember(stats.maxDrawdownDollar, stats.maxDrawdownPercent, displayCurrency, idrRate, isPrivacyMode) {
        val ddDollarSigned = if (stats.maxDrawdownDollar > 0.0) -abs(stats.maxDrawdownDollar) else 0.0
        "${String.format(Locale.US, "%.1f%%", stats.maxDrawdownPercent)} · ${Formatters.formatCompactUsd(ddDollarSigned, masked = isPrivacyMode)}"
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val gridHairline = Color.White.copy(alpha = 0.07f)

            // Header — STATISTICS only (no top-right trades/open pill)
            Text(
                text = str("statistics"),
                style = MonoTypography.Small.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = colors.gold
            )

            // UPPER UNIFIED CONTAINER — Outcome Ratio | Avg Win/R:R/Avg Loss | Largest Win/Loss
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF18181E),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1) Outcome Ratio bar + Wins / BEP / Losses
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 8.dp rounded segmented horizontal outcome bar with 2.dp gaps
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        ) {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = colors.surface,
                                size = size,
                                cornerRadius = corner
                            )

                            if (totalClosedOutcomes > 0 && outcomeSegments.isNotEmpty()) {
                                val gapPx = 2.dp.toPx()
                                val totalGap = gapPx * (outcomeSegments.size - 1)
                                val usableWidth = (size.width - totalGap).coerceAtLeast(0f)
                                val progress = animProgress.value
                                var cursorX = 0f
                                outcomeSegments.forEach { (count, segColor) ->
                                    val targetW = usableWidth * (count.toFloat() / totalClosedOutcomes.toFloat())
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
                                text = winsCounterText,
                                textColor = colors.profit
                            )
                            OutcomeInlineCounter(
                                dotColor = colors.textMuted,
                                text = bepCounterText,
                                textColor = colors.textSecondary
                            )
                            OutcomeInlineCounter(
                                dotColor = colors.loss,
                                text = lossesCounterText,
                                textColor = colors.loss
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(gridHairline)
                    )

                    // 2) Avg Win vs. Avg Loss (with R:R badge)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        MagnitudeComparisonRow(
                            leftLabel = str("avg_win"),
                            leftValue = avgWinText,
                            rightLabel = str("avg_loss"),
                            rightValue = avgLossText,
                            centerBadge = rrBadgeText,
                            winMagnitude = abs(stats.avgWin),
                            lossMagnitude = abs(stats.avgLoss),
                            progressProvider = { animProgress.value }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(gridHairline)
                    )

                    // 3) Largest Win vs. Largest Loss
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        MagnitudeComparisonRow(
                            leftLabel = str("largest_win"),
                            leftValue = largestWinText,
                            rightLabel = str("largest_loss"),
                            rightValue = largestLossText,
                            centerBadge = null,
                            winMagnitude = abs(stats.largestWin),
                            lossMagnitude = abs(stats.largestLoss),
                            progressProvider = { animProgress.value }
                        )
                    }
                }
            }

            // SECTION C + D — Unified 4x2 Statistics Grid Container
            val winShort = str("win_short")
            val lossShort = str("loss_short")
            val streakAnnotated = remember(stats.longestWinStreak, stats.longestLoseStreak, colors.profit, colors.loss, colors.textMuted, winShort, lossShort) {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.profit, fontWeight = FontWeight.Bold)) {
                        append("${stats.longestWinStreak}$winShort")
                    }
                    withStyle(SpanStyle(color = colors.textMuted, fontWeight = FontWeight.Medium)) {
                        append(" / ")
                    }
                    withStyle(SpanStyle(color = colors.loss, fontWeight = FontWeight.Bold)) {
                        append("${stats.longestLoseStreak}$lossShort")
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF18181E),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: LONG | SHORT
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        DirectionSplitCell(
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            label = "LONG",
                            tradeCount = stats.longTrades,
                            winRatePercent = stats.longWinRatePercent,
                            accentColor = colors.profit,
                            progressProvider = { animProgress.value },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(gridHairline)
                        )
                        DirectionSplitCell(
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            label = "SHORT",
                            tradeCount = stats.shortTrades,
                            winRatePercent = stats.shortWinRatePercent,
                            accentColor = colors.loss,
                            progressProvider = { animProgress.value },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(gridHairline)
                    )

                    // Row 2: Expectancy | Max Drawdown
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        HighlightMiniCell(
                            label = str("expectancy"),
                            value = expectancyValueText,
                            valueColor = expColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(gridHairline)
                        )
                        HighlightMiniCell(
                            label = str("max_drawdown"),
                            value = maxDrawdownValueText,
                            valueColor = ddColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(gridHairline)
                    )

                    // Row 3: Best / Worst Streak | Avg. Hold Time
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        HighlightAnnotatedMiniCell(
                            label = str("best_worst_streak"),
                            value = streakAnnotated,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(gridHairline)
                        )
                        HighlightMiniCell(
                            label = str("avg_hold_time"),
                            value = stats.avgTimeInTradesFormatted,
                            valueColor = colors.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(gridHairline)
                    )

                    // Row 4: Top Strategy | Top Pair
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        HighlightMiniCell(
                            label = str("top_strategy"),
                            value = stats.mostUsedStrategy,
                            valueColor = colors.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(gridHairline)
                        )
                        HighlightMiniCell(
                            label = str("top_pair"),
                            value = stats.mostUsedPair,
                            valueColor = colors.gold,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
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
    val totalMagnitude = remember(winMagnitude, lossMagnitude) { winMagnitude + lossMagnitude }
    val hasBothSides = remember(winMagnitude, lossMagnitude) { winMagnitude > 0.0 && lossMagnitude > 0.0 }
    val winFraction = remember(winMagnitude, totalMagnitude) {
        if (totalMagnitude > 0.0) (winMagnitude / totalMagnitude).toFloat() else 0f
    }
    val lossFraction = remember(lossMagnitude, totalMagnitude) {
        if (totalMagnitude > 0.0) (lossMagnitude / totalMagnitude).toFloat() else 0f
    }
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
            if (totalMagnitude > 0.0) {
                val progress = progressProvider()
                val gapPx = if (hasBothSides) 2.dp.toPx() else 0f
                val usableW = (size.width - gapPx).coerceAtLeast(0f)
                val winW = (usableW * winFraction * progress).coerceAtLeast(0f)
                val lossW = (usableW * lossFraction * progress).coerceAtLeast(0f)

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
private fun DirectionSplitCell(
    icon: ImageVector,
    label: String,
    tradeCount: Int,
    winRatePercent: Double,
    accentColor: Color,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val tradeCountText = remember(tradeCount, lang) { "$tradeCount ${tr(lang, "trade_plural")}" }
    val winRateText = remember(winRatePercent) { "${String.format(Locale.US, "%.1f%%", winRatePercent)} WR" }
    val baseWinRateFraction = remember(winRatePercent) { (winRatePercent / 100.0).toFloat().coerceIn(0f, 1f) }
    Column(
        modifier = modifier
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
                text = tradeCountText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        Text(
            text = winRateText,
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
            val barW = size.width * (baseWinRateFraction * progressProvider())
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

@Composable
private fun HighlightMiniCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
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

@Composable
private fun HighlightAnnotatedMiniCell(
    label: String,
    value: AnnotatedString,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
