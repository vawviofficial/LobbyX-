package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.JoinedMatchRecord
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.ViolationType
import com.example.data.remote.WhatsAppDispatcher
import com.example.ui.components.ReportPlayerBottomSheet
import com.example.ui.components.ReportPlayerTriggerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCountdownHms
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.LocalClutchGridColors

private const val FIFTEEN_MINUTES_MS = 15L * 60L * 1000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaitingRoomScreen(
    tournament: Tournament?,
    joinedRecord: JoinedMatchRecord?,
    roomCredentialsState: UiState<RoomCredentials?>,
    currentTimeMillis: Long,
    currentUserId: String,
    busyAction: Boolean,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSubmitPlayerReport: (
        tournamentId: String,
        tournamentTitle: String,
        suspectUid: String,
        violationType: ViolationType,
        description: String,
        evidenceUrl: String,
        whatsappProofHandoff: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showReportSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Match Waiting Room", style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("waiting_room_back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ext.chromeSurface,
                        titleContentColor = ext.onChrome,
                        navigationIconContentColor = ext.onChrome
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = ext.chromeBorder)
            }
        }
    ) { innerPadding ->
        if (tournament == null || joinedRecord == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Loading slot confirmation...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.onBackdropMuted
                )
            }
            return@Scaffold
        }

        val remainingMs = (tournament.startTimeMillis - currentTimeMillis).coerceAtLeast(0L)
        val withinUnlockWindow = remainingMs <= FIFTEEN_MINUTES_MS || tournament.tournamentStatus == TournamentStatus.LIVE
        val creds = (roomCredentialsState as? UiState.Success)?.data
        val isRoomUnlocked = tournament.roomPublished && withinUnlockWindow && creds != null &&
            (creds.roomId.isNotBlank() || creds.teamCode.isNotBlank())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Countdown Hero Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardSurface,
                    shadowElevation = ext.cardElevation,
                    border = if (ext.isDark) BorderStroke(1.dp, ext.amber.copy(alpha = 0.45f)) else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = ext.amber, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (remainingMs == 0L) "MATCH LIVE / STARTING NOW" else "MATCH STARTS IN",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.amber
                            )
                        }
                        Text(
                            text = formatCountdownHms(remainingMs),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("waiting_room_countdown")
                        )
                        Text(
                            text = "${tournament.title} • ${tournament.mapName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatMatchDateTime(tournament.startTimeMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Confirmed Slot & WhatsApp Opt-In Badge
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardSurface,
                    shadowElevation = ext.cardElevation,
                    border = if (ext.isDark) BorderStroke(1.dp, ext.emerald.copy(alpha = 0.45f)) else null
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(20.dp))
                                Text("Slot Confirmed", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill(
                                text = "SLOT #${joinedRecord.slotNumber}",
                                accentColor = ext.emerald,
                                containerColor = ext.emeraldContainer
                            )
                        }

                        HorizontalDivider(color = ext.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DetailPair(label = "IN-GAME NAME", value = joinedRecord.ign)
                            DetailPair(label = "GAME UID", value = joinedRecord.gameUid)
                        }

                        // Verify WhatsApp Opt-in Badge
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whatsapp_optin_badge"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (joinedRecord.whatsappOptIn) ext.emeraldContainer else ext.amberContainer,
                            border = BorderStroke(
                                1.dp,
                                if (joinedRecord.whatsappOptIn) ext.emerald.copy(alpha = 0.4f) else ext.amber.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "WhatsApp Opt-in Verified",
                                    tint = if (joinedRecord.whatsappOptIn) ext.emerald else ext.amber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (joinedRecord.whatsappOptIn) "WhatsApp Opt-in Verified" else "WhatsApp Alerts Paused",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (joinedRecord.whatsappOptIn) ext.emerald else ext.amber
                                    )
                                    Text(
                                        text = "Registered: ${joinedRecord.whatsappNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Room ID & Password / Team Code Vault Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_credentials_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardSurface,
                    shadowElevation = ext.cardElevation,
                    border = if (ext.isDark) BorderStroke(1.dp, if (isRoomUnlocked) ext.emerald else ext.borderStrong) else null
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (isRoomUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isRoomUnlocked) ext.emerald else ext.amber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Room ID & Password / Team Code",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }

                        if (!isRoomUnlocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ext.surfaceElevated)
                                    .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = if (!withinUnlockWindow) "LOCKED • TIMED VAULT" else "AWAITING ADMIN PUBLISH",
                                        accentColor = ext.amber,
                                        containerColor = ext.amberContainer
                                    )
                                    Text(
                                        text = "Unlocks 15 mins before match start. You will also receive these details on your registered WhatsApp number.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (creds != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (creds.roomId.isNotBlank()) {
                                    CredentialCopyRow(
                                        label = "ROOM ID",
                                        value = creds.roomId,
                                        testTag = "copy_room_id_button",
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(creds.roomId))
                                            onShowMessage("Room ID copied: ${creds.roomId}")
                                        }
                                    )
                                }
                                if (creds.roomPassword.isNotBlank()) {
                                    CredentialCopyRow(
                                        label = "PASSWORD",
                                        value = creds.roomPassword,
                                        testTag = "copy_room_password_button",
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(creds.roomPassword))
                                            onShowMessage("Password copied")
                                        }
                                    )
                                }
                                if (creds.teamCode.isNotBlank()) {
                                    CredentialCopyRow(
                                        label = "TEAM CODE",
                                        value = creds.teamCode,
                                        testTag = "copy_team_code_button",
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(creds.teamCode))
                                            onShowMessage("Team Code copied: ${creds.teamCode}")
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val all = buildString {
                                                if (creds.roomId.isNotBlank()) append("Room ID: ${creds.roomId} ")
                                                if (creds.roomPassword.isNotBlank()) append("Pass: ${creds.roomPassword} ")
                                                if (creds.teamCode.isNotBlank()) append("Code: ${creds.teamCode}")
                                            }.trim()
                                            clipboard.setText(AnnotatedString(all))
                                            onShowMessage("Room credentials copied to clipboard")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("copy_all_room_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ext.accent,
                                            contentColor = ext.onAccent
                                        )
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy Room Info", style = MaterialTheme.typography.labelLarge)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val msg = WhatsAppDispatcher.buildRoomAlertMessage(
                                                tournamentTitle = tournament.title,
                                                mapName = tournament.mapName,
                                                roomId = creds.roomId,
                                                roomPassword = creds.roomPassword,
                                                teamCode = creds.teamCode
                                            )
                                            WhatsAppDispatcher.launchWhatsAppShare(context, msg, joinedRecord.whatsappNumber)
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("share_room_whatsapp_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ext.borderStrong)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Send to WhatsApp", tint = ext.emerald, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Subtle In-App Report Suspicious Player Action
            item {
                ReportPlayerTriggerCard(
                    onClick = { showReportSheet = true },
                    testTag = "waiting_room_report_player_button"
                )
            }
        }
    }

    if (showReportSheet && tournament != null) {
        ReportPlayerBottomSheet(
            tournamentTitle = tournament.title,
            reporterUid = currentUserId,
            reporterIgn = joinedRecord?.ign.orEmpty(),
            reporterGameUid = joinedRecord?.gameUid.orEmpty(),
            busyAction = busyAction,
            onDismiss = { showReportSheet = false },
            onSubmitReport = { suspect, violation, desc, url, waHandoff ->
                onSubmitPlayerReport(
                    tournament.id,
                    tournament.title,
                    suspect,
                    violation,
                    desc,
                    url,
                    waHandoff
                ) {
                    showReportSheet = false
                }
            }
        )
    }
}

@Composable
private fun DetailPair(label: String, value: String) {
    val ext = LocalClutchGridColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CredentialCopyRow(
    label: String,
    value: String,
    testTag: String,
    onCopy: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ext.surfaceElevated)
            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = ext.emerald
            )
        }
        IconButton(onClick = onCopy, modifier = Modifier.testTag(testTag)) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy $label",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
