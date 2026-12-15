package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.ui.theme.ZiyaPalette

@Composable
fun ZiyaTopHeader(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    unreadNotificationCount: Int,
    isHardwareActive: Boolean,
    isEmergencyStopped: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        BorderStroke(1.2.dp, ZiyaPalette.NeonAccentGradient),
                        RoundedCornerShape(14.dp)
                    )
                    .background(ZiyaPalette.NavySurface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ziya_logo),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleLarge,
                    color = ZiyaPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.appSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZiyaPalette.NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("language_toggle_button")
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleLanguage),
                shape = RoundedCornerShape(50),
                color = ZiyaPalette.NavyElevated,
                border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = if (language == AppLanguage.EN) "EN • বাং" else "বাং • EN",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZiyaPalette.NeonCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onOpenPrivacy,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("privacy_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = if (isHardwareActive || isEmergencyStopped) {
                            Icons.Rounded.Shield
                        } else {
                            Icons.Outlined.Shield
                        },
                        contentDescription = strings.privacyTitle,
                        tint = when {
                            isEmergencyStopped -> ZiyaPalette.AlertCoral
                            isHardwareActive -> ZiyaPalette.EmeraldOnline
                            else -> ZiyaPalette.NeonCyan
                        }
                    )
                    if (isHardwareActive || isEmergencyStopped) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isEmergencyStopped) ZiyaPalette.EmergencyRed
                                    else ZiyaPalette.EmeraldOnline
                                )
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("notifications_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = strings.notificationsTitle,
                        tint = ZiyaPalette.TextPrimary
                    )
                    if (unreadNotificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ZiyaPalette.NeonPurple)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = strings.settingsTitle,
                    tint = ZiyaPalette.TextPrimary
                )
            }
        }
    }
}

@Composable
fun HardwareActivityBanner(
    strings: ZiyaLocalizedStrings,
    isListening: Boolean,
    isCameraActive: Boolean,
    isEmergencyStopped: Boolean,
    onEmergencyStop: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = isListening || isCameraActive || isEmergencyStopped
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val accentColor = when {
            isEmergencyStopped -> ZiyaPalette.AlertCoral
            isCameraActive -> ZiyaPalette.AmberActive
            else -> ZiyaPalette.NeonCyan
        }
        val label = when {
            isEmergencyStopped -> strings.statusEmergencyPaused
            isCameraActive -> strings.cameraActiveBanner
            else -> strings.micActiveBanner
        }
        val icon = when {
            isEmergencyStopped -> Icons.Rounded.PauseCircle
            isCameraActive -> Icons.Rounded.CameraAlt
            else -> Icons.Rounded.Mic
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hardware_activity_banner"),
            shape = RoundedCornerShape(16.dp),
            color = accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = ZiyaPalette.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (isEmergencyStopped) {
                    FilledTonalButton(
                        onClick = onResume,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ZiyaPalette.EmeraldOnline.copy(alpha = 0.22f),
                            contentColor = ZiyaPalette.EmeraldOnline
                        ),
                        modifier = Modifier.testTag("banner_resume_button")
                    ) {
                        Text(
                            text = strings.resumeAssistant,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onEmergencyStop,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ZiyaPalette.EmergencyRed.copy(alpha = 0.22f),
                            contentColor = ZiyaPalette.AlertCoral
                        ),
                        modifier = Modifier.testTag("banner_emergency_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = strings.emergencyStop,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.emergencyStop,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ZiyaAvatarHeroCard(
    strings: ZiyaLocalizedStrings,
    greeting: String,
    statusMessage: String,
    isListening: Boolean,
    isSpeaking: Boolean,
    isCameraActive: Boolean,
    isEmergencyStopped: Boolean,
    onSpeakStatus: () -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_aura")
    val orbitalRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbital_rotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isListening || isSpeaking) 1.07f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening || isSpeaking) 900 else 2600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val statusColor = when {
        isEmergencyStopped -> ZiyaPalette.AlertCoral
        isListening -> ZiyaPalette.NeonCyan
        isSpeaking -> ZiyaPalette.NeonPurple
        isCameraActive -> ZiyaPalette.AmberActive
        else -> ZiyaPalette.EmeraldOnline
    }
    val statusText = when {
        isEmergencyStopped -> strings.statusEmergencyPaused
        isListening -> strings.statusListening
        isSpeaking -> strings.statusSpeaking
        isCameraActive -> strings.statusCameraActive
        else -> strings.statusOnlineReady
    }

    ZiyaGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_assistant_card"),
        shape = RoundedCornerShape(28.dp),
        borderBrush = Brush.linearGradient(
            colors = listOf(
                ZiyaPalette.NeonCyan.copy(alpha = 0.65f),
                ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                ZiyaPalette.NeonPurple.copy(alpha = 0.65f)
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZiyaPalette.HeroAuraGradient)
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor,
                                modifier = Modifier.testTag("assistant_status_badge")
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = if (isSpeaking) onStopSpeaking else onSpeakStatus,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ZiyaPalette.NavyElevated,
                            contentColor = ZiyaPalette.NeonCyan
                        ),
                        modifier = Modifier.testTag("hero_speak_button")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.GraphicEq else Icons.Rounded.VolumeUp,
                            contentDescription = if (isSpeaking) strings.stopReading else strings.speakResponse,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isSpeaking) strings.stopReading else strings.speakResponse,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier.size(172.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(pulseScale)
                    ) {
                        val radius = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    statusColor.copy(alpha = 0.30f),
                                    ZiyaPalette.NeonPurple.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            ),
                            radius = radius
                        )

                        rotate(orbitalRotation) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        ZiyaPalette.NeonCyan,
                                        Color.Transparent,
                                        ZiyaPalette.NeonPurple,
                                        Color.Transparent
                                    )
                                ),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(
                                    size.width - 12.dp.toPx(),
                                    size.height - 12.dp.toPx()
                                ),
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .clip(CircleShape)
                            .border(
                                BorderStroke(2.dp, ZiyaPalette.NeonAccentGradient),
                                CircleShape
                            )
                            .background(ZiyaPalette.NavyVoid)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ziya_avatar),
                            contentDescription = strings.assistantTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ZiyaPalette.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.assistantTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZiyaPalette.NeonCyan
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ZiyaPalette.NavyVoid.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ZiyaPalette.ElectricBlue.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextSecondary,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("assistant_status_message")
                    )
                }
            }
        }
    }
}
