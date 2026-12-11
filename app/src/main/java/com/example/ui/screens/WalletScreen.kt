package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DepositRequest
import com.example.data.model.DepositStatus
import com.example.data.model.PaymentAdminConfig
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalMethod
import com.example.data.remote.WhatsAppDispatcher
import com.example.ui.components.BannedAccountBanner
import com.example.ui.components.ManualUpiDepositSheet
import com.example.ui.components.PainterlyCard
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.LocalClutchGridColors

@Composable
fun WalletScreen(
    userProfileState: UiState<UserProfile?>,
    transactionsState: UiState<List<WalletTransaction>>,
    myDepositRequestsState: UiState<List<DepositRequest>>,
    paymentConfig: PaymentAdminConfig,
    blacklistLockReason: String?,
    busyAction: Boolean,
    onCreateDepositRequest: (
        amount: Long,
        onCreated: (DepositRequest) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onSubmitDepositPaymentProof: (
        requestId: String,
        uniqueCode: String,
        utrNumber: String,
        onDone: () -> Unit
    ) -> Unit,
    onRequestWithdrawal: (
        amount: Long,
        method: WithdrawalMethod,
        upiId: String,
        bankAccount: String,
        ifscCode: String,
        onDone: () -> Unit
    ) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val profile = (userProfileState as? UiState.Success)?.data
    val banBannerReason = when {
        profile?.isBanned == true -> profile.banReason.ifBlank { "Fair Play Violation — Withdrawals Frozen" }
        !blacklistLockReason.isNullOrBlank() -> blacklistLockReason
        else -> null
    }
    val isSuspended = banBannerReason != null
    var showAddMoneySheet by remember { mutableStateOf(false) }
    var resumingDeposit by remember { mutableStateOf<DepositRequest?>(null) }
    var showWithdrawSheet by remember { mutableStateOf(false) }

    val activeDepositCards = remember(myDepositRequestsState) {
        val list = (myDepositRequestsState as? UiState.Success)?.data ?: emptyList()
        val pending = list.filter { DepositStatus.fromCode(it.status) == DepositStatus.PENDING }
        val recentRejected = list.filter { DepositStatus.fromCode(it.status) == DepositStatus.REJECTED }.take(3)
        pending + recentRejected
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Wallet",
                style = MaterialTheme.typography.headlineSmall,
                color = ext.onBackdrop
            )
        }

        if (banBannerReason != null) {
            item {
                BannedAccountBanner(
                    reason = banBannerReason,
                    onContactSupport = {
                        WhatsAppDispatcher.launchBanSupportWhatsApp(
                            context = context,
                            userId = profile?.userId.orEmpty(),
                            ign = profile?.ign.orEmpty(),
                            gameUid = profile?.gameUid.orEmpty(),
                            banReason = banBannerReason
                        )
                    }
                )
            }
        }

        // 1. Compact Hero Balance Card
        item {
            PainterlyCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "TOTAL BALANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                            Text(
                                text = formatInr(profile?.totalBalance ?: 0L),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("wallet_total_balance")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(ext.emeraldContainer)
                                .testTag("wallet_verified_icon"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "Verified Wallet",
                                tint = ext.emerald,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Clean 3-Column Balance Breakdown (Label + ₹ Amount only)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.surfaceElevated)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BalanceSplitColumn(
                            label = "Deposit",
                            amount = profile?.depositBalance ?: 0L,
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_deposit_balance")
                        )
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = ext.border
                        )
                        BalanceSplitColumn(
                            label = "Winnings",
                            amount = profile?.winningBalance ?: 0L,
                            accent = ext.emerald,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_winning_balance")
                        )
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = ext.border
                        )
                        BalanceSplitColumn(
                            label = "Bonus",
                            amount = profile?.bonusBalance ?: 0L,
                            accent = ext.amber,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_bonus_balance")
                        )
                    }

                    // Sleek 46.dp Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAddMoneySheet = true },
                            enabled = !isSuspended,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wallet_add_money_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.accent,
                                contentColor = ext.onAccent,
                                disabledContainerColor = ext.surfaceElevated,
                                disabledContentColor = ext.textMuted
                            )
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Add Money",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Button(
                            onClick = { showWithdrawSheet = true },
                            enabled = !isSuspended,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wallet_withdraw_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.surfaceElevated,
                                contentColor = if (isSuspended) ext.danger else MaterialTheme.colorScheme.onSurface,
                                disabledContainerColor = ext.surfaceElevated,
                                disabledContentColor = ext.danger
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = if (isSuspended) ext.danger else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isSuspended) "Frozen" else "Withdraw",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSuspended) ext.danger else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Subtle Borderless Trust Caption
        item {
            Text(
                text = "Secure UPI • Instant Payouts (Min ₹20)",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = ext.onBackdropMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            )
        }

        // Compact Single-Row Payment Help Banner
        item {
            PainterlyCard(
                onClick = {
                    WhatsAppDispatcher.launchWalletSupportWhatsApp(
                        context = context,
                        userId = profile?.userId.orEmpty(),
                        ign = profile?.ign.orEmpty(),
                        gameUid = profile?.gameUid.orEmpty()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_support_whatsapp_button"),
                cornerRadius = 14.dp,
                showOffsetShadow = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ext.accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HeadsetMic,
                                contentDescription = "Wallet WhatsApp Support",
                                tint = ext.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Payment Help?",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.accentContainer
                        ) {
                            Text(
                                text = "Help",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = ext.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Sleek Pending & Recent Rejected Manual UPI Deposits
        if (activeDepositCards.isNotEmpty()) {
            item {
                val pendingCount = activeDepositCards.count { DepositStatus.fromCode(it.status) == DepositStatus.PENDING }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pending UPI Deposits",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.onBackdrop
                        )
                        if (pendingCount > 0) {
                            if (ext.isDark) {
                                Text(
                                    text = "$pendingCount Active",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ext.amber
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ext.cardSurface
                                ) {
                                    Text(
                                        text = "$pendingCount Active",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = ext.amber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    PainterlyCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            activeDepositCards.forEachIndexed { index, dep ->
                                WalletDepositRequestRow(
                                    request = dep,
                                    onResumePending = {
                                        resumingDeposit = dep
                                        showAddMoneySheet = true
                                    }
                                )
                                if (index < activeDepositCards.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Transactions Section
        item {
            Text(
                text = "Transactions",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ext.onBackdrop,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ext.accent, modifier = Modifier.size(28.dp))
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = transactionsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.danger
                    )
                }
            }

            is UiState.Success -> {
                if (transactionsState.data.isEmpty()) {
                    item {
                        PainterlyCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            showOffsetShadow = false
                        ) {
                            Text(
                                text = "No transactions yet. Tap Add Money to submit a Manual UPI deposit or join a free match.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item {
                        PainterlyCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                transactionsState.data.forEachIndexed { index, tx ->
                                    TransactionLedgerRow(tx = tx)
                                    if (index < transactionsState.data.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = ext.border,
                                            modifier = Modifier.padding(horizontal = 14.dp)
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

    if (showAddMoneySheet) {
        ManualUpiDepositSheet(
            paymentConfig = paymentConfig,
            initialDeposit = resumingDeposit,
            busyAction = busyAction,
            onDismiss = {
                showAddMoneySheet = false
                resumingDeposit = null
            },
            onCreateDepositRequest = onCreateDepositRequest,
            onSubmitPaymentProof = onSubmitDepositPaymentProof,
            onContactSupport = { depCode, depAmount ->
                WhatsAppDispatcher.launchWalletSupportWhatsApp(
                    context = context,
                    userId = profile?.userId.orEmpty(),
                    ign = profile?.ign.orEmpty(),
                    gameUid = profile?.gameUid.orEmpty(),
                    depositCode = depCode,
                    depositAmount = depAmount
                )
            },
            onShowMessage = onShowMessage
        )
    }

    if (showWithdrawSheet) {
        WithdrawMoneySheet(
            winningBalance = profile?.winningBalance ?: 0L,
            busyAction = busyAction,
            onDismiss = { showWithdrawSheet = false },
            onConfirmWithdraw = { amount, method, upi, bank, ifsc ->
                onRequestWithdrawal(amount, method, upi, bank, ifsc) { showWithdrawSheet = false }
            }
        )
    }
}

@Composable
private fun BalanceSplitColumn(
    label: String,
    amount: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = formatInr(amount),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TransactionLedgerRow(tx: WalletTransaction) {
    val ext = LocalClutchGridColors.current
    val txType = TransactionType.fromCode(tx.type)
    val txStatus = TransactionStatus.fromCode(tx.status)
    val isCredit = txType == TransactionType.DEPOSIT ||
        txType == TransactionType.PRIZE_CREDIT ||
        txType == TransactionType.REFUND

    val statusColor = when (txStatus) {
        TransactionStatus.SUCCESS -> ext.emerald
        TransactionStatus.PENDING -> ext.amber
        TransactionStatus.FAILED -> ext.danger
        TransactionStatus.REFUNDED -> ext.info
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isCredit) ext.emeraldContainer else ext.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                contentDescription = txType.label,
                tint = if (isCredit) ext.emerald else ext.amber,
                modifier = Modifier.size(17.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = tx.description.ifBlank { txType.label },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatTimestampShort(tx.createdAt?.seconds),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = ext.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${if (isCredit) "+" else "-"}${formatInr(tx.amount)}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isCredit) ext.emerald else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = txStatus.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = statusColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WalletDepositRequestRow(
    request: DepositRequest,
    onResumePending: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val status = DepositStatus.fromCode(request.status)
    val isPending = status == DepositStatus.PENDING

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isPending) Modifier.clickable(onClick = onResumePending) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("wallet_deposit_req_${request.id}"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Line 1: LBX-XXXX • ₹100 + Complete UPI >
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${request.uniqueCode} • ${formatInr(request.amount)}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            if (isPending) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (request.paymentSubmitted) "Awaiting Review" else "Complete UPI",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (request.paymentSubmitted) ext.amber else ext.accent
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (request.paymentSubmitted) ext.amber else ext.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Text(
                    text = "Rejected",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ext.danger
                )
            }
        }

        // Line 2: Timestamp (and UTR if submitted)
        Text(
            text = buildString {
                if (request.utrNumber.isNotBlank()) {
                    append("UTR: ${request.utrNumber} • ")
                }
                append(formatTimestampShort(request.createdAt?.seconds))
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = ext.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (!isPending && request.adminNote.isNotBlank()) {
            Text(
                text = "Reason: ${request.adminNote}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.danger,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WithdrawMoneySheet(
    winningBalance: Long,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onConfirmWithdraw: (
        amount: Long,
        method: WithdrawalMethod,
        upiId: String,
        bankAccount: String,
        ifscCode: String
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val quickAmounts = listOf(20L, 50L, 100L, 250L, 500L)

    var method by remember { mutableStateOf(WithdrawalMethod.UPI) }
    var amountText by remember { mutableStateOf(if (winningBalance >= 20L) "20" else "") }
    var upiId by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.accent,
        unfocusedBorderColor = ext.borderStrong,
        focusedContainerColor = ext.surfaceElevated,
        unfocusedContainerColor = ext.surfaceElevated,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = ext.accent,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = ext.inputPlaceholder,
        unfocusedPlaceholderColor = ext.inputPlaceholder
    )

    ModalBottomSheet(
        onDismissRequest = { if (!busyAction) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Withdraw Winning Cash", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Withdrawable Balance: ${formatInr(winningBalance)} • Min. withdrawal: ₹20",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = ext.emerald
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WithdrawalMethod.entries.forEach { m ->
                    val selected = method == m
                    Surface(
                        onClick = { method = m; errorMsg = null },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ext.accentContainer else ext.surfaceElevated,
                        border = BorderStroke(ext.inkBorderWidth, if (selected) ext.accent else ext.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Quick-Amount Chips (₹20, ₹50, ₹100, ₹250, ₹500)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickAmounts.forEach { preset ->
                    val selected = amountText == preset.toString()
                    Surface(
                        onClick = {
                            amountText = preset.toString()
                            errorMsg = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("withdraw_preset_$preset"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ext.accentContainer else ext.surfaceElevated,
                        border = BorderStroke(ext.inkBorderWidth, if (selected) ext.accent else ext.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "₹$preset",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (selected) ext.accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() }; errorMsg = null },
                label = { Text("Withdrawal Amount (Min. withdrawal: ₹20)") },
                supportingText = {
                    Text(
                        text = "Min. withdrawal: ₹20 • Credited to verified UPI / Bank",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = ext.textMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
            )

            if (method == WithdrawalMethod.UPI) {
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it; errorMsg = null },
                    label = { Text("Verified UPI ID") },
                    placeholder = { Text("yourname@okaxis") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_upi_input")
                )
            } else {
                OutlinedTextField(
                    value = bankAccount,
                    onValueChange = { bankAccount = it.filter { c -> c.isDigit() }; errorMsg = null },
                    label = { Text("Bank Account Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ifscCode,
                    onValueChange = { ifscCode = it.uppercase(); errorMsg = null },
                    label = { Text("IFSC Code") },
                    placeholder = { Text("HDFC0001234") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = ext.border)

            if (errorMsg != null) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = ext.danger)
            }

            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    when {
                        amt < 20L -> errorMsg = "Minimum withdrawal amount is ₹20."
                        amt > winningBalance -> errorMsg = "Exceeds withdrawable Winning Cash (${formatInr(winningBalance)})."
                        method == WithdrawalMethod.UPI && (!upiId.contains("@") || upiId.length < 5) ->
                            errorMsg = "Enter a valid UPI ID (e.g., player@upi)."
                        method == WithdrawalMethod.BANK && (bankAccount.length < 8 || ifscCode.length < 6) ->
                            errorMsg = "Enter valid Bank Account Number and IFSC code."
                        else -> onConfirmWithdraw(amt, method, upiId, bankAccount, ifscCode)
                    }
                },
                enabled = !busyAction && winningBalance >= 20L,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_withdraw_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accent,
                    contentColor = ext.onAccent
                )
            ) {
                if (busyAction) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("Submit Withdrawal Request", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
