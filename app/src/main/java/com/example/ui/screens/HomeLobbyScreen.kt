package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FeeTier
import com.example.data.model.GameMode
import com.example.data.model.GameTitle
import com.example.data.model.JoinedMatchRecord
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.WhatsAppDispatcher
import com.example.ui.components.BannedAccountBanner
import com.example.ui.components.PainterlyCard
import com.example.ui.components.SkeletonTournamentCard
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalBannerImage
import com.example.ui.components.formatInr
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.LocalClutchGridColors
import com.example.ui.viewmodel.LobbyFilterState

@Composable
fun HomeLobbyScreen(
    userProfileState: UiState<UserProfile?>,
    tournamentsState: UiState<List<Tournament>>,
    joinedMatches: List<JoinedMatchRecord>,
    filterState: LobbyFilterState,
    blacklistLockReason: String?,
    onSelectGame: (GameTitle?) -> Unit,
    onSelectMode: (GameMode?) -> Unit,
    onSelectFeeTier: (FeeTier) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenSupport: () -> Unit = {},
    onOpenTournamentDetail: (String) -> Unit,
    onOpenWaitingRoom: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val joinedIds = joinedMatches.map { it.tournamentId }.toSet()
    val profile = (userProfileState as? UiState.Success)?.data
    val banBannerReason = when {
        profile?.isBanned == true -> profile.banReason.ifBlank { "Fair Play Violation — Permanent Ban" }
        !blacklistLockReason.isNullOrBlank() -> blacklistLockReason
        else -> null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sleek Top Header: Brand + Support Icon + Live Wallet Balance Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_clutchgrid_logo_1796905603241),
                        contentDescription = "LobbyX Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            text = "LobbyX",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ext.onBackdrop
                        )
                        Text(
                            text = "Esports Arena",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.onBackdropMuted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenSupport,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("header_support_button"),
                        shape = CircleShape,
                        color = ext.backdropPillSurface,
                        shadowElevation = if (!ext.isDark) 3.dp else 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.HeadsetMic,
                                contentDescription = "24/7 Support",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenWallet,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("header_wallet_pill"),
                        shape = RoundedCornerShape(999.dp),
                        color = ext.backdropPillSurface,
                        shadowElevation = if (!ext.isDark) 3.dp else 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = "Open Wallet",
                                tint = ext.emerald,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = formatInr(profile?.totalBalance ?: 0L),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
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

        // 1. Top Segmented Game Switcher (All | BGMI | Free Fire)
        item {
            SegmentedGameSwitcher(
                selectedGame = filterState.selectedGame,
                onSelectGame = onSelectGame
            )
        }

        // 2. Single Compact Horizontal Filter Row (All, Solo, Duo, Squad, Clash Squad, Free, Paid)
        item {
            val isAllSelected = filterState.selectedMode == null && filterState.selectedFeeTier == FeeTier.ALL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinimalFilterPill(
                    label = "All",
                    selected = isAllSelected,
                    onClick = {
                        onSelectMode(null)
                        onSelectFeeTier(FeeTier.ALL)
                    },
                    testTag = "filter_mode_all"
                )
                GameMode.entries.forEach { mode ->
                    val selected = filterState.selectedMode == mode
                    MinimalFilterPill(
                        label = mode.label,
                        selected = selected,
                        onClick = { onSelectMode(if (selected) null else mode) },
                        testTag = "filter_mode_${mode.code.lowercase()}"
                    )
                }
                MinimalFilterPill(
                    label = "Free",
                    selected = filterState.selectedFeeTier == FeeTier.FREE,
                    onClick = {
                        onSelectFeeTier(
                            if (filterState.selectedFeeTier == FeeTier.FREE) FeeTier.ALL else FeeTier.FREE
                        )
                    },
                    testTag = "filter_fee_free"
                )
                MinimalFilterPill(
                    label = "Paid",
                    selected = filterState.selectedFeeTier == FeeTier.PAID,
                    accentColor = ext.amber,
                    onClick = {
                        onSelectFeeTier(
                            if (filterState.selectedFeeTier == FeeTier.PAID) FeeTier.ALL else FeeTier.PAID
                        )
                    },
                    testTag = "filter_fee_paid"
                )
            }
        }

        // Tournament Feed
        when (tournamentsState) {
            is UiState.Loading -> {
                items(3) {
                    SkeletonTournamentCard()
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ext.dangerContainer
                    ) {
                        Text(
                            text = tournamentsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.danger,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val activeList = tournamentsState.data.filter {
                    it.tournamentStatus != TournamentStatus.CANCELLED
                }
                if (activeList.isEmpty()) {
                    item {
                        EmptyLobbyCard(
                            onResetFilters = {
                                onSelectGame(null)
                                onSelectMode(null)
                                onSelectFeeTier(FeeTier.ALL)
                            }
                        )
                    }
                } else {
                    items(activeList, key = { it.id }) { tournament ->
                        val isJoined = joinedIds.contains(tournament.id)
                        TournamentLobbyCard(
                            tournament = tournament,
                            isJoined = isJoined,
                            onClickCard = {
                                if (isJoined) onOpenWaitingRoom(tournament.id)
                                else onOpenTournamentDetail(tournament.id)
                            },
                            onPrimaryCta = {
                                if (isJoined) onOpenWaitingRoom(tournament.id)
                                else onOpenTournamentDetail(tournament.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedGameSwitcher(
    selectedGame: GameTitle?,
    onSelectGame: (GameTitle?) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val options = listOf(
        Triple("All", null, "filter_game_all"),
        Triple("BGMI", GameTitle.BGMI, "filter_game_bgmi"),
        Triple("Free Fire", GameTitle.FREE_FIRE, "filter_game_freefire")
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (ext.isDark) ext.surfaceElevated else Color.White.copy(alpha = 0.94f),
        shadowElevation = if (!ext.isDark) 3.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (label, gameValue, tag) ->
                val selected = selectedGame == gameValue
                Surface(
                    onClick = { onSelectGame(gameValue) },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag(tag),
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) {
                        if (ext.isDark) MaterialTheme.colorScheme.surface else ext.accent
                    } else {
                        Color.Transparent
                    },
                    shadowElevation = if (selected && !ext.isDark) 1.5.dp else 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                if (ext.isDark) ext.accent else ext.onAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    accentColor: Color = LocalClutchGridColors.current.accent
) {
    val ext = LocalClutchGridColors.current
    val containerColor = if (ext.isDark) {
        if (selected) accentColor.copy(alpha = 0.16f) else ext.surfaceElevated
    } else {
        if (selected) accentColor else Color.White.copy(alpha = 0.94f)
    }
    val contentColor = if (ext.isDark) {
        if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = if (!ext.isDark) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TournamentLobbyCard(
    tournament: Tournament,
    isJoined: Boolean,
    onClickCard: () -> Unit,
    onPrimaryCta: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val status = tournament.tournamentStatus

    PainterlyCard(
        onClick = onClickCard,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_card_${tournament.id}"),
        cornerRadius = 16.dp,
        borderColor = if (isJoined) ext.emerald.copy(alpha = 0.45f) else ext.border
    ) {
        Column {
            // Full-bleed edge-to-edge banner with dark bottom gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                TacticalBannerImage(
                    bannerKey = tournament.bannerKey,
                    contentDescription = "${tournament.mapName} Map Banner",
                    modifier = Modifier.fillMaxSize()
                )

                // Top Overlay Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = tournament.gameTitle.label,
                            accentColor = ext.bannerOverlayText,
                            containerColor = ext.bannerChipScrim
                        )
                        StatusPill(
                            text = tournament.gameMode.label,
                            accentColor = ext.amber,
                            containerColor = ext.bannerChipAmberScrim
                        )
                    }
                    when {
                        isJoined -> StatusPill(
                            text = "JOINED",
                            accentColor = ext.emerald,
                            containerColor = ext.emeraldContainer,
                            leadingDot = true
                        )
                        status == TournamentStatus.LIVE -> StatusPill(
                            text = "LIVE",
                            accentColor = ext.amber,
                            containerColor = ext.amberContainer,
                            leadingDot = true
                        )
                        status == TournamentStatus.COMPLETED -> StatusPill(
                            text = "ENDED",
                            accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            containerColor = ext.surfaceElevated
                        )
                    }
                }

                // Bottom Overlay Title, Map & Start Time
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ext.bannerOverlayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = ext.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tournament.mapName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ext.bannerOverlayText.copy(alpha = 0.92f),
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = ext.amber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = formatMatchDateTime(tournament.startTimeMillis),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = ext.bannerOverlayText.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Card Body: Equal-Height 3-Column Metrics Strip + 4dp Slot Progress + Solid Emerald CTA
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Unified Equal-Height 3-Column Metrics Strip with Thin Vertical Hairlines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.surfaceElevated)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricStripColumn(
                        label = "PRIZE POOL",
                        value = formatInr(tournament.prizePool),
                        valueColor = ext.emerald,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = ext.border
                    )
                    MetricStripColumn(
                        label = "PER KILL",
                        value = formatInr(tournament.perKillReward),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = ext.border
                    )
                    MetricStripColumn(
                        label = "ENTRY FEE",
                        value = if (tournament.entryFee == 0L) "FREE" else formatInr(tournament.entryFee),
                        valueColor = when {
                            tournament.entryFee == 0L -> ext.emerald
                            tournament.entryFee >= 100L -> ext.amber
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                SlotProgressBar(
                    joinedSlots = tournament.joinedSlots,
                    maxSlots = tournament.maxSlots
                )

                val ctaEnabled = isJoined || (!tournament.slotsFull && status == TournamentStatus.UPCOMING)
                Button(
                    onClick = onPrimaryCta,
                    enabled = ctaEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("join_cta_${tournament.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accent,
                        contentColor = ext.onAccent,
                        disabledContainerColor = ext.surfaceElevated,
                        disabledContentColor = ext.textMuted
                    )
                ) {
                    if (isJoined) {
                        Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Open Waiting Room",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    } else if (status == TournamentStatus.COMPLETED) {
                        Text("Match Completed", style = MaterialTheme.typography.labelLarge)
                    } else if (status == TournamentStatus.LIVE) {
                        Text("Match In Progress", style = MaterialTheme.typography.labelLarge)
                    } else if (tournament.slotsFull) {
                        Text("Lobby Full", style = MaterialTheme.typography.labelLarge)
                    } else {
                        val feeLabel = if (tournament.entryFee == 0L) "FREE" else formatInr(tournament.entryFee)
                        Text(
                            text = "Join Match • $feeLabel",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricStripColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    }
}

@Composable
private fun EmptyLobbyCard(onResetFilters: () -> Unit) {
    val ext = LocalClutchGridColors.current
    PainterlyCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SportsEsports,
                contentDescription = null,
                tint = ext.textMuted,
                modifier = Modifier.size(36.dp)
            )
            Text("No tournaments match these filters", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Try switching game mode or fee tier to inspect upcoming lobbies.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onResetFilters,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accent,
                    contentColor = ext.onAccent
                )
            ) {
                Text(
                    text = "Reset Filters",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
