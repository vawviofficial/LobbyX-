package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DepositRequest
import com.example.data.model.DepositStatus
import com.example.data.model.PaymentAdminConfig
import com.example.data.model.UiState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.LocalClutchGridColors

@Composable
fun AdminDepositsTab(
    depositsState: UiState<List<DepositRequest>>,
    paymentConfig: PaymentAdminConfig,
    busyAction: Boolean,
    onSavePaymentConfig: (upiId: String, payeeName: String) -> Unit,
    onApproveDeposit: (DepositRequest) -> Unit,
    onRejectDeposit: (DepositRequest, reason: String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    var upiIdInput by remember(paymentConfig) { mutableStateOf(paymentConfig.upiId) }
    var payeeNameInput by remember(paymentConfig) { mutableStateOf(paymentConfig.payeeName.ifBlank { "LobbyX" }) }
    var depositFilter by remember { mutableIntStateOf(0) } // 0 = Pending, 1 = All
    var rejectingRequest by remember { mutableStateOf<DepositRequest?>(null) }

    val allDeposits = (depositsState as? UiState.Success)?.data ?: emptyList()
    val pendingDeposits = remember(allDeposits) {
        allDeposits.filter { DepositStatus.fromCode(it.status) == DepositStatus.PENDING }
    }
    val visibleDeposits = if (depositFilter == 0) pendingDeposits else allDeposits

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.emerald,
        unfocusedBorderColor = ext.borderStrong,
        focusedContainerColor = ext.surfaceElevated,
        unfocusedContainerColor = ext.surfaceElevated
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Configurable Admin UPI Settings Card (/adminConfig/payments)
        item {
            val isConfigured = paymentConfig.upiId.isNotBlank()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isConfigured) ext.emerald.copy(alpha = 0.5f) else ext.amber.copy(alpha = 0.65f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = "Receiving UPI Settings",
                                tint = if (isConfigured) ext.emerald else ext.amber,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Admin UPI Settings", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(
                            text = if (isConfigured) "ACTIVE" else "NOT CONFIGURED",
                            accentColor = if (isConfigured) ext.emerald else ext.amber,
                            containerColor = if (isConfigured) ext.emeraldContainer else ext.amberContainer
                        )
                    }

                    Text(
                        text = "Update your receiving UPI ID anytime without rebuilding the app. Player deposits remain paused while this field is empty.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = upiIdInput,
                        onValueChange = { upiIdInput = it },
                        label = { Text("Receiving Admin UPI ID (VPA)") },
                        placeholder = { Text("e.g. lobbyx@okaxis") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_payment_upi_input")
                    )

                    OutlinedTextField(
                        value = payeeNameInput,
                        onValueChange = { payeeNameInput = it.take(60) },
                        label = { Text("Payee Display Name (UPI Intent pn)") },
                        placeholder = { Text("LobbyX") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_payment_payee_input")
                    )

                    Button(
                        onClick = { onSavePaymentConfig(upiIdInput, payeeNameInput) },
                        enabled = !busyAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_payment_config_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.emerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Save Receiving UPI Settings",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // 2. Deposit Requests Queue Header & Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = ext.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Manual UPI Deposit Queue", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${pendingDeposits.size} Pending",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pendingDeposits.isNotEmpty()) ext.amber else ext.textMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { depositFilter = 0 },
                        modifier = Modifier.testTag("admin_deposits_filter_pending"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (depositFilter == 0) ext.amberContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (depositFilter == 0) ext.amber else ext.border)
                    ) {
                        Text(
                            text = "Pending (${pendingDeposits.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (depositFilter == 0) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { depositFilter = 1 },
                        modifier = Modifier.testTag("admin_deposits_filter_all"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (depositFilter == 1) ext.amberContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (depositFilter == 1) ext.amber else ext.border)
                    ) {
                        Text(
                            text = "All (${allDeposits.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (depositFilter == 1) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        when (depositsState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Text(
                            text = "Loading Manual UPI deposit requests...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = ext.dangerContainer,
                        border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = depositsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (visibleDeposits.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.emerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (depositFilter == 0) {
                                        "No pending UPI deposits waiting for review."
                                    } else {
                                        "No deposit requests submitted yet."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(visibleDeposits, key = { it.id }) { req ->
                        AdminDepositRequestCard(
                            request = req,
                            busyAction = busyAction,
                            onApprove = { onApproveDeposit(req) },
                            onRejectClick = { rejectingRequest = req }
                        )
                    }
                }
            }
        }
    }

    val targetReject = rejectingRequest
    if (targetReject != null) {
        RejectDepositDialog(
            request = targetReject,
            busyAction = busyAction,
            onDismiss = { rejectingRequest = null },
            onConfirmReject = { reason ->
                onRejectDeposit(targetReject, reason)
                rejectingRequest = null
            }
        )
    }
}

@Composable
private fun AdminDepositRequestCard(
    request: DepositRequest,
    busyAction: Boolean,
    onApprove: () -> Unit,
    onRejectClick: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val status = DepositStatus.fromCode(request.status)
    val isPending = status == DepositStatus.PENDING

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isPending) ext.amber.copy(alpha = 0.5f) else ext.border
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = request.uniqueCode,
                        accentColor = ext.amber,
                        containerColor = ext.amberContainer
                    )
                    if (isPending) {
                        StatusPill(
                            text = if (request.paymentSubmitted) "Player Paid" else "Intent Opened",
                            accentColor = if (request.paymentSubmitted) ext.emerald else ext.textMuted,
                            containerColor = if (request.paymentSubmitted) ext.emeraldContainer else ext.surfaceElevated
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(request.amount),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = ext.emerald
                    )
                    StatusPill(
                        text = status.label,
                        accentColor = when (status) {
                            DepositStatus.PENDING -> ext.amber
                            DepositStatus.APPROVED -> ext.emerald
                            DepositStatus.REJECTED -> ext.danger
                        },
                        containerColor = ext.surfaceElevated
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = request.playerName.ifBlank { "LobbyX Player" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Submitted: ${formatTimestampShort(request.createdAt?.seconds)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = ext.textMuted
                )
            }

            if (request.utrNumber.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.surfaceElevated,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Text(
                        text = "UTR / Ref: ${request.utrNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (request.adminNote.isNotBlank()) {
                Text(
                    text = "Admin Note: ${request.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status == DepositStatus.REJECTED) ext.danger else ext.textMuted
                )
            }

            if (isPending) {
                HorizontalDivider(color = ext.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRejectClick,
                        enabled = !busyAction,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_reject_dep_${request.id}"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = ext.danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", color = ext.danger, style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onApprove,
                        enabled = !busyAction,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("admin_approve_dep_${request.id}"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.emerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Approve & Credit",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RejectDepositDialog(
    request: DepositRequest,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onConfirmReject: (String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val quickReasons = listOf(
        "Payment not received in UPI statement",
        "Amount mismatch with UPI transfer",
        "Invalid or duplicate UTR reference"
    )
    var reasonText by remember { mutableStateOf(quickReasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = "Reject Deposit ${request.uniqueCode}",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Rejecting ${formatInr(request.amount)} from ${request.playerName} will NOT credit their wallet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickReasons.forEach { preset ->
                        val selected = reasonText == preset
                        Surface(
                            onClick = { reasonText = preset },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) ext.dangerContainer else ext.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ext.danger else ext.border)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ext.danger else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { reasonText = it.take(200) },
                    label = { Text("Rejection Reason (Optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ext.danger,
                        unfocusedBorderColor = ext.borderStrong,
                        focusedContainerColor = ext.surfaceElevated,
                        unfocusedContainerColor = ext.surfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_reject_dep_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReject(reasonText.trim()) },
                enabled = !busyAction,
                modifier = Modifier.testTag("admin_confirm_reject_dep_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.danger,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Confirm Reject")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
