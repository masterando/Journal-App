package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.VoiceTranscriptionState
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.str
import com.example.ui.theme.LocalTradingColors

@Composable
fun VoiceNoteRecorderSection(
    voiceState: VoiceTranscriptionState,
    permissionDenied: Boolean,
    onToggleRecord: () -> Unit,
    onCancelRecord: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    headerTitle: String? = null
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val haptics = LocalHapticFeedback.current
    val isListening = voiceState is VoiceTranscriptionState.Listening
    val isProcessing = voiceState is VoiceTranscriptionState.Processing

    val buttonBg by animateColorAsState(
        targetValue = when {
            isListening -> colors.lossContainer
            else -> colors.goldContainer
        },
        label = "voice_note_btn_bg"
    )
    val buttonBorder by animateColorAsState(
        targetValue = when {
            isListening -> colors.loss.copy(alpha = 0.7f)
            else -> colors.gold.copy(alpha = 0.6f)
        },
        label = "voice_note_btn_border"
    )
    val buttonFg by animateColorAsState(
        targetValue = when {
            isListening -> colors.loss
            else -> colors.gold
        },
        label = "voice_note_btn_fg"
    )

    val btnInteractionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = headerTitle ?: if (id) "Alasan / Konfluensi" else "Reason / Confluence",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleRecord()
                },
                enabled = !isProcessing,
                interactionSource = btnInteractionSource,
                shape = RoundedCornerShape(10.dp),
                color = buttonBg,
                border = BorderStroke(1.dp, buttonBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minHeight = 36.dp)
                    .pressScale(interactionSource = btnInteractionSource)
                    .testTag("voice_note_record_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when {
                        isProcessing -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colors.gold
                            )
                        }
                        isListening -> {
                            PulsingRecordDot()
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = if (id) "Hentikan rekaman catatan suara" else "Stop recording voice note",
                                tint = buttonFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = if (id) "Rekam catatan suara untuk setup trade" else "Record voice note for trade setup",
                                tint = buttonFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = when {
                            isProcessing -> if (id) "Mentranskrip" else "Transcribing"
                            isListening -> if (id) "Berhenti" else "Stop"
                            else -> if (id) "Catatan Suara" else "Voice Note"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = buttonFg,
                        maxLines = 1
                    )
                }
            }
        }

        // Live listening & partial transcription bar
        AnimatedVisibility(
            visible = isListening || isProcessing,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (isListening) colors.loss.copy(alpha = 0.45f) else colors.gold.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_note_status_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (voiceState is VoiceTranscriptionState.Listening) {
                        VoiceLevelBars(rmsDb = voiceState.rmsDb)
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.gold
                        )
                    }

                    val statusText = when (voiceState) {
                        is VoiceTranscriptionState.Listening -> {
                            voiceState.partialTranscript.ifBlank {
                                if (id) "Mendengarkan… ucapkan alasan setup Anda" else "Listening… speak your setup thesis"
                            }
                        }
                        is VoiceTranscriptionState.Processing -> {
                            if (id) "Mentranskrip catatan suara…" else "Transcribing voice note…"
                        }
                        else -> ""
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (voiceState is VoiceTranscriptionState.Listening && voiceState.partialTranscript.isNotBlank()) {
                            colors.textPrimary
                        } else {
                            colors.textSecondary
                        },
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onCancelRecord,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("voice_note_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (id) "Batalkan rekaman suara" else "Cancel voice note recording",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Permission denied or speech recognition error banner
        val errorMessage = when {
            permissionDenied -> if (id) "Izin mikrofon diperlukan untuk merekam catatan suara." else "Microphone permission is needed to record voice notes."
            voiceState is VoiceTranscriptionState.Error -> voiceState.message
            else -> null
        }
        AnimatedVisibility(
            visible = errorMessage != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.lossContainer,
                border = BorderStroke(1.dp, colors.loss.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_note_error_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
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
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.loss,
                        maxLines = 3,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = str("close"),
                            tint = colors.loss,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PulsingRecordDot() {
    val colors = LocalTradingColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "voice_rec_dot")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_rec_dot_alpha"
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            .background(colors.loss)
    )
}

@Composable
private fun VoiceLevelBars(rmsDb: Float) {
    val colors = LocalTradingColors.current
    val normalized = ((rmsDb + 2f) / 12f).coerceIn(0.15f, 1.0f)
    val animatedLevel by animateFloatAsState(
        targetValue = normalized,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "voice_rms_level"
    )
    val multipliers = remember { listOf(0.55f, 1.0f, 0.72f, 0.9f) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(18.dp)
    ) {
        multipliers.forEach { mult ->
            val barH = (4f + 14f * animatedLevel * mult).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barH)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.loss)
            )
        }
    }
}
