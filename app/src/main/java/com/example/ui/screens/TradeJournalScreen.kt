package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccountEntity
import com.example.data.DateRangePreset
import com.example.data.MarketType
import com.example.data.MtmUpdateEntity
import com.example.data.PartialExitEntity
import com.example.data.StrategyEntity
import com.example.data.TradeEntity
import com.example.data.TradeStatus
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.TradeFilterState
import com.example.ui.datePresetLabel
import com.example.ui.formatAccountDisplayName
import com.example.ui.marketTypeLabel
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.tradeStatusLabel
import com.example.ui.components.CompactDropdownItem
import com.example.ui.components.CompactDropdownMenu
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpandableTradeCard
import com.example.ui.components.FilterPill
import com.example.ui.components.ManualMtmDialog
import com.example.ui.components.clearFocusOnTapOutside
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography

@Composable
fun TradeJournalScreen(
    marketType: MarketType,
    trades: List<TradeEntity>,
    allTrades: List<TradeEntity> = trades,
    mtmUpdatesByTradeId: Map<Long, List<MtmUpdateEntity>>,
    partialExitsByTradeId: Map<Long, List<PartialExitEntity>> = emptyMap(),
    accounts: List<AccountEntity>,
    strategies: List<StrategyEntity>,
    availableTags: List<String> = emptyList(),
    filter: TradeFilterState,
    onUpdateFilter: ((TradeFilterState) -> TradeFilterState) -> Unit,
    onAddTrade: () -> Unit,
    onEditTrade: (TradeEntity) -> Unit,
    onDeleteTrade: (TradeEntity) -> Unit,
    onMoveSlToBep: (TradeEntity) -> Unit,
    onQuickCloseTrade: (TradeEntity) -> Unit,
    onLogMtm: (TradeEntity) -> Unit,
    onPartialExit: (TradeEntity) -> Unit = {},
    onDeletePartialExit: (PartialExitEntity) -> Unit = {},
    onAiReviewTrade: (TradeEntity) -> Unit,
    onOpenScreenshot: (String, String) -> Unit,
    onCopyImageUri: (Uri, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onUpdateBeforeScreenshot: (TradeEntity, String?) -> Unit = { _, _ -> },
    onUpdateAfterScreenshot: (TradeEntity, String?) -> Unit = { _, _ -> },
    isSyncingAllMtm: Boolean = false,
    syncingMtmTradeIds: Set<Long> = emptySet(),
    onSyncLiveMtm: ((TradeEntity) -> Unit)? = null,
    onSyncAllOpenMtm: () -> Unit = {},
    pendingManualMtmTrade: TradeEntity? = null,
    onSubmitManualMtm: (TradeEntity, Double) -> Unit = { _, _ -> },
    onDismissManualMtm: () -> Unit = {},
    isEntryLocked: Boolean = false,
    selectedTradeId: Long? = null,
    onSelectTradeId: (Long?) -> Unit = {},
    topPadding: Dp = 10.dp,
    bottomPadding: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val compactPrefKey = remember(marketType) { "compact_mode_${marketType.name.lowercase()}" }
    val uiPrefs = remember(context) {
        context.getSharedPreferences("trade_journal_ui_prefs", Context.MODE_PRIVATE)
    }
    var isCompactMode by rememberSaveable(marketType.name) {
        mutableStateOf(uiPrefs.getBoolean(compactPrefKey, false))
    }
    val memoizedTrades = remember(trades) { trades }
    val memoizedMtmUpdatesByTradeId = remember(mtmUpdatesByTradeId) { mtmUpdatesByTradeId }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val accountDisplayNamesById = remember(accounts, lang) {
        accounts.associate { it.id to formatAccountDisplayName(lang, it.name) }
    }
    val defaultAccountDisplayName = remember(lang) { formatAccountDisplayName(lang, "Main Account") }

    var accountMenuOpen by remember { mutableStateOf(false) }
    var strategyMenuOpen by remember { mutableStateOf(false) }
    var tagMenuOpen by remember { mutableStateOf(false) }
    var statusMenuOpen by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val openTrades = remember(memoizedTrades) { memoizedTrades.filter { it.status == TradeStatus.RUN.name } }
    val openCount = openTrades.size
    val realizedPnl = remember(memoizedTrades) {
        memoizedTrades.filter { it.status != TradeStatus.RUN.name }.sumOf { it.pnlDollar }
    }
    val latestMtmByTradeId = remember(memoizedMtmUpdatesByTradeId) {
        memoizedMtmUpdatesByTradeId.mapValues { (_, list) ->
            list.maxWithOrNull(compareBy<MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
        }
    }
    val openMtmSnapshots = remember(openTrades, latestMtmByTradeId) {
        openTrades.mapNotNull { t -> latestMtmByTradeId[t.id] }
    }
    val openFloatingMtmPnl = remember(openMtmSnapshots) {
        openMtmSnapshots.sumOf { it.unrealizedPnlDollar }
    }
    val activeFilterCount = remember(filter) {
        var count = 0
        if (filter.accountId != null) count++
        if (filter.status != null) count++
        if (filter.strategy != null) count++
        if (filter.tag != null) count++
        if (filter.datePreset != DateRangePreset.ALL_TIME) count++
        count
    }
    val hasActiveFilters = activeFilterCount > 0 || filter.pairQuery.isNotBlank()

    val statusOptions = remember(marketType) {
        if (marketType == MarketType.FUTURE) {
            listOf("RUN", "TP", "SL", "BEP", "CLOSE")
        } else {
            listOf("RUN", "TP", "SL", "CLOSE")
        }
    }
    val datePresets = remember {
        listOf(DateRangePreset.ALL_TIME, DateRangePreset.THIS_MONTH, DateRangePreset.THIS_YEAR)
    }

    val listState = rememberLazyListState()
    val selectedTrade = remember(memoizedTrades, allTrades, selectedTradeId) {
        selectedTradeId?.let { id ->
            memoizedTrades.firstOrNull { it.id == id }
                ?: allTrades.firstOrNull { it.id == id }
        }
    }
    var lastViewedTrade by remember { mutableStateOf<TradeEntity?>(null) }
    if (selectedTrade != null) {
        lastViewedTrade = selectedTrade
    }

    LaunchedEffect(selectedTradeId, selectedTrade) {
        if (selectedTradeId != null && selectedTrade == null) {
            onSelectTradeId(null)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedTrade?.id,
            transitionSpec = {
                if (targetState != null && initialState == null) {
                    (slideInHorizontally(animationSpec = tween(220)) { it / 3 } + fadeIn(tween(220)))
                        .togetherWith(
                            slideOutHorizontally(animationSpec = tween(180)) { -it / 5 } + fadeOut(tween(180))
                        )
                } else {
                    (slideInHorizontally(animationSpec = tween(200)) { -it / 4 } + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutHorizontally(animationSpec = tween(180)) { it / 3 } + fadeOut(tween(180))
                        )
                }
            },
            label = "trade_list_detail_transition",
            modifier = Modifier.fillMaxSize()
        ) { activeTradeId ->
            val detailTrade = if (activeTradeId != null) {
                allTrades.firstOrNull { it.id == activeTradeId }
                    ?: memoizedTrades.firstOrNull { it.id == activeTradeId }
                    ?: lastViewedTrade?.takeIf { it.id == activeTradeId }
            } else {
                null
            }

            if (detailTrade != null) {
                TradeDetailScreen(
                    trade = detailTrade,
                    allTrades = allTrades,
                    accountName = accountDisplayNamesById[detailTrade.accountId] ?: defaultAccountDisplayName,
                    mtmUpdates = memoizedMtmUpdatesByTradeId[detailTrade.id].orEmpty(),
                    precomputedLatestMtm = latestMtmByTradeId[detailTrade.id],
                    partialExits = partialExitsByTradeId[detailTrade.id].orEmpty(),
                    onBack = { onSelectTradeId(null) },
                    onEdit = { onEditTrade(detailTrade) },
                    onDelete = {
                        onDeleteTrade(detailTrade)
                        onSelectTradeId(null)
                    },
                    onMoveSlToBep = { onMoveSlToBep(detailTrade) },
                    onQuickClose = { onQuickCloseTrade(detailTrade) },
                    onLogMtm = { (onSyncLiveMtm ?: onLogMtm).invoke(detailTrade) },
                    isSyncingMtm = detailTrade.id in syncingMtmTradeIds,
                    onSyncLiveMtm = onSyncLiveMtm?.let { fn -> { fn(detailTrade) } },
                    pendingManualMtmTrade = pendingManualMtmTrade?.takeIf { it.marketType == marketType.name },
                    onSubmitManualMtm = onSubmitManualMtm,
                    onDismissManualMtm = onDismissManualMtm,
                    onPartialExit = { onPartialExit(detailTrade) },
                    onDeletePartialExit = onDeletePartialExit,
                    onAiReview = { onAiReviewTrade(detailTrade) },
                    onImageClick = { path -> onOpenScreenshot(path, detailTrade.pair) },
                    onCopyImageUri = onCopyImageUri,
                    onUpdateBeforeScreenshot = { path -> onUpdateBeforeScreenshot(detailTrade, path) },
                    onUpdateAfterScreenshot = { path -> onUpdateAfterScreenshot(detailTrade, path) },
                    topPadding = topPadding,
                    bottomPadding = bottomPadding
                )
            } else {
                val focusManager = LocalFocusManager.current
                val keyboardController = LocalSoftwareKeyboardController.current
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .clearFocusOnTapOutside(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactMode) 8.dp else 12.dp)
                ) {
            // Unified Neutral Obsidian Top KPI Summary Container
            item(key = "journal_summary_strip", contentType = "summary_strip") {
                val pnlPositive = realizedPnl >= 0.0
                val mtmColor = when {
                    openMtmSnapshots.isEmpty() -> colors.textSecondary
                    openFloatingMtmPnl > 0.0 -> colors.profit
                    openFloatingMtmPnl < 0.0 -> colors.loss
                    else -> colors.gold
                }
                val mtmSubtitle = when {
                    openMtmSnapshots.isNotEmpty() ->
                        strFmt("mtm_fmt", Formatters.formatUsd(openFloatingMtmPnl, showSign = true, masked = isPrivacyMode))
                    openCount > 0 -> str("no_mtm_logged")
                    else -> str("no_open_positions")
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1A1A20),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        JournalBentoSummaryTile(
                            label = str("realized_pnl"),
                            value = Formatters.formatUsd(realizedPnl, showSign = true, masked = isPrivacyMode),
                            valueColor = if (pnlPositive) colors.profit else colors.loss,
                            subtitle = strFmt("trades_count_suffix_fmt", memoizedTrades.size, marketTypeLabel(lang, marketType)),
                            subtitleColor = colors.textSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        VerticalDivider(
                            modifier = Modifier.fillMaxHeight(),
                            thickness = 1.dp,
                            color = Color.White.copy(alpha = 0.08f)
                        )
                        JournalBentoSummaryTile(
                            label = str("active_positions"),
                            value = strFmt("open_count_fmt", openCount),
                            valueColor = if (openCount > 0) colors.textPrimary else colors.textSecondary,
                            subtitle = mtmSubtitle,
                            subtitleColor = mtmColor,
                            trailingTopAction = if (openCount > 0) {
                                {
                                    Surface(
                                        onClick = { if (!isSyncingAllMtm) onSyncAllOpenMtm() },
                                        shape = RoundedCornerShape(9.dp),
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(0.8.dp, colors.border),
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("sync_all_mtm_${marketType.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isSyncingAllMtm) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 1.6.dp,
                                                    color = colors.gold
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Sync,
                                                    contentDescription = "Sync live prices for active positions",
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // Slim Single-Row Toolbar: Left [ Search + Filter ] | Right [ + Add + Compact ]
            item(key = "journal_filters", contentType = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (filter.pairQuery.isNotBlank()) colors.gold.copy(alpha = 0.55f) else colors.border.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .widthIn(min = 150.dp, max = 210.dp)
                                    .height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (filter.pairQuery.isEmpty()) {
                                            Text(
                                                text = if (lang == "ID") "Cari" else "Search",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                                color = colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = filter.pairQuery,
                                            onValueChange = { q -> onUpdateFilter { it.copy(pairQuery = q) } },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.sp,
                                                color = colors.textPrimary
                                            ),
                                            cursorBrush = SolidColor(colors.gold),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("pair_search_${marketType.name.lowercase()}")
                                        )
                                    }
                                    if (filter.pairQuery.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                    onUpdateFilter { it.copy(pairQuery = "") }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear search",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val isFilterHighlighted = filtersExpanded || activeFilterCount > 0
                            Box(contentAlignment = Alignment.TopEnd) {
                                Surface(
                                    onClick = { filtersExpanded = !filtersExpanded },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isFilterHighlighted) colors.goldContainer else colors.surfaceElevated,
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isFilterHighlighted) colors.gold.copy(alpha = 0.6f) else colors.border.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("toggle_filters_${marketType.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = if (filtersExpanded) "Hide filters" else "Show filters",
                                            tint = if (isFilterHighlighted) colors.gold else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (activeFilterCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 3.dp, y = (-3).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(colors.gold),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = activeFilterCount.toString(),
                                            style = MonoTypography.Tiny.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.background,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onAddTrade,
                                shape = CircleShape,
                                color = if (isEntryLocked) colors.surfaceElevated else Color(0xFFF4F4F5),
                                border = if (isEntryLocked) BorderStroke(0.8.dp, colors.border) else null,
                                modifier = Modifier
                                    .size(38.dp)
                                    .graphicsLayer { alpha = if (isEntryLocked) 0.48f else 1f }
                                    .testTag("fab_add_${marketType.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.cd_add_trade),
                                        tint = if (isEntryLocked) colors.textMuted else Color(0xFF09090B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            val compactBg by animateColorAsState(
                                targetValue = if (isCompactMode) Color(0xFFF4F4F5) else Color(0xFF1D1D22),
                                animationSpec = tween(180),
                                label = "compact_bg"
                            )
                            val compactTint by animateColorAsState(
                                targetValue = if (isCompactMode) Color(0xFF09090B) else Color(0xFFD4D4D8),
                                animationSpec = tween(180),
                                label = "compact_tint"
                            )
                            val compactRotation by animateFloatAsState(
                                targetValue = if (isCompactMode) 180f else 0f,
                                animationSpec = tween(220),
                                label = "compact_rotation"
                            )

                            Surface(
                                onClick = {
                                    val next = !isCompactMode
                                    isCompactMode = next
                                    uiPrefs.edit().putBoolean(compactPrefKey, next).apply()
                                },
                                shape = CircleShape,
                                color = compactBg,
                                border = if (isCompactMode) null else BorderStroke(0.8.dp, colors.border.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("compact_mode_toggle_${marketType.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AnimatedContent(
                                        targetState = isCompactMode,
                                        transitionSpec = {
                                            (scaleIn(initialScale = 0.8f, animationSpec = tween(140)) + fadeIn(tween(140)))
                                                .togetherWith(fadeOut(tween(100)))
                                        },
                                        label = "compact_icon_morph"
                                    ) { compact ->
                                        Icon(
                                            imageVector = if (compact) Icons.Outlined.UnfoldMore else Icons.Outlined.UnfoldLess,
                                            contentDescription = if (compact) "Switch to normal card view" else "Switch to compact card view",
                                            tint = compactTint,
                                            modifier = Modifier
                                                .size(19.dp)
                                                .graphicsLayer { rotationZ = compactRotation }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = filtersExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            datePresets.forEach { preset ->
                                FilterPill(
                                    label = datePresetLabel(lang, preset),
                                    selected = filter.datePreset == preset,
                                    onClick = { onUpdateFilter { it.copy(datePreset = preset) } },
                                    compact = true
                                )
                            }

                            val density = LocalDensity.current
                            var accountAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var statusAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var strategyAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var tagAnchorWidthPx by remember { mutableIntStateOf(0) }

                            // Account Dropdown Pill
                            Box {
                                val accLabel = filter.accountId?.let { id ->
                                    accountMap[id]?.name?.let { formatAccountDisplayName(lang, it) }
                                } ?: str("all_accounts")
                                DropdownPill(
                                    label = accLabel,
                                    active = filter.accountId != null,
                                    onClick = { accountMenuOpen = true },
                                    modifier = Modifier.onGloballyPositioned { accountAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = accountMenuOpen,
                                    onDismissRequest = { accountMenuOpen = false },
                                    anchorWidthDp = with(density) { accountAnchorWidthPx.toDp() }
                                ) {
                                    CompactDropdownItem(
                                        label = str("all_accounts"),
                                        selected = filter.accountId == null,
                                        onClick = {
                                            onUpdateFilter { it.copy(accountId = null) }
                                            accountMenuOpen = false
                                        }
                                    )
                                    accounts.forEach { acc ->
                                        CompactDropdownItem(
                                            label = formatAccountDisplayName(lang, acc.name),
                                            selected = filter.accountId == acc.id,
                                            onClick = {
                                                onUpdateFilter { it.copy(accountId = acc.id) }
                                                accountMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Status Dropdown Pill
                            Box {
                                val selectedStatusLabel = filter.status?.let { raw ->
                                    tradeStatusLabel(lang, TradeStatus.fromString(raw))
                                } ?: str("status")
                                DropdownPill(
                                    label = selectedStatusLabel,
                                    active = filter.status != null,
                                    onClick = { statusMenuOpen = true },
                                    modifier = Modifier.onGloballyPositioned { statusAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = statusMenuOpen,
                                    onDismissRequest = { statusMenuOpen = false },
                                    anchorWidthDp = with(density) { statusAnchorWidthPx.toDp() }
                                ) {
                                    CompactDropdownItem(
                                        label = str("all_statuses"),
                                        selected = filter.status == null,
                                        onClick = {
                                            onUpdateFilter { it.copy(status = null) }
                                            statusMenuOpen = false
                                        }
                                    )
                                    statusOptions.forEach { st ->
                                        CompactDropdownItem(
                                            label = tradeStatusLabel(lang, TradeStatus.fromString(st)),
                                            selected = filter.status == st,
                                            onClick = {
                                                onUpdateFilter { it.copy(status = st) }
                                                statusMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Strategy Dropdown Pill
                            Box {
                                DropdownPill(
                                    label = filter.strategy ?: str("strategy"),
                                    active = filter.strategy != null,
                                    onClick = { strategyMenuOpen = true },
                                    modifier = Modifier.onGloballyPositioned { strategyAnchorWidthPx = it.size.width }
                                )
                                CompactDropdownMenu(
                                    expanded = strategyMenuOpen,
                                    onDismissRequest = { strategyMenuOpen = false },
                                    anchorWidthDp = with(density) { strategyAnchorWidthPx.toDp() }
                                ) {
                                    CompactDropdownItem(
                                        label = str("all_strategies"),
                                        selected = filter.strategy == null,
                                        onClick = {
                                            onUpdateFilter { it.copy(strategy = null) }
                                            strategyMenuOpen = false
                                        }
                                    )
                                    strategies.forEach { s ->
                                        CompactDropdownItem(
                                            label = s.name,
                                            selected = filter.strategy == s.name,
                                            onClick = {
                                                onUpdateFilter { it.copy(strategy = s.name) }
                                                strategyMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Custom Tag Dropdown Pill
                            if (availableTags.isNotEmpty() || filter.tag != null) {
                                Box {
                                    DropdownPill(
                                        label = filter.tag?.let { "#$it" } ?: str("tag"),
                                        active = filter.tag != null,
                                        onClick = { tagMenuOpen = true },
                                        modifier = Modifier.onGloballyPositioned { tagAnchorWidthPx = it.size.width }
                                    )
                                    CompactDropdownMenu(
                                        expanded = tagMenuOpen,
                                        onDismissRequest = { tagMenuOpen = false },
                                        anchorWidthDp = with(density) { tagAnchorWidthPx.toDp() }
                                    ) {
                                        CompactDropdownItem(
                                            label = str("all_tags"),
                                            selected = filter.tag == null,
                                            onClick = {
                                                onUpdateFilter { it.copy(tag = null) }
                                                tagMenuOpen = false
                                            }
                                        )
                                        availableTags.forEach { tagName ->
                                            CompactDropdownItem(
                                                label = "#$tagName",
                                                selected = filter.tag == tagName,
                                                onClick = {
                                                    onUpdateFilter { it.copy(tag = tagName) }
                                                    tagMenuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (hasActiveFilters) {
                                Surface(
                                    onClick = { onUpdateFilter { TradeFilterState() } },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minHeight = 34.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.lossContainer,
                                    border = BorderStroke(1.dp, colors.loss.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.FilterAltOff, contentDescription = "Reset filters", tint = colors.loss, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(str("clear"), style = MaterialTheme.typography.labelMedium, color = colors.loss)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (memoizedTrades.isEmpty()) {
                item(key = "empty_trades", contentType = "empty_state") {
                    EmptyStateCard(
                        title = strFmt("no_market_trades_found_fmt", marketTypeLabel(lang, marketType)),
                        subtitle = if (hasActiveFilters) {
                            str("no_trades_filter_sub")
                        } else {
                            strFmt("no_trades_empty_sub", marketTypeLabel(lang, marketType))
                        },
                        icon = Icons.Outlined.CandlestickChart
                    )
                }
            } else {
                itemsIndexed(
                    items = memoizedTrades,
                    key = { _, it -> it.id },
                    contentType = { _, _ -> "trade_card" }
                ) { index, trade ->
                    ExpandableTradeCard(
                        trade = trade,
                        accountName = accountDisplayNamesById[trade.accountId] ?: defaultAccountDisplayName,
                        mtmUpdates = memoizedMtmUpdatesByTradeId[trade.id].orEmpty(),
                        precomputedLatestMtm = latestMtmByTradeId[trade.id],
                        partialExits = partialExitsByTradeId[trade.id].orEmpty(),
                        onClick = { onSelectTradeId(trade.id) },
                        onMoveSlToBep = { onMoveSlToBep(trade) },
                        onQuickClose = { onQuickCloseTrade(trade) },
                        onLogMtm = { (onSyncLiveMtm ?: onLogMtm).invoke(trade) },
                        onPartialExit = { onPartialExit(trade) },
                        isSyncingMtm = trade.id in syncingMtmTradeIds,
                        isCompact = isCompactMode,
                        cardIndex = index
                    )
                }
            }
        }
            }
        }

        val activeManualMtmTrade = pendingManualMtmTrade?.takeIf { it.marketType == marketType.name }
        if (selectedTrade == null && activeManualMtmTrade != null) {
            ManualMtmDialog(
                trade = activeManualMtmTrade,
                partialExits = partialExitsByTradeId[activeManualMtmTrade.id].orEmpty(),
                onSaveMtm = { markPrice -> onSubmitManualMtm(activeManualMtmTrade, markPrice) },
                onDismiss = onDismissManualMtm
            )
        }
    }
}

@Composable
private fun JournalBentoSummaryTile(
    label: String,
    value: String,
    valueColor: Color,
    subtitle: String,
    subtitleColor: Color,
    trailingTopAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    var valueFontSize by remember(value) { mutableStateOf(22.sp) }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .padding(horizontal = 15.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            trailingTopAction?.invoke()
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = value,
                style = MonoTypography.Large.copy(
                    fontSize = valueFontSize,
                    lineHeight = (valueFontSize.value + 4f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if ((result.didOverflowWidth || result.hasVisualOverflow) && valueFontSize > 14.sp) {
                        valueFontSize = (valueFontSize.value - 1f).sp
                    }
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DropdownPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 34.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (active) colors.goldContainer else colors.surfaceElevated,
        border = BorderStroke(1.dp, if (active) colors.gold else colors.border.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) colors.gold else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (active) colors.gold else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
