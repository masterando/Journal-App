package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.AccountEntity
import com.example.data.CapitalTransactionEntity
import com.example.data.CapitalTxType
import com.example.ui.Formatters
import com.example.ui.LocalPrivacyMode
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Locale

@Composable
fun ManageCapitalDialog(
    accounts: List<AccountEntity>,
    transactions: List<CapitalTransactionEntity>,
    balanceForAccount: (Long) -> Double,
    onAddAccount: (String, Double) -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onLogCapitalTx: (Long, CapitalTxType, Double, String) -> Unit,
    onDeleteCapitalTx: (CapitalTransactionEntity) -> Unit,
    onDismiss: () -> Unit,
    fullScreen: Boolean = true
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedAccId by remember { mutableLongStateOf(accounts.firstOrNull()?.id ?: 1L) }
    var pendingSelectLatestAccount by remember { mutableStateOf(false) }

    LaunchedEffect(accounts) {
        if (pendingSelectLatestAccount && accounts.isNotEmpty()) {
            selectedAccId = accounts.maxByOrNull { it.id }?.id ?: accounts.first().id
            pendingSelectLatestAccount = false
        } else if (accounts.none { it.id == selectedAccId } && accounts.isNotEmpty()) {
            selectedAccId = accounts.first().id
        }
    }

    val selectedAcc = accounts.firstOrNull { it.id == selectedAccId } ?: accounts.firstOrNull()

    var startingBalText by remember(selectedAcc?.id, selectedAcc?.startingBalance) {
        mutableStateOf(
            selectedAcc?.startingBalance?.let { String.format(Locale.US, "%.2f", it) } ?: "10000.00"
        )
    }
    var txType by remember { mutableStateOf(CapitalTxType.DEPOSIT) }
    var txAmountText by remember { mutableStateOf("") }
    var txNoteText by remember { mutableStateOf("") }

    var showCreateAccountModal by remember { mutableStateOf(false) }
    var accountPendingDelete by remember { mutableStateOf<AccountEntity?>(null) }
    var lastAccountPendingDelete by remember { mutableStateOf<AccountEntity?>(null) }
    if (accountPendingDelete != null) {
        lastAccountPendingDelete = accountPendingDelete
    }

    ClearFocusOnKeyboardDismiss()

    BackHandler {
        when {
            accountPendingDelete != null -> {
                accountPendingDelete = null
            }
            showCreateAccountModal -> {
                focusManager.clearFocus()
                keyboardController?.hide()
                showCreateAccountModal = false
            }
            else -> {
                focusManager.clearFocus()
                keyboardController?.hide()
                onDismiss()
            }
        }
    }

    val cardContainerColor = if (fullScreen) colors.surface else colors.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("manage_capital_overlay")
    ) {
        if (fullScreen) {
            // Mode 1: Full-Screen In-App Overlay (opened from Settings)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .clearFocusOnTapOutside()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("manage_capital_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                    Text(
                        text = "Accounts & Capital",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))

                ManageCapitalBody(
                    accounts = accounts,
                    selectedAcc = selectedAcc,
                    transactions = transactions,
                    balanceForAccount = balanceForAccount,
                    startingBalText = startingBalText,
                    onStartingBalTextChange = { startingBalText = it },
                    txType = txType,
                    onTxTypeChange = { txType = it },
                    txAmountText = txAmountText,
                    onTxAmountTextChange = { txAmountText = it },
                    txNoteText = txNoteText,
                    onTxNoteTextChange = { txNoteText = it },
                    isPrivacyMode = isPrivacyMode,
                    cardContainerColor = cardContainerColor,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onSelectAccount = { selectedAccId = it },
                    onOpenCreateAccount = { showCreateAccountModal = true },
                    onUpdateAccount = onUpdateAccount,
                    onRequestDeleteAccount = { accountPendingDelete = it },
                    onLogCapitalTx = { accId, type, amt, note ->
                        onLogCapitalTx(accId, type, amt, note)
                        txAmountText = ""
                        txNoteText = ""
                    },
                    onDeleteCapitalTx = onDeleteCapitalTx,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            // Mode 2: Compact Centered Floating Bento Modal (opened from Recap Wallet icon)
            val scrimInteraction = remember { MutableInteractionSource() }
            val modalInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onDismiss()
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 355.dp)
                        .heightIn(max = 540.dp)
                        .clickable(
                            interactionSource = modalInteraction,
                            indication = null
                        ) {}
                        .clearFocusOnTapOutside()
                        .testTag("manage_capital_modal_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(0.8.dp, colors.border),
                    shadowElevation = 16.dp,
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Accounts & Capital",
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
                                    .size(34.dp)
                                    .testTag("manage_capital_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))

                        ManageCapitalBody(
                            accounts = accounts,
                            selectedAcc = selectedAcc,
                            transactions = transactions,
                            balanceForAccount = balanceForAccount,
                            startingBalText = startingBalText,
                            onStartingBalTextChange = { startingBalText = it },
                            txType = txType,
                            onTxTypeChange = { txType = it },
                            txAmountText = txAmountText,
                            onTxAmountTextChange = { txAmountText = it },
                            txNoteText = txNoteText,
                            onTxNoteTextChange = { txNoteText = it },
                            isPrivacyMode = isPrivacyMode,
                            cardContainerColor = cardContainerColor,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onSelectAccount = { selectedAccId = it },
                            onOpenCreateAccount = { showCreateAccountModal = true },
                            onUpdateAccount = onUpdateAccount,
                            onRequestDeleteAccount = { accountPendingDelete = it },
                            onLogCapitalTx = { accId, type, amt, note ->
                                onLogCapitalTx(accId, type, amt, note)
                                txAmountText = ""
                                txNoteText = ""
                            },
                            onDeleteCapitalTx = onDeleteCapitalTx,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        )
                    }
                }
            }
        }

        // Compact Centered Obsidian Bento "Create New Account" Modal
        AnimatedVisibility(
            visible = showCreateAccountModal,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            CreateAccountModalOverlay(
                onCreateAccount = { name, startingBalance ->
                    pendingSelectLatestAccount = true
                    onAddAccount(name, startingBalance)
                    showCreateAccountModal = false
                },
                onDismiss = { showCreateAccountModal = false }
            )
        }

        // Centered Obsidian Bento "Delete Account?" Confirmation Modal
        AnimatedVisibility(
            visible = accountPendingDelete != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            lastAccountPendingDelete?.let { accToDelete ->
                ConfirmDeleteAccountOverlay(
                    accountName = accToDelete.name,
                    onConfirmDelete = {
                        accountPendingDelete = null
                        onDeleteAccount(accToDelete)
                    },
                    onDismiss = { accountPendingDelete = null }
                )
            }
        }
    }
}

