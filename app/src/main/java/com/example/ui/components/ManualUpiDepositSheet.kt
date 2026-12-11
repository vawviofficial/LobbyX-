package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DepositRequest
import com.example.data.model.PaymentAdminConfig
import com.example.ui.theme.LocalClutchGridColors

fun buildUpiPaymentUri(
    upiId: String,
    payeeName: String,
    amount: Long,
    uniqueCode: String
): Uri {
    return Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", upiId.trim())
        .appendQueryParameter("pn", payeeName.trim().ifBlank { "LobbyX" })
        .appendQueryParameter("am", amount.toString())
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tn", uniqueCode.trim())
        .build()
}

fun launchUpiPaymentApp(
    context: Context,
    upiId: String,
    payeeName: String,
    amount: Long,
    uniqueCode: String
): Boolean {
    val uri = buildUpiPaymentUri(upiId, payeeName, amount, uniqueCode)
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        val chooser = Intent.createChooser(intent, "Pay ₹$amount via UPI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualUpiDepositSheet(
    paymentConfig: PaymentAdminConfig,
    initialDeposit: DepositRequest? = null,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onCreateDepositRequest: (
        amount: Long,
        onCreated: (DepositRequest) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onSubmitPaymentProof: (
        requestId: String,
        uniqueCode: String,
        utrNumber: String,
        onDone: () -> Unit
    ) -> Unit,
    onContactSupport: ((depositCode: String, amount: Long) -> Unit)? = null,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeDeposit by remember(initialDeposit?.id) { mutableStateOf(initialDeposit) }
    var amountText by remember { mutableStateOf("100") }
    var utrText by remember(initialDeposit?.id) { mutableStateOf(initialDeposit?.utrNumber.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presets = listOf(50L, 100L, 200L, 500L)
    val adminUpi = paymentConfig.upiId.trim()
    val adminPayee = paymentConfig.payeeName.trim().ifBlank { "LobbyX" }
    val isUpiConfigured = adminUpi.isNotBlank()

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isUpiConfigured && activeDeposit == null) {
                // Blocked cleanly until Admin configures a receiving UPI ID
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = "Deposits Unavailable",
                        tint = ext.amber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "UPI Deposits Unavailable",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ext.amberContainer,
                    border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "Manual UPI deposits are temporarily paused because the LobbyX Admin has not configured a receiving UPI ID yet. Please check back shortly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                if (onContactSupport != null) {
                    OutlinedButton(
                        onClick = { onContactSupport("", 0L) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("deposit_unavailable_support_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HeadsetMic,
                            contentDescription = "WhatsApp Support",
                            tint = ext.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Contact WhatsApp Support",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.emerald
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("deposit_unavailable_close_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.surfaceElevated,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge)
                }
            } else if (activeDeposit == null) {
                // STEP 1: Select or Enter Deposit Amount (Min ₹10)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Cash via UPI", style = MaterialTheme.typography.titleLarge)
                    StatusPill(
                        text = "STEP 1 OF 2",
                        accentColor = ext.accent,
                        containerColor = ext.accentContainer
                    )
                }

                Text(
                    text = "Select an amount (minimum ₹10). We will generate a unique LBX reference code and open your UPI app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = amountText == preset.toString()
                        Surface(
                            onClick = { amountText = preset.toString(); errorMsg = null },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("deposit_preset_$preset"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) ext.accentContainer else ext.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ext.accent else ext.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "₹$preset",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (selected) ext.accent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() }.take(5); errorMsg = null },
                    label = { Text("Enter Amount (Min ₹10)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.surfaceElevated,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = ext.info,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Deposits are verified by LobbyX Admin against your unique LBX code and credited directly to your Deposit Cash balance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.danger
                    )
                }

                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull()
                        if (amt == null || amt < 10L || amt > 50000L) {
                            errorMsg = "Enter an amount between ₹10 and ₹50,000."
                        } else {
                            errorMsg = null
                            onCreateDepositRequest(
                                amt,
                                { created -> activeDeposit = created },
                                { err -> errorMsg = err }
                            )
                        }
                    },
                    enabled = !busyAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("proceed_to_pay_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accent,
                        contentColor = ext.onAccent
                    )
                ) {
                    if (busyAction) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ext.onAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Proceed to Pay ₹${amountText.ifBlank { "0" }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            } else {
                // STEP 2: Display Unique Code (LBX-XXXX) + Pay via UPI App + Copy UPI + Optional UTR + I Have Paid
                val deposit = activeDeposit!!

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Complete UPI Payment",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Amount to Pay: ${formatInr(deposit.amount)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ext.emerald
                        )
                    }
                    StatusPill(
                        text = "PENDING",
                        accentColor = ext.amber,
                        containerColor = ext.amberContainer
                    )
                }

                // Highlighted Unique Reference Code Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ext.amberContainer,
                    border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.65f))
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
                            Column {
                                Text(
                                    text = "UNIQUE REFERENCE CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.amber
                                )
                                Text(
                                    text = deposit.uniqueCode,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("deposit_unique_code_text")
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(deposit.uniqueCode))
                                    onShowMessage("Code ${deposit.uniqueCode} copied")
                                },
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("copy_unique_code_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ext.amber),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy reference code",
                                    tint = ext.amber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Copy", color = ext.amber, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(
                            text = "This code is auto-filled in the UPI remark/note. Keep it intact so Admin can verify your payment immediately.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Primary UPI App Intent Button
                Button(
                    onClick = {
                        if (adminUpi.isBlank()) {
                            onShowMessage("Admin UPI ID is currently unavailable.")
                        } else {
                            val launched = launchUpiPaymentApp(
                                context = context,
                                upiId = adminUpi,
                                payeeName = adminPayee,
                                amount = deposit.amount,
                                uniqueCode = deposit.uniqueCode
                            )
                            if (!launched) {
                                onShowMessage("No UPI app detected. Use Copy UPI ID below and paste ${deposit.uniqueCode} as note.")
                            }
                        }
                    },
                    enabled = !busyAction && adminUpi.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pay_via_upi_app_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accent,
                        contentColor = ext.onAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pay via UPI App (${formatInr(deposit.amount)})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                // Fallback Admin UPI ID + Copy Button
                if (adminUpi.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ext.surfaceElevated,
                        border = BorderStroke(1.dp, ext.borderStrong)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FALLBACK: PAY MANUALLY TO UPI ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textMuted
                                )
                                Text(
                                    text = adminUpi,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("deposit_admin_upi_text")
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(adminUpi))
                                    onShowMessage("UPI ID copied ($adminUpi)")
                                },
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("copy_admin_upi_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ext.borderStrong),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy UPI ID",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Copy UPI ID", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                HorizontalDivider(color = ext.border)

                // Optional UTR / Reference Number Field
                OutlinedTextField(
                    value = utrText,
                    onValueChange = { utrText = it.take(40) },
                    label = { Text("UTR / UPI Reference Number (Optional)") },
                    placeholder = { Text("e.g. 412398765432") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_utr_input")
                )

                // Confirm "I Have Paid" Button
                Button(
                    onClick = {
                        onSubmitPaymentProof(deposit.id, deposit.uniqueCode, utrText.trim()) {
                            onDismiss()
                        }
                    },
                    enabled = !busyAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("deposit_i_have_paid_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.amber,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    if (busyAction) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onSecondary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "I Have Paid — Submit for Review",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (onContactSupport != null) {
                    OutlinedButton(
                        onClick = { onContactSupport(deposit.uniqueCode, deposit.amount) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("deposit_help_whatsapp_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HeadsetMic,
                            contentDescription = "Deposit Support",
                            tint = ext.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Deposit Issue? Chat on WhatsApp Support",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ext.emerald
                        )
                    }
                }
            }
        }
    }
}
