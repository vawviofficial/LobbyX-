package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UidVerificationStatus
import com.example.data.model.UserProfile
import com.example.data.model.ViolationType
import com.example.data.model.calculateSplitDeduction
import com.example.data.remote.WhatsAppDispatcher
import com.example.security.DeviceIntegrityChecker
import com.example.security.DeviceIntegrityResult
import com.example.ui.components.BannedAccountBanner
import com.example.ui.components.FairPlayAlertDialog
import com.example.ui.components.ReportPlayerBottomSheet
import com.example.ui.components.ReportPlayerTriggerCard
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.PainterlyCard
import com.example.ui.components.TacticalBannerImage
import com.example.ui.components.formatInr
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.LocalClutchGridColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailAndJoinScreen(
    tournament: Tournament?,
    userProfile: UserProfile?,
    currentUserId: String,
    isAlreadyJoined: Boolean,
    adminEmulatorTestMode: Boolean,
    blacklistLockReason: String?,
    busyAction: Boolean,
    onBack: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWaitingRoom: (String) -> Unit,
    onSubmitPlayerReport: (
        tournamentId: String,
        tournamentTitle: String,
        suspectUid: String,
        violationType: ViolationType,
        description: String,
        evidenceUrl: String,
        whatsappProofHandoff: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onConfirmPayAndJoin: (
        ign: String,
        gameUid: String,
        whatsappNumber: String,
        whatsappOptIn: Boolean,
        onJoined: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    var showPayModal by remember { mutableStateOf(false) }
    var showUidVerificationDialog by remember { mutableStateOf(false) }
    var fairPlayAlertResult by remember { mutableStateOf<DeviceIntegrityResult?>(null) }
    var showReportSheet by remember { mutableStateOf(false) }

    val effectiveBanReason = when {
        userProfile?.isBanned == true -> userProfile.banReason.ifBlank { "Fair Play Violation — Permanent Ban" }
        !blacklistLockReason.isNullOrBlank() -> blacklistLockReason
        else -> null
    }
    val isBlockedByBan = effectiveBanReason != null
    val requiresUidVerification = tournament != null &&
        tournament.entryFee > 0L &&
        userProfile?.isUidVerified != true

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Match Briefing", style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("match_detail_back")) {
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
        bottomBar = {
            if (tournament != null) {
                Surface(color = ext.chromeSurface) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = ext.chromeBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "ENTRY FEE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.onChromeMuted
                                )
                                Text(
                                    text = if (tournament.entryFee == 0L) "FREE" else formatInr(tournament.entryFee),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ext.emerald
                                )
                            }

                            Button(
                                onClick = {
                                    if (isAlreadyJoined) {
                                        onOpenWaitingRoom(tournament.id)
                                    } else {
                                        // Paid Match Game UID Verification Gate (Level 40+ required; applies uniformly to all accounts)
                                        if (requiresUidVerification) {
                                            showUidVerificationDialog = true
                                            return@Button
                                        }
                                        // Pre-Join Device Integrity Gate for Paid Tournaments
                                        if (tournament.entryFee > 0L && !adminEmulatorTestMode) {
                                            val check = DeviceIntegrityChecker.evaluate(context)
                                            if (check.isCompromised) {
                                                fairPlayAlertResult = check
                                                return@Button
                                            }
                                        }
                                        showPayModal = true
                                    }
                                },
                                enabled = isAlreadyJoined || (!isBlockedByBan && !tournament.slotsFull && tournament.tournamentStatus == TournamentStatus.UPCOMING),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("open_pay_join_modal_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!isAlreadyJoined && requiresUidVerification) ext.amber else ext.accent,
                                    contentColor = if (!isAlreadyJoined && requiresUidVerification) MaterialTheme.colorScheme.onSecondary else ext.onAccent,
                                    disabledContainerColor = ext.surfaceElevated,
                                    disabledContentColor = ext.textMuted
                                )
                            ) {
                                Text(
                                    text = when {
                                        isAlreadyJoined -> "Open Waiting Room"
                                        isBlockedByBan -> "Account Suspended"
                                        tournament.slotsFull -> "Lobby Full"
                                        tournament.tournamentStatus == TournamentStatus.COMPLETED -> "Match Completed"
                                        requiresUidVerification -> "Verify UID to Join"
                                        tournament.entryFee == 0L -> "Join Free Match"
                                        else -> "Pay & Join Match"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (tournament == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ext.accent)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (effectiveBanReason != null) {
                item {
                    BannedAccountBanner(
                        reason = effectiveBanReason,
                        onContactSupport = {
                            WhatsAppDispatcher.launchBanSupportWhatsApp(
                                context = context,
                                userId = currentUserId,
                                ign = userProfile?.ign.orEmpty(),
                                gameUid = userProfile?.gameUid.orEmpty(),
                                banReason = effectiveBanReason
                            )
                        }
                    )
                }
            }

            if (requiresUidVerification && !isAlreadyJoined && !isBlockedByBan) {
                item {
                    val vStatus = userProfile?.verificationStatus ?: UidVerificationStatus.UNVERIFIED
                    val accent = if (vStatus == UidVerificationStatus.REJECTED) ext.danger else ext.amber
                    val container = if (vStatus == UidVerificationStatus.REJECTED) ext.dangerContainer else ext.amberContainer
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("match_detail_uid_gate_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = container,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = when (vStatus) {
                                        UidVerificationStatus.PENDING -> "Game UID Verification Pending"
                                        UidVerificationStatus.REJECTED -> "Game UID Verification Rejected"
                                        else -> "Game UID Verification Required"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                            Text(
                                text = when (vStatus) {
                                    UidVerificationStatus.PENDING ->
                                        "Your UID is awaiting Admin Level 40+ review. Once approved, all paid lobbies unlock automatically."
                                    UidVerificationStatus.REJECTED ->
                                        "Reason: ${userProfile?.verificationNote?.ifBlank { "Account below Level 40" }}. Update your Game UID in Profile to re-verify."
                                    else ->
                                        "Verify your Game UID (Level 40+ required) in Profile before joining paid matches."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedButton(
                                onClick = onOpenProfile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("match_detail_go_profile_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "Go to Profile Verification",
                                    color = accent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            if (adminEmulatorTestMode && tournament.entryFee > 0L) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ext.amberContainer,
                        border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Admin Emulator Test Mode Active — Paid device integrity block bypassed for preview testing.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.amber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Hero Card
            item {
                PainterlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            TacticalBannerImage(
                                bannerKey = tournament.bannerKey,
                                contentDescription = tournament.mapName,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    text = tournament.gameTitle.label,
                                    accentColor = ext.bannerOverlayText,
                                    containerColor = ext.bannerChipScrim
                                )
                                StatusPill(
                                    text = "${tournament.gameMode.label} • ${tournament.mapName}",
                                    accentColor = ext.amber,
                                    containerColor = ext.bannerChipAmberScrim
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = tournament.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = ext.bannerOverlayText
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = ext.amber, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = formatMatchDateTime(tournament.startTimeMillis),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = ext.bannerOverlayText.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.padding(14.dp)) {
                            SlotProgressBar(
                                joinedSlots = tournament.joinedSlots,
                                maxSlots = tournament.maxSlots
                            )
                        }
                    }
                }
            }

            // Prize Distribution Breakdown
            item {
                PainterlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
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
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(20.dp))
                                Text("Prize Distribution", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Total ${formatInr(tournament.prizePool)}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ext.emerald
                            )
                        }

                        HorizontalDivider(color = ext.border)

                        PrizeRow(rank = "1st Place (Winner)", amount = formatInr(tournament.firstPrize), highlight = true)
                        PrizeRow(rank = "2nd Place (Runner-Up)", amount = formatInr(tournament.secondPrize))
                        if (tournament.thirdPrize > 0L) {
                            PrizeRow(rank = "3rd Place", amount = formatInr(tournament.thirdPrize))
                        }
                        PrizeRow(rank = "Per Kill Reward", amount = "${formatInr(tournament.perKillReward)} / Kill")
                    }
                }
            }

            // Fair Play & Anti-Cheat Rules
            item {
                PainterlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, tint = ext.amber, modifier = Modifier.size(20.dp))
                            Text("Strict Fair Play Rules", style = MaterialTheme.typography.titleMedium)
                        }
                        HorizontalDivider(color = ext.border)
                        val rules = tournament.rules.ifEmpty {
                            listOf(
                                "Mobile devices only — emulators & hacks lead to instant disqualification.",
                                "Room ID & Password unlock 15 minutes before match start.",
                                "Prizes auto-credit to Winning Cash upon verification."
                            )
                        }
                        rules.forEachIndexed { idx, rule ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "0${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = ext.amber
                                )
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            // Subtle Report Suspicious Player CTA on Completed Matches (or Joined Matches)
            if (tournament.tournamentStatus == TournamentStatus.COMPLETED || isAlreadyJoined) {
                item {
                    ReportPlayerTriggerCard(
                        onClick = { showReportSheet = true },
                        testTag = "match_detail_report_player_button"
                    )
                }
            }
        }
    }

    if (showUidVerificationDialog) {
        val vStatus = userProfile?.verificationStatus ?: UidVerificationStatus.UNVERIFIED
        AlertDialog(
            onDismissRequest = { showUidVerificationDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = "Verification Required",
                    tint = if (vStatus == UidVerificationStatus.REJECTED) ext.danger else ext.amber,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Game UID Verification Required",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Verify your Game UID (Level 40+ required) in Profile before joining paid matches.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (vStatus == UidVerificationStatus.PENDING) {
                        Text(
                            text = "Current Status: Pending Admin Review.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.amber
                        )
                    } else if (vStatus == UidVerificationStatus.REJECTED) {
                        Text(
                            text = "Rejected: ${userProfile?.verificationNote?.ifBlank { "Account below Level 40" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUidVerificationDialog = false
                        onOpenProfile()
                    },
                    modifier = Modifier.testTag("uid_gate_dialog_profile_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accent,
                        contentColor = ext.onAccent
                    )
                ) {
                    Text("Verify in Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUidVerificationDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (fairPlayAlertResult != null) {
        FairPlayAlertDialog(
            integrityResult = fairPlayAlertResult!!,
            onDismiss = { fairPlayAlertResult = null }
        )
    }

    if (showReportSheet && tournament != null) {
        ReportPlayerBottomSheet(
            tournamentTitle = tournament.title,
            reporterUid = currentUserId,
            reporterIgn = userProfile?.ign.orEmpty(),
            reporterGameUid = userProfile?.gameUid.orEmpty(),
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

    if (showPayModal && tournament != null) {
        PayAndJoinModalSheet(
            tournament = tournament,
            userProfile = userProfile,
            busyAction = busyAction,
            onDismiss = { showPayModal = false },
            onAddMoneyClick = {
                showPayModal = false
                onOpenWallet()
            },
            onConfirmJoin = { ign, uid, phone, optIn, onError ->
                onConfirmPayAndJoin(
                    ign, uid, phone, optIn,
                    {
                        showPayModal = false
                        onOpenWaitingRoom(tournament.id)
                    },
                    onError
                )
            }
        )
    }
}

@Composable
private fun PrizeRow(
    rank: String,
    amount: String,
    highlight: Boolean = false
) {
    val ext = LocalClutchGridColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) ext.emeraldContainer else ext.surfaceElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rank,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) ext.emerald else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayAndJoinModalSheet(
    tournament: Tournament,
    userProfile: UserProfile?,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onAddMoneyClick: () -> Unit,
    onConfirmJoin: (
        ign: String,
        gameUid: String,
        whatsappNumber: String,
        whatsappOptIn: Boolean,
        onError: (String) -> Unit
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var ign by remember(userProfile) { mutableStateOf(userProfile?.ign.orEmpty()) }
    var gameUid by remember(userProfile) { mutableStateOf(userProfile?.gameUid.orEmpty()) }
    var whatsappNumber by remember(userProfile) { mutableStateOf(userProfile?.whatsappNumber.orEmpty()) }
    var whatsappOptIn by remember(userProfile) { mutableStateOf(userProfile?.whatsappOptIn ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    val preview = calculateSplitDeduction(
        entryFee = tournament.entryFee,
        bonusBalance = userProfile?.bonusBalance ?: 0L,
        depositBalance = userProfile?.depositBalance ?: 0L,
        winningBalance = userProfile?.winningBalance ?: 0L
    )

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
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Confirm Entry & Player Details",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "${tournament.title} • ${tournament.mapName} (${tournament.gameMode.label})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = ign,
                onValueChange = { ign = it; localError = null },
                label = { Text("In-Game Name (IGN)") },
                placeholder = { Text("Exact BGMI / Free Fire name") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_ign_input")
            )

            val lockVerifiedUid = tournament.entryFee > 0L && userProfile?.isUidVerified == true && userProfile.gameUid.isNotBlank()
            OutlinedTextField(
                value = if (lockVerifiedUid) userProfile!!.gameUid else gameUid,
                onValueChange = { if (!lockVerifiedUid) { gameUid = it; localError = null } },
                readOnly = lockVerifiedUid,
                label = { Text(if (lockVerifiedUid) "Verified Game UID" else "Game UID") },
                placeholder = { Text("e.g. 5123456789") },
                trailingIcon = if (lockVerifiedUid) {
                    {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Verified UID",
                            tint = ext.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null,
                supportingText = if (lockVerifiedUid) {
                    {
                        val lv = userProfile?.verifiedLevel ?: 0L
                        val lvSuffix = if (lv > 0L) " • Lv.$lv" else ""
                        Text("Locked to your verified Game UID$lvSuffix", color = ext.emerald)
                    }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_uid_input")
            )

            OutlinedTextField(
                value = whatsappNumber,
                onValueChange = { whatsappNumber = it; localError = null },
                label = { Text("WhatsApp Number (for Room ID alerts)") },
                placeholder = { Text("10-digit mobile number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_whatsapp_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = whatsappOptIn,
                    onCheckedChange = { whatsappOptIn = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = ext.accent,
                        checkmarkColor = ext.onAccent
                    )
                )
                Text(
                    text = "Send Room ID & Password alert to my WhatsApp 15 mins before match",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Split Wallet Deduction Summary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = ext.surfaceElevated,
                border = BorderStroke(1.dp, if (preview.hasEnoughFunds) ext.border else ext.danger.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(16.dp))
                            Text("Wallet Deduction", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = if (tournament.entryFee == 0L) "FREE" else formatInr(tournament.entryFee),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                            color = ext.emerald
                        )
                    }
                    if (tournament.entryFee > 0L) {
                        Text(
                            text = "Bonus: ${formatInr(preview.bonusUsed)}  •  Deposit: ${formatInr(preview.depositUsed)}  •  Winnings: ${formatInr(preview.winningUsed)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!preview.hasEnoughFunds) {
                        Text(
                            text = "Shortfall of ${formatInr(preview.shortfall)}. Add money to Wallet to complete entry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger
                        )
                    }
                }
            }

            if (localError != null) {
                Text(
                    text = localError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.danger
                )
            }

            if (preview.hasEnoughFunds) {
                Button(
                    onClick = {
                        localError = null
                        onConfirmJoin(ign, gameUid, whatsappNumber, whatsappOptIn) { err ->
                            localError = err
                        }
                    },
                    enabled = !busyAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_pay_join_button"),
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
                        Spacer(Modifier.width(8.dp))
                        Text("Processing Atomic Entry...")
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        val label = if (tournament.entryFee == 0L) "Confirm Free Entry"
                        else "Pay ${formatInr(tournament.entryFee)} & Join"
                        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            } else {
                Button(
                    onClick = onAddMoneyClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("shortfall_add_money_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.amber,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text("Add ${formatInr(preview.shortfall)} to Wallet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
