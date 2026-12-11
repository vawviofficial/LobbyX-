package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BlacklistEntry
import com.example.data.model.DepositRequest
import com.example.data.model.DepositStatus
import com.example.data.model.GameMode
import com.example.data.model.GameTitle
import com.example.data.model.PaymentAdminConfig
import com.example.data.model.PlayerReport
import com.example.data.model.ReportStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UidVerificationStatus
import com.example.data.model.VerificationRequest
import com.example.data.model.WhatsAppAdminConfig
import com.example.data.model.WithdrawalMethod
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
import com.example.data.remote.WhatsAppDispatcher
import com.example.data.repository.OffenderLookupResult
import com.example.data.repository.WinnerPayoutInput
import com.example.security.DeviceIntegrityResult
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatMatchDateTime
import com.example.ui.components.launchUpiPaymentApp
import com.example.ui.theme.LocalClutchGridColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    isAdmin: Boolean,
    tournaments: List<Tournament>,
    selectedAdminTournamentId: String?,
    entriesState: UiState<List<TournamentEntry>>,
    depositsState: UiState<List<DepositRequest>>,
    verificationRequestsState: UiState<List<VerificationRequest>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    reportsState: UiState<List<PlayerReport>>,
    blacklistState: UiState<List<BlacklistEntry>>,
    deviceIntegrity: DeviceIntegrityResult,
    adminEmulatorTestMode: Boolean,
    paymentConfig: PaymentAdminConfig,
    whatsAppConfig: WhatsAppAdminConfig,
    busyAction: Boolean,
    onBack: () -> Unit,
    onSelectAdminTournament: (String?) -> Unit,
    onSaveTournament: (
        existingId: String?,
        title: String,
        game: GameTitle,
        mode: GameMode,
        mapName: String,
        bannerKey: String,
        startTimeMillis: Long,
        entryFee: Long,
        prizePool: Long,
        perKillReward: Long,
        firstPrize: Long,
        secondPrize: Long,
        thirdPrize: Long,
        maxSlots: Long,
        status: String,
        onDone: () -> Unit
    ) -> Unit,
    onCancelTournament: (Tournament) -> Unit,
    onSaveWhatsAppConfig: (url: String, token: String, autoTrigger: Boolean) -> Unit,
    onSavePaymentConfig: (upiId: String, payeeName: String) -> Unit,
    onPublishRoomCredentials: (Tournament, roomId: String, roomPassword: String, teamCode: String, onStatus: (String) -> Unit) -> Unit,
    onDeclareWinners: (Tournament, List<WinnerPayoutInput>, onDone: () -> Unit) -> Unit,
    onApproveDeposit: (DepositRequest) -> Unit,
    onRejectDeposit: (DepositRequest, reason: String) -> Unit,
    onApproveUidVerification: (VerificationRequest, level: Int?) -> Unit,
    onRejectUidVerification: (VerificationRequest, level: Int?, reason: String) -> Unit,
    onProcessWithdrawal: (WithdrawalRequest, approve: Boolean, note: String) -> Unit,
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
    var activeTab by remember { mutableIntStateOf(0) } // 0=Matches, 1=Room/WA, 2=Payouts, 3=Deposits, 4=Verify IDs, 5=Withdrawals, 6=Reports & Bans
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var rosterTournament by remember { mutableStateOf<Tournament?>(null) }
    val pendingDepositCount = ((depositsState as? UiState.Success)?.data ?: emptyList())
        .count { DepositStatus.fromCode(it.status) == DepositStatus.PENDING }
    val pendingVerifyCount = ((verificationRequestsState as? UiState.Success)?.data ?: emptyList())
        .count { it.verificationStatus == UidVerificationStatus.PENDING }
    val pendingReportCount = ((reportsState as? UiState.Success)?.data ?: emptyList())
        .count { ReportStatus.fromCode(it.status) == ReportStatus.PENDING }

    val selectedTournament = tournaments.firstOrNull { it.id == selectedAdminTournamentId } ?: tournaments.firstOrNull()
    LaunchedEffect(selectedTournament?.id) {
        if (selectedTournament != null && selectedAdminTournamentId != selectedTournament.id) {
            onSelectAdminTournament(selectedTournament.id)
        }
    }

    val entries = (entriesState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Admin Console", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Role-Verified Operations Desk",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.amber
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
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
        },
        floatingActionButton = {
            if (isAdmin && activeTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingTournament = null
                        showEditorSheet = true
                    },
                    modifier = Modifier.testTag("admin_create_tourney_fab"),
                    containerColor = ext.accent,
                    contentColor = ext.onAccent
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Tournament")
                }
            }
        }
    ) { innerPadding ->
        if (!isAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ext.dangerContainer,
                    border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Access Denied: Admin privileges are strictly enforced by role-based Firestore security rules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.danger,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Admin Module Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "Tournaments",
                    "Room & WhatsApp",
                    "Payouts",
                    if (pendingDepositCount > 0) "Deposits ($pendingDepositCount)" else "Deposits",
                    if (pendingVerifyCount > 0) "Verify IDs ($pendingVerifyCount)" else "Verify IDs",
                    "Withdrawals",
                    if (pendingReportCount > 0) "Reports & Bans ($pendingReportCount)" else "Reports & Bans"
                )
                tabs.forEachIndexed { idx, label ->
                    val sel = activeTab == idx
                    Surface(
                        onClick = { activeTab = idx },
                        modifier = Modifier.testTag("admin_tab_$idx"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) ext.amberContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (sel) ext.amber else ext.border)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sel) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> AdminTournamentsTab(
                    tournaments = tournaments,
                    busyAction = busyAction,
                    onEdit = { t ->
                        editingTournament = t
                        showEditorSheet = true
                    },
                    onViewRoster = { t ->
                        onSelectAdminTournament(t.id)
                        rosterTournament = t
                    },
                    onCancelMatch = onCancelTournament
                )

                1 -> AdminRoomAndWhatsAppTab(
                    tournaments = tournaments,
                    selectedTournament = selectedTournament,
                    entries = entries,
                    whatsAppConfig = whatsAppConfig,
                    busyAction = busyAction,
                    onSelectTournament = { onSelectAdminTournament(it.id) },
                    onSaveWhatsAppConfig = onSaveWhatsAppConfig,
                    onPublishRoom = onPublishRoomCredentials
                )

                2 -> AdminPayoutsTab(
                    tournaments = tournaments,
                    selectedTournament = selectedTournament,
                    entries = entries,
                    busyAction = busyAction,
                    onSelectTournament = { onSelectAdminTournament(it.id) },
                    onDeclareWinners = onDeclareWinners
                )

                3 -> AdminDepositsTab(
                    depositsState = depositsState,
                    paymentConfig = paymentConfig,
                    busyAction = busyAction,
                    onSavePaymentConfig = onSavePaymentConfig,
                    onApproveDeposit = onApproveDeposit,
                    onRejectDeposit = onRejectDeposit
                )

                4 -> AdminVerifyIdsTab(
                    verificationRequestsState = verificationRequestsState,
                    busyAction = busyAction,
                    onApproveUid = onApproveUidVerification,
                    onRejectUid = onRejectUidVerification
                )

                5 -> AdminWithdrawalsTab(
                    withdrawalsState = withdrawalsState,
                    busyAction = busyAction,
                    onProcessWithdrawal = onProcessWithdrawal
                )

                6 -> AdminReportsAndBansTab(
                    reportsState = reportsState,
                    blacklistState = blacklistState,
                    deviceIntegrity = deviceIntegrity,
                    adminEmulatorTestMode = adminEmulatorTestMode,
                    busyAction = busyAction,
                    onToggleEmulatorTestMode = onToggleEmulatorTestMode,
                    onRefreshDeviceIntegrity = onRefreshDeviceIntegrity,
                    onLookupOffender = onLookupOffender,
                    onDismissReport = onDismissReport,
                    onExecutePermanentBan = onExecutePermanentBan,
                    onRevokeBan = onRevokeBan
                )
            }
        }
    }

    if (showEditorSheet) {
        TournamentEditorSheet(
            editingTournament = editingTournament,
            busyAction = busyAction,
            onDismiss = { showEditorSheet = false },
            onSave = { id, title, game, mode, map, banner, start, fee, pool, kill, p1, p2, p3, slots, status ->
                onSaveTournament(id, title, game, mode, map, banner, start, fee, pool, kill, p1, p2, p3, slots, status) {
                    showEditorSheet = false
                }
            }
        )
    }

    if (rosterTournament != null) {
        AdminPlayersRosterSheet(
            tournament = rosterTournament!!,
            entries = entries,
            onDismiss = { rosterTournament = null }
        )
    }
}

