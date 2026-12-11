package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.ui.components.PainterlyCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.LocalClutchGridColors

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<LeaderboardEntry>>,
    currentUserId: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Leaderboard",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ext.onBackdrop
                    )
                    Text(
                        text = "Season rankings by verified prize winnings",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onBackdropMuted
                    )
                }
                StatusPill(
                    text = "SEASON 04",
                    accentColor = if (ext.isDark) ext.amber else ext.accent,
                    containerColor = if (ext.isDark) ext.amberContainer else ext.cardSurface
                )
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ext.accent)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(leaderboardState.message, style = MaterialTheme.typography.bodyMedium, color = ext.danger)
                }
            }

            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    item {
                        PainterlyCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 14.dp
                        ) {
                            Text(
                                text = "Rankings will populate as players complete tournaments.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    // Top 3 Podium Row
                    if (entries.size >= 3) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                PodiumCard(rank = 2, entry = entries[1], accent = ext.medalSilver, modifier = Modifier.weight(1f))
                                PodiumCard(rank = 1, entry = entries[0], accent = ext.amber, modifier = Modifier.weight(1.1f))
                                PodiumCard(rank = 3, entry = entries[2], accent = ext.medalBronze, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    itemsIndexed(entries, key = { _, item -> item.userId }) { index, entry ->
                        val isMe = entry.userId == currentUserId
                        LeaderboardRow(
                            rank = index + 1,
                            entry = entry,
                            isCurrentUser = isMe
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumCard(
    rank: Int,
    entry: LeaderboardEntry,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    PainterlyCard(
        modifier = modifier,
        cornerRadius = 15.dp,
        borderColor = if (rank == 1) accent.copy(alpha = 0.45f) else ext.border
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "Rank #$rank",
                tint = accent,
                modifier = Modifier.size(if (rank == 1) 26.dp else 20.dp)
            )
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
            )
            Text(
                text = entry.ign.ifBlank { entry.displayName },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatInr(entry.totalWinnings),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = ext.emerald
            )
            Text(
                text = "${entry.totalKills} Kills",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = ext.textMuted
            )
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val ext = LocalClutchGridColors.current
    PainterlyCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        containerColor = if (isCurrentUser && ext.isDark) ext.accentContainer.copy(alpha = 0.65f) else ext.cardSurface,
        borderColor = if (isCurrentUser) ext.accent else ext.border,
        borderWidth = if (isCurrentUser && !ext.isDark) 1.5.dp else 1.dp,
        showOffsetShadow = isCurrentUser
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ext.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (rank <= 3) ext.amber else MaterialTheme.colorScheme.onSurface
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.ign.ifBlank { entry.displayName } + if (isCurrentUser) " (You)" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.matchesWon} Wins • ${entry.totalKills} Kills • ${entry.matchesPlayed} Matches",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = formatInr(entry.totalWinnings),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = ext.emerald
            )
        }
    }
}
