package com.example.data.remote

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.model.WhatsAppAdminConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object WhatsAppDispatcher {
    private const val TAG = "WhatsAppDispatcher"

    const val OFFICIAL_SUPPORT_WHATSAPP = "916263671579"
    const val OFFICIAL_SUPPORT_DISPLAY = "+91 6263671579"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Dispatches a structured JSON alert payload to an admin-configured WhatsApp Business API webhook.
     * Returns a concise status string for Admin UI and Firestore logging.
     */
    suspend fun dispatchRoomAlertWebhook(
        config: WhatsAppAdminConfig,
        tournament: Tournament,
        roomId: String,
        roomPassword: String,
        teamCode: String,
        entries: List<TournamentEntry>
    ): String = withContext(Dispatchers.IO) {
        val url = config.webhookUrl.trim()
        val optedInPlayers = entries.filter { it.whatsappOptIn && it.whatsappNumber.isNotBlank() }

        if (url.isBlank()) {
            return@withContext "Published locally (No webhook URL configured • ${optedInPlayers.size} WhatsApp recipients ready for Intent)"
        }
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return@withContext "Invalid webhook URL scheme (must start with https://)"
        }

        val recipientsArray = JSONArray()
        optedInPlayers.forEach { entry ->
            recipientsArray.put(
                JSONObject().apply {
                    put("uid", entry.userId)
                    put("ign", entry.ign)
                    put("slotNumber", entry.slotNumber)
                    put("whatsappNumber", entry.whatsappNumber)
                }
            )
        }

        val payloadJson = JSONObject().apply {
            put("event", "lobbyx.room.published")
            put("tournamentId", tournament.id)
            put("tournamentTitle", tournament.title)
            put("game", tournament.game)
            put("mode", tournament.mode)
            put("mapName", tournament.mapName)
            put("roomId", roomId)
            put("roomPassword", roomPassword)
            put("teamCode", teamCode)
            put("recipientCount", optedInPlayers.size)
            put("recipients", recipientsArray)
        }

        return@withContext try {
            val requestBuilder = Request.Builder()
                .url(url)
                .post(payloadJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Content-Type", "application/json")
            if (config.authHeaderToken.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer ${config.authHeaderToken.trim()}")
            }
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    "Webhook HTTP ${response.code} OK (${optedInPlayers.size} opted-in)"
                } else {
                    "Webhook HTTP ${response.code}: ${response.message}"
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Webhook dispatch failed: ${e.message}", e)
            "Webhook unreachable (${e.javaClass.simpleName}) — Use WhatsApp Share"
        }
    }

    fun buildRoomAlertMessage(
        tournamentTitle: String,
        mapName: String,
        roomId: String,
        roomPassword: String,
        teamCode: String
    ): String = buildString {
        appendLine("LobbyX Match Room Unlocked")
        appendLine("Match: $tournamentTitle ($mapName)")
        if (roomId.isNotBlank()) appendLine("Room ID: $roomId")
        if (roomPassword.isNotBlank()) appendLine("Password: $roomPassword")
        if (teamCode.isNotBlank()) appendLine("Team Code: $teamCode")
        append("Join lobby 5 mins before start. Fair play strictly enforced.")
    }

    fun launchWhatsAppShare(context: Context, message: String, phoneNumber: String? = null) {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val cleanedPhone = phoneNumber?.filter { it.isDigit() }.orEmpty()
        val intent = if (cleanedPhone.length >= 10) {
            val formattedPhone = if (cleanedPhone.length == 10) "91$cleanedPhone" else cleanedPhone
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$formattedPhone?text=$encoded"))
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Send via WhatsApp"))
        }.onFailure { e ->
            Log.w(TAG, "Unable to launch WhatsApp share intent: ${e.message}")
            Toast.makeText(context, "Unable to open WhatsApp share.", Toast.LENGTH_SHORT).show()
        }
    }

    fun copySupportNumberToClipboard(context: Context, showToast: Boolean = true) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("LobbyX Support", OFFICIAL_SUPPORT_DISPLAY))
        }
        if (showToast) {
            Toast.makeText(
                context,
                "Support number $OFFICIAL_SUPPORT_DISPLAY copied to clipboard.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Opens official LobbyX WhatsApp Support (+91 6263671579) with URL-encoded context.
     * Falls back gracefully by copying +91 6263671579 to the clipboard and showing a Toast.
     */
    fun openOfficialSupportWhatsApp(context: Context, message: String): Boolean {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$OFFICIAL_SUPPORT_WHATSAPP?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.onFailure { e ->
            Log.w(TAG, "Unable to launch WhatsApp support intent: ${e.message}")
            copySupportNumberToClipboard(context, showToast = false)
            Toast.makeText(
                context,
                "WhatsApp not available. Official support number $OFFICIAL_SUPPORT_DISPLAY copied.",
                Toast.LENGTH_LONG
            ).show()
        }.getOrDefault(false)
    }

    private fun StringBuilder.appendPlayerIdentity(
        userId: String,
        ign: String,
        gameUid: String
    ) {
        if (ign.isNotBlank()) appendLine("Player IGN: ${ign.trim()}")
        if (gameUid.isNotBlank()) appendLine("Game UID: ${gameUid.trim()}")
        if (userId.isNotBlank()) appendLine("Account Ref: ${userId.take(8)}")
    }

    fun launchSupportWhatsApp(
        context: Context,
        userId: String,
        ign: String = "",
        gameUid: String = "",
        topic: String = "General Account & Match Support"
    ) {
        val message = buildString {
            appendLine("Hi LobbyX Support, I need assistance.")
            appendLine("Topic: $topic")
            appendPlayerIdentity(userId, ign, gameUid)
            append("Please help me with my request.")
        }
        openOfficialSupportWhatsApp(context, message)
    }

    fun launchWalletSupportWhatsApp(
        context: Context,
        userId: String,
        ign: String = "",
        gameUid: String = "",
        depositCode: String = "",
        depositAmount: Long = 0L
    ) {
        val message = buildString {
            appendLine("Hi LobbyX Support, I need help with Wallet / UPI.")
            if (depositCode.isNotBlank()) {
                appendLine("Deposit Code: ${depositCode.trim()}")
            }
            if (depositAmount > 0L) {
                appendLine("Amount: ₹$depositAmount")
            }
            appendPlayerIdentity(userId, ign, gameUid)
            append("Please assist with my deposit or withdrawal query.")
        }
        openOfficialSupportWhatsApp(context, message)
    }

    fun launchBanSupportWhatsApp(
        context: Context,
        userId: String,
        ign: String = "",
        gameUid: String = "",
        banReason: String = ""
    ) {
        val message = buildString {
            appendLine("Hi LobbyX Support, I am contacting regarding an Account Suspension / Ban review.")
            if (banReason.isNotBlank()) {
                appendLine("Ban Notice: ${banReason.trim()}")
            }
            appendPlayerIdentity(userId, ign, gameUid)
            append("Please review my account status.")
        }
        openOfficialSupportWhatsApp(context, message)
    }

    fun launchReportProofWhatsApp(
        context: Context,
        tournamentTitle: String,
        suspectUid: String,
        violationLabel: String,
        reporterUid: String,
        reporterIgn: String = "",
        reporterGameUid: String = ""
    ) {
        val message = buildString {
            appendLine("LobbyX Fair Play Video Proof Submission")
            appendLine("Match: $tournamentTitle")
            appendLine("Suspect IGN/UID: ${suspectUid.ifBlank { "Not specified" }}")
            appendLine("Violation: $violationLabel")
            appendPlayerIdentity(reporterUid, reporterIgn, reporterGameUid)
            append("Attaching gameplay video clip proof below:")
        }
        openOfficialSupportWhatsApp(context, message)
    }
}
