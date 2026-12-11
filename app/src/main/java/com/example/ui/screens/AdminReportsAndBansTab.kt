package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BlacklistEntry
import com.example.data.model.PlayerReport
import com.example.data.model.ReportStatus
import com.example.data.model.UiState
import com.example.data.model.ViolationType
import com.example.data.repository.OffenderLookupResult
import com.example.security.DeviceIntegrityChecker
import com.example.security.DeviceIntegrityResult
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalClutchGridColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class BanModalDraft(
    val reportId: String = "",
    val suspectLabel: String = "",
    val userId: String = "",
    val androidDeviceId: String = "",
    val whatsappNumber: String = "",
    val upiId: String = "",
    val reason: String = "",
    val isLookingUp: Boolean = false
)

@Composable
fun AdminReportsAndBansTab(
    reportsState: UiState<List<PlayerReport>>,
    blacklistState: UiState<List<BlacklistEntry>>,
    deviceIntegrity: DeviceIntegrityResult,
    adminEmulatorTestMode: Boolean,
    busyAction: Boolean,
    onToggleEmulatorTestMode: (Boolean) -> Unit,
    onRefreshDeviceIntegrity: (DeviceIntegrityResult) -> Unit,
    onLookupOffender: (PlayerReport, (OffenderLookupResult) -> Unit) -> Unit,
    onDismissReport: (String, String) -> Unit,
    onExecutePermanentBan: (
        userId: String,
        suspectLabel: String,
        androidDeviceId: String,
        whatsappNumber: String,
        upiId: String,
        reason: String,
        reportId: String,
        onDone: () -> Unit
    ) -> Unit,
    onRevokeBan: (BlacklistEntry) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current

    var reportFilter by remember { mutableIntStateOf(0) } // 0 = Pending, 1 = All
    var activeBanDraft by remember { mutableStateOf<BanModalDraft?>(null) }

    val allReports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val pendingReports = remember(allReports) {
        allReports.filter {
            val st = ReportStatus.fromCode(it.status)
            st == ReportStatus.PENDING || st == ReportStatus.REVIEWED
        }
    }
    val visibleReports = if (reportFilter == 0) pendingReports else allReports
    val allBlacklist = (blacklistState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Fair Play Device Integrity & Admin Emulator Test Controls
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (adminEmulatorTestMode) ext.amber.copy(alpha = 0.6f) else ext.borderStrong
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
                                imageVector = if (deviceIntegrity.isCompromised) Icons.Filled.GppBad else Icons.Filled.GppGood,
                                contentDescription = "Device Integrity",
                                tint = if (deviceIntegrity.isCompromised) ext.danger else ext.emerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Fair Play Device Diagnostic", style = MaterialTheme.typography.titleSmall)
                        }

                        StatusPill(
                            text = if (deviceIntegrity.isCompromised) "FLAGGED" else "CLEAN",
                            accentColor = if (deviceIntegrity.isCompromised) ext.danger else ext.emerald,
                            containerColor = if (deviceIntegrity.isCompromised) ext.dangerContainer else ext.emeraldContainer
                        )
                    }

                    if (deviceIntegrity.isCompromised && deviceIntegrity.flaggedCategories.isNotEmpty()) {
                        Text(
                            text = "Flags: ${deviceIntegrity.flaggedCategories.joinToString(" • ") { it.label }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.danger
                        )
                    } else {
                        Text(
                            text = "No root binaries, emulator builds, or virtual-space containers detected on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Device ID: ${deviceIntegrity.androidDeviceId.ifBlank { "Unavailable" }.take(18)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = ext.textMuted
                        )
                        OutlinedButton(
                            onClick = { onRefreshDeviceIntegrity(DeviceIntegrityChecker.evaluate(context)) },
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("admin_rescan_integrity_button"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, ext.borderStrong)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Re-scan", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    HorizontalDivider(color = ext.border)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Emulator Test Mode (Admin Only)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (adminEmulatorTestMode) ext.amber else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Bypass the paid-match pre-join integrity gate on this device during emulator previews.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = adminEmulatorTestMode,
                            onCheckedChange = onToggleEmulatorTestMode,
                            modifier = Modifier.testTag("admin_emulator_test_mode_switch"),
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = ext.amber,
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        // 2. Incoming Player Reports Header & Filter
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
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = ext.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Incoming Player Reports", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${pendingReports.size} Pending",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pendingReports.isNotEmpty()) ext.amber else ext.textMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { reportFilter = 0 },
                        modifier = Modifier.testTag("admin_reports_filter_pending"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (reportFilter == 0) ext.amberContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (reportFilter == 0) ext.amber else ext.border)
                    ) {
                        Text(
                            text = "Pending (${pendingReports.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (reportFilter == 0) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { reportFilter = 1 },
                        modifier = Modifier.testTag("admin_reports_filter_all"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (reportFilter == 1) ext.amberContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (reportFilter == 1) ext.amber else ext.border)
                    ) {
                        Text(
                            text = "All (${allReports.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (reportFilter == 1) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        when (reportsState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Text(
                            text = "Loading Fair Play reports...",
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
                            text = reportsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (visibleReports.isEmpty()) {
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
                                    text = if (reportFilter == 0) {
                                        "No pending Fair Play reports. Queue is clear."
                                    } else {
                                        "No player reports submitted yet."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(visibleReports, key = { it.id }) { report ->
                        AdminReportCard(
                            report = report,
                            busyAction = busyAction,
                            onOpenProofLink = { url ->
                                val clean = url.trim()
                                if (clean.startsWith("https://", ignoreCase = true) ||
                                    clean.startsWith("http://", ignoreCase = true)
                                ) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
                                    }
                                }
                            },
                            onDismiss = {
                                onDismissReport(report.id, "Dismissed after Fair Play review")
                            },
                            onPermanentBan = {
                                val violationLabel = ViolationType.fromCode(report.reason).label
                                activeBanDraft = BanModalDraft(
                                    reportId = report.id,
                                    suspectLabel = report.suspectUid,
                                    userId = report.suspectUserId,
                                    reason = "$violationLabel (${report.tournamentTitle})".take(200),
                                    isLookingUp = true
                                )
                                onLookupOffender(report) { lookup ->
                                    activeBanDraft = BanModalDraft(
                                        reportId = report.id,
                                        suspectLabel = lookup.suspectLabel.ifBlank { report.suspectUid },
                                        userId = lookup.userId,
                                        androidDeviceId = lookup.androidDeviceId,
                                        whatsappNumber = lookup.whatsappNumber,
                                        upiId = lookup.upiId,
                                        reason = "$violationLabel (${report.tournamentTitle})".take(200),
                                        isLookingUp = false
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // 3. Triple-Lock Blacklist Registry Header
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Triple-Lock Blacklist", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${allBlacklist.count { it.active }} active • User + Device + WhatsApp + UPI",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
                OutlinedButton(
                    onClick = {
                        activeBanDraft = BanModalDraft(
                            reason = "Confirmed Fair Play Violation"
                        )
                    },
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("admin_manual_ban_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddModerator,
                        contentDescription = null,
                        tint = ext.danger,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Manual Ban", color = ext.danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        when (blacklistState) {
            is UiState.Loading -> {
                item {
                    Text(
                        text = "Loading blacklist registry...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = blacklistState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.danger
                    )
                }
            }

            is UiState.Success -> {
                if (allBlacklist.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Text(
                                text = "No accounts or devices have been permanently banned yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(allBlacklist, key = { it.id }) { entry ->
                        AdminBlacklistCard(
                            entry = entry,
                            busyAction = busyAction,
                            onRevoke = { onRevokeBan(entry) }
                        )
                    }
                }
            }
        }
    }

    val draft = activeBanDraft
    if (draft != null) {
        PermanentBanModalSheet(
            draft = draft,
            busyAction = busyAction,
            onDismiss = { activeBanDraft = null },
            onConfirmBan = { uid, label, devId, phone, upi, reason ->
                onExecutePermanentBan(uid, label, devId, phone, upi, reason, draft.reportId) {
                    activeBanDraft = null
                }
            }
        )
    }
}

@Composable
private fun AdminReportCard(
    report: PlayerReport,
    busyAction: Boolean,
    onOpenProofLink: (String) -> Unit,
    onDismiss: () -> Unit,
    onPermanentBan: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val status = ReportStatus.fromCode(report.status)
    val violation = ViolationType.fromCode(report.reason)
    val isActionable = status == ReportStatus.PENDING || status == ReportStatus.REVIEWED

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isActionable) ext.amber.copy(alpha = 0.45f) else ext.border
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
                StatusPill(
                    text = violation.label,
                    accentColor = ext.danger,
                    containerColor = ext.dangerContainer
                )
                StatusPill(
                    text = status.label,
                    accentColor = when (status) {
                        ReportStatus.PENDING -> ext.amber
                        ReportStatus.REVIEWED -> ext.info
                        ReportStatus.ACTIONED -> ext.danger
                        ReportStatus.DISMISSED -> ext.textMuted
                    },
                    containerColor = ext.surfaceElevated
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Suspect: ${report.suspectUid}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${report.tournamentTitle} • Reported by ${report.reporterIgn.ifBlank { report.reporterUid.take(8) }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                report.createdAt?.toDate()?.let { date ->
                    Text(
                        text = formatReportTimestamp(date),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
            }

            if (report.description.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.surfaceElevated,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Text(
                        text = report.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }

            if (report.evidenceUrl.isNotBlank() || report.whatsappProofHandoff) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (report.evidenceUrl.isNotBlank()) {
                        Surface(
                            onClick = { onOpenProofLink(report.evidenceUrl) },
                            shape = RoundedCornerShape(8.dp),
                            color = ext.infoContainer,
                            border = BorderStroke(1.dp, ext.info.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = "Open video proof link",
                                    tint = ext.info,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = report.evidenceUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.info,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (report.whatsappProofHandoff) {
                        StatusPill(
                            text = "WA Proof Sent",
                            accentColor = ext.emerald,
                            containerColor = ext.emeraldContainer
                        )
                    }
                }
            }

            if (report.adminNote.isNotBlank()) {
                Text(
                    text = "Admin Note: ${report.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted
                )
            }

            if (isActionable) {
                HorizontalDivider(color = ext.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !busyAction,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_dismiss_report_${report.id}"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ext.borderStrong)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                    }

                    Button(
                        onClick = onPermanentBan,
                        enabled = !busyAction,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("admin_ban_report_${report.id}"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.danger,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Permanent Ban",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBlacklistCard(
    entry: BlacklistEntry,
    busyAction: Boolean,
    onRevoke: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (entry.active) ext.danger.copy(alpha = 0.45f) else ext.border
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.suspectLabel.ifBlank { "Banned Offender" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = entry.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = if (entry.active) "ACTIVE BAN" else "REVOKED",
                    accentColor = if (entry.active) ext.danger else ext.textMuted,
                    containerColor = if (entry.active) ext.dangerContainer else ext.surfaceElevated
                )
            }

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
                    if (entry.userId.isNotBlank()) {
                        Text(
                            text = "UID: ${entry.userId}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (entry.androidDeviceId.isNotBlank()) {
                        Text(
                            text = "Device ID: ${entry.androidDeviceId}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (entry.whatsappNumber.isNotBlank()) {
                        Text(
                            text = "WhatsApp: ${entry.whatsappNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (entry.upiId.isNotBlank()) {
                        Text(
                            text = "UPI ID: ${entry.upiId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (entry.active) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onRevoke,
                        enabled = !busyAction,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("admin_revoke_ban_${entry.id}"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ext.borderStrong)
                    ) {
                        Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Revoke Ban", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PermanentBanModalSheet(
    draft: BanModalDraft,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onConfirmBan: (
        userId: String,
        suspectLabel: String,
        androidDeviceId: String,
        whatsappNumber: String,
        upiId: String,
        reason: String
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var suspectLabel by remember(draft) { mutableStateOf(draft.suspectLabel) }
    var userId by remember(draft) { mutableStateOf(draft.userId) }
    var androidDeviceId by remember(draft) { mutableStateOf(draft.androidDeviceId) }
    var whatsappNumber by remember(draft) { mutableStateOf(draft.whatsappNumber) }
    var upiId by remember(draft) { mutableStateOf(draft.upiId) }
    var reason by remember(draft) { mutableStateOf(draft.reason) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.danger,
        unfocusedBorderColor = ext.borderStrong,
        focusedContainerColor = ext.surfaceElevated,
        unfocusedContainerColor = ext.surfaceElevated
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "Permanent Triple-Lock Ban",
                    tint = ext.danger,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Permanent Triple-Lock Ban",
                    style = MaterialTheme.typography.titleLarge,
                    color = ext.danger
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.dangerContainer,
                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = ext.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Blocks this Account UID, Android Device ID, WhatsApp Number, and UPI ID across LobbyX, sets isBanned = true, and immediately freezes any pending withdrawals without refunding tainted winnings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (draft.isLookingUp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ext.amber
                    )
                    Text(
                        text = "Cross-referencing match roster, profile & payout UPI...",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.amber
                    )
                }
            }

            OutlinedTextField(
                value = suspectLabel,
                onValueChange = { suspectLabel = it; validationError = null },
                label = { Text("Suspect IGN / Label") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_modal_label_input")
            )

            OutlinedTextField(
                value = userId,
                onValueChange = { userId = it; validationError = null },
                label = { Text("Account User ID (Firebase UID)") },
                placeholder = { Text("Auto-filled if matched in tournament roster") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_modal_userid_input")
            )

            OutlinedTextField(
                value = androidDeviceId,
                onValueChange = { androidDeviceId = it; validationError = null },
                label = { Text("Android Device ID (Lock #1)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_modal_deviceid_input")
            )

            OutlinedTextField(
                value = whatsappNumber,
                onValueChange = { whatsappNumber = it; validationError = null },
                label = { Text("WhatsApp Number (Lock #2)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_modal_whatsapp_input")
            )

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it; validationError = null },
                label = { Text("UPI ID (Lock #3)") },
                placeholder = { Text("e.g. suspect@upi") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_modal_upi_input")
            )

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; validationError = null },
                label = { Text("Ban Reason") },
                minLines = 2,
                maxLines = 3,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_modal_reason_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.danger
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !busyAction,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        if (userId.isBlank() && androidDeviceId.isBlank() && whatsappNumber.isBlank() && upiId.isBlank()) {
                            validationError = "Provide at least one identifier (User ID, Device ID, WhatsApp, or UPI ID)."
                            return@Button
                        }
                        if (reason.trim().length < 3) {
                            validationError = "Enter a brief Fair Play ban reason."
                            return@Button
                        }
                        onConfirmBan(
                            userId.trim(),
                            suspectLabel.trim(),
                            androidDeviceId.trim(),
                            whatsappNumber.trim(),
                            upiId.trim(),
                            reason.trim()
                        )
                    },
                    enabled = !busyAction && !draft.isLookingUp,
                    modifier = Modifier
                        .weight(1.6f)
                        .height(50.dp)
                        .testTag("confirm_permanent_ban_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.danger,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    if (busyAction) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Confirm Ban",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

private fun formatReportTimestamp(date: Date): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    return formatter.format(date)
}
