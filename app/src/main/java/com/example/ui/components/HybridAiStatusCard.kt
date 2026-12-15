package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ai.HybridAiStatus
import com.example.core.ai.OperatingMode
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.ui.theme.ZiyaPalette

@Composable
fun HybridAiStatusCard(
    strings: ZiyaLocalizedStrings,
    hybridStatus: HybridAiStatus,
    onToggleOfflineMode: () -> Unit,
    onRetryOnline: () -> Unit,
    onOpenVoiceAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOnlineMode = hybridStatus.operatingMode == OperatingMode.ONLINE_AI
    val isCooldown = hybridStatus.operatingMode == OperatingMode.QUOTA_COOLDOWN

    val indicatorColor = when (hybridStatus.operatingMode) {
        OperatingMode.ONLINE_AI -> ZiyaPalette.EmeraldOnline
        OperatingMode.QUOTA_COOLDOWN -> ZiyaPalette.AlertCoral
        OperatingMode.OFFLINE_LOCAL -> ZiyaPalette.AmberActive
    }

    val badgeText = when (hybridStatus.operatingMode) {
        OperatingMode.ONLINE_AI -> strings.modeOnlineBadge
        OperatingMode.QUOTA_COOLDOWN -> strings.modeQuotaCooldownBadge
        OperatingMode.OFFLINE_LOCAL -> strings.modeOfflineBadge
    }

    val connectionText = when (hybridStatus.operatingMode) {
        OperatingMode.ONLINE_AI -> strings.connectionOnlineLabel
        OperatingMode.QUOTA_COOLDOWN -> strings.connectionQuotaLabel
        OperatingMode.OFFLINE_LOCAL -> strings.connectionOfflineLabel
    }

    val modeText = when (hybridStatus.operatingMode) {
        OperatingMode.ONLINE_AI -> strings.operatingModeOnline
        OperatingMode.QUOTA_COOLDOWN -> strings.operatingModeCooldown
        OperatingMode.OFFLINE_LOCAL -> strings.operatingModeOffline
    }

    val freeUsageText = if (isCooldown) {
        strings.freeApiLimitReachedNote
    } else {
        strings.freeApiUsageFormat.format(hybridStatus.freeTierRequestsToday)
    }

    ZiyaGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_hybrid_status_card"),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = indicatorColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, indicatorColor.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("home_online_offline_indicator")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(indicatorColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = when (hybridStatus.operatingMode) {
                                OperatingMode.ONLINE_AI -> Icons.Rounded.CloudDone
                                OperatingMode.QUOTA_COOLDOWN -> Icons.Rounded.HourglassTop
                                OperatingMode.OFFLINE_LOCAL -> Icons.Rounded.CloudOff
                            },
                            contentDescription = badgeText,
                            tint = indicatorColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = indicatorColor
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ZiyaPalette.NavyElevated,
                    border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("home_free_usage_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ZiyaPalette.NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = freeUsageText,
                            style = MaterialTheme.typography.labelSmall,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = connectionText,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZiyaPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_ai_connection_status")
                )
                Text(
                    text = modeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZiyaPalette.TextSecondary,
                    modifier = Modifier.testTag("home_operating_mode_label")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZiyaPalette.NavyElevated,
                    border = BorderStroke(1.dp, ZiyaPalette.ElectricBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (isOnlineMode) onToggleOfflineMode() else onRetryOnline()
                        }
                        .testTag("home_mode_switch_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isOnlineMode) Icons.Rounded.CloudOff else Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = indicatorColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOnlineMode) strings.switchToOfflineLabel else strings.retryOnlineLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onOpenVoiceAssistant,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ZiyaPalette.NeonPurple.copy(alpha = 0.24f),
                        contentColor = ZiyaPalette.NeonCyan
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_voice_shortcut_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = strings.voiceAssistantShortcut,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.voiceAssistantShortcut,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