@Composable
private fun AdminTournamentsTab(
    tournaments: List<Tournament>,
    busyAction: Boolean,
    onEdit: (Tournament) -> Unit,
    onViewRoster: (Tournament) -> Unit,
    onCancelMatch: (Tournament) -> Unit
) {
    val ext = LocalClutchGridColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tournaments, key = { it.id }) { t ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.border)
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
                            Text(t.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${t.gameTitle.label} • ${t.gameMode.label} • ${t.mapName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = t.tournamentStatus.label,
                            accentColor = when (t.tournamentStatus) {
                                TournamentStatus.LIVE -> ext.amber
                                TournamentStatus.COMPLETED -> ext.emerald
                                TournamentStatus.CANCELLED -> ext.danger
                                TournamentStatus.UPCOMING -> ext.info
                            },
                            containerColor = ext.surfaceElevated
                        )
                    }

                    Text(
                        text = "Pool: ${formatInr(t.prizePool)} • Fee: ${formatInr(t.entryFee)} • Slots: ${t.joinedSlots}/${t.maxSlots} • ${formatMatchDateTime(t.startTimeMillis)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = ext.textMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onViewRoster(t) },
                            modifier = Modifier.weight(1f).testTag("admin_roster_${t.id}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Players", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = { onEdit(t) },
                            modifier = Modifier.weight(1f).testTag("admin_edit_${t.id}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium)
                        }

                        if (t.tournamentStatus == TournamentStatus.UPCOMING || t.tournamentStatus == TournamentStatus.LIVE) {
                            OutlinedButton(
                                onClick = { onCancelMatch(t) },
                                enabled = !busyAction,
                                modifier = Modifier.weight(1f).testTag("admin_cancel_${t.id}"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, tint = ext.danger, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cancel", color = ext.danger, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRoomAndWhatsAppTab(
    tournaments: List<Tournament>,
    selectedTournament: Tournament?,
    entries: List<TournamentEntry>,
    whatsAppConfig: WhatsAppAdminConfig,
    busyAction: Boolean,
    onSelectTournament: (Tournament) -> Unit,
    onSaveWhatsAppConfig: (String, String, Boolean) -> Unit,
    onPublishRoom: (Tournament, String, String, String, (String) -> Unit) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current

    var roomId by remember(selectedTournament?.id) { mutableStateOf("") }
    var roomPassword by remember(selectedTournament?.id) { mutableStateOf("") }
    var teamCode by remember(selectedTournament?.id) { mutableStateOf("") }
    var lastDispatchStatus by remember(selectedTournament?.id) { mutableStateOf<String?>(null) }

    var webhookUrl by remember(whatsAppConfig) { mutableStateOf(whatsAppConfig.webhookUrl) }
    var authToken by remember(whatsAppConfig) { mutableStateOf(whatsAppConfig.authHeaderToken) }
    var autoTrigger by remember(whatsAppConfig) { mutableStateOf(whatsAppConfig.autoTriggerEnabled) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.emerald,
        unfocusedBorderColor = ext.borderStrong,
        focusedContainerColor = ext.surfaceElevated,
        unfocusedContainerColor = ext.surfaceElevated
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Match Selector Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Target Match", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tournaments.filter { it.tournamentStatus != TournamentStatus.CANCELLED }.forEach { t ->
                        val sel = selectedTournament?.id == t.id
                        Surface(
                            onClick = { onSelectTournament(t) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) ext.emeraldContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (sel) ext.emerald else ext.border)
                        ) {
                            Text(
                                text = t.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) ext.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Room Credentials Publishing Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.borderStrong)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(20.dp))
                        Text("Publish Room Credentials", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${entries.count { it.whatsappOptIn }} opted-in players ready in ${selectedTournament?.title ?: "selected match"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = roomId,
                        onValueChange = { roomId = it },
                        label = { Text("Room ID") },
                        placeholder = { Text("e.g. 7492081") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_room_id_input")
                    )

                    OutlinedTextField(
                        value = roomPassword,
                        onValueChange = { roomPassword = it },
                        label = { Text("Room Password") },
                        placeholder = { Text("e.g. CG2026") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_room_password_input")
                    )

                    OutlinedTextField(
                        value = teamCode,
                        onValueChange = { teamCode = it },
                        label = { Text("Team Code (Optional for Clash Squad)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_team_code_input")
                    )

                    if (lastDispatchStatus != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.emeraldContainer,
                            border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = lastDispatchStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.emerald,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (selectedTournament != null) {
                                onPublishRoom(selectedTournament, roomId, roomPassword, teamCode) { status ->
                                    lastDispatchStatus = status
                                }
                            }
                        },
                        enabled = !busyAction && selectedTournament != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_publish_whatsapp_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.emerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Publish & Trigger WhatsApp Alert", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }

                    OutlinedButton(
                        onClick = {
                            if (selectedTournament != null) {
                                val msg = WhatsAppDispatcher.buildRoomAlertMessage(
                                    tournamentTitle = selectedTournament.title,
                                    mapName = selectedTournament.mapName,
                                    roomId = roomId.ifBlank { "TBD" },
                                    roomPassword = roomPassword,
                                    teamCode = teamCode
                                )
                                WhatsAppDispatcher.launchWhatsAppShare(context, msg)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("admin_whatsapp_intent_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ext.borderStrong)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Broadcast via WhatsApp App Intent", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Configurable WhatsApp Business API Webhook Settings
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("WhatsApp Business API Webhook", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Configure your server webhook endpoint to receive structured JSON POST payloads whenever room details are published.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = webhookUrl,
                        onValueChange = { webhookUrl = it },
                        label = { Text("Webhook HTTPS Endpoint URL") },
                        placeholder = { Text("https://api.yourdomain.com/webhooks/whatsapp") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_webhook_url_input")
                    )

                    OutlinedTextField(
                        value = authToken,
                        onValueChange = { authToken = it },
                        label = { Text("Optional Bearer Auth Token") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-trigger webhook on publish", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = autoTrigger,
                            onCheckedChange = { autoTrigger = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ext.emerald)
                        )
                    }

                    OutlinedButton(
                        onClick = { onSaveWhatsAppConfig(webhookUrl, authToken, autoTrigger) },
                        enabled = !busyAction,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("admin_save_webhook_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Webhook Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPayoutsTab(
    tournaments: List<Tournament>,
    selectedTournament: Tournament?,
    entries: List<TournamentEntry>,
    busyAction: Boolean,
    onSelectTournament: (Tournament) -> Unit,
    onDeclareWinners: (Tournament, List<WinnerPayoutInput>, () -> Unit) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val killsMap = remember(selectedTournament?.id) { mutableStateMapOf<String, String>() }
    val placementMap = remember(selectedTournament?.id) { mutableStateMapOf<String, Long>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Match to Declare Winners", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tournaments.filter { it.tournamentStatus != TournamentStatus.CANCELLED }.forEach { t ->
                        val sel = selectedTournament?.id == t.id
                        Surface(
                            onClick = { onSelectTournament(t) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) ext.emeraldContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (sel) ext.emerald else ext.border)
                        ) {
                            Text(
                                text = t.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) ext.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Text(
                        text = "No registered players in this match to credit prizes yet. Players appear here immediately after joining.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(entries, key = { it.userId }) { entry ->
                val rank = placementMap[entry.userId] ?: entry.placement
                val killsStr = killsMap[entry.userId] ?: entry.kills.toString()
                val kills = killsStr.toLongOrNull() ?: 0L
                val rankReward = when (rank) {
                    1L -> selectedTournament?.firstPrize ?: 0L
                    2L -> selectedTournament?.secondPrize ?: 0L
                    3L -> selectedTournament?.thirdPrize ?: 0L
                    else -> 0L
                }
                val killReward = kills * (selectedTournament?.perKillReward ?: 0L)
                val totalCredit = rankReward + killReward

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (totalCredit > 0L) ext.emerald.copy(alpha = 0.5f) else ext.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Slot #${entry.slotNumber} • ${entry.ign}", style = MaterialTheme.typography.titleSmall)
                                Text("UID: ${entry.gameUid}", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            }
                            Text(
                                text = "Credit ${formatInr(totalCredit)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = ext.emerald
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0L to "None", 1L to "1st", 2L to "2nd", 3L to "3rd").forEach { (r, lbl) ->
                                val sel = rank == r
                                Surface(
                                    onClick = { placementMap[entry.userId] = r },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (sel) ext.amberContainer else ext.surfaceElevated,
                                    border = BorderStroke(1.dp, if (sel) ext.amber else ext.border)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            OutlinedTextField(
                                value = killsStr,
                                onValueChange = { killsMap[entry.userId] = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Kills") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(84.dp)
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (selectedTournament != null) {
                            val payouts = entries.mapNotNull { e ->
                                val rank = placementMap[e.userId] ?: e.placement
                                val kills = (killsMap[e.userId] ?: e.kills.toString()).toLongOrNull() ?: 0L
                                val rankPrize = when (rank) {
                                    1L -> selectedTournament.firstPrize
                                    2L -> selectedTournament.secondPrize
                                    3L -> selectedTournament.thirdPrize
                                    else -> 0L
                                }
                                val total = rankPrize + kills * selectedTournament.perKillReward
                                if (total > 0L || rank > 0L || kills > 0L) {
                                    WinnerPayoutInput(
                                        userId = e.userId,
                                        placement = rank,
                                        kills = kills,
                                        totalPrize = total
                                    )
                                } else null
                            }
                            onDeclareWinners(selectedTournament, payouts) {}
                        }
                    },
                    enabled = !busyAction && selectedTournament != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_declare_winners_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.emerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Declare Winners & Auto-Credit Winnings", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun AdminWithdrawalsTab(
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    busyAction: Boolean,
    onProcessWithdrawal: (WithdrawalRequest, approve: Boolean, note: String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val launchedUpiMap = remember { mutableStateMapOf<String, Boolean>() }

    when (withdrawalsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading withdrawal requests...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(withdrawalsState.message, color = ext.danger)
            }
        }

        is UiState.Success -> {
            val list = withdrawalsState.data
            if (list.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No withdrawal requests in queue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { req ->
                        val status = WithdrawalStatus.fromCode(req.status)
                        val method = WithdrawalMethod.fromCode(req.method)
                        val hasUpiId = method == WithdrawalMethod.UPI && req.upiId.isNotBlank()
                        val upiLaunched = launchedUpiMap[req.id] == true
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shadowElevation = ext.cardElevation,
                            border = BorderStroke(
                                width = if (upiLaunched && status == WithdrawalStatus.PENDING) 1.5.dp else 1.dp,
                                color = when {
                                    upiLaunched && status == WithdrawalStatus.PENDING -> ext.emerald
                                    status == WithdrawalStatus.PENDING -> ext.amber.copy(alpha = 0.5f)
                                    else -> ext.border
                                }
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
                                            text = req.playerName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (hasUpiId) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "UPI: ${req.upiId}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val cleanUpi = req.upiId.trim()
                                                        clipboard.setText(AnnotatedString(cleanUpi))
                                                        Toast.makeText(context, "UPI ID copied: $cleanUpi", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .testTag("admin_copy_wdr_upi_${req.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.ContentCopy,
                                                        contentDescription = "Copy UPI ID",
                                                        tint = ext.accent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = if (method == WithdrawalMethod.UPI) "UPI: ${req.upiId}"
                                                else "Bank: ${req.bankAccount} (${req.ifscCode})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatInr(req.amount),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                                            color = ext.emerald
                                        )
                                        StatusPill(
                                            text = status.label,
                                            accentColor = when (status) {
                                                WithdrawalStatus.PENDING -> ext.amber
                                                WithdrawalStatus.APPROVED -> ext.emerald
                                                WithdrawalStatus.REJECTED -> ext.danger
                                            },
                                            containerColor = ext.surfaceElevated
                                        )
                                    }
                                }

                                if (status == WithdrawalStatus.PENDING) {
                                    HorizontalDivider(color = ext.border)

                                    if (hasUpiId) {
                                        Button(
                                            onClick = {
                                                val cleanUpi = req.upiId.trim()
                                                val launched = launchUpiPaymentApp(
                                                    context = context,
                                                    upiId = cleanUpi,
                                                    payeeName = req.playerName.ifBlank { "LobbyX Player" },
                                                    amount = req.amount,
                                                    uniqueCode = "LobbyX Payout"
                                                )
                                                if (launched) {
                                                    launchedUpiMap[req.id] = true
                                                } else {
                                                    clipboard.setText(AnnotatedString(cleanUpi))
                                                    Toast.makeText(
                                                        context,
                                                        "No UPI app found. UPI ID copied: $cleanUpi",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            },
                                            enabled = !busyAction,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("admin_pay_upi_wdr_${req.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ext.accent,
                                                contentColor = ext.onAccent
                                            )
                                        ) {
                                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Pay ${formatInr(req.amount)} via UPI",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                    }

                                    if (upiLaunched) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp),
                                            color = ext.emeraldContainer
                                        ) {
                                            Text(
                                                text = "UPI app opened — tap Approve Paid once transfer succeeds.",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = ext.emerald,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onProcessWithdrawal(req, false, "Rejected — Invalid payout details") },
                                            enabled = !busyAction,
                                            modifier = Modifier.weight(1f).height(44.dp).testTag("admin_reject_wdr_${req.id}"),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.6f))
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, tint = ext.danger, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reject & Refund", color = ext.danger, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = {
                                                launchedUpiMap.remove(req.id)
                                                onProcessWithdrawal(req, true, "Paid via instant UPI/IMPS")
                                            },
                                            enabled = !busyAction,
                                            modifier = Modifier
                                                .weight(if (upiLaunched) 1.25f else 1f)
                                                .height(44.dp)
                                                .testTag("admin_approve_wdr_${req.id}"),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ext.emerald,
                                                contentColor = if (ext.isDark) Color(0xFF031A0D) else Color.White
                                            )
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (upiLaunched) "Approve Paid ✓" else "Approve Paid",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                } else if (req.adminNote.isNotBlank()) {
                                    Text(
                                        text = "Note: ${req.adminNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.textMuted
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