@Composable
private fun ManageCapitalBody(
    accounts: List<AccountEntity>,
    selectedAcc: AccountEntity?,
    transactions: List<CapitalTransactionEntity>,
    balanceForAccount: (Long) -> Double,
    startingBalText: String,
    onStartingBalTextChange: (String) -> Unit,
    txType: CapitalTxType,
    onTxTypeChange: (CapitalTxType) -> Unit,
    txAmountText: String,
    onTxAmountTextChange: (String) -> Unit,
    txNoteText: String,
    onTxNoteTextChange: (String) -> Unit,
    isPrivacyMode: Boolean,
    cardContainerColor: Color,
    contentPadding: PaddingValues,
    onSelectAccount: (Long) -> Unit,
    onOpenCreateAccount: () -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onRequestDeleteAccount: (AccountEntity) -> Unit,
    onLogCapitalTx: (Long, CapitalTxType, Double, String) -> Unit,
    onDeleteCapitalTx: (CapitalTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Select Account Row + "+ New" pill immediately beside the last account
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "SELECT ACCOUNT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp
                ),
                color = colors.textMuted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                accounts.forEach { acc ->
                    val isSelected = acc.id == selectedAcc?.id
                    val balLabel = Formatters.formatCompactUsd(
                        balanceForAccount(acc.id),
                        masked = isPrivacyMode
                    )
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onSelectAccount(acc.id)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) colors.gold else cardContainerColor,
                        border = BorderStroke(
                            0.8.dp,
                            if (isSelected) colors.gold else colors.border
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("account_pill_${acc.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${acc.name} ($balLabel)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) colors.onAccent else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Compact "+ New" pill immediately to the right of the last account
                Surface(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onOpenCreateAccount()
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF5F5F7),
                    border = BorderStroke(0.8.dp, Color(0xFFF5F5F7)),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("new_account_pill_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create new account",
                            tint = Color(0xFF0A0A0C),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF0A0A0C),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (selectedAcc != null) {
            val currentAccBalance = balanceForAccount(selectedAcc.id)

            // Bento Card 1: Starting Balance
            TradingCard(
                containerColor = cardContainerColor,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Starting Balance — ${selectedAcc.name}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Current Balance · ${Formatters.formatUsd(currentAccBalance, masked = isPrivacyMode)}",
                            style = MonoTypography.Tiny,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (accounts.size > 1) {
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onRequestDeleteAccount(selectedAcc)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("delete_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete account",
                                tint = colors.loss,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    ObsidianLabeledInput(
                        label = "Starting Balance",
                        value = startingBalText,
                        onValueChange = onStartingBalTextChange,
                        suffix = "$",
                        keyboardType = KeyboardType.Decimal,
                        isMono = true,
                        testTag = "starting_balance_input",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val bal = startingBalText.toDoubleOrNull()
                            if (bal != null && bal >= 0.0) {
                                onUpdateAccount(selectedAcc.copy(startingBalance = bal))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF5F5F7),
                            contentColor = Color(0xFF0A0A0C)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("update_starting_balance_button")
                    ) {
                        Text(
                            text = "Update",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }

            // Bento Card 2: Log Deposit / Withdrawal + History
            TradingCard(
                containerColor = cardContainerColor,
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = "Log Deposit / Withdrawal",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surfaceElevated)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isDeposit = txType == CapitalTxType.DEPOSIT
                    Surface(
                        onClick = { onTxTypeChange(CapitalTxType.DEPOSIT) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDeposit) colors.profitContainer else Color.Transparent,
                        border = if (isDeposit) BorderStroke(0.8.dp, colors.profit.copy(alpha = 0.55f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("capital_tx_deposit_pill")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Deposit (+)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isDeposit) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isDeposit) colors.profit else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        onClick = { onTxTypeChange(CapitalTxType.WITHDRAWAL) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (!isDeposit) colors.lossContainer else Color.Transparent,
                        border = if (!isDeposit) BorderStroke(0.8.dp, colors.loss.copy(alpha = 0.55f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("capital_tx_withdrawal_pill")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Withdrawal (-)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (!isDeposit) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (!isDeposit) colors.loss else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    ObsidianLabeledInput(
                        label = "Amount",
                        value = txAmountText,
                        onValueChange = onTxAmountTextChange,
                        placeholder = "0.00",
                        suffix = "$",
                        keyboardType = KeyboardType.Decimal,
                        isMono = true,
                        testTag = "capital_tx_amount_input",
                        modifier = Modifier.weight(0.92f)
                    )
                    ObsidianLabeledInput(
                        label = "Note",
                        value = txNoteText,
                        onValueChange = onTxNoteTextChange,
                        placeholder = "Optional note",
                        keyboardType = KeyboardType.Text,
                        isMono = false,
                        testTag = "capital_tx_note_input",
                        modifier = Modifier.weight(1.18f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                val canLogTx = (txAmountText.toDoubleOrNull() ?: 0.0) > 0.0
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        val amt = txAmountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onLogCapitalTx(selectedAcc.id, txType, amt, txNoteText.trim())
                        }
                    },
                    enabled = canLogTx,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("log_capital_tx_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (txType == CapitalTxType.DEPOSIT) colors.profit else colors.loss,
                        contentColor = Color(0xFF09090B),
                        disabledContainerColor = colors.surfaceElevated,
                        disabledContentColor = colors.textMuted
                    )
                ) {
                    Text(
                        text = "Log ${txType.label}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                val accTxs = remember(transactions, selectedAcc.id) {
                    transactions.filter { it.accountId == selectedAcc.id }
                }
                if (accTxs.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${accTxs.size} ${if (accTxs.size == 1) "entry" else "entries"}",
                            style = MonoTypography.Tiny,
                            color = colors.textMuted
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    val shownTxs = accTxs.take(10)
                    shownTxs.forEachIndexed { index, tx ->
                        val isDep = tx.type == CapitalTxType.DEPOSIT.name
                        val signedAmt = if (isDep) tx.amount else -tx.amount
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = Formatters.formatUsd(
                                        value = signedAmt,
                                        showSign = true,
                                        masked = isPrivacyMode
                                    ),
                                    style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDep) colors.profit else colors.loss,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${tx.note.ifBlank { if (isDep) "Deposit" else "Withdrawal" }} · ${Formatters.formatShortDate(tx.timestamp)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteCapitalTx(tx) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete transaction",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        if (index < shownTxs.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.border.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDeleteAccountOverlay(
    accountName: String,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null
            ) { onDismiss() }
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
                .testTag("confirm_delete_account_dialog"),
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
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = colors.loss,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Delete Account?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Delete \"$accountName\"? This will remove the account and its capital history permanently.",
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
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("cancel_delete_account_button")
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onConfirmDelete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.loss,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("confirm_delete_account_button")
                    ) {
                        Text(
                            text = "Delete",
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
private fun CreateAccountModalOverlay(
    onCreateAccount: (String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    var newAccName by remember { mutableStateOf("") }
    var newAccBal by remember { mutableStateOf("5000") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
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
            .testTag("create_account_overlay"),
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
                .testTag("create_account_card"),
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
                        text = "Create New Account",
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
                            .testTag("create_account_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                ObsidianLabeledInput(
                    label = "Account Name",
                    value = newAccName,
                    onValueChange = { newAccName = it },
                    placeholder = "e.g., Sub Account 2",
                    keyboardType = KeyboardType.Text,
                    isMono = false,
                    testTag = "new_account_name_input",
                    modifier = Modifier.fillMaxWidth()
                )

                ObsidianLabeledInput(
                    label = "Starting Balance",
                    value = newAccBal,
                    onValueChange = { newAccBal = it },
                    placeholder = "5000",
                    suffix = "$",
                    keyboardType = KeyboardType.Decimal,
                    isMono = true,
                    testTag = "new_account_balance_input",
                    modifier = Modifier.fillMaxWidth()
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
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("create_account_cancel_button")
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
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val trimmedName = newAccName.trim()
                            if (trimmedName.isNotEmpty()) {
                                val parsedBal = (newAccBal.toDoubleOrNull() ?: 1000.0).coerceAtLeast(0.0)
                                onCreateAccount(trimmedName, parsedBal)
                            }
                        },
                        enabled = newAccName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF5F5F7),
                            contentColor = Color(0xFF0A0A0C),
                            disabledContainerColor = colors.surfaceElevated,
                            disabledContentColor = colors.textMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(42.dp)
                            .testTag("create_account_confirm_button")
                    ) {
                        Text(
                            text = "Create Account",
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

@Composable
private fun ObsidianLabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    isMono: Boolean = false,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceElevated)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = if (isMono) {
                                MonoTypography.Small.copy(color = colors.textMuted)
                            } else {
                                MaterialTheme.typography.bodyMedium.copy(color = colors.textMuted)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = if (isMono) {
                            MonoTypography.Small.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary)
                        },
                        cursorBrush = SolidColor(colors.textPrimary),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                    )
                }
                if (!suffix.isNullOrBlank()) {
                    Text(
                        text = suffix,
                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
