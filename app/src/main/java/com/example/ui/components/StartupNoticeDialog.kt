package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalClutchGridColors

/**
 * Recurring startup "Important Notice" dialog (also re-openable from Profile -> About).
 * Theme-safe across all 7 themes: dark matte surface on Free Fire & BGMI, pure white (#FFFFFF)
 * surface with #111827 primary text on Light, Solar Yellow, Electric Blue, Turf Green & Blaze Orange.
 */
@Composable
fun StartupNoticeDialog(
    showDontShowAgainOption: Boolean = true,
    requireExplicitGotIt: Boolean = true,
    onConfirm: (dontShowAgain: Boolean) -> Unit,
    onDismissRequest: () -> Unit = {}
) {
    val ext = LocalClutchGridColors.current
    var dontShowAgain by rememberSaveable { mutableStateOf(false) }

    val primaryInk = MaterialTheme.colorScheme.onSurface
    val bodyInk = MaterialTheme.colorScheme.onSurfaceVariant

    val noticeRules = listOf(
        buildRuleText(
            leadIn = "Play at Your Own Risk: ",
            bodyBefore = "Participate responsibly in paid tournaments; entry fees are non-refundable once a match is joined.",
            leadColor = primaryInk,
            bodyColor = bodyInk
        ),
        buildRuleText(
            leadIn = "Level 40+ & Verified UID Required: ",
            bodyBefore = "Your Free Fire or BGMI account must be ",
            highlight = "Level 40 or above",
            bodyAfter = " and verified in Profile Settings to join paid matches.",
            leadColor = primaryInk,
            bodyColor = bodyInk
        ),
        buildRuleText(
            leadIn = "Strict Anti-Cheat Policy: ",
            bodyBefore = "Use of hacks, mods, scripts, or unauthorized tools leads to immediate account ban and prize forfeiture.",
            leadColor = primaryInk,
            bodyColor = bodyInk
        ),
        buildRuleText(
            leadIn = "No Teaming: ",
            bodyBefore = "Teaming with opponents in Solo or Duo matches will result in disqualification and account suspension.",
            leadColor = primaryInk,
            bodyColor = bodyInk
        ),
        buildRuleText(
            leadIn = "Room ID & On-Time Entry: ",
            bodyBefore = "Room ID & Password unlock 15 minutes before match start. Never share Room details publicly and join your assigned slot on time.",
            leadColor = primaryInk,
            bodyColor = bodyInk
        ),
        buildRuleText(
            leadIn = "Genuine UPI & ₹20 Min Withdrawal: ",
            bodyBefore = "Submit only valid UPI UTRs (fake UTRs cause permanent ban). Minimum withdrawal is ",
            highlight = "₹20",
            bodyAfter = " from Winnings.",
            leadColor = primaryInk,
            bodyColor = bodyInk
        )
    )

    Dialog(
        onDismissRequest = {
            if (!requireExplicitGotIt) {
                onDismissRequest()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !requireExplicitGotIt,
            dismissOnClickOutside = !requireExplicitGotIt,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 640.dp)
                .testTag("startup_important_notice_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, if (ext.isDark) ext.cardBorder else ext.border)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Shield Icon + Title + Subtitle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Important Notice",
                            tint = ext.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Important Notice",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = primaryInk
                        )
                        Text(
                            text = "Please read before playing",
                            style = MaterialTheme.typography.bodySmall,
                            color = bodyInk
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = ext.border)

                // Scrollable 6-Rule List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    noticeRules.forEachIndexed { index, ruleAnnotated ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(ext.accentContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ext.accent
                                )
                            }
                            Text(
                                text = ruleAnnotated,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = ext.border)

                // Footer Controls: Don't show again checkbox + Full-width Got It button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showDontShowAgainOption) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    role = Role.Checkbox,
                                    onClick = { dontShowAgain = !dontShowAgain }
                                )
                                .padding(vertical = 4.dp)
                                .testTag("startup_notice_dont_show_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = dontShowAgain,
                                onCheckedChange = { dontShowAgain = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ext.accent,
                                    checkmarkColor = ext.onAccent,
                                    uncheckedColor = bodyInk
                                ),
                                modifier = Modifier.testTag("startup_notice_dont_show_checkbox")
                            )
                            Text(
                                text = "Don't show again",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = primaryInk
                            )
                        }
                    }

                    Button(
                        onClick = { onConfirm(dontShowAgain) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("startup_notice_got_it_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accent,
                            contentColor = ext.onAccent
                        )
                    ) {
                        Text(
                            text = "Got It",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

private fun buildRuleText(
    leadIn: String,
    bodyBefore: String,
    highlight: String? = null,
    bodyAfter: String = "",
    leadColor: androidx.compose.ui.graphics.Color,
    bodyColor: androidx.compose.ui.graphics.Color
): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = leadColor)) {
        append(leadIn)
    }
    withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = bodyColor)) {
        append(bodyBefore)
    }
    if (!highlight.isNullOrEmpty()) {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = leadColor)) {
            append(highlight)
        }
    }
    if (bodyAfter.isNotEmpty()) {
        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = bodyColor)) {
            append(bodyAfter)
        }
    }
}
