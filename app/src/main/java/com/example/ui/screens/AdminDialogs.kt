package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GameMode
import com.example.data.model.GameTitle
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.remote.WhatsAppDispatcher
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.LocalClutchGridColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentEditorSheet(
    editingTournament: Tournament?,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
        status: String
    ) -> Unit
) {
    val ext = LocalClutchGridColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(editingTournament?.title ?: "") }
    var game by remember { mutableStateOf(editingTournament?.gameTitle ?: GameTitle.BGMI) }
    var mode by remember { mutableStateOf(editingTournament?.gameMode ?: GameMode.SQUAD) }
    var mapName by remember { mutableStateOf(editingTournament?.mapName ?: "Erangel") }
    var bannerKey by remember { mutableStateOf(editingTournament?.bannerKey ?: "erangel") }
    var minutesFromNow by remember { mutableStateOf("45") }
    var entryFee by remember { mutableStateOf((editingTournament?.entryFee ?: 50L).toString()) }
    var prizePool by remember { mutableStateOf((editingTournament?.prizePool ?: 2000L).toString()) }
    var perKill by remember { mutableStateOf((editingTournament?.perKillReward ?: 20L).toString()) }
    var firstPrize by remember { mutableStateOf((editingTournament?.firstPrize ?: 1000L).toString()) }
    var secondPrize by remember { mutableStateOf((editingTournament?.secondPrize ?: 600L).toString()) }
    var thirdPrize by remember { mutableStateOf((editingTournament?.thirdPrize ?: 400L).toString()) }
    var maxSlots by remember { mutableStateOf((editingTournament?.maxSlots ?: 48L).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.emerald,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (editingTournament == null) "Create Tournament" else "Edit Tournament",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorMsg = null },
                label = { Text("Tournament Title") },
                placeholder = { Text("e.g. Erangel Midnight Cup #18") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("admin_tourney_title_input")
            )

            // Game Picker
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameTitle.entries.forEach { g ->
                    val sel = game == g
                    Surface(
                        onClick = {
                            game = g
                            if (g == GameTitle.FREE_FIRE && mapName == "Erangel") {
                                mapName = "Bermuda"
                                bannerKey = "bermuda"
                            } else if (g == GameTitle.BGMI && mapName == "Bermuda") {
                                mapName = "Erangel"
                                bannerKey = "erangel"
                            }
                        },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) ext.emeraldContainer else ext.surfaceElevated,
                        border = BorderStroke(1.dp, if (sel) ext.emerald else ext.border)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(g.label, style = MaterialTheme.typography.labelLarge, color = if (sel) ext.emerald else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Mode Picker
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameMode.entries.forEach { m ->
                    val sel = mode == m
                    Surface(
                        onClick = {
                            mode = m
                            if (m == GameMode.CLASH_SQUAD) bannerKey = "clash_squad"
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) ext.amberContainer else ext.surfaceElevated,
                        border = BorderStroke(1.dp, if (sel) ext.amber else ext.border)
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) ext.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mapName,
                    onValueChange = { mapName = it },
                    label = { Text("Map Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minutesFromNow,
                    onValueChange = { minutesFromNow = it.filter { c -> c.isDigit() } },
                    label = { Text("Starts in (mins)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            // Banner Artwork Selector
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("erangel" to "Erangel", "miramar" to "Miramar", "bermuda" to "Bermuda", "clash_squad" to "Arena").forEach { (key, label) ->
                    val sel = bannerKey == key
                    Surface(
                        onClick = { bannerKey = key },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) ext.emeraldContainer else ext.surfaceElevated,
                        border = BorderStroke(1.dp, if (sel) ext.emerald else ext.border)
                    ) {
                        Text(
                            text = "Banner: $label",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) ext.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = entryFee,
                    onValueChange = { entryFee = it.filter { c -> c.isDigit() } },
                    label = { Text("Entry Fee ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = prizePool,
                    onValueChange = { prizePool = it.filter { c -> c.isDigit() } },
                    label = { Text("Prize Pool ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = perKill,
                    onValueChange = { perKill = it.filter { c -> c.isDigit() } },
                    label = { Text("Per Kill ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = firstPrize,
                    onValueChange = { firstPrize = it.filter { c -> c.isDigit() } },
                    label = { Text("1st ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = secondPrize,
                    onValueChange = { secondPrize = it.filter { c -> c.isDigit() } },
                    label = { Text("2nd ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = thirdPrize,
                    onValueChange = { thirdPrize = it.filter { c -> c.isDigit() } },
                    label = { Text("3rd ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = maxSlots,
                onValueChange = { maxSlots = it.filter { c -> c.isDigit() } },
                label = { Text("Max Lobby Slots (2–100)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = ext.danger)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val mins = minutesFromNow.toLongOrNull()?.coerceAtLeast(1L) ?: 30L
                        val startMillis = editingTournament?.startTimeMillis
                            ?: (System.currentTimeMillis() + mins * 60_000L)
                        val slots = maxSlots.toLongOrNull() ?: 48L
                        if (title.trim().length < 3) {
                            errorMsg = "Title must be at least 3 characters."
                        } else if (slots !in 2L..100L) {
                            errorMsg = "Max slots must be between 2 and 100."
                        } else {
                            onSave(
                                editingTournament?.id,
                                title,
                                game,
                                mode,
                                mapName,
                                bannerKey,
                                startMillis,
                                entryFee.toLongOrNull() ?: 0L,
                                prizePool.toLongOrNull() ?: 0L,
                                perKill.toLongOrNull() ?: 0L,
                                firstPrize.toLongOrNull() ?: 0L,
                                secondPrize.toLongOrNull() ?: 0L,
                                thirdPrize.toLongOrNull() ?: 0L,
                                slots,
                                editingTournament?.status ?: "upcoming"
                            )
                        }
                    },
                    enabled = !busyAction,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_save_tourney_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.emerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(if (editingTournament == null) "Publish Match" else "Save Changes", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPlayersRosterSheet(
    tournament: Tournament,
    entries: List<TournamentEntry>,
    onDismiss: () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Joined Players Roster", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${tournament.title} • ${entries.size} verified registrations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "${tournament.joinedSlots}/${tournament.maxSlots}",
                    accentColor = ext.emerald,
                    containerColor = ext.emeraldContainer
                )
            }

            if (entries.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = ext.surfaceElevated,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Text(
                        text = "No player registrations recorded for this match yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries, key = { it.userId }) { entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = ext.surfaceElevated,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Slot #${entry.slotNumber} • ${entry.ign}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Text(
                                        text = "UID: ${entry.gameUid} • Paid ${formatInr(entry.entryFeePaid)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "WhatsApp: ${entry.whatsappNumber} (${if (entry.whatsappOptIn) "Opted-In" else "No Opt-In"})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.whatsappOptIn) ext.emerald else ext.amber
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val msg = "Hi ${entry.ign}, your slot #${entry.slotNumber} for ${tournament.title} is confirmed on LobbyX!"
                                        WhatsAppDispatcher.launchWhatsAppShare(context, msg, entry.whatsappNumber)
                                    }
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Message player on WhatsApp", tint = ext.emerald, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
