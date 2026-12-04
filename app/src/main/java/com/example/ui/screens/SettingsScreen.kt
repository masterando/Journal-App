package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.AppPreferences
import com.example.data.BackupManager
import com.example.data.LocalStorageSummary
import com.example.data.PreferencesManager
import com.example.data.RiskGuardrailSettings
import com.example.data.StrategyEntity
import com.example.data.TradeTagEntity
import com.example.domain.AiTradeCoachService
import com.example.domain.AnalyticsEngine
import com.example.domain.AuthUserState
import com.example.domain.CloudSyncUiState
import com.example.domain.TradingSession
import com.example.ui.Formatters
import com.example.ui.components.TradingCard
import com.example.ui.components.clearFocusOnTapOutside
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import kotlinx.coroutines.delay
import java.util.Locale

private enum class SettingsRoute {
    MAIN,
    GUARDRAILS,
    SCALP,
    FEES,
    TAGS_STRATEGIES,
    AI_CAPITAL,
    BACKUP,
    STORAGE
}

@Composable
fun SettingsScreenDialog(
    hasDummyData: Boolean,
    guardrailSettings: RiskGuardrailSettings,
    lastRiskLimitSavedAtMillis: Long = 0L,
    scalpRiskPercent: Double = 1.0,
    scalpLeverage: Double = 50.0,
    scalpChecklistItems: List<String> = PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS,
    defaultMakerFeePct: Double = 0.02,
    defaultTakerFeePct: Double = 0.05,
    autoFillFeeOnClose: Boolean = true,
    aiCoachStyle: String = AiTradeCoachService.COACH_STYLE_BALANCED,
    sessionTimezone: String = "LOCAL",
    accountCount: Int = 1,
    strategies: List<StrategyEntity> = emptyList(),
    tradeTags: List<TradeTagEntity> = emptyList(),
    customGeminiApiKey: String,
    appPreferences: AppPreferences,
    isPrivacyMode: Boolean = false,
    appLockEnabled: Boolean = false,
    authUser: AuthUserState = AuthUserState(),
    isAuthLoading: Boolean = false,
    cloudSyncState: CloudSyncUiState = CloudSyncUiState.Idle,
    autoCloudSyncEnabled: Boolean = true,
    lastCloudSyncMillis: Long = 0L,
    storageSummary: LocalStorageSummary = LocalStorageSummary(),
    isStorageBusy: Boolean = false,
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSetAutoCloudSync: (Boolean) -> Unit = {},
    onSyncToCloudNow: () -> Unit = {},
    onRestoreFromCloudNow: () -> Unit = {},
    onSaveGuardrailSettings: (RiskGuardrailSettings) -> Unit,
    onSaveScalpSettings: (Double, Double) -> Unit = { _, _ -> },
    onSaveScalpChecklistItems: (List<String>, String?) -> Unit = { _, _ -> },
    onSaveFeeSettings: (Double, Double, Boolean) -> Unit = { _, _, _ -> },
    onSaveAiCoachStyle: (String) -> Unit = {},
    onSetSessionTimezone: (String) -> Unit = {},
    onAddStrategy: (String) -> Unit = {},
    onDeleteStrategy: (StrategyEntity) -> Unit = {},
    onAddTradeTag: (String) -> Unit = {},
    onDeleteTradeTag: (TradeTagEntity) -> Unit = {},
    onOpenStrategyPlaybook: (() -> Unit)? = null,
    onSaveCustomGeminiApiKey: (String) -> Unit,
    onSetAppLanguage: (String) -> Unit,
    onSetDisplayCurrency: (String) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetCompactDensityEnabled: (Boolean) -> Unit,
    onSetPrivacyMode: (Boolean) -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onRefreshStorageSummary: () -> Unit = {},
    onClearUnusedScreenshots: () -> Unit = {},
    onResetAllData: () -> Unit = {},
    onExportZip: () -> Unit,
    onImportZip: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onClearDummyData: () -> Unit,
    onOpenCapitalManager: () -> Unit,
    onDismiss: () -> Unit,
    openDirectlyToGuardrails: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    var currentRoute by remember(openDirectlyToGuardrails) {
        mutableStateOf(if (openDirectlyToGuardrails) SettingsRoute.GUARDRAILS else SettingsRoute.MAIN)
    }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showTimezonePicker by remember { mutableStateOf(false) }
    var showSignOutConfirmation by remember { mutableStateOf(false) }
    var showRestoreCloudConfirmation by remember { mutableStateOf(false) }

    BackHandler {
        if (showRestoreCloudConfirmation) {
            showRestoreCloudConfirmation = false
        } else if (showSignOutConfirmation) {
            showSignOutConfirmation = false
        } else if (openDirectlyToGuardrails && currentRoute == SettingsRoute.GUARDRAILS) {
            onDismiss()
        } else if (currentRoute != SettingsRoute.MAIN) {
            currentRoute = SettingsRoute.MAIN
        } else {
            onDismiss()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
            .testTag("settings_screen"),
        color = colors.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    if (targetState != SettingsRoute.MAIN && initialState == SettingsRoute.MAIN) {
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
                label = "settings_subscreen_transition",
                modifier = Modifier.fillMaxSize()
            ) { route ->
                when (route) {
                    SettingsRoute.MAIN -> SettingsMainMenu(
                        guardrailSettings = guardrailSettings,
                        scalpRiskPercent = scalpRiskPercent,
                        scalpLeverage = scalpLeverage,
                        scalpRuleCount = scalpChecklistItems.size,
                        defaultMakerFeePct = defaultMakerFeePct,
                        defaultTakerFeePct = defaultTakerFeePct,
                        aiCoachStyle = aiCoachStyle,
                        sessionTimezone = sessionTimezone,
                        accountCount = accountCount,
                        strategyCount = strategies.size,
                        tagCount = tradeTags.size,
                        appPreferences = appPreferences,
                        isPrivacyMode = isPrivacyMode,
                        appLockEnabled = appLockEnabled,
                        authUser = authUser,
                        isAuthLoading = isAuthLoading,
                        cloudSyncState = cloudSyncState,
                        autoCloudSyncEnabled = autoCloudSyncEnabled,
                        lastCloudSyncMillis = lastCloudSyncMillis,
                        storageSummary = storageSummary,
                        onBack = onDismiss,
                        onNavigate = { currentRoute = it },
                        onOpenCapitalManager = onOpenCapitalManager,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onRequestSignOut = { showSignOutConfirmation = true },
                        onSetAutoCloudSync = onSetAutoCloudSync,
                        onSyncToCloudNow = onSyncToCloudNow,
                        onRequestRestoreCloud = { showRestoreCloudConfirmation = true },
                        onOpenLanguagePicker = { showLanguagePicker = true },
                        onOpenCurrencyPicker = { showCurrencyPicker = true },
                        onOpenTimezonePicker = { showTimezonePicker = true },
                        onToggleHaptics = onSetHapticsEnabled,
                        onToggleCompactDensity = onSetCompactDensityEnabled,
                        onTogglePrivacyMode = onSetPrivacyMode,
                        onToggleAppLock = onToggleAppLock
                    )

                    SettingsRoute.GUARDRAILS -> SettingsGuardrailsSubScreen(
                        guardrailSettings = guardrailSettings,
                        lastRiskLimitSavedAtMillis = lastRiskLimitSavedAtMillis,
                        onSave = onSaveGuardrailSettings,
                        onBack = {
                            if (openDirectlyToGuardrails) onDismiss() else currentRoute = SettingsRoute.MAIN
                        }
                    )

                    SettingsRoute.SCALP -> SettingsScalpSubScreen(
                        scalpRiskPercent = scalpRiskPercent,
                        scalpLeverage = scalpLeverage,
                        scalpChecklistItems = scalpChecklistItems,
                        onSave = onSaveScalpSettings,
                        onSaveChecklist = onSaveScalpChecklistItems,
                        onBack = { currentRoute = SettingsRoute.MAIN }
                    )

                    SettingsRoute.FEES -> SettingsDefaultFeesSubScreen(
                        defaultMakerFeePct = defaultMakerFeePct,
                        defaultTakerFeePct = defaultTakerFeePct,
                        autoFillFeeOnClose = autoFillFeeOnClose,
                        onSave = onSaveFeeSettings,
                        onBack = { currentRoute = SettingsRoute.MAIN }
                    )

                    SettingsRoute.TAGS_STRATEGIES -> SettingsTagsStrategiesSubScreen(
                        strategies = strategies,
                        tradeTags = tradeTags,
                        onAddStrategy = onAddStrategy,
                        onDeleteStrategy = onDeleteStrategy,
                        onAddTradeTag = onAddTradeTag,
                        onDeleteTradeTag = onDeleteTradeTag,
                        onOpenStrategyPlaybook = onOpenStrategyPlaybook,
                        onBack = { currentRoute = SettingsRoute.MAIN }
                    )

                    SettingsRoute.AI_CAPITAL -> SettingsAiCapitalSubScreen(
                        hasDummyData = hasDummyData,
                        aiCoachStyle = aiCoachStyle,
                        customGeminiApiKey = customGeminiApiKey,
                        onSaveAiCoachStyle = onSaveAiCoachStyle,
                        onSaveCustomGeminiApiKey = onSaveCustomGeminiApiKey,
                        onOpenCapitalManager = onOpenCapitalManager,
                        onClearDummyData = onClearDummyData,
                        onBack = { currentRoute = SettingsRoute.MAIN }
                    )

                    SettingsRoute.BACKUP -> SettingsBackupSubScreen(
                        authUser = authUser,
                        isAuthLoading = isAuthLoading,
                        cloudSyncState = cloudSyncState,
                        autoCloudSyncEnabled = autoCloudSyncEnabled,
                        lastCloudSyncMillis = lastCloudSyncMillis,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onSetAutoCloudSync = onSetAutoCloudSync,
                        onSyncToCloudNow = onSyncToCloudNow,
                        onRequestRestoreCloud = { showRestoreCloudConfirmation = true },
                        onExportZip = onExportZip,
                        onImportZip = onImportZip,
                        onExportJson = onExportJson,
                        onImportJson = onImportJson,
                        onExportCsv = onExportCsv,
                        onImportCsv = onImportCsv,
                        onBack = { currentRoute = SettingsRoute.MAIN }
                    )

                    SettingsRoute.STORAGE -> SettingsStorageCleanupSubScreen(
                        storageSummary = storageSummary,
                        isBusy = isStorageBusy,
                        onRefresh = onRefreshStorageSummary,
                        onClearUnusedScreenshots = onClearUnusedScreenshots,
                        onResetAllData = onResetAllData,
                        onBack = { currentRoute = SettingsRoute.MAIN }
                    )
                }
            }

            // Centered Obsidian Bento Confirmation Overlay before signing out of Google
            AnimatedVisibility(
                visible = showSignOutConfirmation,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.fillMaxSize()
            ) {
                val backdropInteraction = remember { MutableInteractionSource() }
                val cardInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .clickable(
                            interactionSource = backdropInteraction,
                            indication = null
                        ) { showSignOutConfirmation = false }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 330.dp)
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null
                            ) {}
                            .testTag("confirm_sign_out_dialog"),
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.lossContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = colors.loss,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = "Sign Out?",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = "Sign out of ${authUser.email.ifBlank { "your Google account" }}? Your local trades and settings will remain safely on this device.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = colors.textSecondary
                            )

                            Spacer(Modifier.height(2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { showSignOutConfirmation = false },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("cancel_sign_out_button")
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = {
                                        showSignOutConfirmation = false
                                        onSignOut()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.loss,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("confirm_sign_out_button")
                                ) {
                                    Text(
                                        text = "Sign Out",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Centered Obsidian Bento Confirmation Overlay before restoring from Cloud
            AnimatedVisibility(
                visible = showRestoreCloudConfirmation,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.fillMaxSize()
            ) {
                val backdropInteraction = remember { MutableInteractionSource() }
                val cardInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .clickable(
                            interactionSource = backdropInteraction,
                            indication = null
                        ) { showRestoreCloudConfirmation = false }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 330.dp)
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null
                            ) {}
                            .testTag("confirm_restore_cloud_dialog"),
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Restore from Cloud?",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = "This will replace your current local trades, accounts, rules, strategies, and tags with your latest cloud snapshot. Continue?",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = colors.textSecondary
                            )

                            Spacer(Modifier.height(2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { showRestoreCloudConfirmation = false },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("cancel_restore_cloud_button")
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = {
                                        showRestoreCloudConfirmation = false
                                        onRestoreFromCloudNow()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFF5F5F7),
                                        contentColor = Color(0xFF0A0A0C)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("confirm_restore_cloud_button")
                                ) {
                                    Text(
                                        text = "Restore Cloud",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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

    if (showLanguagePicker) {
        OptionPickerDialog(
            title = "Language",
            subtitle = "Applies to AI Trade Coach responses & preferences",
            options = listOf(
                PickerOption(value = "EN", label = "English", detail = "AI Coach responds in English"),
                PickerOption(value = "ID", label = "Indonesia", detail = "AI Coach merespons dalam Bahasa Indonesia")
            ),
            selectedValue = appPreferences.appLanguage,
            onSelect = { selected ->
                onSetAppLanguage(selected)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showCurrencyPicker) {
        OptionPickerDialog(
            title = "Display Currency",
            subtitle = "Choose the currency format shown across balances and PnL",
            options = listOf(
                PickerOption(value = "USD", label = "USD ($)", detail = "$1,234.00"),
                PickerOption(value = "USDT", label = "USDT", detail = "1,234.00 USDT"),
                PickerOption(value = "IDR", label = "IDR (Rp)", detail = "Rp1,234")
            ),
            selectedValue = appPreferences.displayCurrency,
            onSelect = { selected ->
                onSetDisplayCurrency(selected)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    if (showTimezonePicker) {
        val localLabel = Formatters.sessionTimezoneDisplayLabel("LOCAL")
        val localAsiaSample = Formatters.formatSessionWindow(TradingSession.ASIA, "LOCAL")
        OptionPickerDialog(
            title = "Session Timezone",
            subtitle = "Display trading session windows in device local time or UTC",
            options = listOf(
                PickerOption(
                    value = "LOCAL",
                    label = localLabel,
                    detail = "Asia $localAsiaSample · device local hours"
                ),
                PickerOption(
                    value = "UTC",
                    label = "UTC",
                    detail = "Asia 00:00–07:59 UTC · standard market hours"
                )
            ),
            selectedValue = sessionTimezone,
            onSelect = { selected ->
                onSetSessionTimezone(selected)
                showTimezonePicker = false
            },
            onDismiss = { showTimezonePicker = false }
        )
    }
}

@Composable
private fun SettingsMainMenu(
    guardrailSettings: RiskGuardrailSettings,
    scalpRiskPercent: Double,
    scalpLeverage: Double,
    scalpRuleCount: Int,
    defaultMakerFeePct: Double,
    defaultTakerFeePct: Double,
    aiCoachStyle: String,
    sessionTimezone: String,
    accountCount: Int,
    strategyCount: Int,
    tagCount: Int,
    appPreferences: AppPreferences,
    isPrivacyMode: Boolean,
    appLockEnabled: Boolean,
    authUser: AuthUserState,
    isAuthLoading: Boolean,
    cloudSyncState: CloudSyncUiState,
    autoCloudSyncEnabled: Boolean,
    lastCloudSyncMillis: Long,
    storageSummary: LocalStorageSummary,
    onBack: () -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
    onOpenCapitalManager: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onRequestSignOut: () -> Unit,
    onSetAutoCloudSync: (Boolean) -> Unit,
    onSyncToCloudNow: () -> Unit,
    onRequestRestoreCloud: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onOpenTimezonePicker: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleCompactDensity: (Boolean) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit
) {
    val colors = LocalTradingColors.current
    val riskSummary = remember(guardrailSettings) {
        val riskStr = AnalyticsEngine.formatLimitNumber(guardrailSettings.defaultRiskPercent)
        val dailyLossStr = AnalyticsEngine.formatLimitNumber(guardrailSettings.dailyLossLimitPct)
        val dailyProfitStr = AnalyticsEngine.formatLimitNumber(guardrailSettings.dailyProfitLimitPct)
        val dailyCap = if (dailyLossStr == dailyProfitStr) "±$dailyLossStr%" else "-$dailyLossStr/+$dailyProfitStr%"
        "$riskStr% risk · $dailyCap daily · ${guardrailSettings.cooldownHoursAfterLosses}h cool-down"
    }
    val scalpSummary = remember(scalpRiskPercent, scalpLeverage, scalpRuleCount) {
        val rStr = AnalyticsEngine.formatLimitNumber(scalpRiskPercent)
        val lStr = AnalyticsEngine.formatLimitNumber(scalpLeverage)
        val ruleWord = if (scalpRuleCount == 1) "rule" else "rules"
        "$rStr% risk · ${lStr}x · $scalpRuleCount $ruleWord"
    }
    val feeSummary = remember(defaultMakerFeePct, defaultTakerFeePct) {
        "Maker ${formatFeePercent(defaultMakerFeePct)}% · Taker ${formatFeePercent(defaultTakerFeePct)}%"
    }
    val tagsStrategiesSummary = remember(strategyCount, tagCount) {
        val stratWord = if (strategyCount == 1) "strategy" else "strategies"
        val tagWord = if (tagCount == 1) "tag" else "tags"
        "$strategyCount $stratWord · $tagCount $tagWord"
    }
    val coachStyleLabel = remember(aiCoachStyle) {
        when (AiTradeCoachService.normalizeCoachStyle(aiCoachStyle)) {
            AiTradeCoachService.COACH_STYLE_STRICT -> "Strict"
            AiTradeCoachService.COACH_STYLE_CONCISE -> "Concise"
            else -> "Balanced"
        }
    }
    val languagePillLabel = if (appPreferences.appLanguage == "ID") "Indonesia" else "English"
    val currencyPillLabel = when (appPreferences.displayCurrency) {
        "USDT" -> "USDT"
        "IDR" -> "IDR (Rp)"
        else -> "USD ($)"
    }
    val timezonePillLabel = remember(sessionTimezone) {
        Formatters.sessionTimezoneDisplayLabel(sessionTimezone)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsTopHeader(
            title = "Settings",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Google Account Profile & Cloud Sync Bento Card (above TRADING & AI)
            SettingsGoogleProfileCard(
                authUser = authUser,
                isAuthLoading = isAuthLoading,
                cloudSyncState = cloudSyncState,
                autoCloudSyncEnabled = autoCloudSyncEnabled,
                lastCloudSyncMillis = lastCloudSyncMillis,
                onSignInWithGoogle = onSignInWithGoogle,
                onRequestSignOut = onRequestSignOut,
                onSetAutoCloudSync = onSetAutoCloudSync,
                onSyncToCloudNow = onSyncToCloudNow,
                onRequestRestoreCloud = onRequestRestoreCloud
            )

            // Section 1: TRADING & AI
            SettingsSectionBlock(title = "TRADING & AI") {
                SettingsMenuRow(
                    icon = Icons.Default.Shield,
                    title = "Risk Limit",
                    subtitle = riskSummary,
                    onClick = { onNavigate(SettingsRoute.GUARDRAILS) },
                    testTag = "settings_row_guardrails"
                )
                SettingsRowDivider()
                SettingsMenuRow(
                    icon = Icons.Default.Bolt,
                    title = "Scalp Settings",
                    subtitle = scalpSummary,
                    onClick = { onNavigate(SettingsRoute.SCALP) },
                    testTag = "settings_row_scalp"
                )
                SettingsRowDivider()
                SettingsMenuRow(
                    icon = Icons.Default.Percent,
                    title = "Default Fees",
                    subtitle = feeSummary,
                    onClick = { onNavigate(SettingsRoute.FEES) },
                    testTag = "settings_row_default_fees"
                )
                SettingsRowDivider()
                SettingsMenuRow(
                    icon = Icons.Default.LocalOffer,
                    title = "Tags & Strategies",
                    subtitle = tagsStrategiesSummary,
                    onClick = { onNavigate(SettingsRoute.TAGS_STRATEGIES) },
                    testTag = "settings_row_tags_strategies"
                )
                SettingsRowDivider()
                SettingsMenuRow(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "Accounts & Capital",
                    subtitle = "$accountCount ${if (accountCount == 1) "account" else "accounts"} · Balances, deposits & withdrawals",
                    onClick = onOpenCapitalManager,
                    testTag = "settings_row_accounts_capital"
                )
                SettingsRowDivider()
                SettingsMenuRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "AI Coach & Capital",
                    subtitle = "$coachStyleLabel Coach · API Key & Capital",
                    onClick = { onNavigate(SettingsRoute.AI_CAPITAL) },
                    testTag = "settings_row_ai_capital"
                )
            }

            // Section 2: PREFERENCES
            SettingsSectionBlock(title = "PREFERENCES") {
                SettingsValuePillRow(
                    icon = Icons.Default.Language,
                    title = "Language",
                    valueLabel = languagePillLabel,
                    onClick = onOpenLanguagePicker,
                    testTag = "settings_row_language"
                )
                SettingsRowDivider()
                SettingsValuePillRow(
                    icon = Icons.Default.AttachMoney,
                    title = "Currency",
                    valueLabel = currencyPillLabel,
                    onClick = onOpenCurrencyPicker,
                    testTag = "settings_row_currency"
                )
                SettingsRowDivider()
                SettingsValuePillRow(
                    icon = Icons.Default.Schedule,
                    title = "Session Timezone",
                    valueLabel = timezonePillLabel,
                    onClick = onOpenTimezonePicker,
                    testTag = "settings_row_session_timezone"
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    icon = Icons.Default.Lock,
                    title = "App Lock",
                    subtitle = "Require fingerprint or device PIN",
                    checked = appLockEnabled,
                    onCheckedChange = onToggleAppLock,
                    testTag = "settings_app_lock_switch"
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    icon = if (isPrivacyMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    title = "Privacy Mode",
                    subtitle = "Hide balances & PnL amounts",
                    checked = isPrivacyMode,
                    onCheckedChange = onTogglePrivacyMode,
                    testTag = "settings_privacy_mode_switch"
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    icon = Icons.Default.Vibration,
                    title = "Haptic Feedback",
                    checked = appPreferences.hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    testTag = "settings_haptics_switch"
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    icon = Icons.Default.AspectRatio,
                    title = "Compact Display (440dp)",
                    checked = appPreferences.compactDensityEnabled,
                    onCheckedChange = onToggleCompactDensity,
                    testTag = "settings_compact_density_switch"
                )
            }

            // Section 3: DATA & STORAGE
            val storageSubtitle = remember(storageSummary) {
                val tradeWord = if (storageSummary.totalTradesCount == 1) "trade" else "trades"
                "${storageSummary.totalTradesCount} $tradeWord · ${BackupManager.formatStorageBytes(storageSummary.totalBytes)}"
            }
            SettingsSectionBlock(title = "DATA & STORAGE") {
                SettingsMenuRow(
                    icon = Icons.Default.CloudDone,
                    title = "Backup & Restore",
                    subtitle = "Full ZIP with screenshots, JSON & CSV",
                    onClick = { onNavigate(SettingsRoute.BACKUP) },
                    testTag = "settings_row_backup"
                )
                SettingsRowDivider()
                SettingsMenuRow(
                    icon = Icons.Default.Storage,
                    title = "Storage & Clean-Up",
                    subtitle = storageSubtitle,
                    onClick = { onNavigate(SettingsRoute.STORAGE) },
                    testTag = "settings_row_storage"
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = "TradeLedger · Obsidian Edition",
                style = MonoTypography.Tiny.copy(letterSpacing = 0.6.sp),
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            )
        }
    }
}

@Composable
private fun SettingsGoogleProfileCard(
    authUser: AuthUserState,
    isAuthLoading: Boolean,
    cloudSyncState: CloudSyncUiState,
    autoCloudSyncEnabled: Boolean,
    lastCloudSyncMillis: Long,
    onSignInWithGoogle: () -> Unit,
    onRequestSignOut: () -> Unit,
    onSetAutoCloudSync: (Boolean) -> Unit,
    onSyncToCloudNow: () -> Unit,
    onRequestRestoreCloud: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    TradingCard(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.testTag("settings_google_profile_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (authUser.isSignedIn && !authUser.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = authUser.photoUrl,
                    contentDescription = authUser.displayName.ifBlank { "Google profile photo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                )
            } else {
                val initial = authUser.displayName.firstOrNull()?.uppercase()
                    ?: authUser.email.firstOrNull()?.uppercase()
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (authUser.isSignedIn && !initial.isNullOrBlank()) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Google account",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (authUser.isSignedIn) {
                        authUser.displayName.ifBlank { "Google Account" }
                    } else {
                        "Sign in with Google"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (authUser.isSignedIn) {
                        authUser.email.ifBlank { "Signed in" }
                    } else {
                        "Enable automatic cloud backup & sync"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (authUser.isSignedIn) {
                Surface(
                    onClick = onRequestSignOut,
                    enabled = !isAuthLoading,
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(0.8.dp, colors.border),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("settings_google_sign_out_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sign Out",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onSignInWithGoogle,
                    enabled = !isAuthLoading,
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF5F5F7),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("settings_google_sign_in_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = Color(0xFF0A0A0C),
                                strokeWidth = 1.8.dp
                            )
                        } else {
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0A0A0C),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (authUser.isSignedIn) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.65f))
            Spacer(Modifier.height(10.dp))

            CloudSyncControlsBody(
                cloudSyncState = cloudSyncState,
                autoCloudSyncEnabled = autoCloudSyncEnabled,
                lastCloudSyncMillis = lastCloudSyncMillis,
                onSetAutoCloudSync = { enabled ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSetAutoCloudSync(enabled)
                },
                onSyncToCloudNow = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSyncToCloudNow()
                },
                onRequestRestoreCloud = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRequestRestoreCloud()
                },
                tagPrefix = "profile"
            )
        }
    }
}

@Composable
private fun CloudSyncControlsBody(
    cloudSyncState: CloudSyncUiState,
    autoCloudSyncEnabled: Boolean,
    lastCloudSyncMillis: Long,
    onSetAutoCloudSync: (Boolean) -> Unit,
    onSyncToCloudNow: () -> Unit,
    onRequestRestoreCloud: () -> Unit,
    tagPrefix: String
) {
    val colors = LocalTradingColors.current
    val isSyncing = cloudSyncState is CloudSyncUiState.Syncing
    val effectiveLastSynced = when (cloudSyncState) {
        is CloudSyncUiState.Success -> maxOf(cloudSyncState.lastSyncedMillis, lastCloudSyncMillis)
        else -> lastCloudSyncMillis
    }
    val statusText = when (cloudSyncState) {
        is CloudSyncUiState.Syncing -> "Syncing with cloud..."
        is CloudSyncUiState.Error -> cloudSyncState.message
        else -> if (effectiveLastSynced > 0L) {
            "Synced · ${Formatters.formatDateTime(effectiveLastSynced)}"
        } else {
            "Not synced yet"
        }
    }
    val statusColor = when (cloudSyncState) {
        is CloudSyncUiState.Error -> colors.loss
        is CloudSyncUiState.Syncing -> colors.textPrimary
        else -> if (effectiveLastSynced > 0L) colors.profit else colors.textMuted
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = colors.textPrimary,
                    strokeWidth = 1.8.dp
                )
            } else {
                Icon(
                    imageVector = if (effectiveLastSynced > 0L && cloudSyncState !is CloudSyncUiState.Error) {
                        Icons.Default.CloudDone
                    } else {
                        Icons.Default.CloudSync
                    },
                    contentDescription = "Cloud sync status",
                    tint = statusColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = statusColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto Cloud Sync",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Automatically backs up changes in the background",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = autoCloudSyncEnabled,
                onCheckedChange = onSetAutoCloudSync,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF0A0A0C),
                    checkedTrackColor = Color(0xFFF5F5F7),
                    uncheckedThumbColor = colors.textSecondary,
                    uncheckedTrackColor = colors.surfaceElevated,
                    uncheckedBorderColor = colors.border
                ),
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = 0.84f
                        scaleY = 0.84f
                    }
                    .testTag("${tagPrefix}_auto_cloud_sync_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSyncToCloudNow,
                enabled = !isSyncing,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF5F5F7),
                    contentColor = Color(0xFF0A0A0C),
                    disabledContainerColor = colors.surfaceElevated,
                    disabledContentColor = colors.textMuted
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("${tagPrefix}_sync_now_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isSyncing) "Syncing..." else "Sync Now",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onRequestRestoreCloud,
                enabled = !isSyncing,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, colors.border),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("${tagPrefix}_restore_cloud_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Restore Cloud",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SettingsGuardrailsSubScreen(
    guardrailSettings: RiskGuardrailSettings,
    lastRiskLimitSavedAtMillis: Long,
    onSave: (RiskGuardrailSettings) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current

    val lockEndMillis = if (lastRiskLimitSavedAtMillis > 0L) {
        lastRiskLimitSavedAtMillis + AnalyticsEngine.RISK_LIMIT_EDIT_LOCK_MILLIS
    } else {
        0L
    }
    var isEditLocked by remember(lastRiskLimitSavedAtMillis) {
        mutableStateOf(AnalyticsEngine.isRiskLimitEditLocked(lastRiskLimitSavedAtMillis))
    }

    var defaultRiskText by remember(guardrailSettings) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(guardrailSettings.defaultRiskPercent))
    }
    var dailyLossText by remember(guardrailSettings) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(guardrailSettings.dailyLossLimitPct))
    }
    var dailyProfitText by remember(guardrailSettings) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(guardrailSettings.dailyProfitLimitPct))
    }
    var weeklyLossText by remember(guardrailSettings) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(guardrailSettings.weeklyLossLimitPct))
    }
    var weeklyProfitText by remember(guardrailSettings) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(guardrailSettings.weeklyProfitLimitPct))
    }
    var maxActiveFuturesText by remember(guardrailSettings) {
        mutableStateOf(guardrailSettings.maxActiveFutures.toString())
    }
    var maxTradesPerDayText by remember(guardrailSettings) {
        mutableStateOf(guardrailSettings.maxTradesPerDay.toString())
    }
    var cooldownHoursText by remember(guardrailSettings) {
        mutableStateOf(guardrailSettings.cooldownHoursAfterLosses.toString())
    }
    var consecutiveLossesText by remember(guardrailSettings) {
        mutableStateOf(guardrailSettings.consecutiveLossesForCooldown.toString())
    }
    var pendingSaveSettings by remember { mutableStateOf<RiskGuardrailSettings?>(null) }
    var pendingSaveIsDefaults by remember { mutableStateOf(false) }

    BackHandler(enabled = pendingSaveSettings != null) {
        pendingSaveSettings = null
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsBorderlessBackRow(onBack = onBack)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = viewportHeight)
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isEditLocked) {
                            RiskLimitLockBanner(
                                lockEndMillis = lockEndMillis,
                                onLockExpired = { isEditLocked = false }
                            )
                            Spacer(Modifier.height(18.dp))
                        }

                        Text(
                            text = "Risk Limit",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Customize default risk, daily/weekly caps & cool-down timer",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = colors.textSecondary
                        )

                        Spacer(Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            SettingsLabeledNumberField(
                                label = "Default Risk",
                                value = defaultRiskText,
                                onValueChange = { defaultRiskText = it },
                                suffix = "%",
                                keyboardType = KeyboardType.Decimal,
                                enabled = !isEditLocked,
                                testTag = "guardrail_default_risk_input",
                                modifier = Modifier.weight(1f)
                            )
                            SettingsLabeledNumberField(
                                label = "Max Trades / Day",
                                value = maxTradesPerDayText,
                                onValueChange = { maxTradesPerDayText = it },
                                keyboardType = KeyboardType.Number,
                                enabled = !isEditLocked,
                                testTag = "guardrail_max_trades_day_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            SettingsLabeledNumberField(
                                label = "Daily Max Loss",
                                value = dailyLossText,
                                onValueChange = { dailyLossText = it },
                                suffix = "%",
                                keyboardType = KeyboardType.Decimal,
                                enabled = !isEditLocked,
                                testTag = "guardrail_daily_loss_input",
                                modifier = Modifier.weight(1f)
                            )
                            SettingsLabeledNumberField(
                                label = "Daily Max Profit",
                                value = dailyProfitText,
                                onValueChange = { dailyProfitText = it },
                                suffix = "%",
                                keyboardType = KeyboardType.Decimal,
                                enabled = !isEditLocked,
                                testTag = "guardrail_daily_profit_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            SettingsLabeledNumberField(
                                label = "Weekly Max Loss",
                                value = weeklyLossText,
                                onValueChange = { weeklyLossText = it },
                                suffix = "%",
                                keyboardType = KeyboardType.Decimal,
                                enabled = !isEditLocked,
                                testTag = "guardrail_weekly_loss_input",
                                modifier = Modifier.weight(1f)
                            )
                            SettingsLabeledNumberField(
                                label = "Weekly Max Profit",
                                value = weeklyProfitText,
                                onValueChange = { weeklyProfitText = it },
                                suffix = "%",
                                keyboardType = KeyboardType.Decimal,
                                enabled = !isEditLocked,
                                testTag = "guardrail_weekly_profit_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            SettingsLabeledNumberField(
                                label = "Max Active Futures",
                                value = maxActiveFuturesText,
                                onValueChange = { maxActiveFuturesText = it },
                                keyboardType = KeyboardType.Number,
                                enabled = !isEditLocked,
                                testTag = "guardrail_max_active_futures_input",
                                modifier = Modifier.weight(1f)
                            )
                            SettingsLabeledNumberField(
                                label = "Cool-Down Duration",
                                value = cooldownHoursText,
                                onValueChange = { cooldownHoursText = it },
                                suffix = "hrs",
                                keyboardType = KeyboardType.Number,
                                enabled = !isEditLocked,
                                testTag = "guardrail_cooldown_hours_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        SettingsLabeledNumberField(
                            label = "Consecutive Losses for Cool-Down",
                            value = consecutiveLossesText,
                            onValueChange = { consecutiveLossesText = it },
                            suffix = "losses",
                            keyboardType = KeyboardType.Number,
                            enabled = !isEditLocked,
                            testTag = "guardrail_consecutive_losses_input",
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.align(Alignment.End),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    pendingSaveIsDefaults = true
                                    pendingSaveSettings = RiskGuardrailSettings()
                                },
                                enabled = !isEditLocked,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 46.dp)
                                    .graphicsLayer { alpha = if (isEditLocked) 0.45f else 1f }
                                    .testTag("reset_guardrail_settings_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = if (isEditLocked) colors.textMuted else colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Defaults",
                                    color = if (isEditLocked) colors.textMuted else colors.textSecondary,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    val updated = RiskGuardrailSettings(
                                        defaultRiskPercent = (defaultRiskText.toDoubleOrNull() ?: guardrailSettings.defaultRiskPercent).coerceIn(0.1, 100.0),
                                        dailyLossLimitPct = (dailyLossText.toDoubleOrNull() ?: guardrailSettings.dailyLossLimitPct).coerceIn(0.1, 100.0),
                                        dailyProfitLimitPct = (dailyProfitText.toDoubleOrNull() ?: guardrailSettings.dailyProfitLimitPct).coerceIn(0.1, 1000.0),
                                        weeklyLossLimitPct = (weeklyLossText.toDoubleOrNull() ?: guardrailSettings.weeklyLossLimitPct).coerceIn(0.1, 100.0),
                                        weeklyProfitLimitPct = (weeklyProfitText.toDoubleOrNull() ?: guardrailSettings.weeklyProfitLimitPct).coerceIn(0.1, 1000.0),
                                        maxActiveFutures = (maxActiveFuturesText.toIntOrNull() ?: guardrailSettings.maxActiveFutures).coerceAtLeast(1),
                                        maxTradesPerDay = (maxTradesPerDayText.toIntOrNull() ?: guardrailSettings.maxTradesPerDay).coerceAtLeast(1),
                                        cooldownHoursAfterLosses = (cooldownHoursText.toIntOrNull() ?: guardrailSettings.cooldownHoursAfterLosses).coerceAtLeast(0),
                                        consecutiveLossesForCooldown = (consecutiveLossesText.toIntOrNull() ?: guardrailSettings.consecutiveLossesForCooldown).coerceAtLeast(1)
                                    )
                                    pendingSaveIsDefaults = false
                                    pendingSaveSettings = updated
                                },
                                enabled = !isEditLocked,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 46.dp)
                                    .graphicsLayer { alpha = if (isEditLocked) 0.45f else 1f }
                                    .testTag("save_guardrail_settings_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = colors.onAccent,
                                    disabledContainerColor = colors.surfaceElevated,
                                    disabledContentColor = colors.textMuted
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (isEditLocked) "Locked (24h)" else "Save",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Centered Obsidian Bento Confirmation Overlay before committing 24h lock
        AnimatedVisibility(
            visible = pendingSaveSettings != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            val backdropInteraction = remember { MutableInteractionSource() }
            val cardInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = backdropInteraction,
                        indication = null
                    ) { pendingSaveSettings = null }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 330.dp)
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null
                        ) {}
                        .testTag("confirm_risk_limit_save_dialog"),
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.goldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = colors.gold,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = "Lock Risk Limit for 24h?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "After saving, these Risk Limit values will be locked and cannot be edited for 24 hours. Are you sure?",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = colors.textSecondary
                        )

                        Spacer(Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { pendingSaveSettings = null },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("cancel_risk_limit_save_button")
                            ) {
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = {
                                    val confirmed = pendingSaveSettings
                                    if (confirmed != null) {
                                        if (pendingSaveIsDefaults) {
                                            defaultRiskText = AnalyticsEngine.formatLimitNumber(confirmed.defaultRiskPercent)
                                            dailyLossText = AnalyticsEngine.formatLimitNumber(confirmed.dailyLossLimitPct)
                                            dailyProfitText = AnalyticsEngine.formatLimitNumber(confirmed.dailyProfitLimitPct)
                                            weeklyLossText = AnalyticsEngine.formatLimitNumber(confirmed.weeklyLossLimitPct)
                                            weeklyProfitText = AnalyticsEngine.formatLimitNumber(confirmed.weeklyProfitLimitPct)
                                            maxActiveFuturesText = confirmed.maxActiveFutures.toString()
                                            maxTradesPerDayText = confirmed.maxTradesPerDay.toString()
                                            cooldownHoursText = confirmed.cooldownHoursAfterLosses.toString()
                                            consecutiveLossesText = confirmed.consecutiveLossesForCooldown.toString()
                                        }
                                        pendingSaveSettings = null
                                        onSave(confirmed)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF5F5F7),
                                    contentColor = Color(0xFF0A0A0C)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(40.dp)
                                    .testTag("confirm_risk_limit_save_button")
                            ) {
                                Text(
                                    text = "Confirm Save",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun RiskLimitLockBanner(
    lockEndMillis: Long,
    onLockExpired: () -> Unit
) {
    val colors = LocalTradingColors.current
    var remainingMs by remember(lockEndMillis) {
        mutableLongStateOf((lockEndMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(lockEndMillis) {
        while (true) {
            val remaining = (lockEndMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMs = remaining
            if (remaining <= 0L) {
                onLockExpired()
                break
            }
            delay(1000L)
        }
    }

    val totalLockMs = AnalyticsEngine.RISK_LIMIT_EDIT_LOCK_MILLIS.toFloat().coerceAtLeast(1f)
    val elapsedProgress = ((totalLockMs - remainingMs.toFloat()) / totalLockMs).coerceIn(0f, 1f)
    val countdownText = AnalyticsEngine.formatCooldownRemaining(remainingMs)
    val unlockLabel = remember(lockEndMillis) {
        "Unlocks ${Formatters.formatDateTime(lockEndMillis)}"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_limit_edit_lock_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(0.8.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.goldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Risk Limit locked",
                        tint = colors.gold,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Locked for 24h",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = unlockLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = countdownText,
                    style = MonoTypography.Small.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.testTag("risk_limit_lock_countdown_text")
                )
            }

            LinearProgressIndicator(
                progress = { elapsedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = colors.gold,
                trackColor = colors.background.copy(alpha = 0.7f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SettingsScalpSubScreen(
    scalpRiskPercent: Double,
    scalpLeverage: Double,
    scalpChecklistItems: List<String>,
    onSave: (Double, Double) -> Unit,
    onSaveChecklist: (List<String>, String?) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var riskText by remember(scalpRiskPercent) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(scalpRiskPercent))
    }
    var leverageText by remember(scalpLeverage) {
        mutableStateOf(AnalyticsEngine.formatLimitNumber(scalpLeverage))
    }
    var newRuleText by remember { mutableStateOf("") }
    var editingRuleIndex by remember { mutableStateOf<Int?>(null) }
    var editingRuleDraft by remember { mutableStateOf("") }

    BackHandler(enabled = editingRuleIndex != null) {
        editingRuleIndex = null
    }

    fun submitNewRule() {
        val cleaned = newRuleText.trim()
        if (cleaned.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSaveChecklist(scalpChecklistItems + cleaned, "Scalp rule \"$cleaned\" added")
            newRuleText = ""
        }
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsBorderlessBackRow(onBack = onBack)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = viewportHeight)
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Scalp Settings",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Default risk per trade & leverage used automatically in ScalpTrade",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = colors.textSecondary
                        )

                        Spacer(Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            SettingsLabeledNumberField(
                                label = "Scalp Risk / Trade",
                                value = riskText,
                                onValueChange = { riskText = it },
                                suffix = "%",
                                keyboardType = KeyboardType.Decimal,
                                testTag = "scalp_risk_percent_input",
                                modifier = Modifier.weight(1f)
                            )
                            SettingsLabeledNumberField(
                                label = "Scalp Leverage",
                                value = leverageText,
                                onValueChange = { leverageText = it },
                                suffix = "x",
                                keyboardType = KeyboardType.Decimal,
                                testTag = "scalp_leverage_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(22.dp))
                        HorizontalDivider(thickness = 0.6.dp, color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(20.dp))

                        // Borderless Pre-Scalp Checklist Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pre_scalp_checklist_settings_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pre-Scalp Checklist",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Rules shown in ScalpTrade before entry",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = colors.textSecondary,
                                        maxLines = 2
                                    )
                                }
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onSaveChecklist(
                                            PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS,
                                            "Pre-Scalp Checklist reset to defaults"
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF16161B),
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 32.dp)
                                        .testTag("reset_scalp_checklist_defaults_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Defaults",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            val canDelete = scalpChecklistItems.size > 1
                            Column(modifier = Modifier.fillMaxWidth()) {
                                scalpChecklistItems.forEachIndexed { idx, ruleLabel ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .testTag("scalp_checklist_item_row_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textMuted
                                        )
                                        Text(
                                            text = ruleLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                editingRuleIndex = idx
                                                editingRuleDraft = ruleLabel
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("edit_scalp_rule_button_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit $ruleLabel",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (canDelete) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val updated = scalpChecklistItems.toMutableList().apply {
                                                        removeAt(idx)
                                                    }
                                                    onSaveChecklist(updated, "Scalp rule \"$ruleLabel\" removed")
                                                }
                                            },
                                            enabled = canDelete,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("delete_scalp_rule_button_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete $ruleLabel",
                                                tint = if (canDelete) colors.loss.copy(alpha = 0.85f) else colors.textMuted.copy(alpha = 0.35f),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    if (idx < scalpChecklistItems.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = Color.White.copy(alpha = 0.08f)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newRuleText,
                                    onValueChange = { newRuleText = it },
                                    placeholder = {
                                        Text(
                                            text = "Add scalp rule...",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                            color = colors.textMuted
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFF16161B),
                                        unfocusedContainerColor = Color(0xFF16161B),
                                        focusedBorderColor = colors.gold.copy(alpha = 0.75f),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary,
                                        cursorColor = colors.gold
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { submitNewRule() }),
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_scalp_rule_input")
                                )
                                Button(
                                    onClick = { submitNewRule() },
                                    enabled = newRuleText.trim().isNotEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFF5F5F7),
                                        contentColor = Color(0xFF0A0A0C),
                                        disabledContainerColor = Color(0xFF16161B),
                                        disabledContentColor = colors.textMuted
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("add_scalp_rule_button")
                                ) {
                                    Text(
                                        text = "+ Add",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.align(Alignment.End),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    riskText = "1"
                                    leverageText = "50"
                                    onSave(1.0, 50.0)
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 46.dp)
                                    .testTag("reset_scalp_settings_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Defaults", color = colors.textSecondary, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    val parsedRisk = (riskText.trim().replace(",", ".").toDoubleOrNull() ?: scalpRiskPercent)
                                        .coerceIn(0.1, 100.0)
                                    val parsedLev = (leverageText.trim().replace(",", ".").toDoubleOrNull() ?: scalpLeverage)
                                        .coerceIn(1.0, 200.0)
                                    riskText = AnalyticsEngine.formatLimitNumber(parsedRisk)
                                    leverageText = AnalyticsEngine.formatLimitNumber(parsedLev)
                                    onSave(parsedRisk, parsedLev)
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 46.dp)
                                    .testTag("save_scalp_settings_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Compact Obsidian Bento Overlay for Editing a Pre-Scalp Checklist Rule
        AnimatedVisibility(
            visible = editingRuleIndex != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val backdropInteraction = remember { MutableInteractionSource() }
            val cardInteraction = remember { MutableInteractionSource() }
            val activeIdx = editingRuleIndex
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = backdropInteraction,
                        indication = null
                    ) { editingRuleIndex = null }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 330.dp)
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null
                        ) {}
                        .testTag("edit_scalp_rule_dialog"),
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Edit Scalp Rule",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        OutlinedTextField(
                            value = editingRuleDraft,
                            onValueChange = { editingRuleDraft = it },
                            placeholder = { Text("Rule name...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val cleaned = editingRuleDraft.trim()
                                    if (activeIdx != null && activeIdx in scalpChecklistItems.indices && cleaned.isNotEmpty()) {
                                        val updated = scalpChecklistItems.toMutableList().apply {
                                            this[activeIdx] = cleaned
                                        }
                                        onSaveChecklist(updated, "Scalp rule updated")
                                        editingRuleIndex = null
                                    }
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_scalp_rule_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    editingRuleIndex = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("cancel_edit_scalp_rule_button")
                            ) {
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = {
                                    val cleaned = editingRuleDraft.trim()
                                    if (activeIdx != null && activeIdx in scalpChecklistItems.indices && cleaned.isNotEmpty()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val updated = scalpChecklistItems.toMutableList().apply {
                                            this[activeIdx] = cleaned
                                        }
                                        onSaveChecklist(updated, "Scalp rule updated")
                                        editingRuleIndex = null
                                    }
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                },
                                enabled = editingRuleDraft.trim().isNotEmpty(),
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
                                    .testTag("confirm_edit_scalp_rule_button")
                            ) {
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
private fun SettingsDefaultFeesSubScreen(
    defaultMakerFeePct: Double,
    defaultTakerFeePct: Double,
    autoFillFeeOnClose: Boolean,
    onSave: (Double, Double, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var makerText by remember(defaultMakerFeePct) {
        mutableStateOf(formatFeePercent(defaultMakerFeePct))
    }
    var takerText by remember(defaultTakerFeePct) {
        mutableStateOf(formatFeePercent(defaultTakerFeePct))
    }
    var autoFillEnabled by remember(autoFillFeeOnClose) {
        mutableStateOf(autoFillFeeOnClose)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
            .testTag("settings_default_fees_subscreen")
    ) {
        SettingsBorderlessBackRow(onBack = onBack)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Default Fees",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Used to estimate round-trip fees when closing or scaling out positions",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        SettingsLabeledNumberField(
                            label = "Maker Fee",
                            value = makerText,
                            onValueChange = { makerText = it },
                            suffix = "%",
                            keyboardType = KeyboardType.Decimal,
                            testTag = "fee_maker_input",
                            modifier = Modifier.weight(1f)
                        )
                        SettingsLabeledNumberField(
                            label = "Taker Fee",
                            value = takerText,
                            onValueChange = { takerText = it },
                            suffix = "%",
                            keyboardType = KeyboardType.Decimal,
                            testTag = "fee_taker_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(thickness = 0.6.dp, color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                autoFillEnabled = !autoFillEnabled
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Auto-fill fee on Quick Close / Partial TP",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                maxLines = 2
                            )
                            Text(
                                text = "Pre-fills estimated round-trip taker fee (editable)",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                                maxLines = 2
                            )
                        }
                        Switch(
                            checked = autoFillEnabled,
                            onCheckedChange = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                autoFillEnabled = it
                            },
                            modifier = Modifier.testTag("fee_autofill_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.gold,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = Color(0xFF16161B),
                                uncheckedBorderColor = Color.White.copy(alpha = 0.14f)
                            )
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                makerText = formatFeePercent(0.02)
                                takerText = formatFeePercent(0.05)
                                autoFillEnabled = true
                                onSave(0.02, 0.05, true)
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("reset_fee_settings_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Defaults", color = colors.textSecondary, maxLines = 1)
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                val parsedMaker = (makerText.trim().replace(",", ".").toDoubleOrNull() ?: defaultMakerFeePct)
                                    .coerceIn(0.0, 5.0)
                                val parsedTaker = (takerText.trim().replace(",", ".").toDoubleOrNull() ?: defaultTakerFeePct)
                                    .coerceIn(0.0, 5.0)
                                makerText = formatFeePercent(parsedMaker)
                                takerText = formatFeePercent(parsedTaker)
                                onSave(parsedMaker, parsedTaker, autoFillEnabled)
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("save_fee_settings_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTagsStrategiesSubScreen(
    strategies: List<StrategyEntity>,
    tradeTags: List<TradeTagEntity>,
    onAddStrategy: (String) -> Unit,
    onDeleteStrategy: (StrategyEntity) -> Unit,
    onAddTradeTag: (String) -> Unit,
    onDeleteTradeTag: (TradeTagEntity) -> Unit,
    onOpenStrategyPlaybook: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var newStrategyText by remember { mutableStateOf("") }
    var newTagText by remember { mutableStateOf("") }

    val borderDividerColor = Color.White.copy(alpha = 0.08f)
    val inputBg = Color(0xFF16161B)
    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = inputBg,
        unfocusedContainerColor = inputBg,
        focusedBorderColor = colors.gold.copy(alpha = 0.75f),
        unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.gold
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
            .testTag("settings_tags_strategies_subscreen")
    ) {
        SettingsBorderlessBackRow(onBack = onBack)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Tags & Strategies",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Manage setup playbooks, strategies & custom trade tags",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = colors.textSecondary
                    )

                    if (onOpenStrategyPlaybook != null) {
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(inputBg)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenStrategyPlaybook()
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("settings_open_strategy_playbook_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Open Strategy Playbook",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Review setup rules, confluences & execution criteria",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = colors.textSecondary,
                                    maxLines = 2
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 1: Strategies
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Strategies",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Used across trade entry forms & Recap strategy analytics",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                                maxLines = 2
                            )
                        }
                        Text(
                            text = "${strategies.size}",
                            style = MonoTypography.Medium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.gold
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newStrategyText,
                            onValueChange = { newStrategyText = it },
                            placeholder = {
                                Text(
                                    text = "New strategy name...",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                    color = colors.textMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = inputColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val cleaned = newStrategyText.trim()
                                    if (cleaned.isNotEmpty()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddStrategy(cleaned)
                                        newStrategyText = ""
                                    }
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_add_strategy_input")
                        )
                        Button(
                            onClick = {
                                val cleaned = newStrategyText.trim()
                                if (cleaned.isNotEmpty()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddStrategy(cleaned)
                                    newStrategyText = ""
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            },
                            enabled = newStrategyText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.onAccent,
                                disabledContainerColor = inputBg,
                                disabledContentColor = colors.textMuted
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("settings_add_strategy_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val canDeleteStrategy = strategies.size > 1
                    Column(modifier = Modifier.fillMaxWidth()) {
                        strategies.forEachIndexed { idx, strategy ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strategy.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDeleteStrategy(strategy)
                                    },
                                    enabled = canDeleteStrategy,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_strategy_${strategy.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete strategy ${strategy.name}",
                                        tint = if (canDeleteStrategy) colors.loss else colors.textMuted.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < strategies.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                            }
                        }
                    }

                    if (!canDeleteStrategy && strategies.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "At least one strategy must remain active.",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp),
                            color = colors.textMuted
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 2: Custom Tags
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Tags",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Add new tags or remove unused ones from your tag library",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                                maxLines = 2
                            )
                        }
                        Text(
                            text = "${tradeTags.size}",
                            style = MonoTypography.Medium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.gold
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newTagText,
                            onValueChange = { newTagText = it },
                            placeholder = {
                                Text(
                                    text = "New custom tag...",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                    color = colors.textMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = inputColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val cleaned = newTagText.trim()
                                    if (cleaned.isNotEmpty()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddTradeTag(cleaned)
                                        newTagText = ""
                                    }
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_add_tag_input")
                        )
                        Button(
                            onClick = {
                                val cleaned = newTagText.trim()
                                if (cleaned.isNotEmpty()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddTradeTag(cleaned)
                                    newTagText = ""
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            },
                            enabled = newTagText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.onAccent,
                                disabledContainerColor = inputBg,
                                disabledContentColor = colors.textMuted
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("settings_add_tag_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Tag", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (tradeTags.isEmpty()) {
                        Text(
                            text = "No saved custom tags yet. Add one above.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            tradeTags.forEachIndexed { idx, tag ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "#${tag.name}",
                                        style = MonoTypography.Medium.copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDeleteTradeTag(tag)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_tag_${tag.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete tag ${tag.name}",
                                            tint = colors.loss,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (idx < tradeTags.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAiCapitalSubScreen(
    hasDummyData: Boolean,
    aiCoachStyle: String,
    customGeminiApiKey: String,
    onSaveAiCoachStyle: (String) -> Unit,
    onSaveCustomGeminiApiKey: (String) -> Unit,
    onOpenCapitalManager: () -> Unit,
    onClearDummyData: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var customApiKeyInput by remember(customGeminiApiKey) { mutableStateOf(customGeminiApiKey) }
    var showApiKeyText by remember { mutableStateOf(false) }
    val normalizedStyle = AiTradeCoachService.normalizeCoachStyle(aiCoachStyle)
    val styleDescription = when (normalizedStyle) {
        AiTradeCoachService.COACH_STYLE_STRICT ->
            "Direct, brutally honest critique highlighting discipline & risk mistakes first."
        AiTradeCoachService.COACH_STYLE_CONCISE ->
            "Ultra-short 4–5 punchy bullet points total for fast reading on mobile."
        else ->
            "Objective, constructive coaching balancing core edge and improvements."
    }
    val borderDividerColor = Color.White.copy(alpha = 0.08f)
    val inputBg = Color(0xFF16161B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
    ) {
        SettingsBorderlessBackRow(onBack = onBack)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "AI Coach & Capital",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Configure AI coaching tone, optional API key & capital tools",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(22.dp))

                    // Section 1: AI Coach Style
                    Text(
                        text = "AI Coach Style",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFFD4D4D8)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = styleDescription,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val styleOptions = listOf(
                            AiTradeCoachService.COACH_STYLE_STRICT to "Strict",
                            AiTradeCoachService.COACH_STYLE_BALANCED to "Balanced",
                            AiTradeCoachService.COACH_STYLE_CONCISE to "Concise"
                        )
                        styleOptions.forEach { (styleKey, label) ->
                            val isSelected = normalizedStyle == styleKey
                            Surface(
                                onClick = {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSaveAiCoachStyle(styleKey)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) colors.goldContainer else inputBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.8.dp,
                                    color = if (isSelected) colors.gold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_coach_style_${styleKey.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) colors.gold else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 2: Custom Gemini API Key
                    Text(
                        text = "AI Coach API Key (Optional)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (customGeminiApiKey.isNotBlank()) {
                            "Custom Gemini API key active (overrides default)"
                        } else {
                            "Leave blank to use default GEMINI_API_KEY from Secrets"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary,
                        maxLines = 3
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Custom Gemini API Key",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFFD4D4D8),
                        maxLines = 2
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customApiKeyInput,
                        onValueChange = { customApiKeyInput = it },
                        placeholder = { Text("AIza...", color = colors.textMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputBg,
                            unfocusedContainerColor = inputBg,
                            focusedBorderColor = colors.gold.copy(alpha = 0.75f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.gold
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        visualTransformation = if (showApiKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKeyText = !showApiKeyText },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (showApiKeyText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showApiKeyText) "Hide API key" else "Show API key",
                                    tint = colors.textSecondary
                                )
                            }
                        },
                        textStyle = MonoTypography.Medium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_gemini_api_key_input")
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                customApiKeyInput = ""
                                onSaveCustomGeminiApiKey("")
                            },
                            enabled = customGeminiApiKey.isNotBlank() || customApiKeyInput.isNotBlank(),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("clear_gemini_api_key_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text("Clear", color = colors.textSecondary, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onSaveCustomGeminiApiKey(customApiKeyInput)
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("save_gemini_api_key_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Save API Key",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 3: Accounts & Sample Data
                    Text(
                        text = "Accounts & Sample Data",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Manage starting balances, deposits, withdrawals, or remove sample seed trades.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onOpenCapitalManager,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_open_capital_manager_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = colors.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Manage Accounts & Capital",
                            color = colors.gold,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = onClearDummyData,
                        enabled = hasDummyData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("clear_dummy_data_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.lossContainer,
                            contentColor = colors.loss,
                            disabledContainerColor = inputBg,
                            disabledContentColor = colors.textMuted
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (hasDummyData) "Clear Dummy Data" else "Dummy Data Already Cleared",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsBackupSubScreen(
    authUser: AuthUserState,
    isAuthLoading: Boolean,
    cloudSyncState: CloudSyncUiState,
    autoCloudSyncEnabled: Boolean,
    lastCloudSyncMillis: Long,
    onSignInWithGoogle: () -> Unit,
    onSetAutoCloudSync: (Boolean) -> Unit,
    onSyncToCloudNow: () -> Unit,
    onRequestRestoreCloud: () -> Unit,
    onExportZip: () -> Unit,
    onImportZip: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    val borderDividerColor = Color.White.copy(alpha = 0.08f)

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsBorderlessBackRow(onBack = onBack)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Cloud snapshot sync, portable ZIP archives, JSON & CSV export",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(22.dp))

                    // Section 1: Cloud Sync (Firestore)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_cloud_sync_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Cloud Sync (Firestore)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (authUser.isSignedIn) {
                            Text(
                                text = "Private offline-first journal sync tied to ${authUser.email.ifBlank { "your Google account" }}.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(14.dp))
                            CloudSyncControlsBody(
                                cloudSyncState = cloudSyncState,
                                autoCloudSyncEnabled = autoCloudSyncEnabled,
                                lastCloudSyncMillis = lastCloudSyncMillis,
                                onSetAutoCloudSync = { enabled ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetAutoCloudSync(enabled)
                                },
                                onSyncToCloudNow = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSyncToCloudNow()
                                },
                                onRequestRestoreCloud = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRequestRestoreCloud()
                                },
                                tagPrefix = "backup"
                            )
                        } else {
                            Text(
                                text = "Sign in with Google to back up your journal snapshot to the cloud and restore seamlessly on new devices.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onSignInWithGoogle,
                                enabled = !isAuthLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF5F5F7),
                                    contentColor = Color(0xFF0A0A0C)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 46.dp)
                                    .testTag("backup_sign_in_google_button")
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color(0xFF0A0A0C),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Sign in with Google",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 2: Full Backup with Charts (.zip)
                    Text(
                        text = "Full Backup with Charts (.zip)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Packages your entire database plus all chart screenshots into one portable .zip archive.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onExportZip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("export_zip_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Export Full Backup (.zip)",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onImportZip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("import_zip_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Import Full Backup (.zip)",
                            color = colors.gold,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 3: Data-Only Backup (JSON)
                    Text(
                        text = "Data-Only Backup (JSON)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Exports or restores database records in JSON format without chart image files.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportJson,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("export_json_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Export JSON",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.gold,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("import_json_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Import JSON",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 4: Spreadsheet Backup (CSV)
                    Text(
                        text = "Spreadsheet Backup (CSV)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Export or import trade rows for Excel, Google Sheets, or external analytics tools.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("export_csv_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, tint = colors.profit, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Export CSV",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.profit,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        OutlinedButton(
                            onClick = onImportCsv,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("import_csv_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Import CSV",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsStorageCleanupSubScreen(
    storageSummary: LocalStorageSummary,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onClearUnusedScreenshots: () -> Unit,
    onResetAllData: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    var showResetDialog by remember { mutableStateOf(false) }
    val borderDividerColor = Color.White.copy(alpha = 0.08f)

    LaunchedEffect(Unit) {
        onRefresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
    ) {
        SettingsBorderlessBackRow(onBack = onBack)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Storage & Clean-Up",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRefresh()
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("storage_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh storage usage",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "On-device Room database & chart screenshots",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(22.dp))

                    // Borderless 3-Column Live Storage Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StorageMetricTile(
                            label = "TRADES",
                            value = storageSummary.totalTradesCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StorageMetricTile(
                            label = "CHARTS",
                            value = storageSummary.screenshotFileCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StorageMetricTile(
                            label = "TOTAL SIZE",
                            value = BackupManager.formatStorageBytes(storageSummary.totalBytes),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Database ${BackupManager.formatStorageBytes(storageSummary.databaseBytes)} · Screenshots ${BackupManager.formatStorageBytes(storageSummary.screenshotsBytes)}",
                        style = MonoTypography.Tiny.copy(fontSize = 12.sp),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 2: Orphaned Screenshot Clean-Up
                    Text(
                        text = "Screenshot Clean-Up",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Remove orphaned chart files not linked to any logged trade",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary,
                        maxLines = 2
                    )

                    Spacer(Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearUnusedScreenshots()
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("clear_unused_screenshots_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF16161B),
                            contentColor = colors.textPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = colors.gold,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBusy) "Scanning..." else "Clear Unused Screenshots",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(22.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderDividerColor)
                    Spacer(Modifier.height(20.dp))

                    // Section 3: Danger Zone - Reset All Data
                    Text(
                        text = "Reset All Data",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.loss,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Clears all trades, MTM logs, partial exits, capital transactions, and screenshots. Keeps 1 Main Account, Future/Spot rules, and default strategies.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            showResetDialog = true
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reset_all_data_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.lossContainer,
                            contentColor = colors.loss,
                            disabledContainerColor = Color(0xFF16161B),
                            disabledContentColor = colors.textMuted
                        ),
                        border = BorderStroke(0.8.dp, colors.loss.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Reset All Data",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        ResetAllDataConfirmDialog(
            isBusy = isBusy,
            onConfirmReset = {
                showResetDialog = false
                onResetAllData()
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
private fun StorageMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MonoTypography.Tiny.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp
            ),
            color = Color(0xFFD4D4D8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MonoTypography.Medium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ResetAllDataConfirmDialog(
    isBusy: Boolean,
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var confirmText by remember { mutableStateOf("") }
    val isConfirmed = confirmText.trim() == "RESET"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clearFocusOnTapOutside(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.loss.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.lossContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = colors.loss,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Confirm Full Reset",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "This action cannot be undone",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.loss
                        )
                    }
                }

                Text(
                    text = "All trades, MTM logs, partial exits, capital transactions, and local chart screenshots will be permanently erased. Your default Main Account, Future/Spot rules, and strategies will remain intact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Type RESET to confirm",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    OutlinedTextField(
                        value = confirmText,
                        onValueChange = { confirmText = it },
                        placeholder = {
                            Text(
                                text = "RESET",
                                style = MonoTypography.Small,
                                color = colors.textMuted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        textStyle = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_confirm_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reset_cancel_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, colors.border)
                    ) {
                        Text("Cancel", color = colors.textSecondary, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onConfirmReset()
                        },
                        enabled = isConfirmed && !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reset_confirm_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.lossContainer,
                            contentColor = colors.loss,
                            disabledContainerColor = colors.surfaceElevated,
                            disabledContentColor = colors.textMuted
                        ),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isConfirmed) colors.loss.copy(alpha = 0.55f) else colors.border
                        )
                    ) {
                        Text("Erase Data", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsBorderlessBackRow(
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("settings_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary
            )
        }
    }
}

@Composable
private fun SettingsTopHeader(
    title: String,
    onBack: () -> Unit
) {
    val colors = LocalTradingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("settings_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MonoTypography.Tiny.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = colors.textMuted,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    val colors = LocalTradingColors.current
    HorizontalDivider(
        thickness = 0.5.dp,
        color = colors.border,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalTradingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsValuePillRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalTradingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(0.8.dp, colors.border)
        ) {
            Text(
                text = valueLabel,
                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    subtitle: String? = null
) {
    val colors = LocalTradingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.gold,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceElevated,
                uncheckedBorderColor = colors.border
            )
        )
    }
}

private data class PickerOption(
    val value: String,
    val label: String,
    val detail: String
)

@Composable
private fun OptionPickerDialog(
    title: String,
    subtitle: String,
    options: List<PickerOption>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(2.dp))

                options.forEach { option ->
                    val isSelected = option.value.equals(selectedValue, ignoreCase = true)
                    Surface(
                        onClick = { onSelect(option.value) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) colors.goldContainer else colors.surfaceElevated,
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isSelected) colors.gold.copy(alpha = 0.55f) else colors.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = option.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = colors.profit,
                                    modifier = Modifier.size(18.dp)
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
private fun SettingsLabeledNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    enabled: Boolean = true,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputBg = Color(0xFF16161B)
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (enabled) Color(0xFFD4D4D8) else colors.textMuted,
            maxLines = 2
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            suffix = if (!suffix.isNullOrBlank()) {
                {
                    Text(
                        text = suffix,
                        style = MonoTypography.Small.copy(fontSize = 14.sp),
                        color = colors.textMuted
                    )
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = inputBg,
                unfocusedContainerColor = inputBg,
                disabledContainerColor = inputBg.copy(alpha = 0.65f),
                focusedBorderColor = colors.gold.copy(alpha = 0.75f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                disabledBorderColor = Color.White.copy(alpha = 0.05f),
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                disabledTextColor = colors.textMuted,
                cursorColor = colors.gold
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            ),
            textStyle = MonoTypography.Medium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

internal fun formatFeePercent(value: Double): String {
    val formatted = String.format(Locale.US, "%.4f", value)
        .trimEnd('0')
        .trimEnd('.')
    return if (formatted.isEmpty()) "0" else formatted
}
