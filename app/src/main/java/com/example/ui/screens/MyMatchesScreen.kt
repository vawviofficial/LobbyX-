package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.JoinedMatchRecord
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.ui.components.PainterlyCard
import com.example.ui.components.SkeletonTournamentCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCountdownHms
import com.example.ui.components.formatInr
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.LocalClutchGridColors

@Composable
fun MyMatchesScreen(
    joinedMatchesState: UiState<List<JoinedMatchRecord>>,
    tournaments: List<Tournament>,
    currentTimeMillis: Long,
    onOpenWaitingRoom: (String) -> Unit,
    onOpenMatchDetail: (String) -> Unit,
    onBrowseLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Active, 1 = History
    val tourneyMap = remember(tournaments) { tournaments.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "My Matches",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ext.onBackdrop
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (ext.isDark) ext.surfaceElevated else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.94f),
                    shadowElevation = if (!ext.isDark) 3.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MyMatchesTabChip(
                            label = "Active & Upcoming",
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.weight(1f).testTag("my_matches_tab_active")
                        )
                        MyMatchesTabChip(
                            label = "Completed",
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f).testTag("my_matches_tab_history")
                        )
                    }
                }
            }
        }

        when (joinedMatchesState) {
            is UiState.Loading -> {
                items(2) { SkeletonTournamentCard() }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ext.dangerContainer,
                        border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = joinedMatchesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.danger,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val filtered = joinedMatchesState.data.filter { record ->
                    val status = tourneyMap[record.tournamentId]?.tournamentStatus ?: TournamentStatus.UPCOMING
                    if (selectedTab == 0) {
                        status == TournamentStatus.UPCOMING || status == TournamentStatus.LIVE
                    } else {
                        status == TournamentStatus.COMPLETED || status == TournamentStatus.CANCELLED
                    }
                }

                if (filtered.isEmpty()) {
                    item {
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
                                Text(
                                    text = if (selectedTab == 0) "No active matches joined yet" else "No completed matches yet",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Join a BGMI or Free Fire tournament from the Lobby to lock your slot and unlock your Waiting Room.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (selectedTab == 0) {
                                    Button(
                                        onClick = onBrowseLobby,
                                        modifier = Modifier.testTag("browse_lobby_from_my_matches"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ext.accent,
                                            contentColor = ext.onAccent
                                        )
                                    ) {
                                        Text("Browse Tournaments")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.tournamentId }) { record ->
                        val tournament = tourneyMap[record.tournamentId]
                        val status = tournament?.tournamentStatus ?: TournamentStatus.UPCOMING
                        JoinedMatchCard(
                            record = record,
                            tournament = tournament,
                            currentTimeMillis = currentTimeMillis,
                            onClick = {
                                if (status == TournamentStatus.COMPLETED || status == TournamentStatus.CANCELLED) {
                                    onOpenMatchDetail(record.tournamentId)
                                } else {
                                    onOpenWaitingRoom(record.tournamentId)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyMatchesTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) {
            if (ext.isDark) MaterialTheme.colorScheme.surface else ext.accent
        } else {
            androidx.compose.ui.graphics.Color.Transparent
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
                }
            )
        }
    }
}

@Composable
private fun JoinedMatchCard(
    record: JoinedMatchRecord,
    tournament: Tournament?,
    currentTimeMillis: Long,
    onClick: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val remaining = ((tournament?.startTimeMillis ?: 0L) - currentTimeMillis).coerceAtLeast(0L)
    val status = tournament?.tournamentStatus ?: TournamentStatus.UPCOMING

    PainterlyCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("joined_match_card_${record.tournamentId}"),
        cornerRadius = 16.dp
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
                StatusPill(
                    text = "SLOT #${record.slotNumber}",
                    accentColor = ext.accent,
                    containerColor = ext.accentContainer
                )
                StatusPill(
                    text = status.label,
                    accentColor = when (status) {
                        TournamentStatus.LIVE -> ext.amber
                        TournamentStatus.COMPLETED -> ext.emerald
                        TournamentStatus.CANCELLED -> ext.danger
                        TournamentStatus.UPCOMING -> ext.info
                    },
                    containerColor = when (status) {
                        TournamentStatus.LIVE -> ext.amberContainer
                        TournamentStatus.COMPLETED -> ext.emeraldContainer
                        TournamentStatus.CANCELLED -> ext.dangerContainer
                        TournamentStatus.UPCOMING -> ext.infoContainer
                    },
                    leadingDot = status == TournamentStatus.LIVE
                )
            }

            Text(
                text = tournament?.title ?: "Tournament #${record.tournamentId.takeLast(5)}",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "IGN: ${record.ign} • Paid ${formatInr(record.entryFeePaid)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tournament != null) {
                    Text(
                        text = formatMatchDateTime(tournament.startTimeMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
            }

            if (status == TournamentStatus.UPCOMING || status == TournamentStatus.LIVE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = ext.amber, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (remaining == 0L) "Starting Now" else formatCountdownHms(remaining),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ext.amber
                        )
                    }

                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accent,
                            contentColor = ext.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Waiting Room", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap to view details or report suspicious players",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                    Text(
                        text = "Match Details",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.accent
                    )
                }
            }
        }
    }
}
