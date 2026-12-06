package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TradeTagCodec
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.str
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography

@Composable
fun TradeTagChip(
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val colors = LocalTradingColors.current
    val bg = if (highlighted) colors.goldContainer else colors.surfaceElevated
    val border = if (highlighted) colors.gold.copy(alpha = 0.55f) else colors.border.copy(alpha = 0.65f)
    val fg = if (highlighted) colors.gold else colors.textSecondary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(0.75.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "#",
                style = MonoTypography.Tiny.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = colors.gold.copy(alpha = 0.85f),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeTagsPickerSection(
    availableTags: List<String>,
    selectedTags: List<String>,
    onToggleTag: (String) -> Unit,
    onAddCustomTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val haptics = LocalHapticFeedback.current
    var newTagInput by remember { mutableStateOf("") }

    val mergedOptions = remember(availableTags, selectedTags) {
        val seen = LinkedHashSet<String>()
        val list = mutableListOf<String>()
        (availableTags + selectedTags).forEach { raw ->
            val cleaned = TradeTagCodec.normalize(raw)
            if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase())) {
                list.add(cleaned)
            }
        }
        list
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun submitCustomTag() {
        focusManager.clearFocus()
        keyboardController?.hide()
        val cleaned = TradeTagCodec.normalize(newTagInput)
        if (cleaned.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onAddCustomTag(cleaned)
            newTagInput = ""
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalOffer,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = str("custom_tags"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )
            }
            if (selectedTags.isNotEmpty()) {
                Text(
                    text = if (id) "${selectedTags.size} dipilih" else "${selectedTags.size} selected",
                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.gold,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (mergedOptions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mergedOptions.forEachIndexed { idx, tag ->
                    val isSelected = selectedTags.any { it.equals(tag, ignoreCase = true) }
                    val shape = RoundedCornerShape(10.dp)
                    Surface(
                        modifier = Modifier
                            .clip(shape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTag(tag)
                            }
                            .testTag("form_tag_chip_$idx"),
                        shape = shape,
                        color = if (isSelected) colors.textPrimary else colors.surfaceElevated,
                        border = null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) colors.onAccent else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BentoInputField(
                label = "",
                value = newTagInput,
                onValueChange = { newTagInput = it },
                placeholder = if (id) "Tambah tag (mis. Trend Following)" else "Add tag (e.g., Trend Following)",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submitCustomTag() }),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                modifier = Modifier.weight(1f),
                fieldModifier = Modifier.testTag("custom_tag_input")
            )
            FilledTonalButton(
                onClick = { submitCustomTag() },
                enabled = newTagInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.goldContainer,
                    contentColor = colors.gold,
                    disabledContainerColor = colors.surfaceElevated,
                    disabledContentColor = colors.textMuted
                ),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("add_custom_tag_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (id) "Tambah tag kustom" else "Add custom tag",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = str("add"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}
