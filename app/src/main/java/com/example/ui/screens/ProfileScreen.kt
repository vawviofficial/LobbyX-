package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.UiState
import com.example.data.model.UidVerificationStatus
import com.example.data.model.UserProfile
import com.example.data.remote.WhatsAppDispatcher
import com.example.ui.components.BannedAccountBanner
import com.example.ui.components.PainterlyCard
import com.example.ui.components.StartupNoticeDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.LocalClutchGridColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userProfileState: UiState<UserProfile?>,
    isAdmin: Boolean,
    blacklistLockReason: String?,
    onOpenProfileSettings: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val profile = (userProfileState as? UiState.Success)?.data
    val banBannerReason = when {
        profile?.isBanned == true -> profile.banReason.ifBlank { "Fair Play Violation — Permanent Ban" }
        !blacklistLockReason.isNullOrBlank() -> blacklistLockReason
        else -> null
    }

    var showAboutSheet by remember { mutableStateOf(false) }
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val status = profile?.verificationStatus ?: UidVerificationStatus.UNVERIFIED
    val (verificationLabel, verificationAccent, verificationContainer) = when (status) {
        UidVerificationStatus.VERIFIED -> Triple(
            if ((profile?.verifiedLevel ?: 0L) > 0L) "VERIFIED • LV.${profile?.verifiedLevel}" else "VERIFIED",
            ext.emerald,
            ext.emeraldContainer
        )
        UidVerificationStatus.PENDING -> Triple(
            "PENDING",
            ext.amber,
            ext.amberContainer
        )
        UidVerificationStatus.REJECTED -> Triple(
            "REJECTED",
            ext.danger,
            ext.dangerContainer
        )
        UidVerificationStatus.UNVERIFIED -> Triple(
            "UNVERIFIED",
            ext.textMuted,
            ext.surfaceElevated
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Profile Header Title (no top-right headset icon)
        item {
            Text(
                text = "Profile",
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

        // 1. Profile Header Card (Avatar, Name, Email, ADMIN + Verification Pill, 4-Column Career Stats)
        item {
            PainterlyCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_header_card"),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ext.accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Player Avatar",
                                tint = ext.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profile?.displayName?.ifBlank { "ClutchPlayer" } ?: "Loading...",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isAdmin) {
                                    StatusPill(
                                        text = "ADMIN",
                                        accentColor = ext.amber,
                                        containerColor = ext.amberContainer
                                    )
                                }
                                StatusPill(
                                    text = verificationLabel,
                                    accentColor = verificationAccent,
                                    containerColor = verificationContainer,
                                    leadingDot = status == UidVerificationStatus.VERIFIED ||
                                        status == UidVerificationStatus.PENDING,
                                    modifier = Modifier.testTag("profile_verification_status_pill")
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)

                    // Unified 4-Column Horizontal Career Stats Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CareerStatColumn("Matches", "${profile?.matchesPlayed ?: 0}", Modifier.weight(1f))
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = ext.border
                        )
                        CareerStatColumn("Wins", "${profile?.matchesWon ?: 0}", Modifier.weight(1f))
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = ext.border
                        )
                        CareerStatColumn("Kills", "${profile?.totalKills ?: 0}", Modifier.weight(1f))
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = ext.border
                        )
                        CareerStatColumn(
                            label = "Won",
                            value = formatInr(profile?.totalWinnings ?: 0L),
                            modifier = Modifier.weight(1.15f),
                            valueColor = ext.emerald
                        )
                    }
                }
            }
        }

        // 2. Admin Console Row (Strictly visible to Admins only)
        if (isAdmin) {
            item {
                PainterlyCard(
                    onClick = onOpenAdminConsole,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_admin_console_card"),
                    cornerRadius = 14.dp,
                    containerColor = ext.amberContainer,
                    borderColor = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.amber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin Console",
                                tint = ext.amber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LobbyX Admin Console",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.amber
                            )
                            Text(
                                text = "Matches, deposits, UID review, payouts & bans",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = ext.amber
                        )
                    }
                }
            }
        }

        // 3. Clean Menu Card (Profile Settings, Help & Support, About, Sign Out)
        item {
            PainterlyCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileMenuRow(
                        icon = Icons.Filled.ManageAccounts,
                        iconTint = ext.accent,
                        iconContainer = ext.accentContainer,
                        title = "Profile Settings",
                        subtitle = "Game ID Verification, IGN, UID, Alerts & Theme",
                        onClick = onOpenProfileSettings,
                        testTag = "profile_menu_settings_row"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)

                    ProfileMenuRow(
                        icon = Icons.Filled.HeadsetMic,
                        iconTint = ext.emerald,
                        iconContainer = ext.emeraldContainer,
                        title = "Help & Support",
                        subtitle = "Official WhatsApp • ${WhatsAppDispatcher.OFFICIAL_SUPPORT_DISPLAY}",
                        subtitleTabular = true,
                        onClick = {
                            WhatsAppDispatcher.launchSupportWhatsApp(
                                context = context,
                                userId = profile?.userId.orEmpty(),
                                ign = profile?.ign.orEmpty(),
                                gameUid = profile?.gameUid.orEmpty(),
                                topic = "Profile / Account Support"
                            )
                        },
                        testTag = "profile_whatsapp_support_button"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)

                    ProfileMenuRow(
                        icon = Icons.Filled.Info,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconContainer = ext.surfaceElevated,
                        title = "About",
                        subtitle = "App version, Fair Play & Rules",
                        onClick = { showAboutSheet = true },
                        testTag = "profile_menu_about_row"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)

                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        iconTint = ext.danger,
                        iconContainer = ext.dangerContainer,
                        title = "Sign Out",
                        titleColor = ext.danger,
                        chevronTint = ext.danger.copy(alpha = 0.7f),
                        onClick = { showSignOutDialog = true },
                        testTag = "profile_sign_out_button"
                    )
                }
            }
        }
    }

    if (showAboutSheet) {
        AboutLobbyXBottomSheet(
            onDismiss = { showAboutSheet = false },
            onViewImportantNotice = {
                showAboutSheet = false
                showNoticeDialog = true
            },
            onContactSupport = {
                showAboutSheet = false
                WhatsAppDispatcher.launchSupportWhatsApp(
                    context = context,
                    userId = profile?.userId.orEmpty(),
                    ign = profile?.ign.orEmpty(),
                    gameUid = profile?.gameUid.orEmpty(),
                    topic = "About & Fair Play Inquiry"
                )
            },
            onCopySupportNumber = {
                WhatsAppDispatcher.copySupportNumberToClipboard(context, showToast = true)
            }
        )
    }

    if (showNoticeDialog) {
        StartupNoticeDialog(
            showDontShowAgainOption = false,
            requireExplicitGotIt = false,
            onConfirm = { showNoticeDialog = false },
            onDismissRequest = { showNoticeDialog = false }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Sign Out?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "You can sign back in anytime with your Google account to access your wallet, verified Game UID, and match history.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    modifier = Modifier.testTag("cancel_sign_out_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    title: String,
    subtitle: String? = null,
    subtitleTabular: Boolean = false,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    chevronTint: Color = LocalClutchGridColors.current.textMuted,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = if (subtitleTabular) {
                        MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = chevronTint
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutLobbyXBottomSheet(
    onDismiss: () -> Unit,
    onViewImportantNotice: () -> Unit,
    onContactSupport: () -> Unit,
    onCopySupportNumber: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Header + Version Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_clutchgrid_logo_1796905603241),
                    contentDescription = "LobbyX Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LobbyX",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        StatusPill(
                            text = "v${BuildConfig.VERSION_NAME}",
                            accentColor = ext.accent,
                            containerColor = ext.accentContainer
                        )
                    }
                    Text(
                        text = "Competitive BGMI & Free Fire Tournaments",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Fair Play & Rules Summary Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ext.surfaceElevated
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "FAIR PLAY & TOURNAMENT RULES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.textMuted
                    )
                    AboutRuleRow(
                        icon = Icons.Filled.VerifiedUser,
                        tint = ext.emerald,
                        title = "Verified Game UID (Level 40+)",
                        description = "Paid lobbies require a one-time Admin-verified BGMI or Free Fire UID to keep matches smurf-free."
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)
                    AboutRuleRow(
                        icon = Icons.Filled.GppGood,
                        tint = ext.amber,
                        title = "Zero-Tolerance Anti-Cheat",
                        description = "Emulators, panel hacks, teaming, and GFX/script exploits result in permanent device & account bans."
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = ext.border)
                    AboutRuleRow(
                        icon = Icons.Filled.AccountBalanceWallet,
                        tint = ext.emerald,
                        title = "Transparent Wallet & Payouts",
                        description = "Prizes credit straight to Winnings with UPI withdrawals starting at ₹20."
                    )
                }
            }

            // Quick Re-Open Link for Full Tournament Notice
            Surface(
                onClick = onViewImportantNotice,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_view_important_notice_button"),
                shape = RoundedCornerShape(12.dp),
                color = ext.surfaceElevated
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "View Important Notice",
                            tint = ext.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "View Important Notice & Rules",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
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

            // Support CTA & Copy Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onContactSupport,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("about_whatsapp_support_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accent,
                        contentColor = ext.onAccent
                    )
                ) {
                    Icon(Icons.Filled.HeadsetMic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "WhatsApp Support",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
                OutlinedButton(
                    onClick = onCopySupportNumber,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("about_copy_support_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Support Number", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutRuleRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CareerStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val ext = LocalClutchGridColors.current
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
