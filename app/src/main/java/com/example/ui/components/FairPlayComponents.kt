package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ViolationType
import com.example.data.remote.WhatsAppDispatcher
import com.example.security.DeviceIntegrityResult
import com.example.ui.theme.LocalClutchGridColors

@Composable
fun BannedAccountBanner(
    reason: String,
    modifier: Modifier = Modifier,
    onContactSupport: (() -> Unit)? = null
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("banned_account_banner"),
        shape = MaterialTheme.shapes.medium,
        color = ext.dangerContainer,
        border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.danger.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = "Account Suspended",
                        tint = ext.danger,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Account Permanently Suspended",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.danger
                    )
                    Text(
                        text = reason.ifBlank { "Fair Play Violation — Triple-Lock Ban Active" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tournament entries and withdrawals are permanently blocked and pending payouts are frozen.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    if (onContactSupport != null) {
                        onContactSupport()
                    } else {
                        WhatsAppDispatcher.launchBanSupportWhatsApp(
                            context = context,
                            userId = "",
                            banReason = reason
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("banned_account_support_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Filled.HeadsetMic,
                    contentDescription = "Contact Ban Support on WhatsApp",
                    tint = ext.danger,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Appeal / Contact Support on WhatsApp",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ext.danger
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FairPlayAlertDialog(
    integrityResult: DeviceIntegrityResult,
    onDismiss: () -> Unit
) {
    val ext = LocalClutchGridColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.dangerContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.GppBad,
                    contentDescription = "Fair Play Alert",
                    tint = ext.danger,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Fair Play Alert",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Fair Play Alert: Rooted devices, emulators, and virtual spaces are not allowed in paid LobbyX tournaments.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (integrityResult.flaggedCategories.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        integrityResult.flaggedCategories.forEach { cat ->
                            StatusPill(
                                text = cat.label.uppercase(),
                                accentColor = ext.danger,
                                containerColor = ext.dangerContainer
                            )
                        }
                    }
                }

                if (integrityResult.signals.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.surfaceElevated,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "DETECTED SIGNALS",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                            integrityResult.signals.take(3).forEach { sig ->
                                Text(
                                    text = "• $sig",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("fair_play_alert_dismiss"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.danger,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Understood", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    )
}

@Composable
fun ReportPlayerTriggerCard(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = ext.amber,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Fair Play Desk",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Spot a hacker, config mod, or teamers?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier
                    .height(40.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = "Report Suspicious Player",
                    tint = ext.amber,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Report Player",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.amber
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportPlayerBottomSheet(
    tournamentTitle: String,
    reporterUid: String,
    reporterIgn: String = "",
    reporterGameUid: String = "",
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onSubmitReport: (
        suspectUid: String,
        violationType: ViolationType,
        description: String,
        evidenceUrl: String,
        whatsappProofHandoff: Boolean
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var suspectUid by remember { mutableStateOf("") }
    var selectedViolation by remember { mutableStateOf(ViolationType.PANEL_HEADSHOT_HACK) }
    var description by remember { mutableStateOf("") }
    var evidenceUrl by remember { mutableStateOf("") }
    var whatsappHandoffUsed by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.amber,
        unfocusedBorderColor = ext.borderStrong,
        focusedContainerColor = ext.surfaceElevated,
        unfocusedContainerColor = ext.surfaceElevated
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
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Flag, contentDescription = null, tint = ext.amber, modifier = Modifier.size(22.dp))
                Column {
                    Text("Report Suspicious Player", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = tournamentTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = suspectUid,
                onValueChange = { suspectUid = it; localError = null },
                label = { Text("Suspect's IGN or Game UID") },
                placeholder = { Text("e.g. VX_HackerOP or 5123456789") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_suspect_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Violation Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViolationType.entries.forEach { vType ->
                        val selected = selectedViolation == vType
                        Surface(
                            onClick = { selectedViolation = vType },
                            modifier = Modifier.testTag("report_violation_${vType.code}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) ext.amberContainer else ext.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ext.amber else ext.border)
                        ) {
                            Text(
                                text = vType.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 500) description = it },
                label = { Text("Description (Optional)") },
                placeholder = { Text("e.g. Instant headshot through smoke at 08:14, suspicious tracking") },
                minLines = 2,
                maxLines = 4,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_description_input")
            )

            OutlinedTextField(
                value = evidenceUrl,
                onValueChange = { if (it.length <= 300) evidenceUrl = it },
                label = { Text("Video Proof Link (Optional)") },
                placeholder = { Text("YouTube, Google Drive, or screen-recording URL") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_evidence_url_input")
            )

            // WhatsApp Support Video Proof Handoff
            OutlinedButton(
                onClick = {
                    whatsappHandoffUsed = true
                    WhatsAppDispatcher.launchReportProofWhatsApp(
                        context = context,
                        tournamentTitle = tournamentTitle,
                        suspectUid = suspectUid.trim(),
                        violationLabel = selectedViolation.label,
                        reporterUid = reporterUid,
                        reporterIgn = reporterIgn,
                        reporterGameUid = reporterGameUid
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("report_whatsapp_proof_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Filled.VideoCall,
                    contentDescription = "Send Video Proof on WhatsApp",
                    tint = ext.emerald,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (whatsappHandoffUsed) "WhatsApp Proof Handoff Opened" else "Send Video Proof via WhatsApp Support",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.emerald
                )
            }

            HorizontalDivider(color = ext.border)

            if (localError != null) {
                Text(
                    text = localError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.danger
                )
            }

            Button(
                onClick = {
                    val trimmed = suspectUid.trim()
                    if (trimmed.length !in 2..60) {
                        localError = "Enter the suspect's IGN or Game UID (2–60 characters)."
                    } else {
                        onSubmitReport(
                            trimmed,
                            selectedViolation,
                            description.trim(),
                            evidenceUrl.trim(),
                            whatsappHandoffUsed
                        )
                    }
                },
                enabled = !busyAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("report_submit_button"),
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
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Submit Fair Play Report",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
