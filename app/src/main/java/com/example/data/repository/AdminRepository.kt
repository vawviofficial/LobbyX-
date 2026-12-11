package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BlacklistEntry
import com.example.data.model.DepositRequest
import com.example.data.model.GameMode
import com.example.data.model.GameTitle
import com.example.data.model.PlayerReport
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.WhatsAppAdminConfig
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.OperationType
import com.example.data.remote.WhatsAppDispatcher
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
import java.util.UUID

data class WinnerPayoutInput(
    val userId: String,
    val placement: Long,
    val kills: Long,
    val totalPrize: Long
)

data class OffenderLookupResult(
    val userId: String = "",
    val suspectLabel: String = "",
    val androidDeviceId: String = "",
    val whatsappNumber: String = "",
    val upiId: String = ""
)

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAdminSession(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin session required.")

    fun observeTournamentEntries(tournamentId: String, adminUid: String): Flow<List<TournamentEntry>> = flow {
        val path = "tournaments/$tournamentId/entries"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("entries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.slotNumber }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeAllWithdrawals(adminUid: String): Flow<List<WithdrawalRequest>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeWhatsAppConfig(adminUid: String): Flow<WhatsAppAdminConfig> = flow {
        val path = "adminConfig/whatsapp"
        emitAll(
            db.collection("adminConfig").document("whatsapp")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(WhatsAppAdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: WhatsAppAdminConfig()
                    } else WhatsAppAdminConfig()
                }
                .catch { error ->
                    logIfActive(error, OperationType.GET, path, adminUid)
                    throw error
                }
        )
    }

    fun observeAllReports(adminUid: String): Flow<List<PlayerReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeAllBlacklist(adminUid: String): Flow<List<BlacklistEntry>> = flow {
        val path = "blacklist"
        emitAll(
            db.collection("blacklist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlacklistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeAllDepositRequests(adminUid: String): Flow<List<DepositRequest>> = flow {
        val path = "depositRequests"
        emitAll(
            db.collection("depositRequests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeAllVerificationRequests(adminUid: String): Flow<List<VerificationRequest>> = flow {
        val path = "verificationRequests"
        emitAll(
            db.collection("verificationRequests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<VerificationRequest> { if (it.status == "pending") 0 else 1 }
                                .thenByDescending { it.submittedAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    suspend fun saveTournament(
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
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanMap = mapName.trim()
        if (cleanTitle.length !in 3..80) {
            return Result.failure(IllegalArgumentException("Title must be 3–80 characters."))
        }
        if (cleanMap.length !in 2..40) {
            return Result.failure(IllegalArgumentException("Map name must be 2–40 characters."))
        }
        if (maxSlots !in 2L..100L) {
            return Result.failure(IllegalArgumentException("Max slots must be 2–100."))
        }

        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: "t_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docRef = db.collection("tournaments").document(docId)

        return try {
            requireAdminSession()
            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "title" to cleanTitle,
                    "game" to game.code,
                    "mode" to mode.code,
                    "mapName" to cleanMap,
                    "bannerKey" to bannerKey.ifBlank { "erangel" },
                    "startTimeMillis" to startTimeMillis,
                    "entryFee" to entryFee.coerceIn(0L, 100000L),
                    "prizePool" to prizePool.coerceIn(0L, 10000000L),
                    "perKillReward" to perKillReward.coerceIn(0L, 50000L),
                    "firstPrize" to firstPrize.coerceIn(0L, 10000000L),
                    "secondPrize" to secondPrize.coerceIn(0L, 10000000L),
                    "thirdPrize" to thirdPrize.coerceIn(0L, 10000000L),
                    "maxSlots" to maxSlots,
                    "joinedSlots" to 0L,
                    "status" to status,
                    "roomPublished" to false,
                    "rules" to listOf(
                        "Mobile devices only — no emulators, scripts, or GFX mods.",
                        "Room ID & Password unlock 15 minutes before match start.",
                        "Prizes auto-credit to Winning Cash upon verification."
                    ),
                    "catalogVisible" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "game" to game.code,
                        "mode" to mode.code,
                        "mapName" to cleanMap,
                        "bannerKey" to bannerKey.ifBlank { "erangel" },
                        "startTimeMillis" to startTimeMillis,
                        "entryFee" to entryFee.coerceIn(0L, 100000L),
                        "prizePool" to prizePool.coerceIn(0L, 10000000L),
                        "perKillReward" to perKillReward.coerceIn(0L, 50000L),
                        "firstPrize" to firstPrize.coerceIn(0L, 10000000L),
                        "secondPrize" to secondPrize.coerceIn(0L, 10000000L),
                        "thirdPrize" to thirdPrize.coerceIn(0L, 10000000L),
                        "maxSlots" to maxSlots,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/$docId")
            Result.failure(e)
        }
    }

    suspend fun cancelTournamentAndRefund(tournament: Tournament): Result<Int> {
        val tourneyRef = db.collection("tournaments").document(tournament.id)
        return try {
            requireAdminSession()
            val entriesSnap = tourneyRef.collection("entries").get().await()
            val entries = entriesSnap.toObjects(TournamentEntry::class.java)

            tourneyRef.update(
                mapOf(
                    "status" to "cancelled",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            var refundedCount = 0
            entries.forEach { entry ->
                if (entry.entryFeePaid > 0L) {
                    val userRef = db.collection("users").document(entry.userId)
                    val txId = "tx_ref_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                    val txRef = userRef.collection("transactions").document(txId)
                    db.runTransaction { txn ->
                        val userSnap = txn.get(userRef)
                        if (userSnap.exists()) {
                            val currentDeposit = userSnap.getLong("depositBalance") ?: 0L
                            txn.update(
                                userRef,
                                mapOf(
                                    "depositBalance" to (currentDeposit + entry.entryFeePaid),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            txn.set(
                                txRef,
                                mapOf(
                                    "userId" to entry.userId,
                                    "type" to "refund",
                                    "amount" to entry.entryFeePaid,
                                    "balanceBucket" to "deposit",
                                    "status" to "refunded",
                                    "referenceId" to "REF-${tournament.id.takeLast(6).uppercase()}",
                                    "description" to "Match Cancelled Refund • ${tournament.title}",
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }.await()
                    refundedCount++
                }
            }
            Result.success(refundedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tournaments/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun saveWhatsAppConfig(
        webhookUrl: String,
        authHeaderToken: String,
        autoTriggerEnabled: Boolean
    ): Result<Unit> {
        val ref = db.collection("adminConfig").document("whatsapp")
        return try {
            requireAdminSession()
            ref.set(
                mapOf(
                    "webhookUrl" to webhookUrl.trim().take(300),
                    "authHeaderToken" to authHeaderToken.trim().take(200),
                    "autoTriggerEnabled" to autoTriggerEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "adminConfig/whatsapp")
            Result.failure(e)
        }
    }

    suspend fun savePaymentConfig(
        upiId: String,
        payeeName: String
    ): Result<Unit> {
        val cleanUpi = upiId.trim().take(100)
        val cleanPayee = payeeName.trim().ifBlank { "LobbyX" }.take(60)
        if (cleanUpi.isNotEmpty() && (!cleanUpi.contains("@") || cleanUpi.length < 5 || cleanUpi.contains(" "))) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., lobbyx@okaxis) or leave blank to pause deposits."))
        }
        val ref = db.collection("adminConfig").document("payments")
        return try {
            requireAdminSession()
            ref.set(
                mapOf(
                    "upiId" to cleanUpi,
                    "payeeName" to cleanPayee,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "adminConfig/payments")
            Result.failure(e)
        }
    }

    suspend fun approveDepositAtomic(
        deposit: DepositRequest,
        adminNote: String = ""
    ): Result<Unit> {
        val depositRef = db.collection("depositRequests").document(deposit.id)
        val userRef = db.collection("users").document(deposit.userId)
        val txRef = userRef.collection("transactions")
            .document("tx_dep_${UUID.randomUUID().toString().replace("-", "").take(10)}")
        val cleanNote = adminNote.trim().ifBlank { "Verified UPI credit (${deposit.uniqueCode})" }.take(200)

        return try {
            requireAdminSession()
            db.runTransaction { txn ->
                val depSnap = txn.get(depositRef)
                val userSnap = txn.get(userRef)

                if (!depSnap.exists()) throw IllegalStateException("Deposit request not found.")
                if (depSnap.getString("status") != "pending") {
                    throw IllegalStateException("Deposit request has already been processed.")
                }
                if (!userSnap.exists()) throw IllegalStateException("Player wallet profile not found.")

                val currentDeposit = userSnap.getLong("depositBalance") ?: 0L
                val amount = depSnap.getLong("amount") ?: deposit.amount
                val code = depSnap.getString("uniqueCode").orEmpty().ifBlank { deposit.uniqueCode }
                val utr = depSnap.getString("utrNumber").orEmpty()

                txn.update(
                    depositRef,
                    mapOf(
                        "status" to "approved",
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.update(
                    userRef,
                    mapOf(
                        "depositBalance" to (currentDeposit + amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val desc = if (utr.isNotBlank()) {
                    "UPI Deposit Verified ($code • UTR $utr)"
                } else {
                    "UPI Deposit Verified ($code)"
                }.take(200)

                txn.set(
                    txRef,
                    mapOf(
                        "userId" to deposit.userId,
                        "type" to "deposit",
                        "amount" to amount,
                        "balanceBucket" to "deposit",
                        "status" to "success",
                        "referenceId" to code,
                        "description" to desc,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "depositRequests/${deposit.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectDepositRequest(
        deposit: DepositRequest,
        adminNote: String
    ): Result<Unit> {
        val depositRef = db.collection("depositRequests").document(deposit.id)
        val cleanNote = adminNote.trim().ifBlank { "Payment not received in UPI statement" }.take(200)
        return try {
            requireAdminSession()
            db.runTransaction { txn ->
                val depSnap = txn.get(depositRef)
                if (!depSnap.exists()) throw IllegalStateException("Deposit request not found.")
                if (depSnap.getString("status") != "pending") {
                    throw IllegalStateException("Deposit request has already been processed.")
                }
                txn.update(
                    depositRef,
                    mapOf(
                        "status" to "rejected",
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "depositRequests/${deposit.id}")
            Result.failure(e)
        }
    }

    suspend fun approveUidVerificationAtomic(
        request: VerificationRequest,
        level: Int?,
        adminNote: String = ""
    ): Result<Unit> {
        val targetUid = request.userId.ifBlank { request.id }
        val safeLevel = (level ?: 0).coerceIn(0, 200).toLong()
        val cleanNote = adminNote.trim().ifBlank {
            if (safeLevel > 0L) "Verified Level $safeLevel" else "Verified by Admin"
        }.take(200)
        val reqRef = db.collection("verificationRequests").document(targetUid)
        val userRef = db.collection("users").document(targetUid)

        return try {
            requireAdminSession()
            db.runTransaction { txn ->
                val reqSnap = txn.get(reqRef)
                val userSnap = txn.get(userRef)
                if (!reqSnap.exists()) throw IllegalStateException("Verification request not found.")
                txn.update(
                    reqRef,
                    mapOf(
                        "status" to "verified",
                        "verifiedLevel" to safeLevel,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (userSnap.exists()) {
                    txn.update(
                        userRef,
                        mapOf(
                            "uidVerificationStatus" to "verified",
                            "verifiedGame" to request.game,
                            "verifiedLevel" to safeLevel,
                            "verificationNote" to cleanNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "verificationRequests/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun rejectUidVerificationAtomic(
        request: VerificationRequest,
        level: Int?,
        adminNote: String
    ): Result<Unit> {
        val targetUid = request.userId.ifBlank { request.id }
        val safeLevel = (level ?: 0).coerceIn(0, 200).toLong()
        val cleanNote = adminNote.trim().ifBlank { "Account below Level 40" }.take(200)
        val reqRef = db.collection("verificationRequests").document(targetUid)
        val userRef = db.collection("users").document(targetUid)

        return try {
            requireAdminSession()
            db.runTransaction { txn ->
                val reqSnap = txn.get(reqRef)
                val userSnap = txn.get(userRef)
                if (!reqSnap.exists()) throw IllegalStateException("Verification request not found.")
                txn.update(
                    reqRef,
                    mapOf(
                        "status" to "rejected",
                        "verifiedLevel" to safeLevel,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (userSnap.exists()) {
                    txn.update(
                        userRef,
                        mapOf(
                            "uidVerificationStatus" to "rejected",
                            "verifiedGame" to request.game,
                            "verifiedLevel" to safeLevel,
                            "verificationNote" to cleanNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "verificationRequests/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun publishRoomAndAlert(
        tournament: Tournament,
        roomId: String,
        roomPassword: String,
        teamCode: String,
        config: WhatsAppAdminConfig,
        entries: List<TournamentEntry>
    ): Result<String> {
        val cleanRoomId = roomId.trim()
        val cleanPass = roomPassword.trim()
        val cleanTeamCode = teamCode.trim()
        if (cleanRoomId.isBlank() && cleanTeamCode.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a Room ID or Team Code before publishing."))
        }

        val tourneyRef = db.collection("tournaments").document(tournament.id)
        val credsRef = tourneyRef.collection("roomCredentials").document("details")

        return try {
            requireAdminSession()
            val webhookStatus = if (config.autoTriggerEnabled) {
                WhatsAppDispatcher.dispatchRoomAlertWebhook(
                    config = config,
                    tournament = tournament,
                    roomId = cleanRoomId,
                    roomPassword = cleanPass,
                    teamCode = cleanTeamCode,
                    entries = entries
                )
            } else {
                "Published (Webhook auto-trigger disabled)"
            }

            db.runBatch { batch ->
                batch.set(
                    credsRef,
                    mapOf(
                        "tournamentId" to tournament.id,
                        "roomId" to cleanRoomId.take(40),
                        "roomPassword" to cleanPass.take(40),
                        "teamCode" to cleanTeamCode.take(40),
                        "webhookStatus" to webhookStatus.take(120),
                        "publishedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    tourneyRef,
                    mapOf(
                        "roomPublished" to true,
                        "status" to "live",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(webhookStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}/roomCredentials/details")
            Result.failure(e)
        }
    }

    suspend fun declareWinnersAtomic(
        tournament: Tournament,
        payouts: List<WinnerPayoutInput>
    ): Result<Int> {
        if (payouts.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one player to award prizes."))
        }
        val tourneyRef = db.collection("tournaments").document(tournament.id)
        return try {
            requireAdminSession()
            var creditedCount = 0
            payouts.forEach { payout ->
                val userRef = db.collection("users").document(payout.userId)
                val entryRef = tourneyRef.collection("entries").document(payout.userId)
                val lbRef = db.collection("leaderboard").document(payout.userId)
                val txId = "tx_prz_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                val txRef = userRef.collection("transactions").document(txId)

                db.runTransaction { txn ->
                    val userSnap = txn.get(userRef)
                    val entrySnap = txn.get(entryRef)
                    val lbSnap = txn.get(lbRef)

                    if (userSnap.exists()) {
                        val currentWinBal = userSnap.getLong("winningBalance") ?: 0L
                        val currentWins = userSnap.getLong("matchesWon") ?: 0L
                        val currentKills = userSnap.getLong("totalKills") ?: 0L
                        val currentTotalWinnings = userSnap.getLong("totalWinnings") ?: 0L
                        val wonIncrement = if (payout.placement == 1L) 1L else 0L

                        txn.update(
                            userRef,
                            mapOf(
                                "winningBalance" to (currentWinBal + payout.totalPrize),
                                "matchesWon" to (currentWins + wonIncrement),
                                "totalKills" to (currentKills + payout.kills),
                                "totalWinnings" to (currentTotalWinnings + payout.totalPrize),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )

                        if (payout.totalPrize > 0L) {
                            val rankLabel = if (payout.placement in 1L..3L) "#${payout.placement} Rank" else "Kills Bonus"
                            txn.set(
                                txRef,
                                mapOf(
                                    "userId" to payout.userId,
                                    "type" to "prize_credit",
                                    "amount" to payout.totalPrize,
                                    "balanceBucket" to "winning",
                                    "status" to "success",
                                    "referenceId" to "PRZ-${tournament.id.takeLast(6).uppercase()}",
                                    "description" to "Prize Won ($rankLabel, ${payout.kills} Kills) • ${tournament.title}",
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }

                    if (entrySnap.exists()) {
                        txn.update(
                            entryRef,
                            mapOf(
                                "kills" to payout.kills,
                                "placement" to payout.placement,
                                "prizeWon" to payout.totalPrize
                            )
                        )
                    }

                    if (lbSnap.exists()) {
                        val lbWins = lbSnap.getLong("matchesWon") ?: 0L
                        val lbKills = lbSnap.getLong("totalKills") ?: 0L
                        val lbWinnings = lbSnap.getLong("totalWinnings") ?: 0L
                        val wonIncrement = if (payout.placement == 1L) 1L else 0L
                        txn.update(
                            lbRef,
                            mapOf(
                                "matchesWon" to (lbWins + wonIncrement),
                                "totalKills" to (lbKills + payout.kills),
                                "totalWinnings" to (lbWinnings + payout.totalPrize),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
                creditedCount++
            }

            tourneyRef.update(
                mapOf(
                    "status" to "completed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(creditedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun processWithdrawalAtomic(
        withdrawal: WithdrawalRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val withdrawalRef = db.collection("withdrawals").document(withdrawal.id)
        val userRef = db.collection("users").document(withdrawal.userId)
        val linkedTxRef = userRef.collection("transactions").document(withdrawal.transactionId)
        val refundTxRef = userRef.collection("transactions")
            .document("tx_wref_${UUID.randomUUID().toString().replace("-", "").take(10)}")
        val cleanNote = adminNote.trim().ifBlank {
            if (approve) "Paid via instant UPI/IMPS" else "Rejected by Admin — Amount refunded"
        }.take(200)

        return try {
            requireAdminSession()
            db.runTransaction { txn ->
                val wSnap = txn.get(withdrawalRef)
                val uSnap = txn.get(userRef)
                val txSnap = txn.get(linkedTxRef)

                if (!wSnap.exists()) throw IllegalStateException("Withdrawal request not found.")
                if (wSnap.getString("status") != "pending") {
                    throw IllegalStateException("Withdrawal has already been processed.")
                }

                txn.update(
                    withdrawalRef,
                    mapOf(
                        "status" to if (approve) "approved" else "rejected",
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (txSnap.exists()) {
                    txn.update(
                        linkedTxRef,
                        mapOf(
                            "status" to if (approve) "success" else "failed",
                            "description" to if (approve) {
                                "Withdrawal Paid • $cleanNote"
                            } else {
                                "Withdrawal Rejected • $cleanNote"
                            }
                        )
                    )
                }

                if (!approve && uSnap.exists()) {
                    val currentWin = uSnap.getLong("winningBalance") ?: 0L
                    txn.update(
                        userRef,
                        mapOf(
                            "winningBalance" to (currentWin + withdrawal.amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    txn.set(
                        refundTxRef,
                        mapOf(
                            "userId" to withdrawal.userId,
                            "type" to "refund",
                            "amount" to withdrawal.amount,
                            "balanceBucket" to "winning",
                            "status" to "refunded",
                            "referenceId" to "WREF-${withdrawal.id.takeLast(6).uppercase()}",
                            "description" to "Withdrawal Rejected Refund • ₹${withdrawal.amount}",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${withdrawal.id}")
            Result.failure(e)
        }
    }

    /**
     * Cross-references tournament entries and user profile to pre-fill Triple-Lock ban identifiers.
     */
    suspend fun lookupOffenderForReport(report: PlayerReport): OffenderLookupResult {
        val target = report.suspectUid.trim()
        return try {
            requireAdminSession()
            var matchedEntry: TournamentEntry? = null
            if (report.tournamentId.isNotBlank()) {
                val entriesSnap = db.collection("tournaments")
                    .document(report.tournamentId)
                    .collection("entries")
                    .get()
                    .await()
                val entries = entriesSnap.toObjects(TournamentEntry::class.java)
                matchedEntry = entries.firstOrNull { e ->
                    e.ign.equals(target, ignoreCase = true) ||
                        e.gameUid.equals(target, ignoreCase = true) ||
                        e.userId == target ||
                        (report.suspectUserId.isNotBlank() && e.userId == report.suspectUserId)
                }
            }

            val resolvedUid = matchedEntry?.userId?.ifBlank { report.suspectUserId } ?: report.suspectUserId
            var profile: UserProfile? = null
            if (resolvedUid.isNotBlank()) {
                val uSnap = db.collection("users").document(resolvedUid).get().await()
                if (uSnap.exists()) {
                    profile = uSnap.toObject(UserProfile::class.java)
                }
            }

            // Also look up latest UPI withdrawal if profile.lastUpiId is empty
            var upiId = profile?.lastUpiId.orEmpty()
            if (upiId.isBlank() && resolvedUid.isNotBlank()) {
                val wSnap = db.collection("withdrawals")
                    .whereEqualTo("userId", resolvedUid)
                    .get()
                    .await()
                upiId = wSnap.toObjects(WithdrawalRequest::class.java)
                    .firstOrNull { it.upiId.isNotBlank() }
                    ?.upiId
                    .orEmpty()
            }

            OffenderLookupResult(
                userId = resolvedUid,
                suspectLabel = matchedEntry?.ign?.ifBlank { target } ?: target,
                androidDeviceId = profile?.androidDeviceId?.ifBlank { matchedEntry?.androidDeviceId.orEmpty() }
                    ?: matchedEntry?.androidDeviceId.orEmpty(),
                whatsappNumber = profile?.whatsappNumber?.ifBlank { matchedEntry?.whatsappNumber.orEmpty() }
                    ?: matchedEntry?.whatsappNumber.orEmpty(),
                upiId = upiId
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            OffenderLookupResult(
                userId = report.suspectUserId,
                suspectLabel = target
            )
        }
    }

    suspend fun dismissReport(reportId: String, adminNote: String): Result<Unit> {
        val ref = db.collection("reports").document(reportId)
        val cleanNote = adminNote.trim().ifBlank { "Reviewed — Insufficient evidence" }.take(200)
        return try {
            requireAdminSession()
            ref.update(
                mapOf(
                    "status" to "dismissed",
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    /**
     * Executes a Triple-Lock Permanent Ban:
     * 1. Writes /blacklist/{banId} with userId, androidDeviceId, whatsappNumber, upiId.
     * 2. Writes zero-PII SHA-256 lock docs in /blacklistTokens/{tokenId}.
     * 3. Marks isBanned = true on /users/{offenderUid}.
     * 4. Freezes/rejects any pending withdrawals for the banned user without refunding tainted winnings.
     * 5. Marks the linked /reports/{reportId} as "actioned".
     */
    suspend fun executePermanentTripleLockBan(
        userId: String,
        suspectLabel: String,
        androidDeviceId: String,
        whatsappNumber: String,
        upiId: String,
        reason: String,
        reportId: String
    ): Result<Int> {
        val cleanUserId = userId.trim().take(128)
        val cleanLabel = suspectLabel.trim().ifBlank { cleanUserId.ifBlank { "Offender" } }.take(60)
        val cleanDevice = androidDeviceId.trim().take(128)
        val cleanPhone = whatsappNumber.filter { it.isDigit() || it == '+' }.take(20)
        val cleanUpi = upiId.trim().lowercase().take(80)
        val cleanReason = reason.trim().ifBlank { "Confirmed Fair Play Violation" }.take(200)
        val cleanReportId = reportId.trim().take(128)

        if (cleanUserId.isBlank() && cleanDevice.isBlank() && cleanPhone.isBlank() && cleanUpi.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide at least one identifier (User ID, Device ID, WhatsApp, or UPI ID)."))
        }

        val adminUid = try {
            requireAdminSession()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val banId = "ban_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val banRef = db.collection("blacklist").document(banId)

        return try {
            // Find any pending withdrawals for this offender so we can freeze them
            val pendingWithdrawals = if (cleanUserId.isNotBlank()) {
                db.collection("withdrawals")
                    .whereEqualTo("userId", cleanUserId)
                    .get()
                    .await()
                    .toObjects(WithdrawalRequest::class.java)
                    .filter { it.status == "pending" }
            } else {
                emptyList()
            }

            // Check if user doc exists before updating it in the batch
            val userDocExists = if (cleanUserId.isNotBlank()) {
                db.collection("users").document(cleanUserId).get().await().exists()
            } else {
                false
            }

            db.runBatch { batch ->
                // 1. Write /blacklist/{banId}
                batch.set(
                    banRef,
                    mapOf(
                        "userId" to cleanUserId,
                        "suspectLabel" to cleanLabel,
                        "androidDeviceId" to cleanDevice,
                        "whatsappNumber" to cleanPhone,
                        "upiId" to cleanUpi,
                        "reason" to cleanReason,
                        "reportId" to cleanReportId,
                        "bannedByUid" to adminUid,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // 2. Write zero-PII hashed Triple-Lock tokens
                listOf("device" to cleanDevice, "whatsapp" to cleanPhone, "upi" to cleanUpi).forEach { (type, value) ->
                    val tokenId = DeviceIntegrityChecker.buildBlacklistTokenId(type, value)
                    if (tokenId != null) {
                        batch.set(
                            db.collection("blacklistTokens").document(tokenId),
                            mapOf(
                                "tokenType" to type,
                                "active" to true,
                                "banId" to banId,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                // 3. Mark isBanned = true on user profile
                if (userDocExists) {
                    batch.update(
                        db.collection("users").document(cleanUserId),
                        mapOf(
                            "isBanned" to true,
                            "banReason" to cleanReason,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // 4. Freeze pending withdrawals (mark rejected WITHOUT refunding tainted winnings)
                pendingWithdrawals.forEach { wdr ->
                    batch.update(
                        db.collection("withdrawals").document(wdr.id),
                        mapOf(
                            "status" to "rejected",
                            "adminNote" to "Frozen: Permanent Fair Play Ban ($cleanReason)".take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (wdr.transactionId.isNotBlank()) {
                        batch.update(
                            db.collection("users").document(cleanUserId)
                                .collection("transactions").document(wdr.transactionId),
                            mapOf(
                                "status" to "failed",
                                "description" to "Payout Frozen • Permanent Fair Play Ban"
                            )
                        )
                    }
                }

                // 5. Mark linked report as actioned
                if (cleanReportId.isNotBlank()) {
                    batch.update(
                        db.collection("reports").document(cleanReportId),
                        mapOf(
                            "status" to "actioned",
                            "adminNote" to "Permanent Triple-Lock Ban ($banId)".take(200),
                            "suspectUserId" to cleanUserId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(pendingWithdrawals.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "blacklist/$banId")
            Result.failure(e)
        }
    }

    suspend fun revokeBlacklistEntry(entry: BlacklistEntry): Result<Unit> {
        return try {
            requireAdminSession()
            val userDocExists = if (entry.userId.isNotBlank()) {
                db.collection("users").document(entry.userId).get().await().exists()
            } else {
                false
            }
            db.runBatch { batch ->
                batch.update(
                    db.collection("blacklist").document(entry.id),
                    mapOf(
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                listOf(
                    "device" to entry.androidDeviceId,
                    "whatsapp" to entry.whatsappNumber,
                    "upi" to entry.upiId
                ).forEach { (type, value) ->
                    val tokenId = DeviceIntegrityChecker.buildBlacklistTokenId(type, value)
                    if (tokenId != null) {
                        batch.set(
                            db.collection("blacklistTokens").document(tokenId),
                            mapOf(
                                "tokenType" to type,
                                "active" to false,
                                "banId" to entry.id,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                if (userDocExists) {
                    batch.update(
                        db.collection("users").document(entry.userId),
                        mapOf(
                            "isBanned" to false,
                            "banReason" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "blacklist/${entry.id}")
            Result.failure(e)
        }
    }

    private fun logIfActive(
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
