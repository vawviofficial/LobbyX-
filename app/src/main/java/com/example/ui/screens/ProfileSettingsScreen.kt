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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GameTitle
import com.example.data.model.UiState
import com.example.data.model.UidVerificationStatus
import com.example.data.model.UserProfile
import com.example.data.preferences.ThemeMode
import com.example.ui.components.PainterlyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BgmiBackdropBottom
import com.example.ui.theme.BgmiBackdropTop
import com.example.ui.theme.BgmiPrimary
import com.example.ui.theme.BlazeOrangeBackdropBottom
import com.example.ui.theme.BlazeOrangeBackdropTop
import com.example.ui.theme.BlazeOrangePrimary
import com.example.ui.theme.ElectricBlueBackdropBottom
import com.example.ui.theme.ElectricBlueBackdropTop
import com.example.ui.theme.ElectricBluePrimary
import com.example.ui.theme.FreeFireBackdropBottom
import com.example.ui.theme.FreeFireBackdropTop
import com.example.ui.theme.FreeFirePrimary
import com.example.ui.theme.LightBackdropBottom
import com.example.ui.theme.LightBackdropTop
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.LocalClutchGridColors
import com.example.ui.theme.SolarYellowBackdropBottom
import com.example.ui.theme.SolarYellowBackdropTop
import com.example.ui.theme.SolarYellowPrimary
import com.example.ui.theme.TurfGreenBackdropBottom
import com.example.ui.theme.TurfGreenBackdropTop
import com.example.ui.theme.TurfGreenPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    userProfileState: UiState<UserProfile?>,
    blacklistLockReason: String?,
    busyAction: Boolean,
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSaveProfile: (displayName: String, ign: String, gameUid: String, whatsapp: String, optIn: Boolean) -> Unit,
    onSubmitUidVerification: (game: GameTitle, ign: String, gameUid: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    val profile = (userProfileState as? UiState.Success)?.data
    val isBanned = profile?.isBanned == true || !blacklistLockReason.isNullOrBlank()

    var displayName by remember { mutableStateOf("") }
    var ign by remember { mutableStateOf("") }
    var gameUid by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var whatsappOptIn by remember { mutableStateOf(true) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName
            ign = profile.ign
            gameUid = profile.gameUid
            whatsapp = profile.whatsappNumber
            whatsappOptIn = profile.whatsappOptIn
        }
    }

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Profile Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("profile_settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = ext.chromeSurface,
                titleContentColor = ext.onChrome,
                navigationIconContentColor = ext.onChrome
            )
        )
        HorizontalDivider(thickness = 1.dp, color = ext.chromeBorder)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Game ID & Level Verification Card
            item {
                GameIdVerificationCard(
                    profile = profile,
                    busyAction = busyAction,
                    isBanned = isBanned,
                    onSubmitVerification = onSubmitUidVerification
                )
            }

            // 2. Game Identity & Alerts Card
            item {
                PainterlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Game Identity & Alerts", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )

                        OutlinedTextField(
                            value = ign,
                            onValueChange = { ign = it },
                            label = { Text("Default In-Game Name (IGN)") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_ign_input")
                        )

                        OutlinedTextField(
                            value = gameUid,
                            onValueChange = { gameUid = it },
                            label = { Text("Default Game UID") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_uid_input")
                        )

                        val uidWillResetVerification = profile != null &&
                            (profile.verificationStatus == UidVerificationStatus.VERIFIED ||
                                profile.verificationStatus == UidVerificationStatus.PENDING) &&
                            gameUid.trim() != profile.gameUid.trim()
                        if (uidWillResetVerification) {
                            Text(
                                text = "Changing your Game UID will reset your verification status for Admin re-review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.amber
                            )
                        }

                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text("WhatsApp Number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_whatsapp_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("WhatsApp Room ID Opt-In", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Room ID & Password alerts 15 mins before match",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = whatsappOptIn,
                                onCheckedChange = { whatsappOptIn = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = ext.accent,
                                    checkedThumbColor = ext.onAccent
                                )
                            )
                        }

                        Button(
                            onClick = { onSaveProfile(displayName, ign, gameUid, whatsapp, whatsappOptIn) },
                            enabled = !busyAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_save_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.accent,
                                contentColor = ext.onAccent
                            )
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Save Profile",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // 3. Appearance / 7-Theme Compact 2-Column Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.onBackdropMuted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    PainterlyCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .testTag("theme_mode_selector_card"),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "App Theme",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${themeMode.label} • ${themeMode.subtitle}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ext.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val themeRows = ThemeMode.entries.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                themeRows.forEach { rowModes ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowModes.forEach { mode ->
                                            ThemeSwatchTile(
                                                mode = mode,
                                                selected = themeMode == mode,
                                                onClick = { onSelectThemeMode(mode) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowModes.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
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
}

@Composable
private fun GameIdVerificationCard(
    profile: UserProfile?,
    busyAction: Boolean,
    isBanned: Boolean,
    onSubmitVerification: (game: GameTitle, ign: String, gameUid: String) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val status = profile?.verificationStatus ?: UidVerificationStatus.UNVERIFIED
    var selectedGame by remember { mutableStateOf(GameTitle.FREE_FIRE) }
    var verifyIgn by remember { mutableStateOf("") }
    var verifyUid by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile?.verifiedGame, profile?.ign, profile?.gameUid) {
        if (profile != null) {
            selectedGame = if (profile.verifiedGame.isNotBlank()) {
                GameTitle.fromCode(profile.verifiedGame)
            } else {
                GameTitle.FREE_FIRE
            }
            if (verifyIgn.isBlank() || verifyIgn == profile.ign) {
                verifyIgn = profile.ign
            }
            if (verifyUid.isBlank() || verifyUid == profile.gameUid) {
                verifyUid = profile.gameUid
            }
        }
    }

    val (badgeLabel, badgeAccent, badgeContainer) = when (status) {
        UidVerificationStatus.VERIFIED -> Triple(
            if ((profile?.verifiedLevel ?: 0L) > 0L) "Verified • Lv.${profile?.verifiedLevel}" else "Verified",
            ext.emerald,
            ext.emeraldContainer
        )
        UidVerificationStatus.PENDING -> Triple(
            "Pending Review",
            ext.amber,
            ext.amberContainer
        )
        UidVerificationStatus.REJECTED -> Triple(
            "Rejected",
            ext.danger,
            ext.dangerContainer
        )
        UidVerificationStatus.UNVERIFIED -> Triple(
            "Unverified",
            ext.textMuted,
            ext.surfaceElevated
        )
    }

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

    PainterlyCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_uid_verification_card"),
        cornerRadius = 16.dp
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (status) {
                            UidVerificationStatus.VERIFIED -> Icons.Filled.CheckCircle
                            UidVerificationStatus.PENDING -> Icons.Filled.HourglassTop
                            UidVerificationStatus.REJECTED -> Icons.Filled.ErrorOutline
                            UidVerificationStatus.UNVERIFIED -> Icons.Filled.VerifiedUser
                        },
                        contentDescription = "Game ID Verification",
                        tint = badgeAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Game ID Verification",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                StatusPill(
                    text = badgeLabel,
                    accentColor = badgeAccent,
                    containerColor = badgeContainer
                )
            }

            when (status) {
                UidVerificationStatus.VERIFIED -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ext.emeraldContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val gameLabel = if (profile?.verifiedGame.isNullOrBlank()) "Verified Game"
                            else GameTitle.fromCode(profile?.verifiedGame).label
                            Text(
                                text = "$gameLabel • ${profile?.ign.orEmpty()} (UID: ${profile?.gameUid.orEmpty()})",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ext.emerald
                            )
                            Text(
                                text = "Unlocked for all paid LobbyX matches. Editing your Game UID resets status for re-review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                UidVerificationStatus.PENDING -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ext.amberContainer
                    ) {
                        Text(
                            text = "Admin is verifying your Game UID (${profile?.gameUid.orEmpty()}) for Account Level 40+. Free matches stay open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.amber,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                UidVerificationStatus.REJECTED -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ext.dangerContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Verification Rejected",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ext.danger
                            )
                            Text(
                                text = profile?.verificationNote?.ifBlank { "Account below Level 40 or invalid Game UID." }
                                    ?: "Account below Level 40 or invalid Game UID.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                UidVerificationStatus.UNVERIFIED -> {
                    Text(
                        text = "Verify your Free Fire or BGMI UID (Level 40+ required) once to unlock all paid lobbies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Segmented Game Selector (Free Fire | BGMI)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = ext.surfaceElevated
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(GameTitle.FREE_FIRE, GameTitle.BGMI).forEach { gameOption ->
                        val selected = selectedGame == gameOption
                        Surface(
                            onClick = { selectedGame = gameOption; localError = null },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("verify_game_${gameOption.code.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (selected && !ext.isDark) 1.dp else 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = gameOption.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = verifyIgn,
                onValueChange = { verifyIgn = it; localError = null },
                label = { Text("In-Game Name (IGN)") },
                placeholder = { Text("Exact Free Fire / BGMI name") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_ign_input")
            )

            OutlinedTextField(
                value = verifyUid,
                onValueChange = { verifyUid = it; localError = null },
                label = { Text("Game UID") },
                placeholder = { Text("e.g. 1842950123") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_uid_input")
            )

            Text(
                text = "Note: Minimum in-game Level 40 is required for UID verification and paid tournaments.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .testTag("verify_uid_level40_note")
            )

            if (localError != null) {
                Text(
                    text = localError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.danger
                )
            }

            val sameVerifiedUid = status == UidVerificationStatus.VERIFIED &&
                verifyUid.trim() == profile?.gameUid?.trim() &&
                selectedGame.code == profile?.verifiedGame

            Button(
                onClick = {
                    val cleanIgn = verifyIgn.trim()
                    val cleanUid = verifyUid.trim()
                    when {
                        cleanIgn.length !in 2..30 -> localError = "Enter your exact IGN (2–30 characters)."
                        cleanUid.length !in 4..24 -> localError = "Enter a valid Game UID (4–24 characters)."
                        else -> {
                            localError = null
                            onSubmitVerification(selectedGame, cleanIgn, cleanUid)
                        }
                    }
                },
                enabled = !busyAction && !isBanned && !sameVerifiedUid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("verify_uid_submit_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accent,
                    contentColor = ext.onAccent,
                    disabledContainerColor = ext.surfaceElevated,
                    disabledContentColor = ext.textMuted
                )
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                val ctaLabel = when {
                    sameVerifiedUid -> "Game UID Verified"
                    status == UidVerificationStatus.VERIFIED -> "Re-Submit New UID for Verification"
                    status == UidVerificationStatus.PENDING -> "Update Pending Verification"
                    status == UidVerificationStatus.REJECTED -> "Re-Submit for Verification"
                    else -> "Submit for Verification"
                }
                Text(ctaLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun ThemeSwatchTile(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    val (gradTop, gradBottom, accentDot) = when (mode) {
        ThemeMode.FREE_FIRE -> Triple(FreeFireBackdropTop, FreeFireBackdropBottom, FreeFirePrimary)
        ThemeMode.BGMI -> Triple(BgmiBackdropTop, BgmiBackdropBottom, BgmiPrimary)
        ThemeMode.LIGHT -> Triple(LightBackdropTop, LightBackdropBottom, LightPrimary)
        ThemeMode.SOLAR_YELLOW -> Triple(SolarYellowBackdropTop, SolarYellowBackdropBottom, SolarYellowPrimary)
        ThemeMode.ELECTRIC_BLUE -> Triple(ElectricBlueBackdropTop, ElectricBlueBackdropBottom, ElectricBluePrimary)
        ThemeMode.TURF_GREEN -> Triple(TurfGreenBackdropTop, TurfGreenBackdropBottom, TurfGreenPrimary)
        ThemeMode.BLAZE_ORANGE -> Triple(BlazeOrangeBackdropTop, BlazeOrangeBackdropBottom, BlazeOrangePrimary)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(58.dp)
            .testTag("theme_mode_${mode.storageKey}"),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ext.accentContainer else ext.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ext.accent else ext.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(gradTop, gradBottom)))
                    .border(
                        width = 1.dp,
                        color = if (mode == ThemeMode.LIGHT) Color(0x33111827) else Color(0x33FFFFFF),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.BottomEnd
            ) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentDot)
                        .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (selected) ext.accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected theme",
                    tint = ext.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

