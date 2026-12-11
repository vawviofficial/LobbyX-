package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.WhatsAppDispatcher
import com.example.ui.theme.LocalClutchGridColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@DrawableRes
fun resolveBannerRes(bannerKey: String): Int = when (bannerKey.lowercase(Locale.ROOT)) {
    "miramar" -> R.drawable.img_banner_miramar_1796905604256
    "bermuda" -> R.drawable.img_banner_bermuda_1796905603099
    "clash_squad" -> R.drawable.img_banner_clash_squad_1796905604422
    else -> R.drawable.img_banner_erangel_1796905603799
}

fun formatInr(amount: Long): String {
    val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return "₹${nf.format(amount)}"
}

fun formatMatchDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun formatTimestampShort(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Just now"
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return sdf.format(Date(seconds * 1000L))
}

fun formatCountdownHms(remainingMillis: Long): String {
    if (remainingMillis <= 0L) return "00:00:00"
    val totalSec = remainingMillis / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
}

/**
 * Retained as a clean no-op so no legacy 2D offset shadow renders anywhere.
 */
fun Modifier.ghibliOffsetShadow(
    shadowColor: Color,
    cornerRadius: Dp = 16.dp,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 0.dp
): Modifier = this

/**
 * Atmospheric matte esports card surface:
 * - Free Fire: Semi-translucent matte dark (#1E1518 @ 90%) with crisp 1dp warm hairline (#FF6B00 @ 18%).
 * - BGMI: Semi-translucent tactical slate (#161F1C @ 90%) with crisp 1dp gold hairline (#F2A900 @ 18%).
 * - Light: Crisp pure white card with soft subtle elevation shadow.
 */
@Composable
fun PainterlyCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = LocalClutchGridColors.current.cardSurface,
    borderColor: Color = LocalClutchGridColors.current.cardBorder,
    borderWidth: Dp = 1.dp,
    showOffsetShadow: Boolean = true,
    content: @Composable () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val resolvedContainer = if (ext.isDark && containerColor == MaterialTheme.colorScheme.surface) {
        ext.cardSurface
    } else {
        containerColor
    }
    val isDefaultBorder = borderColor == ext.border || borderColor == ext.borderStrong || borderColor == ext.cardBorder
    val resolvedBorder = when {
        borderColor == Color.Transparent -> null
        !ext.isDark && isDefaultBorder -> null
        ext.isDark && isDefaultBorder -> BorderStroke(1.dp, ext.cardBorder)
        else -> BorderStroke(borderWidth.coerceAtLeast(1.dp), borderColor)
    }
    val elevation = if (!ext.isDark) {
        if (showOffsetShadow) ext.cardElevation else 2.dp
    } else {
        0.dp
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = resolvedContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = elevation,
        border = resolvedBorder,
        content = content
    )
}

@Composable
fun PainterlyCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = LocalClutchGridColors.current.cardSurface,
    borderColor: Color = LocalClutchGridColors.current.cardBorder,
    borderWidth: Dp = 1.dp,
    showOffsetShadow: Boolean = true,
    content: @Composable () -> Unit
) {
    val ext = LocalClutchGridColors.current
    val resolvedContainer = if (ext.isDark && containerColor == MaterialTheme.colorScheme.surface) {
        ext.cardSurface
    } else {
        containerColor
    }
    val isDefaultBorder = borderColor == ext.border || borderColor == ext.borderStrong || borderColor == ext.cardBorder
    val resolvedBorder = when {
        borderColor == Color.Transparent -> null
        !ext.isDark && isDefaultBorder -> null
        ext.isDark && isDefaultBorder -> BorderStroke(1.dp, ext.cardBorder)
        else -> BorderStroke(borderWidth.coerceAtLeast(1.dp), borderColor)
    }
    val elevation = if (!ext.isDark) {
        if (showOffsetShadow) ext.cardElevation else 2.dp
    } else {
        0.dp
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = resolvedContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = elevation,
        border = resolvedBorder,
        content = content
    )
}

@Composable
fun TacticalBannerImage(
    bannerKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = resolveBannerRes(bannerKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ext.bannerScrimTop,
                        0.42f to ext.bannerScrimMid,
                        1.0f to ext.bannerScrimBottom
                    )
                )
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = text.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = accentColor
            )
        }
    }
}

@Composable
fun SlotProgressBar(
    joinedSlots: Long,
    maxSlots: Long,
    modifier: Modifier = Modifier
) {
    val ext = LocalClutchGridColors.current
    val fraction = if (maxSlots > 0) (joinedSlots.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f) else 0f
    val spotsLeft = (maxSlots - joinedSlots).coerceAtLeast(0L)
    val fillColor = when {
        spotsLeft == 0L -> ext.danger
        fraction >= 0.75f -> ext.secondaryAccent
        else -> ext.accent
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$joinedSlots/$maxSlots Joined",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (spotsLeft == 0L) "Lobby Full" else "$spotsLeft spots left",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                color = fillColor
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ext.surfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun SkeletonTournamentCard(modifier: Modifier = Modifier) {
    val ext = LocalClutchGridColors.current
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shimmerX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            ext.surfaceElevated,
            ext.borderStrong.copy(alpha = 0.5f),
            ext.surfaceElevated
        ),
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 260f, 120f)
    )

    PainterlyCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(brush)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brush)
                )
            }
        }
    }
}

@Composable
fun TrustBadgesRow(modifier: Modifier = Modifier) {
    val ext = LocalClutchGridColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrustPill(
            icon = Icons.Filled.VerifiedUser,
            label = "100% Secure UPI",
            accent = ext.emerald,
            modifier = Modifier.weight(1f)
        )
        TrustPill(
            icon = Icons.Filled.Bolt,
            label = "Fast Payouts • Min ₹20",
            accent = ext.amber,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TrustPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    PainterlyCard(
        modifier = modifier,
        cornerRadius = 12.dp,
        showOffsetShadow = false
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportBottomSheet(
    onDismiss: () -> Unit,
    onOpenWhatsAppSupport: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.emeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = "24/7 Support",
                        tint = ext.emerald
                    )
                }
                Column {
                    Text(
                        text = "24/7 LobbyX Support",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Official WhatsApp: ${WhatsAppDispatcher.OFFICIAL_SUPPORT_DISPLAY}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = ext.emerald
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ext.surfaceElevated
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = ext.amber, modifier = Modifier.size(16.dp))
                        Text("Fair Play & Payout Desk", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "• Deposit/UPI queries resolved with LBX reference code.\n• Room ID disputes require screenshot proof before match start.\n• Withdrawals from ₹20 processed directly to verified UPI/Bank.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onOpenWhatsAppSupport()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("support_whatsapp_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accent,
                    contentColor = ext.onAccent
                )
            ) {
                Icon(Icons.Filled.HeadsetMic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Chat on WhatsApp Support",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            TextButton(
                onClick = {
                    WhatsAppDispatcher.copySupportNumberToClipboard(context, showToast = true)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("support_copy_number_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy Support Number",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Copy Number (${WhatsAppDispatcher.OFFICIAL_SUPPORT_DISPLAY})",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
