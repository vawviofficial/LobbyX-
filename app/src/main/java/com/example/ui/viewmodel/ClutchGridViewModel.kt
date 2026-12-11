package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BlacklistEntry
import com.example.data.model.DepositRequest
import com.example.data.model.FeeTier
import com.example.data.model.GameMode
import com.example.data.model.GameTitle
import com.example.data.model.JoinedMatchRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PaymentAdminConfig
import com.example.data.model.PlayerReport
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VerificationRequest
import com.example.data.model.ViolationType
import com.example.data.model.WalletTransaction
import com.example.data.model.WhatsAppAdminConfig
import com.example.data.model.WithdrawalMethod
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.AdminRepository
import com.example.data.repository.OffenderLookupResult
import com.example.data.repository.PlayerRepository
import com.example.data.repository.WinnerPayoutInput
import com.example.security.DeviceIntegrityResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LobbyFilterState(
    val selectedGame: GameTitle? = null, // null = All Games
    val selectedMode: GameMode? = null,  // null = All Modes
    val selectedFeeTier: FeeTier = FeeTier.ALL
)

@OptIn(ExperimentalCoroutinesApi::class)
class ClutchGridViewModel(
    private val playerRepo: PlayerRepository,
    private val adminRepo: AdminRepository,
    val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    initialIntegrity: DeviceIntegrityResult
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _deviceIntegrity = MutableStateFlow(initialIntegrity)
    val deviceIntegrity: StateFlow<DeviceIntegrityResult> = _deviceIntegrity.asStateFlow()

    // Admin-only Emulator Preview Test Mode toggle (defaults to OFF = strict enforcement)
    private val _adminEmulatorTestMode = MutableStateFlow(false)
    val adminEmulatorTestMode: StateFlow<Boolean> = _adminEmulatorTestMode.asStateFlow()

    private val _blacklistLockReason = MutableStateFlow<String?>(null)
    val blacklistLockReason: StateFlow<String?> = _blacklistLockReason.asStateFlow()

    private val _filterState = MutableStateFlow(LobbyFilterState())
    val filterState: StateFlow<LobbyFilterState> = _filterState.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    // Live 1-second clock for Waiting Room countdown & 15-min unlock calculation
    val currentTimeMillis: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = System.currentTimeMillis()
    )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        playerRepo.observeUserProfile(currentUserId).toUiState("Failed to load player profile")

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        playerRepo.observeTournaments(currentUserId).toUiState("Failed to load tournaments")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        playerRepo.observeTransactions(currentUserId).toUiState("Failed to load wallet ledger")

    val joinedMatchesState: StateFlow<UiState<List<JoinedMatchRecord>>> =
        playerRepo.observeJoinedMatches(currentUserId).toUiState("Failed to load joined matches")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        playerRepo.observeLeaderboard(currentUserId).toUiState("Failed to load leaderboard")

    val paymentConfigState: StateFlow<PaymentAdminConfig> =
        playerRepo.observePaymentConfig(currentUserId)
            .catch { error ->
                val fsErr = findFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(PaymentAdminConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = PaymentAdminConfig()
            )

    val myDepositRequestsState: StateFlow<UiState<List<DepositRequest>>> =
        playerRepo.observeMyDepositRequests(currentUserId).toUiState("Failed to load pending deposits")

    val filteredTournamentsState: StateFlow<UiState<List<Tournament>>> = combine(
        tournamentsState,
        filterState
    ) { state, filter ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val filtered = state.data.filter { t ->
                    val gameOk = filter.selectedGame == null || t.gameTitle == filter.selectedGame
                    val modeOk = filter.selectedMode == null || t.gameMode == filter.selectedMode
                    val feeOk = when (filter.selectedFeeTier) {
                        FeeTier.ALL -> true
                        FeeTier.FREE -> t.entryFee == 0L
                        FeeTier.PAID -> t.entryFee in 1L..99L
                        FeeTier.HIGH_STAKES -> t.entryFee >= 100L
                    }
                    gameOk && modeOk && feeOk
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    // Waiting Room protected room credentials stream for the currently inspected tournament
    private val _activeWaitingRoomTournamentId = MutableStateFlow<String?>(null)

    val activeRoomCredentialsState: StateFlow<UiState<RoomCredentials?>> =
        _activeWaitingRoomTournamentId.flatMapLatest { tid ->
            if (tid.isNullOrBlank()) {
                flowOf(UiState.Success(null))
            } else {
                playerRepo.observeRoomCredentials(tid, currentUserId)
                    .map<RoomCredentials?, UiState<RoomCredentials?>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFlowError(error, "Room credentials locked")) }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Admin-only reactive streams (strictly gated behind _isAdmin == true!)
    private val _selectedAdminTournamentId = MutableStateFlow<String?>(null)
    val selectedAdminTournamentId: StateFlow<String?> = _selectedAdminTournamentId.asStateFlow()

    val adminWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepo.observeAllWithdrawals(currentUserId)
                .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFlowError(error, "Failed to load withdrawals")) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val adminWhatsAppConfigState: StateFlow<WhatsAppAdminConfig> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(WhatsAppAdminConfig())
            else adminRepo.observeWhatsAppConfig(currentUserId)
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(WhatsAppAdminConfig())
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = WhatsAppAdminConfig()
        )

    val adminTournamentEntriesState: StateFlow<UiState<List<TournamentEntry>>> =
        combine(_isAdmin, _selectedAdminTournamentId) { admin, tid -> admin to tid }
            .flatMapLatest { (admin, tid) ->
                if (!admin || tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
                else adminRepo.observeTournamentEntries(tid, currentUserId)
                    .map<List<TournamentEntry>, UiState<List<TournamentEntry>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFlowError(error, "Failed to load player roster")) }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Success(emptyList())
            )

    val adminReportsState: StateFlow<UiState<List<PlayerReport>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepo.observeAllReports(currentUserId)
                .map<List<PlayerReport>, UiState<List<PlayerReport>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFlowError(error, "Failed to load player reports")) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val adminBlacklistState: StateFlow<UiState<List<BlacklistEntry>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepo.observeAllBlacklist(currentUserId)
                .map<List<BlacklistEntry>, UiState<List<BlacklistEntry>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFlowError(error, "Failed to load blacklist")) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val adminDepositRequestsState: StateFlow<UiState<List<DepositRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepo.observeAllDepositRequests(currentUserId)
                .map<List<DepositRequest>, UiState<List<DepositRequest>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFlowError(error, "Failed to load deposit requests")) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val adminVerificationRequestsState: StateFlow<UiState<List<VerificationRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepo.observeAllVerificationRequests(currentUserId)
                .map<List<VerificationRequest>, UiState<List<VerificationRequest>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFlowError(error, "Failed to load UID verification requests")) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val adminVerified = playerRepo.checkIsAdmin(currentUserId)
            _isAdmin.value = adminVerified
            val result = playerRepo.ensureUserBootstrapped(
                uid = currentUserId,
                displayName = userDisplayName,
                email = userEmail,
                isAdmin = adminVerified,
                androidDeviceId = _deviceIntegrity.value.androidDeviceId
            )
            result.onFailure { err ->
                Log.w(TAG, "Bootstrap warning: ${err.message}")
            }
            refreshBlacklistLock()
        }
    }

    fun refreshBlacklistLock(whatsappNumber: String = "", upiId: String = "") {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val phone = whatsappNumber.ifBlank { profile?.whatsappNumber.orEmpty() }
            val upi = upiId.ifBlank { profile?.lastUpiId.orEmpty() }
            val lock = playerRepo.checkBlacklistLock(
                androidDeviceId = _deviceIntegrity.value.androidDeviceId,
                whatsappNumber = phone,
                upiId = upi
            )
            _blacklistLockReason.value = lock
        }
    }

    fun updateDeviceIntegrityResult(result: DeviceIntegrityResult) {
        _deviceIntegrity.value = result
    }

    fun setAdminEmulatorTestMode(enabled: Boolean) {
        if (_isAdmin.value) {
            _adminEmulatorTestMode.value = enabled
            _snackbarEvents.tryEmit(
                if (enabled) "Emulator Test Mode ON — Paid integrity gate bypassed for admin testing"
                else "Emulator Test Mode OFF — Strict Fair Play enforcement active"
            )
        }
    }

    fun submitPlayerReport(
        tournamentId: String,
        tournamentTitle: String,
        suspectUid: String,
        violationType: ViolationType,
        description: String,
        evidenceUrl: String,
        whatsappProofHandoff: Boolean,
        onDone: () -> Unit = {}
    ) {
        val reporterIgn = (userProfileState.value as? UiState.Success)?.data?.ign.orEmpty()
        viewModelScope.launch {
            _busyAction.value = true
            val res = playerRepo.submitPlayerReport(
                tournamentId = tournamentId,
                tournamentTitle = tournamentTitle,
                reporterIgn = reporterIgn,
                suspectUid = suspectUid,
                violationType = violationType,
                description = description,
                evidenceUrl = evidenceUrl,
                whatsappProofHandoff = whatsappProofHandoff
            )
            _busyAction.value = false
            res.onSuccess { repId ->
                _snackbarEvents.tryEmit("Fair Play report submitted (${repId.takeLast(6).uppercase()})")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to submit report")
            }
        }
    }

    fun selectGameFilter(game: GameTitle?) {
        _filterState.value = _filterState.value.copy(selectedGame = game)
    }

    fun selectModeFilter(mode: GameMode?) {
        _filterState.value = _filterState.value.copy(selectedMode = mode)
    }

    fun selectFeeTierFilter(tier: FeeTier) {
        _filterState.value = _filterState.value.copy(selectedFeeTier = tier)
    }

    fun watchWaitingRoom(tournamentId: String?) {
        _activeWaitingRoomTournamentId.value = tournamentId
    }

    fun selectAdminTournament(tournamentId: String?) {
        _selectedAdminTournamentId.value = tournamentId
    }

    fun joinTournament(
        tournamentId: String,
        ign: String,
        gameUid: String,
        whatsappNumber: String,
        whatsappOptIn: Boolean,
        onSuccess: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = playerRepo.joinTournamentAtomic(
                tournamentId = tournamentId,
                ign = ign,
                gameUid = gameUid,
                whatsappNumber = whatsappNumber,
                whatsappOptIn = whatsappOptIn,
                androidDeviceId = _deviceIntegrity.value.androidDeviceId
            )
            _busyAction.value = false
            result.onSuccess { slot ->
                _snackbarEvents.tryEmit("Confirmed Slot #$slot! Entering Waiting Room...")
                onSuccess(slot)
            }.onFailure { err ->
                onError(err.message ?: "Failed to join tournament")
            }
        }
    }

    fun createPendingDepositRequest(
        amount: Long,
        onCreated: (DepositRequest) -> Unit,
        onError: (String) -> Unit
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val playerName = profile?.ign?.ifBlank { profile.displayName } ?: userDisplayName
        viewModelScope.launch {
            _busyAction.value = true
            val result = playerRepo.createPendingDepositRequest(
                playerName = playerName,
                amount = amount,
                androidDeviceId = _deviceIntegrity.value.androidDeviceId
            )
            _busyAction.value = false
            result.onSuccess { req ->
                onCreated(req)
            }.onFailure { err ->
                val msg = err.message ?: "Could not create deposit request"
                _snackbarEvents.tryEmit(msg)
                onError(msg)
            }
        }
    }

    fun submitDepositPaymentProof(
        requestId: String,
        uniqueCode: String,
        utrNumber: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = playerRepo.submitDepositPaymentProof(requestId, utrNumber)
            _busyAction.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Payment submitted for admin verification ($uniqueCode)")
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to submit payment confirmation")
            }
        }
    }

    fun requestWithdrawal(
        amount: Long,
        method: WithdrawalMethod,
        upiId: String,
        bankAccount: String,
        ifscCode: String,
        onComplete: () -> Unit = {}
    ) {
        val playerName = (userProfileState.value as? UiState.Success)?.data?.displayName ?: userDisplayName
        viewModelScope.launch {
            _busyAction.value = true
            val result = playerRepo.requestWithdrawalAtomic(
                playerName = playerName,
                amount = amount,
                method = method,
                upiId = upiId,
                bankAccount = bankAccount,
                ifscCode = ifscCode,
                androidDeviceId = _deviceIntegrity.value.androidDeviceId
            )
            _busyAction.value = false
            result.onSuccess { ref ->
                _snackbarEvents.tryEmit("Withdrawal ₹$amount requested ($ref)")
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Withdrawal failed")
            }
        }
    }

    fun submitUidVerification(
        game: GameTitle,
        ign: String,
        gameUid: String
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val displayName = profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName
        viewModelScope.launch {
            _busyAction.value = true
            val result = playerRepo.submitUidVerificationAtomic(
                displayName = displayName,
                game = game,
                ign = ign,
                gameUid = gameUid
            )
            _busyAction.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Game UID submitted for Admin Level 40+ verification")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to submit Game UID verification")
            }
        }
    }

    fun saveGamerProfile(
        displayName: String,
        ign: String,
        gameUid: String,
        whatsappNumber: String,
        whatsappOptIn: Boolean
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = playerRepo.updateGamerProfile(
                displayName = displayName,
                ign = ign,
                gameUid = gameUid,
                whatsappNumber = whatsappNumber,
                whatsappOptIn = whatsappOptIn
            )
            _busyAction.value = false
            result.onSuccess { verificationReset ->
                if (verificationReset) {
                    _snackbarEvents.tryEmit("Profile saved — Game UID changed, so verification was reset for re-review")
                } else {
                    _snackbarEvents.tryEmit("Gamer profile & WhatsApp settings saved")
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save profile")
            }
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminSaveTournament(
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
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.saveTournament(
                existingId, title, game, mode, mapName, bannerKey, startTimeMillis,
                entryFee, prizePool, perKillReward, firstPrize, secondPrize, thirdPrize,
                maxSlots, status
            )
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(if (existingId == null) "Tournament created" else "Tournament updated")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to save tournament")
            }
        }
    }

    fun adminCancelTournament(tournament: Tournament) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.cancelTournamentAndRefund(tournament)
            _busyAction.value = false
            res.onSuccess { count ->
                _snackbarEvents.tryEmit("Tournament cancelled ($count player refunds processed)")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to cancel tournament")
            }
        }
    }

    fun adminSaveWhatsAppConfig(webhookUrl: String, authToken: String, autoTrigger: Boolean) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.saveWhatsAppConfig(webhookUrl, authToken, autoTrigger)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("WhatsApp Business webhook settings saved")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to save webhook config")
            }
        }
    }

    fun adminPublishRoomCredentials(
        tournament: Tournament,
        roomId: String,
        roomPassword: String,
        teamCode: String,
        onStatus: (String) -> Unit
    ) {
        val entries = (adminTournamentEntriesState.value as? UiState.Success)?.data ?: emptyList()
        val config = adminWhatsAppConfigState.value
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.publishRoomAndAlert(
                tournament = tournament,
                roomId = roomId,
                roomPassword = roomPassword,
                teamCode = teamCode,
                config = config,
                entries = entries
            )
            _busyAction.value = false
            res.onSuccess { status ->
                _snackbarEvents.tryEmit("Room published • $status")
                onStatus(status)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to publish room")
            }
        }
    }

    fun adminDeclareWinners(tournament: Tournament, payouts: List<WinnerPayoutInput>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.declareWinnersAtomic(tournament, payouts)
            _busyAction.value = false
            res.onSuccess { count ->
                _snackbarEvents.tryEmit("Credited prizes to $count players & marked match Completed")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to declare winners")
            }
        }
    }

    fun adminProcessWithdrawal(withdrawal: WithdrawalRequest, approve: Boolean, note: String) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.processWithdrawalAtomic(withdrawal, approve, note)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(
                    if (approve) "Withdrawal ₹${withdrawal.amount} approved"
                    else "Withdrawal rejected & ₹${withdrawal.amount} refunded"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to update withdrawal")
            }
        }
    }

    fun adminSavePaymentConfig(upiId: String, payeeName: String) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.savePaymentConfig(upiId, payeeName)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(
                    if (upiId.isBlank()) "Admin UPI ID cleared — Player deposits paused"
                    else "Admin UPI ID saved (${upiId.trim()})"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to save UPI settings")
            }
        }
    }

    fun adminApproveDeposit(deposit: DepositRequest) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.approveDepositAtomic(deposit)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Approved ₹${deposit.amount} (${deposit.uniqueCode}) — Deposit Cash credited")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to approve deposit")
            }
        }
    }

    fun adminRejectDeposit(deposit: DepositRequest, reason: String) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.rejectDepositRequest(deposit, reason)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Deposit ${deposit.uniqueCode} rejected")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to reject deposit")
            }
        }
    }

    fun adminApproveUidVerification(request: VerificationRequest, level: Int?, note: String = "") {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.approveUidVerificationAtomic(request, level, note)
            _busyAction.value = false
            res.onSuccess {
                val lvLabel = if ((level ?: 0) > 0) " (Lv. $level)" else ""
                _snackbarEvents.tryEmit("Verified ${request.ign} (${request.gameUid})$lvLabel")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to verify Game UID")
            }
        }
    }

    fun adminRejectUidVerification(request: VerificationRequest, level: Int?, reason: String) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.rejectUidVerificationAtomic(request, level, reason)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Rejected UID ${request.gameUid} (${request.ign})")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to reject Game UID")
            }
        }
    }

    fun adminDismissReport(reportId: String, note: String) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.dismissReport(reportId, note)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Report dismissed")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to dismiss report")
            }
        }
    }

    fun adminLookupOffender(report: PlayerReport, onResult: (OffenderLookupResult) -> Unit) {
        viewModelScope.launch {
            val lookup = adminRepo.lookupOffenderForReport(report)
            onResult(lookup)
        }
    }

    fun adminExecutePermanentBan(
        userId: String,
        suspectLabel: String,
        androidDeviceId: String,
        whatsappNumber: String,
        upiId: String,
        reason: String,
        reportId: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.executePermanentTripleLockBan(
                userId = userId,
                suspectLabel = suspectLabel,
                androidDeviceId = androidDeviceId,
                whatsappNumber = whatsappNumber,
                upiId = upiId,
                reason = reason,
                reportId = reportId
            )
            _busyAction.value = false
            res.onSuccess { frozenCount ->
                val payoutMsg = if (frozenCount > 0) " • $frozenCount pending payout(s) frozen" else ""
                _snackbarEvents.tryEmit("Triple-Lock Permanent Ban applied$payoutMsg")
                refreshBlacklistLock()
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to execute ban")
            }
        }
    }

    fun adminRevokeBan(entry: BlacklistEntry) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = adminRepo.revokeBlacklistEntry(entry)
            _busyAction.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Blacklist entry revoked for ${entry.suspectLabel}")
                refreshBlacklistLock()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to revoke ban")
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFlowError(error, fallbackError)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun findFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun unwrapFlowError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = findFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "$fallback: ${rootError.message}", rootError)
        return UiState.Error(rootError.message ?: fallback)
    }

    companion object {
        private const val TAG = "ClutchGridVM"
    }
}
