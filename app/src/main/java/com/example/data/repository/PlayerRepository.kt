package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.DepositRequest
import com.example.data.model.GameTitle
import com.example.data.model.JoinedMatchRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PaymentAdminConfig
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.UserProfile
import com.example.data.model.ViolationType
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalMethod
import com.example.data.model.calculateSplitDeduction
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.security.DeviceIntegrityChecker
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "kkalme05@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun checkIsAdmin(uid: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && currentUser.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$uid")
            false
        }
    }

    /**
     * Ensures the authenticated user has an initialized /users/{uid} wallet profile,
     * starter ledger entries, public leaderboard profile, and (for admins when catalog is empty)
     * 5 realistic upcoming BGMI/Free Fire tournaments + starter leaderboard standings.
     */
    suspend fun ensureUserBootstrapped(
        uid: String,
        displayName: String,
        email: String,
        isAdmin: Boolean,
        androidDeviceId: String = ""
    ): Result<Unit> {
        val safeName = displayName.trim().ifBlank { "ClutchPlayer" }.take(60)
        val defaultIgn = safeName.replace(" ", "").take(16).ifBlank { "Player" }
        val cleanDeviceId = androidDeviceId.trim().take(128)
        val userRef = db.collection("users").document(uid)
        val leaderboardRef = db.collection("leaderboard").document(uid)

        return try {
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(120),
                    "ign" to defaultIgn,
                    "gameUid" to "",
                    "whatsappNumber" to "",
                    "whatsappOptIn" to true,
                    "depositBalance" to 0L,
                    "winningBalance" to 0L,
                    "bonusBalance" to 0L,
                    "matchesPlayed" to 0L,
                    "matchesWon" to 0L,
                    "totalKills" to 0L,
                    "totalWinnings" to 0L,
                    "isBanned" to false,
                    "banReason" to "",
                    "androidDeviceId" to cleanDeviceId,
                    "lastUpiId" to "",
                    "uidVerificationStatus" to "unverified",
                    "verifiedGame" to "",
                    "verifiedLevel" to 0L,
                    "verificationNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()
            } else if (cleanDeviceId.isNotBlank() && userSnap.getString("androidDeviceId").isNullOrBlank()) {
                userRef.update(
                    mapOf(
                        "androidDeviceId" to cleanDeviceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val lbSnap = leaderboardRef.get().await()
            if (!lbSnap.exists()) {
                val lbPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "ign" to defaultIgn,
                    "matchesPlayed" to 0L,
                    "matchesWon" to 0L,
                    "totalKills" to 0L,
                    "totalWinnings" to 0L,
                    "publicVisible" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                leaderboardRef.set(lbPayload).await()
            }

            if (isAdmin) {
                seedInitialCatalogIfEmpty()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun seedInitialCatalogIfEmpty() {
        val existingTournaments = db.collection("tournaments")
            .whereEqualTo("catalogVisible", true)
            .limit(1)
            .get()
            .await()
        if (!existingTournaments.isEmpty) return

        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val minute = 60_000L

        val starterTournaments = listOf(
            "t_bgmi_erangel_pro" to mapOf(
                "title" to "Erangel Tactical Scrims #14",
                "game" to "BGMI",
                "mode" to "SQUAD",
                "mapName" to "Erangel",
                "bannerKey" to "erangel",
                "startTimeMillis" to (now + 12 * minute), // Unlocks within 15m window for instant testing
                "entryFee" to 50L,
                "prizePool" to 2500L,
                "perKillReward" to 25L,
                "firstPrize" to 1200L,
                "secondPrize" to 700L,
                "thirdPrize" to 350L,
                "maxSlots" to 48L,
                "joinedSlots" to 34L,
                "status" to "upcoming",
                "roomPublished" to true,
                "rules" to listOf(
                    "Mobile devices only — emulators, triggers & GFX mods lead to permanent ban.",
                    "Minimum Account Level 35 required to enter paid lobbies.",
                    "Join custom lobby at least 5 minutes prior to match start.",
                    "Submit end-screen kill screenshot on dispute within 15 minutes."
                ),
                "catalogVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "t_ff_bermuda_solo" to mapOf(
                "title" to "Bermuda Rush Solo Cup",
                "game" to "FREE_FIRE",
                "mode" to "SOLO",
                "mapName" to "Bermuda",
                "bannerKey" to "bermuda",
                "startTimeMillis" to (now + 45 * minute),
                "entryFee" to 30L,
                "prizePool" to 1200L,
                "perKillReward" to 15L,
                "firstPrize" to 500L,
                "secondPrize" to 300L,
                "thirdPrize" to 150L,
                "maxSlots" to 48L,
                "joinedSlots" to 29L,
                "status" to "upcoming",
                "roomPublished" to false,
                "rules" to listOf(
                    "No teaming or stream sniping in Solo queues.",
                    "Room ID & Password unlock 15 minutes before start.",
                    "Per-kill payout verified directly from official lobby scoreboard."
                ),
                "catalogVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "t_bgmi_miramar_high" to mapOf(
                "title" to "Miramar High-Stakes Showdown",
                "game" to "BGMI",
                "mode" to "DUO",
                "mapName" to "Miramar",
                "bannerKey" to "miramar",
                "startTimeMillis" to (now + 2 * hour),
                "entryFee" to 200L,
                "prizePool" to 8000L,
                "perKillReward" to 60L,
                "firstPrize" to 4000L,
                "secondPrize" to 2200L,
                "thirdPrize" to 1000L,
                "maxSlots" to 50L,
                "joinedSlots" to 41L,
                "status" to "upcoming",
                "roomPublished" to false,
                "rules" to listOf(
                    "High-stakes verified lobby: screen recording mandatory for Top 3.",
                    "Zero tolerance for teaming, ESP, or recoil macros.",
                    "Prizes credited to Winning Cash within 30 minutes of match end."
                ),
                "catalogVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "t_ff_cs_arena" to mapOf(
                "title" to "Clash Squad 4v4 Knockout",
                "game" to "FREE_FIRE",
                "mode" to "CLASH_SQUAD",
                "mapName" to "Factory Arena",
                "bannerKey" to "clash_squad",
                "startTimeMillis" to (now + 90 * minute),
                "entryFee" to 100L,
                "prizePool" to 1500L,
                "perKillReward" to 20L,
                "firstPrize" to 1000L,
                "secondPrize" to 500L,
                "thirdPrize" to 0L,
                "maxSlots" to 16L,
                "joinedSlots" to 12L,
                "status" to "upcoming",
                "roomPublished" to false,
                "rules" to listOf(
                    "Limited Ammo ON, Character Skills ON, Grenades restricted.",
                    "Team Code unlocks 15 mins prior to lobby lock.",
                    "No roof climbing or map glitch exploitation."
                ),
                "catalogVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "t_bgmi_free_warmup" to mapOf(
                "title" to "Free Community Warmup Lobby",
                "game" to "BGMI",
                "mode" to "SOLO",
                "mapName" to "Erangel",
                "bannerKey" to "erangel",
                "startTimeMillis" to (now + 3 * hour),
                "entryFee" to 0L,
                "prizePool" to 500L,
                "perKillReward" to 5L,
                "firstPrize" to 250L,
                "secondPrize" to 150L,
                "thirdPrize" to 100L,
                "maxSlots" to 64L,
                "joinedSlots" to 52L,
                "status" to "upcoming",
                "roomPublished" to false,
                "rules" to listOf(
                    "Free entry — open to all verified LobbyX accounts.",
                    "WhatsApp opt-in recommended for instant Room ID alerts.",
                    "Fair play rules apply identically to paid tournaments."
                ),
                "catalogVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        starterTournaments.forEach { (id, payload) ->
            db.collection("tournaments").document(id).set(payload).await()
        }

        // Publish sample Room Credentials for the Erangel 12-min tournament so Waiting Room unlock works immediately
        db.collection("tournaments").document("t_bgmi_erangel_pro")
            .collection("roomCredentials").document("details")
            .set(
                mapOf(
                    "tournamentId" to "t_bgmi_erangel_pro",
                    "roomId" to "7492081",
                    "roomPassword" to "CG2026",
                    "teamCode" to "",
                    "webhookStatus" to "Ready for WhatsApp Broadcast",
                    "publishedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

        // Seed realistic competitive leaderboard rivals
        val sampleLeaders = listOf(
            "pro_viper_01" to mapOf(
                "userId" to "pro_viper_01",
                "displayName" to "Aarav Sharma",
                "ign" to "VX_ViperOP",
                "matchesPlayed" to 42L,
                "matchesWon" to 14L,
                "totalKills" to 286L,
                "totalWinnings" to 18450L,
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "pro_reaper_02" to mapOf(
                "userId" to "pro_reaper_02",
                "displayName" to "Kabir Verma",
                "ign" to "SoulReaper99",
                "matchesPlayed" to 38L,
                "matchesWon" to 11L,
                "totalKills" to 241L,
                "totalWinnings" to 14200L,
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "pro_nova_03" to mapOf(
                "userId" to "pro_nova_03",
                "displayName" to "Rohan Deshmukh",
                "ign" to "NovaClutchFF",
                "matchesPlayed" to 31L,
                "matchesWon" to 9L,
                "totalKills" to 198L,
                "totalWinnings" to 11650L,
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "pro_zenith_04" to mapOf(
                "userId" to "pro_zenith_04",
                "displayName" to "Vikram Patel",
                "ign" to "ZenithIGL",
                "matchesPlayed" to 27L,
                "matchesWon" to 6L,
                "totalKills" to 164L,
                "totalWinnings" to 8300L,
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        sampleLeaders.forEach { (id, payload) ->
            db.collection("leaderboard").document(id).set(payload).await()
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeJoinedMatches(userId: String): Flow<List<JoinedMatchRecord>> = flow {
        val path = "users/$userId/joinedMatches"
        emitAll(
            db.collection("users").document(userId).collection("joinedMatches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(JoinedMatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.joinedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTournaments(userId: String): Flow<List<Tournament>> = flow {
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("catalogVisible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.startTimeMillis }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> { it.totalWinnings }
                                .thenByDescending { it.totalKills }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRoomCredentials(tournamentId: String, userId: String): Flow<RoomCredentials?> = flow {
        val path = "tournaments/$tournamentId/roomCredentials/details"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("roomCredentials").document("details")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(RoomCredentials::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observePaymentConfig(userId: String): Flow<PaymentAdminConfig> = flow {
        val path = "adminConfig/payments"
        emitAll(
            db.collection("adminConfig").document("payments")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PaymentAdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PaymentAdminConfig()
                    } else {
                        PaymentAdminConfig()
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeMyDepositRequests(userId: String): Flow<List<DepositRequest>> = flow {
        val path = "depositRequests"
        emitAll(
            db.collection("depositRequests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    /**
     * Checks zero-PII SHA-256 lock tokens in /blacklistTokens/{tokenId} for cross-account
     * Triple-Lock evasion prevention across Device ID, WhatsApp Number, and UPI ID.
     */
    suspend fun checkBlacklistLock(
        androidDeviceId: String,
        whatsappNumber: String = "",
        upiId: String = ""
    ): String? {
        if (auth.currentUser == null) return null
        val checks = listOf(
            "device" to androidDeviceId to "This device is permanently blacklisted under LobbyX Fair Play.",
            "whatsapp" to whatsappNumber to "This WhatsApp number is permanently blacklisted under LobbyX Fair Play.",
            "upi" to upiId to "This UPI ID is permanently blacklisted under LobbyX Fair Play."
        )
        for ((pair, message) in checks) {
            val (type, rawVal) = pair
            val tokenId = DeviceIntegrityChecker.buildBlacklistTokenId(type, rawVal) ?: continue
            try {
                val snap = db.collection("blacklistTokens").document(tokenId).get().await()
                if (snap.exists() && snap.getBoolean("active") == true) {
                    return message
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, "blacklistTokens/$tokenId")
            }
        }
        return null
    }

    /**
     * Submits a Fair Play suspicious player report to /reports/{reportId}.
     */
    suspend fun submitPlayerReport(
        tournamentId: String,
        tournamentTitle: String,
        reporterIgn: String,
        suspectUid: String,
        violationType: ViolationType,
        description: String,
        evidenceUrl: String,
        whatsappProofHandoff: Boolean
    ): Result<String> {
        val cleanSuspect = suspectUid.trim()
        val cleanDesc = description.trim().take(500)
        val cleanUrl = evidenceUrl.trim().take(300)
        if (cleanSuspect.length !in 2..60) {
            return Result.failure(IllegalArgumentException("Enter the suspect's IGN or Game UID (2–60 characters)."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val reportRef = db.collection("reports").document(reportId)
        val payload = mapOf(
            "tournamentId" to tournamentId,
            "tournamentTitle" to tournamentTitle.trim().ifBlank { "LobbyX Match" }.take(80),
            "reporterUid" to uid,
            "reporterIgn" to reporterIgn.trim().take(30),
            "suspectUid" to cleanSuspect,
            "suspectUserId" to "",
            "reason" to violationType.code,
            "description" to cleanDesc,
            "evidenceUrl" to cleanUrl,
            "whatsappProofHandoff" to whatsappProofHandoff,
            "status" to "pending",
            "adminNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            reportRef.set(payload).await()
            Result.success(reportId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    /**
     * Atomic Firestore Transaction for Paid Match Entry:
     * Prevents double-charging, duplicate registration, banned/blacklisted evasion, and joining full matches.
     */
    suspend fun joinTournamentAtomic(
        tournamentId: String,
        ign: String,
        gameUid: String,
        whatsappNumber: String,
        whatsappOptIn: Boolean,
        androidDeviceId: String = ""
    ): Result<Long> {
        val cleanIgn = ign.trim()
        val cleanUid = gameUid.trim()
        val cleanPhone = whatsappNumber.filter { it.isDigit() || it == '+' }
        val cleanDeviceId = androidDeviceId.trim().take(128)

        if (cleanIgn.length !in 2..30) {
            return Result.failure(IllegalArgumentException("In-Game Name must be 2–30 characters."))
        }
        if (cleanUid.length !in 4..24) {
            return Result.failure(IllegalArgumentException("Game UID must be 4–24 characters."))
        }
        if (cleanPhone.length !in 8..20) {
            return Result.failure(IllegalArgumentException("Enter a valid WhatsApp number (10 digits)."))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        // Triple-Lock check across Device ID and WhatsApp Number before deducting wallet
        val lockReason = checkBlacklistLock(androidDeviceId = cleanDeviceId, whatsappNumber = cleanPhone)
        if (lockReason != null) {
            return Result.failure(IllegalStateException(lockReason))
        }

        val userRef = db.collection("users").document(uid)
        val tourneyRef = db.collection("tournaments").document(tournamentId)
        val entryRef = tourneyRef.collection("entries").document(uid)
        val joinedMatchRef = userRef.collection("joinedMatches").document(tournamentId)
        val lbRef = db.collection("leaderboard").document(uid)
        val txId = "tx_join_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val txRef = userRef.collection("transactions").document(txId)

        return try {
            val assignedSlot = db.runTransaction { txn ->
                // 1. ALL READS FIRST
                val userSnap = txn.get(userRef)
                val tourneySnap = txn.get(tourneyRef)
                val existingEntrySnap = txn.get(entryRef)
                val lbSnap = txn.get(lbRef)

                if (!userSnap.exists()) throw IllegalStateException("Player wallet profile not found.")
                if (userSnap.getBoolean("isBanned") == true) {
                    val reason = userSnap.getString("banReason").orEmpty().ifBlank { "Fair Play Violation" }
                    throw IllegalStateException("Account permanently banned ($reason). Match entry is blocked.")
                }
                if (!tourneySnap.exists()) throw IllegalStateException("Tournament no longer exists.")
                if (existingEntrySnap.exists()) throw IllegalStateException("You have already joined this match.")

                val status = tourneySnap.getString("status") ?: "upcoming"
                if (status != "upcoming") throw IllegalStateException("Registration is closed for this match.")

                val maxSlots = tourneySnap.getLong("maxSlots") ?: 0L
                val joinedSlots = tourneySnap.getLong("joinedSlots") ?: 0L
                if (joinedSlots >= maxSlots) throw IllegalStateException("Match lobby is already full ($joinedSlots/$maxSlots).")

                val entryFee = tourneySnap.getLong("entryFee") ?: 0L
                val tourneyTitle = tourneySnap.getString("title") ?: "Tournament"

                // Paid Match Game UID Verification Gate (applies uniformly to all accounts; Free matches stay open)
                if (entryFee > 0L) {
                    val verifyStatus = userSnap.getString("uidVerificationStatus").orEmpty()
                    if (verifyStatus != "verified") {
                        throw IllegalStateException("Verify your Game UID (Level 40+ required) in Profile before joining paid matches.")
                    }
                }
                val effectiveUid = if (entryFee > 0L) {
                    userSnap.getString("gameUid")?.trim()?.takeIf { it.length in 4..24 } ?: cleanUid
                } else {
                    cleanUid
                }

                val depositBal = userSnap.getLong("depositBalance") ?: 0L
                val winningBal = userSnap.getLong("winningBalance") ?: 0L
                val bonusBal = userSnap.getLong("bonusBalance") ?: 0L
                val matchesPlayed = userSnap.getLong("matchesPlayed") ?: 0L
                val displayName = (userSnap.getString("displayName") ?: "Player").take(60)

                val preview = calculateSplitDeduction(
                    entryFee = entryFee,
                    bonusBalance = bonusBal,
                    depositBalance = depositBal,
                    winningBalance = winningBal
                )
                if (!preview.hasEnoughFunds) {
                    throw IllegalStateException("Insufficient wallet balance. Add ₹${preview.shortfall} more to join.")
                }

                val newSlotNumber = joinedSlots + 1L
                val bucketUsed = when {
                    entryFee == 0L -> "deposit"
                    preview.bonusUsed > 0L && (preview.depositUsed > 0L || preview.winningUsed > 0L) -> "mixed"
                    preview.depositUsed > 0L && preview.winningUsed > 0L -> "mixed"
                    preview.bonusUsed > 0L -> "bonus"
                    preview.winningUsed > 0L -> "winning"
                    else -> "deposit"
                }

                // 2. ALL WRITES ATOMICALLY
                txn.update(
                    userRef,
                    mapOf(
                        "depositBalance" to (depositBal - preview.depositUsed),
                        "winningBalance" to (winningBal - preview.winningUsed),
                        "bonusBalance" to (bonusBal - preview.bonusUsed),
                        "matchesPlayed" to (matchesPlayed + 1L),
                        "ign" to cleanIgn,
                        "gameUid" to effectiveUid,
                        "whatsappNumber" to cleanPhone,
                        "whatsappOptIn" to whatsappOptIn,
                        "androidDeviceId" to cleanDeviceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.set(
                    entryRef,
                    mapOf(
                        "tournamentId" to tournamentId,
                        "userId" to uid,
                        "displayName" to displayName,
                        "slotNumber" to newSlotNumber,
                        "ign" to cleanIgn,
                        "gameUid" to effectiveUid,
                        "whatsappNumber" to cleanPhone,
                        "whatsappOptIn" to whatsappOptIn,
                        "entryFeePaid" to entryFee,
                        "kills" to 0L,
                        "placement" to 0L,
                        "prizeWon" to 0L,
                        "androidDeviceId" to cleanDeviceId,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.set(
                    joinedMatchRef,
                    mapOf(
                        "tournamentId" to tournamentId,
                        "userId" to uid,
                        "slotNumber" to newSlotNumber,
                        "ign" to cleanIgn,
                        "gameUid" to effectiveUid,
                        "whatsappNumber" to cleanPhone,
                        "whatsappOptIn" to whatsappOptIn,
                        "entryFeePaid" to entryFee,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.update(
                    tourneyRef,
                    mapOf(
                        "joinedSlots" to newSlotNumber,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "entry_fee",
                        "amount" to entryFee,
                        "balanceBucket" to bucketUsed,
                        "status" to "success",
                        "referenceId" to "ENT-${tournamentId.takeLast(6).uppercase()}-S$newSlotNumber",
                        "description" to "Entry Fee • $tourneyTitle (Slot #$newSlotNumber)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lbSnap.exists()) {
                    val lbPlayed = lbSnap.getLong("matchesPlayed") ?: 0L
                    txn.update(
                        lbRef,
                        mapOf(
                            "ign" to cleanIgn,
                            "matchesPlayed" to (lbPlayed + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                newSlotNumber
            }.await()
            Result.success(assignedSlot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/$tournamentId/entries/$uid")
            Result.failure(e)
        }
    }

    private fun generateUniqueDepositCode(): String {
        val digits = SecureRandom().nextInt(9000) + 1000
        return "LBX-$digits"
    }

    suspend fun createPendingDepositRequest(
        playerName: String,
        amount: Long,
        androidDeviceId: String = ""
    ): Result<DepositRequest> {
        if (amount !in 10L..50000L) {
            return Result.failure(IllegalArgumentException("Deposit amount must be between ₹10 and ₹50,000."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val lockReason = checkBlacklistLock(androidDeviceId = androidDeviceId.trim().take(128))
        if (lockReason != null) {
            return Result.failure(IllegalStateException(lockReason))
        }

        val cleanPlayerName = playerName.trim().ifBlank { "LobbyX Player" }.take(60)
        val requestId = "dep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val uniqueCode = generateUniqueDepositCode()
        val reqRef = db.collection("depositRequests").document(requestId)

        return try {
            val paymentSnap = db.collection("adminConfig").document("payments").get().await()
            val adminUpi = paymentSnap.getString("upiId")?.trim().orEmpty()
            if (adminUpi.isBlank()) {
                return Result.failure(IllegalStateException("UPI deposits are temporarily unavailable until Admin configures a receiving UPI ID."))
            }

            reqRef.set(
                mapOf(
                    "userId" to uid,
                    "playerName" to cleanPlayerName,
                    "amount" to amount,
                    "uniqueCode" to uniqueCode,
                    "utrNumber" to "",
                    "paymentSubmitted" to false,
                    "status" to "pending",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                DepositRequest(
                    id = requestId,
                    userId = uid,
                    playerName = cleanPlayerName,
                    amount = amount,
                    uniqueCode = uniqueCode,
                    utrNumber = "",
                    paymentSubmitted = false,
                    status = "pending",
                    adminNote = ""
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "depositRequests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun submitDepositPaymentProof(
        requestId: String,
        utrNumber: String
    ): Result<Unit> {
        val cleanId = requestId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Deposit request ID is missing."))
        }
        val cleanUtr = utrNumber.trim().take(40)
        return try {
            requireUserId()
            db.collection("depositRequests").document(cleanId)
                .update(
                    mapOf(
                        "utrNumber" to cleanUtr,
                        "paymentSubmitted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "depositRequests/$cleanId")
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawalAtomic(
        playerName: String,
        amount: Long,
        method: WithdrawalMethod,
        upiId: String,
        bankAccount: String,
        ifscCode: String,
        androidDeviceId: String = ""
    ): Result<String> {
        if (amount < 20L) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal amount is ₹20."))
        }
        val cleanUpi = upiId.trim()
        val cleanBank = bankAccount.trim()
        val cleanIfsc = ifscCode.trim().uppercase()
        val cleanDeviceId = androidDeviceId.trim().take(128)
        if (method == WithdrawalMethod.UPI && (!cleanUpi.contains("@") || cleanUpi.length < 5)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., player@upi)."))
        }
        if (method == WithdrawalMethod.BANK && (cleanBank.length < 8 || cleanIfsc.length < 6)) {
            return Result.failure(IllegalArgumentException("Enter a valid Bank Account Number and IFSC code."))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        // Triple-Lock check across Device ID and UPI ID
        val lockReason = checkBlacklistLock(
            androidDeviceId = cleanDeviceId,
            upiId = if (method == WithdrawalMethod.UPI) cleanUpi else ""
        )
        if (lockReason != null) {
            return Result.failure(IllegalStateException(lockReason))
        }

        val userRef = db.collection("users").document(uid)
        val withdrawalId = "wdr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val txId = "tx_wdr_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val withdrawalRef = db.collection("withdrawals").document(withdrawalId)
        val txRef = userRef.collection("transactions").document(txId)
        val refCode = "WDR-${withdrawalId.takeLast(6).uppercase()}"

        return try {
            db.runTransaction { txn ->
                val userSnap = txn.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("Wallet profile not found.")
                if (userSnap.getBoolean("isBanned") == true) {
                    throw IllegalStateException("Withdrawals are permanently frozen due to a Fair Play ban.")
                }
                val winningBalance = userSnap.getLong("winningBalance") ?: 0L
                if (winningBalance < amount) {
                    throw IllegalStateException("Insufficient Winning Cash. Available: ₹$winningBalance")
                }

                val userUpdate = mutableMapOf<String, Any>(
                    "winningBalance" to (winningBalance - amount),
                    "androidDeviceId" to cleanDeviceId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (method == WithdrawalMethod.UPI && cleanUpi.isNotBlank()) {
                    userUpdate["lastUpiId"] = cleanUpi.take(80)
                }
                txn.update(userRef, userUpdate)

                val targetDesc = if (method == WithdrawalMethod.UPI) {
                    "Withdrawal to UPI ($cleanUpi)"
                } else {
                    "Bank Withdrawal (A/C ••${cleanBank.takeLast(4)})"
                }

                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "withdrawal",
                        "amount" to amount,
                        "balanceBucket" to "winning",
                        "status" to "pending",
                        "referenceId" to refCode,
                        "description" to targetDesc,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.set(
                    withdrawalRef,
                    mapOf(
                        "userId" to uid,
                        "playerName" to playerName.trim().ifBlank { "Player" }.take(60),
                        "amount" to amount,
                        "method" to method.code,
                        "upiId" to cleanUpi.take(80),
                        "bankAccount" to cleanBank.take(30),
                        "ifscCode" to cleanIfsc.take(20),
                        "status" to "pending",
                        "transactionId" to txId,
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/$withdrawalId")
            Result.failure(e)
        }
    }

    suspend fun submitUidVerificationAtomic(
        displayName: String,
        game: GameTitle,
        ign: String,
        gameUid: String
    ): Result<Unit> {
        val cleanName = displayName.trim().ifBlank { "LobbyX Player" }.take(60)
        val cleanIgn = ign.trim()
        val cleanUid = gameUid.trim()
        if (cleanIgn.length !in 2..30) {
            return Result.failure(IllegalArgumentException("In-Game Name must be 2–30 characters."))
        }
        if (cleanUid.length !in 4..24) {
            return Result.failure(IllegalArgumentException("Game UID must be 4–24 characters."))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val userRef = db.collection("users").document(uid)
        val reqRef = db.collection("verificationRequests").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)

        return try {
            db.runTransaction { txn ->
                val userSnap = txn.get(userRef)
                val lbSnap = txn.get(lbRef)
                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                if (userSnap.getBoolean("isBanned") == true) {
                    throw IllegalStateException("Banned accounts cannot submit UID verification.")
                }

                val effectiveName = userSnap.getString("displayName")?.trim()?.ifBlank { cleanName }?.take(60) ?: cleanName

                txn.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to effectiveName,
                        "game" to game.code,
                        "ign" to cleanIgn,
                        "gameUid" to cleanUid,
                        "status" to "pending",
                        "verifiedLevel" to 0L,
                        "adminNote" to "",
                        "submittedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.update(
                    userRef,
                    mapOf(
                        "ign" to cleanIgn,
                        "gameUid" to cleanUid,
                        "verifiedGame" to game.code,
                        "uidVerificationStatus" to "pending",
                        "verifiedLevel" to 0L,
                        "verificationNote" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lbSnap.exists()) {
                    txn.update(
                        lbRef,
                        mapOf(
                            "ign" to cleanIgn,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "verificationRequests/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateGamerProfile(
        displayName: String,
        ign: String,
        gameUid: String,
        whatsappNumber: String,
        whatsappOptIn: Boolean
    ): Result<Boolean> {
        val cleanName = displayName.trim()
        val cleanIgn = ign.trim()
        val cleanUid = gameUid.trim().take(24)
        val cleanPhone = whatsappNumber.filter { it.isDigit() || it == '+' }

        if (cleanName.isEmpty() || cleanName.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be 1–60 characters."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val userRef = db.collection("users").document(uid)
        val reqRef = db.collection("verificationRequests").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        return try {
            val verificationReset = db.runTransaction { txn ->
                val userSnap = txn.get(userRef)
                val reqSnap = txn.get(reqRef)
                val lbSnap = txn.get(lbRef)

                val existingUid = userSnap.getString("gameUid")?.trim().orEmpty()
                val existingStatus = userSnap.getString("uidVerificationStatus").orEmpty()
                val uidChanged = existingUid != cleanUid
                val shouldResetVerification = uidChanged && (existingStatus == "verified" || existingStatus == "pending")

                val userUpdate = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "ign" to cleanIgn.take(30),
                    "gameUid" to cleanUid,
                    "whatsappNumber" to cleanPhone.take(20),
                    "whatsappOptIn" to whatsappOptIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (shouldResetVerification) {
                    userUpdate["uidVerificationStatus"] = "unverified"
                    userUpdate["verifiedLevel"] = 0L
                    userUpdate["verificationNote"] = ""
                }
                txn.update(userRef, userUpdate)

                if (shouldResetVerification && reqSnap.exists()) {
                    val safeReqIgn = cleanIgn.take(30).takeIf { it.length >= 2 }
                        ?: (reqSnap.getString("ign") ?: "Player")
                    val safeReqUid = cleanUid.takeIf { it.length >= 4 }
                        ?: (reqSnap.getString("gameUid") ?: "0000")
                    txn.update(
                        reqRef,
                        mapOf(
                            "displayName" to cleanName,
                            "ign" to safeReqIgn,
                            "gameUid" to safeReqUid,
                            "status" to "unverified",
                            "verifiedLevel" to 0L,
                            "adminNote" to "",
                            "submittedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (cleanIgn.isNotBlank() && lbSnap.exists()) {
                    txn.update(
                        lbRef,
                        mapOf(
                            "displayName" to cleanName,
                            "ign" to cleanIgn.take(30),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                shouldResetVerification
            }.await()
            Result.success(verificationReset)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
