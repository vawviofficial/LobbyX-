package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameTitle(val code: String, val label: String) {
    BGMI("BGMI", "BGMI"),
    FREE_FIRE("FREE_FIRE", "Free Fire");

    companion object {
        fun fromCode(raw: String?): GameTitle =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: BGMI
    }
}

enum class GameMode(val code: String, val label: String) {
    SOLO("SOLO", "Solo"),
    DUO("DUO", "Duo"),
    SQUAD("SQUAD", "Squad"),
    CLASH_SQUAD("CLASH_SQUAD", "Clash Squad");

    companion object {
        fun fromCode(raw: String?): GameMode =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: SQUAD
    }
}

enum class FeeTier(val label: String) {
    ALL("All"),
    FREE("Free"),
    PAID("Paid"),
    HIGH_STAKES("High Stakes")
}

enum class TournamentStatus(val code: String, val label: String) {
    UPCOMING("upcoming", "Upcoming"),
    LIVE("live", "Live Now"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromCode(raw: String?): TournamentStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class TransactionType(val code: String, val label: String) {
    DEPOSIT("deposit", "Deposit"),
    ENTRY_FEE("entry_fee", "Match Entry"),
    PRIZE_CREDIT("prize_credit", "Prize Credit"),
    WITHDRAWAL("withdrawal", "Withdrawal"),
    REFUND("refund", "Refund");

    companion object {
        fun fromCode(raw: String?): TransactionType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class TransactionStatus(val code: String, val label: String) {
    SUCCESS("success", "Success"),
    PENDING("pending", "Pending"),
    FAILED("failed", "Failed"),
    REFUNDED("refunded", "Refunded");

    companion object {
        fun fromCode(raw: String?): TransactionStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class WithdrawalMethod(val code: String, val label: String) {
    UPI("UPI", "UPI ID"),
    BANK("BANK", "Bank Transfer");

    companion object {
        fun fromCode(raw: String?): WithdrawalMethod =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UPI
    }
}

enum class WithdrawalStatus(val code: String, val label: String) {
    PENDING("pending", "Pending"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromCode(raw: String?): WithdrawalStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class DepositStatus(val code: String, val label: String) {
    PENDING("pending", "Pending"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromCode(raw: String?): DepositStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ViolationType(val code: String, val label: String) {
    PANEL_HEADSHOT_HACK("panel_headshot_hack", "Panel / Headshot Hack"),
    CONFIG_OBB_MOD("config_obb_mod", "Config / OBB Mod"),
    TEAMING("teaming", "Teaming"),
    ABUSIVE_BEHAVIOR("abusive_behavior", "Abusive Behavior");

    companion object {
        fun fromCode(raw: String?): ViolationType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PANEL_HEADSHOT_HACK
    }
}

enum class ReportStatus(val code: String, val label: String) {
    PENDING("pending", "Pending"),
    REVIEWED("reviewed", "Reviewed"),
    ACTIONED("actioned", "Banned"),
    DISMISSED("dismissed", "Dismissed");

    companion object {
        fun fromCode(raw: String?): ReportStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class UidVerificationStatus(val code: String, val label: String) {
    UNVERIFIED("unverified", "Unverified"),
    PENDING("pending", "Pending Review"),
    VERIFIED("verified", "Verified"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromCode(raw: String?): UidVerificationStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UNVERIFIED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val ign: String = "",
    val gameUid: String = "",
    val whatsappNumber: String = "",
    val whatsappOptIn: Boolean = true,
    val depositBalance: Long = 0L,
    val winningBalance: Long = 0L,
    val bonusBalance: Long = 0L,
    val matchesPlayed: Long = 0L,
    val matchesWon: Long = 0L,
    val totalKills: Long = 0L,
    val totalWinnings: Long = 0L,
    @get:PropertyName("isBanned")
    @PropertyName("isBanned")
    val isBanned: Boolean = false,
    val banReason: String = "",
    val androidDeviceId: String = "",
    val lastUpiId: String = "",
    val uidVerificationStatus: String = "unverified",
    val verifiedGame: String = "",
    val verifiedLevel: Long = 0L,
    val verificationNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalBalance: Long
        get() = depositBalance + winningBalance + bonusBalance

    val verificationStatus: UidVerificationStatus
        get() = UidVerificationStatus.fromCode(uidVerificationStatus)

    val isUidVerified: Boolean
        get() = verificationStatus == UidVerificationStatus.VERIFIED
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "deposit",
    val amount: Long = 0L,
    val balanceBucket: String = "deposit",
    val status: String = "success",
    val referenceId: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinedMatchRecord(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val slotNumber: Long = 1L,
    val ign: String = "",
    val gameUid: String = "",
    val whatsappNumber: String = "",
    val whatsappOptIn: Boolean = true,
    val entryFeePaid: Long = 0L,
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val ign: String = "",
    val matchesPlayed: Long = 0L,
    val matchesWon: Long = 0L,
    val totalKills: Long = 0L,
    val totalWinnings: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val game: String = "BGMI",
    val mode: String = "SQUAD",
    val mapName: String = "Erangel",
    val bannerKey: String = "erangel",
    val startTimeMillis: Long = 0L,
    val entryFee: Long = 0L,
    val prizePool: Long = 0L,
    val perKillReward: Long = 0L,
    val firstPrize: Long = 0L,
    val secondPrize: Long = 0L,
    val thirdPrize: Long = 0L,
    val maxSlots: Long = 48L,
    val joinedSlots: Long = 0L,
    val status: String = "upcoming",
    val roomPublished: Boolean = false,
    val rules: List<String> = emptyList(),
    val catalogVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val gameTitle: GameTitle get() = GameTitle.fromCode(game)
    val gameMode: GameMode get() = GameMode.fromCode(mode)
    val tournamentStatus: TournamentStatus get() = TournamentStatus.fromCode(status)
    val slotsFull: Boolean get() = joinedSlots >= maxSlots
    val fillFraction: Float get() = if (maxSlots > 0) (joinedSlots.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class RoomCredentials(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val teamCode: String = "",
    val webhookStatus: String = "",
    @ServerTimestamp val publishedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentEntry(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val slotNumber: Long = 1L,
    val ign: String = "",
    val gameUid: String = "",
    val whatsappNumber: String = "",
    val whatsappOptIn: Boolean = true,
    val entryFeePaid: Long = 0L,
    val kills: Long = 0L,
    val placement: Long = 0L,
    val prizeWon: Long = 0L,
    val androidDeviceId: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val amount: Long = 0L,
    val method: String = "UPI",
    val upiId: String = "",
    val bankAccount: String = "",
    val ifscCode: String = "",
    val status: String = "pending",
    val transactionId: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WhatsAppAdminConfig(
    @DocumentId val id: String = "",
    val webhookUrl: String = "",
    val authHeaderToken: String = "",
    val autoTriggerEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentAdminConfig(
    @DocumentId val id: String = "",
    val upiId: String = "",
    val payeeName: String = "LobbyX",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val amount: Long = 0L,
    val uniqueCode: String = "",
    val utrNumber: String = "",
    val paymentSubmitted: Boolean = false,
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val game: String = "FREE_FIRE",
    val ign: String = "",
    val gameUid: String = "",
    val status: String = "pending",
    val verifiedLevel: Long = 0L,
    val adminNote: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val gameTitle: GameTitle get() = GameTitle.fromCode(game)
    val verificationStatus: UidVerificationStatus get() = UidVerificationStatus.fromCode(status)
}

@Keep
@IgnoreExtraProperties
data class PlayerReport(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val reporterUid: String = "",
    val reporterIgn: String = "",
    val suspectUid: String = "",
    val suspectUserId: String = "",
    val reason: String = "panel_headshot_hack",
    val description: String = "",
    val evidenceUrl: String = "",
    val whatsappProofHandoff: Boolean = false,
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlacklistEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val suspectLabel: String = "",
    val androidDeviceId: String = "",
    val whatsappNumber: String = "",
    val upiId: String = "",
    val reason: String = "",
    val reportId: String = "",
    val bannedByUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WalletDeductionPreview(
    val bonusUsed: Long,
    val depositUsed: Long,
    val winningUsed: Long,
    val hasEnoughFunds: Boolean,
    val shortfall: Long
)

fun calculateSplitDeduction(
    entryFee: Long,
    bonusBalance: Long,
    depositBalance: Long,
    winningBalance: Long
): WalletDeductionPreview {
    if (entryFee <= 0L) {
        return WalletDeductionPreview(0L, 0L, 0L, true, 0L)
    }
    // Up to 20% of entry fee usable from Bonus Cash, remainder from Deposit, then Winnings
    val maxBonusCap = (entryFee * 20L) / 100L
    val bonusUsed = minOf(bonusBalance.coerceAtLeast(0L), maxBonusCap)
    var remaining = entryFee - bonusUsed
    val depositUsed = minOf(depositBalance.coerceAtLeast(0L), remaining)
    remaining -= depositUsed
    val winningUsed = minOf(winningBalance.coerceAtLeast(0L), remaining)
    remaining -= winningUsed
    return WalletDeductionPreview(
        bonusUsed = bonusUsed,
        depositUsed = depositUsed,
        winningUsed = winningUsed,
        hasEnoughFunds = remaining == 0L,
        shortfall = remaining.coerceAtLeast(0L)
    )
}
