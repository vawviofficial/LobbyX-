package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.UiState
import com.example.data.model.UidVerificationStatus
import com.example.data.model.VerificationRequest
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.LocalClutchGridColors

@Composable
fun AdminVerifyIdsTab(
    verificationRequestsState: UiState<List<VerificationRequest>>,
    busyAction: Boolean,
    onApproveUid: (request: VerificationRequest, level: Int?) -> Unit,
    onRejectUid: (request: VerificationRequest, level: Int?, reason: String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    var showPendingOnly by remember { mutableStateOf(true) }
    val levelInputs = remember { mutableStateMapOf<String, String>() }
    var rejectingTarget by remember { mutableStateOf<VerificationRequest?>(null) }

    val allRequests = (verificationRequestsState as? UiState.Success)?.data ?: emptyList()
    val pendingList = allRequests.filter { it.verificationStatus == UidVerificationStatus.PENDING }
    val visibleList = if (showPendingOnly) pendingList else allRequests

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.emerald,
        unfocusedBorderColor = ext.borderStrong,
        focusedContainerColor = ext.surfaceElevated,
        unfocusedContainerColor = ext.surfaceElevated
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Guidance Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.borderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = ext.emerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Game UID & Level 40+ Verification", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Tap Copy UID to look up the player's actual Level in Free Fire or BGMI, optionally record their Level, and Approve or Reject.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Filter Chips: Pending vs All
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showPendingOnly = true },
                    modifier = Modifier.testTag("admin_verify_filter_pending"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (showPendingOnly) ext.amberContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (showPendingOnly) ext.amber else ext.border)
                ) {
                    Text(
                        text = "Pending (${pendingList.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showPendingOnly) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }

                Surface(
                    onClick = { showPendingOnly = false },
                    modifier = Modifier.testTag("admin_verify_filter_all"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (!showPendingOnly) ext.emeraldContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (!showPendingOnly) ext.emerald else ext.border)
                ) {
                    Text(
                        text = "All Requests (${allRequests.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!showPendingOnly) ext.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        when (verificationRequestsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Loading verification queue...", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            text = verificationRequestsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (visibleList.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Text(
                                text = if (showPendingOnly) {
                                    "All caught up! No pending Game UID verification requests."
                                } else {
                                    "No players have submitted Game UID verification requests yet."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(visibleList, key = { it.userId.ifBlank { it.id } }) { req ->
                        val reqKey = req.userId.ifBlank { req.id }
                        val status = req.verificationStatus
                        val levelText = levelInputs[reqKey] ?: if (req.verifiedLevel > 0L) req.verifiedLevel.toString() else ""
                        val parsedLevel = levelText.toIntOrNull()

                        val (pillAccent, pillContainer, cardBorder) = when (status) {
                            UidVerificationStatus.PENDING -> Triple(ext.amber, ext.amberContainer, ext.amber.copy(alpha = 0.55f))
                            UidVerificationStatus.VERIFIED -> Triple(ext.emerald, ext.emeraldContainer, ext.emerald.copy(alpha = 0.45f))
                            UidVerificationStatus.REJECTED -> Triple(ext.danger, ext.dangerContainer, ext.danger.copy(alpha = 0.45f))
                            UidVerificationStatus.UNVERIFIED -> Triple(ext.textMuted, ext.surfaceElevated, ext.border)
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_verify_card_$reqKey"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, cardBorder)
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = req.ign.ifBlank { req.displayName },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${req.displayName} • ${req.gameTitle.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = if (status == UidVerificationStatus.VERIFIED && req.verifiedLevel > 0L) {
                                            "Verified Lv.${req.verifiedLevel}"
                                        } else {
                                            status.label
                                        },
                                        accentColor = pillAccent,
                                        containerColor = pillContainer
                                    )
                                }

                                // Copyable UID Row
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
                                                text = "GAME UID (${req.gameTitle.label.uppercase()})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.textMuted
                                            )
                                            Text(
                                                text = req.gameUid,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                copyUidToClipboard(context, req.gameUid, req.gameTitle.label)
                                            },
                                            modifier = Modifier
                                                .height(42.dp)
                                                .testTag("admin_copy_uid_$reqKey"),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.65f)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "Copy UID",
                                                tint = ext.emerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Copy UID",
                                                color = ext.emerald,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }

                                val submittedMillis = (req.submittedAt?.seconds ?: 0L) * 1000L
                                if (submittedMillis > 0L) {
                                    Text(
                                        text = "Submitted: ${formatMatchDateTime(submittedMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.textMuted
                                    )
                                }

                                if (req.adminNote.isNotBlank() && status != UidVerificationStatus.PENDING) {
                                    Text(
                                        text = "Admin Note: ${req.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (status == UidVerificationStatus.REJECTED) ext.danger else ext.emerald
                                    )
                                }

                                if (status == UidVerificationStatus.PENDING || status == UidVerificationStatus.REJECTED || status == UidVerificationStatus.VERIFIED) {
                                    HorizontalDivider(color = ext.border)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = levelText,
                                            onValueChange = { raw ->
                                                levelInputs[reqKey] = raw.filter { it.isDigit() }.take(3)
                                            },
                                            label = { Text("Level") },
                                            placeholder = { Text("e.g. 58") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = fieldColors,
                                            modifier = Modifier
                                                .width(104.dp)
                                                .testTag("admin_level_input_$reqKey")
                                        )

                                        Button(
                                            onClick = { onApproveUid(req, parsedLevel) },
                                            enabled = !busyAction,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("admin_approve_uid_$reqKey"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ext.emerald,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (status == UidVerificationStatus.VERIFIED) "Update" else "Approve",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { rejectingTarget = req },
                                            enabled = !busyAction,
                                            modifier = Modifier
                                                .height(50.dp)
                                                .testTag("admin_reject_uid_$reqKey"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.65f))
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Reject", tint = ext.danger, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reject", color = ext.danger, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetToReject = rejectingTarget
    if (targetToReject != null) {
        val reqKey = targetToReject.userId.ifBlank { targetToReject.id }
        val levelVal = levelInputs[reqKey]?.toIntOrNull()
        RejectUidVerificationDialog(
            request = targetToReject,
            busyAction = busyAction,
            onDismiss = { rejectingTarget = null },
            onConfirmReject = { reason ->
                onRejectUid(targetToReject, levelVal, reason)
                rejectingTarget = null
            }
        )
    }
}

@Composable
private fun RejectUidVerificationDialog(
    request: VerificationRequest,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onConfirmReject: (String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    var reason by remember { mutableStateOf("Account below Level 40") }
    val presets = listOf(
        "Account below Level 40",
        "Invalid or non-existent Game UID",
        "IGN does not match this Game UID",
        "Suspected smurf or duplicate account"
    )

    AlertDialog(
        onDismissRequest = { if (!busyAction) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Reject UID Verification", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${request.ign} • UID ${request.gameUid} (${request.gameTitle.label})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                presets.forEach { preset ->
                    val selected = reason == preset
                    Surface(
                        onClick = { reason = preset },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) ext.dangerContainer else ext.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) ext.danger else ext.border)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) ext.danger else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection Reason") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_reject_uid_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReject(reason.trim().ifBlank { "Account below Level 40" }) },
                enabled = !busyAction,
                modifier = Modifier.testTag("admin_confirm_reject_uid_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.danger,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Confirm Reject")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!busyAction) onDismiss() }) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

private fun copyUidToClipboard(context: Context, gameUid: String, gameLabel: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("LobbyX Game UID", gameUid))
    Toast.makeText(context, "Copied UID $gameUid — paste in $gameLabel", Toast.LENGTH_SHORT).show()
}
