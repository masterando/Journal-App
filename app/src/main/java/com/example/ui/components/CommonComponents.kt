package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RuleCheckStatus
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.ruleCheckLabel
import com.example.ui.str
import com.example.ui.tradeStatusLabel
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@Composable
fun ClearFocusOnKeyboardDismiss() {
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var wasImeVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }
}

fun Modifier.clearFocusOnTapOutside(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    this.pointerInput(Unit) {
        detectTapGestures(
            onTap = {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        )
    }
}

fun Modifier.pressScale(
    pressedScale: Float = 0.97f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val resolvedSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by resolvedSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )
    this
        .then(
            if (interactionSource == null) {
                Modifier.pointerInput(resolvedSource) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val press = PressInteraction.Press(down.position)
                            resolvedSource.tryEmit(press)
                            val up = waitForUpOrCancellation()
                            resolvedSource.tryEmit(
                                if (up != null) PressInteraction.Release(press)
                                else PressInteraction.Cancel(press)
                            )
                        }
                    }
                }
            } else {
                Modifier
            }
        )
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
}

@Composable
fun TradingCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    showBorder: Boolean = true,
    leadingAccentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalTradingColors.current
    val resolvedBorderColor = borderColor
        ?: leadingAccentColor?.copy(alpha = 0.24f)
        ?: colors.border
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor ?: colors.surface,
        border = if (showBorder) BorderStroke(0.8.dp, resolvedBorderColor) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (leadingAccentColor != null) {
                        Modifier.drawWithContent {
                            drawContent()
                            val dotCenter = Offset(x = 10.dp.toPx(), y = 10.dp.toPx())
                            drawCircle(
                                color = leadingAccentColor.copy(alpha = 0.20f),
                                radius = 4.8.dp.toPx(),
                                center = dotCenter
                            )
                            drawCircle(
                                color = leadingAccentColor.copy(alpha = 0.90f),
                                radius = 2.2.dp.toPx(),
                                center = dotCenter
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SegmentedTabBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    errorIndices: Set<Int> = emptySet()
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(0.8.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val hasError = index in errorIndices
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.gold else Color.Transparent,
                    label = "segmented_tab_bg_$index"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                    label = "segmented_tab_fg_$index"
                )
                val tabInteractionSource = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onSelect(index) },
                    interactionSource = tabInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 40.dp)
                        .pressScale(interactionSource = tabInteractionSource)
                        .testTag("${tagPrefix}_$index"),
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (hasError) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 5.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.onAccent else colors.loss)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: TradeStatus, modifier: Modifier = Modifier) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val (bg, fg) = when (status) {
        TradeStatus.RUN -> colors.goldContainer to colors.gold
        TradeStatus.TP -> colors.profitContainer to colors.profit
        TradeStatus.SL -> colors.lossContainer to colors.loss
        TradeStatus.BEP -> colors.surfaceElevated to colors.textSecondary
        TradeStatus.CLOSE -> colors.surfaceElevated to colors.textPrimary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = tradeStatusLabel(lang, status),
            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SideBadge(side: TradeSide, leverage: Double? = null, modifier: Modifier = Modifier) {
    val colors = LocalTradingColors.current
    val isLong = side == TradeSide.LONG
    val bg = if (isLong) colors.profitContainer else colors.lossContainer
    val fg = if (isLong) colors.profit else colors.loss
    val text = if (leverage != null && leverage > 1.0) {
        "${side.label} ${leverage.toInt()}x"
    } else {
        side.label
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RuleCheckBadge(status: RuleCheckStatus, modifier: Modifier = Modifier) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val (bg, fg) = when (status) {
        RuleCheckStatus.FULL -> colors.profitContainer to colors.profit
        RuleCheckStatus.PARTIAL -> colors.warning.copy(alpha = 0.16f) to colors.warning
        RuleCheckStatus.NOT_CHECKED -> colors.lossContainer to colors.loss
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "${if (isIndonesian(lang)) "ATURAN" else "RULE"}: ${ruleCheckLabel(lang, status)}",
            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalTradingColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = if (compact) 34.dp else 40.dp)
            .pressScale(interactionSource = interactionSource),
        shape = RoundedCornerShape(if (compact) 8.dp else 10.dp),
        color = if (selected) colors.goldContainer else colors.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) colors.gold else colors.border)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 14.dp,
                vertical = if (compact) 6.dp else 8.dp
            )
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) colors.gold else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "empty_state_float")
    val floatOffsetDp = infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty_state_float_y"
    )
    TradingCard(modifier = modifier, contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer { translationY = floatOffsetDp.value.dp.toPx() }
                    .clip(CircleShape)
                    .background(colors.goldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ChartLightboxDialog(
    imagePath: String,
    pairLabel: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .systemBarsPadding()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                    }
                }
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = if (id) "Tangkapan layar chart $pairLabel" else "$pairLabel chart screenshot",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (id) "$pairLabel · Cubit untuk Zoom" else "$pairLabel · Pinch to Zoom",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = str("close"),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateOnlyPickerDialog(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { utcMillis ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
                        val localCal = Calendar.getInstance().apply {
                            set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onConfirm(localCal.timeInMillis)
                    }
                    onDismiss()
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(if (id) "Konfirmasi" else "Confirm") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text(str("cancel")) }
        }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerFlow(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    var step by remember { mutableStateOf(0) }
    var pickedDateParts by remember { mutableStateOf(Triple(2026, 10, 21)) }

    val initCal = remember(initialMillis) {
        Calendar.getInstance().apply { timeInMillis = initialMillis }
    }

    if (step == 0) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = {
                        val ms = dateState.selectedDateMillis ?: initialMillis
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = ms }
                        pickedDateParts = Triple(
                            utcCal.get(Calendar.YEAR),
                            utcCal.get(Calendar.MONTH),
                            utcCal.get(Calendar.DAY_OF_MONTH)
                        )
                        step = 1
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text(if (id) "Lanjut: Waktu" else "Next: Time") }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text(str("cancel")) }
            }
        ) {
            DatePicker(state = dateState)
        }
    } else {
        val timeState = rememberTimePickerState(
            initialHour = initCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = initCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(if (id) "Pilih Waktu" else "Select Time", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(16.dp))
                    TimePicker(state = timeState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text(str("cancel")) }
                        TextButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    set(pickedDateParts.first, pickedDateParts.second, pickedDateParts.third, timeState.hour, timeState.minute, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                onConfirm(cal.timeInMillis)
                                onDismiss()
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text(if (id) "Atur" else "Set") }
                    }
                }
            }
        }
    }
}

@Composable
fun CompactDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorWidthDp: Dp,
    matchExactWidth: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalTradingColors.current
    val resolvedWidthModifier = when {
        matchExactWidth && anchorWidthDp > 0.dp -> Modifier.width(anchorWidthDp)
        anchorWidthDp > 0.dp -> Modifier.widthIn(min = anchorWidthDp, max = maxOf(anchorWidthDp, 190.dp))
        else -> Modifier.widthIn(min = 120.dp, max = 190.dp)
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = DpOffset(0.dp, 4.dp),
        shape = RoundedCornerShape(14.dp),
        containerColor = Color(0xFF18181D),
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(0.8.dp, colors.border),
        modifier = modifier.then(resolvedWidthModifier),
        content = content
    )
}

@Composable
fun CompactDropdownItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null
) {
    val colors = LocalTradingColors.current
    val resolvedTextColor = when {
        !enabled -> colors.textMuted
        accentColor != null -> accentColor
        selected -> colors.textPrimary
        else -> colors.textSecondary
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 36.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontWeight = if (selected || accentColor != null) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = resolvedTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun BentoInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MonoTypography.Small.copy(fontSize = 13.5.sp)
) {
    val colors = LocalTradingColors.current
    var isFocused by remember { mutableStateOf(false) }
    val resolvedBorder = when {
        isError -> BorderStroke(1.dp, colors.loss)
        isFocused -> BorderStroke(1.dp, colors.textPrimary.copy(alpha = 0.85f))
        else -> null
    }
    val resolvedTextStyle = textStyle.copy(color = colors.textPrimary)

    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (isError) colors.loss else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceElevated,
            border = resolvedBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = resolvedTextStyle,
                cursorBrush = SolidColor(colors.textPrimary),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = fieldModifier
                    .fillMaxSize()
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = resolvedTextStyle.copy(color = colors.textMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
        if (isError && !errorText.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.loss,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BentoSelectorField(
    label: String,
    value: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    triggerModifier: Modifier = Modifier,
    highlighted: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp)
) {
    val colors = LocalTradingColors.current
    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
        }
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceElevated,
            border = if (highlighted) BorderStroke(1.dp, colors.textPrimary.copy(alpha = 0.85f)) else null,
            modifier = triggerModifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = textStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun JournalBrandLogo(
    size: Dp = 36.dp,
    cornerRadius: Dp = if (size <= 44.dp) 12.dp else (size * 0.28f),
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFF18181D),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    }
                )
        ) {
            val w = this.size.width
            val h = this.size.height
            val candleColor = Color(0xFFF4F4F5)
            val wickStroke = (w * 0.052f).coerceAtLeast(1.8.dp.toPx())
            val bodyWidth = w * 0.21f
            val bodyCorner = CornerRadius(w * 0.055f, w * 0.055f)

            // Left candlestick: shorter & lower, chunky rounded solid white body + flat-ended vertical wick
            val leftX = w * 0.34f
            drawLine(
                color = candleColor,
                start = Offset(leftX, h * 0.305f),
                end = Offset(leftX, h * 0.785f),
                strokeWidth = wickStroke,
                cap = StrokeCap.Butt
            )
            drawRoundRect(
                color = candleColor,
                topLeft = Offset(leftX - bodyWidth / 2f, h * 0.402f),
                size = Size(bodyWidth, h * 0.288f),
                cornerRadius = bodyCorner
            )

            // Right candlestick: taller & extending higher/slightly lower, chunky rounded solid white body + flat-ended vertical wick
            val rightX = w * 0.66f
            drawLine(
                color = candleColor,
                start = Offset(rightX, h * 0.163f),
                end = Offset(rightX, h * 0.835f),
                strokeWidth = wickStroke,
                cap = StrokeCap.Butt
            )
            drawRoundRect(
                color = candleColor,
                topLeft = Offset(rightX - bodyWidth / 2f, h * 0.255f),
                size = Size(bodyWidth, h * 0.487f),
                cornerRadius = bodyCorner
            )
        }
    }
}
