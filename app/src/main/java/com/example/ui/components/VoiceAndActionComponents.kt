package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.ui.theme.ZiyaPalette

enum class QuickActionType {
    CAMERA, GALLERY, FILES, STORIES, TRANSLATE, CALCULATOR
}

enum class SmartFeatureType {
    PHONE_CONTROL, AI_IMAGE, AI_WRITER, STUDY_HELPER, SMART_MEMORY, DAILY_PLANNER
}

@Composable
fun VoiceAndChatConsole(
    strings: ZiyaLocalizedStrings,
    isListening: Boolean,
    isEmergencyStopped: Boolean,
    partialTranscript: String,
    commandInput: String,
    onCommandInputChanged: (String) -> Unit,
    onMicClick: () -> Unit,
    onChatClick: () -> Unit,
    onEmergencyStopOrResume: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.12f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 650 else 2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    ZiyaGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onChatClick,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ZiyaPalette.ElectricBlue.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZiyaPalette.NavyElevated.copy(alpha = 0.7f),
                        contentColor = ZiyaPalette.TextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_shortcut_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = strings.chatShortcut,
                        tint = ZiyaPalette.NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.chatShortcut,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Box(contentAlignment = Alignment.Center) {
                    if (isListening) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(micScale)
                                .clip(CircleShape)
                                .background(ZiyaPalette.NeonCyan.copy(alpha = 0.18f))
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(76.dp)
                            .scale(if (isListening) micScale else 1f)
                            .clip(CircleShape)
                            .clickable(onClick = onMicClick)
                            .testTag("mic_button"),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 2.dp,
                            brush = if (isListening) {
                                Brush.linearGradient(listOf(ZiyaPalette.NeonCyan, ZiyaPalette.MagentaGlow))
                            } else {
                                ZiyaPalette.NeonAccentGradient
                            }
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = if (isListening) {
                                            listOf(ZiyaPalette.NeonCyan, ZiyaPalette.ElectricBlue)
                                        } else {
                                            listOf(ZiyaPalette.ElectricBlue, ZiyaPalette.DeepViolet)
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = if (isListening) strings.tapToStop else strings.tapToSpeak,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onEmergencyStopOrResume,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isEmergencyStopped) ZiyaPalette.EmeraldOnline.copy(alpha = 0.7f)
                        else ZiyaPalette.AlertCoral.copy(alpha = 0.65f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isEmergencyStopped) {
                            ZiyaPalette.EmeraldOnline.copy(alpha = 0.14f)
                        } else {
                            ZiyaPalette.EmergencyRed.copy(alpha = 0.12f)
                        },
                        contentColor = if (isEmergencyStopped) ZiyaPalette.EmeraldOnline else ZiyaPalette.AlertCoral
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("emergency_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = if (isEmergencyStopped) strings.resumeAssistant else strings.emergencyStop,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isEmergencyStopped) strings.resumeAssistant else strings.emergencyStop,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = when {
                    isListening && partialTranscript.isNotBlank() -> partialTranscript
                    isListening -> strings.listeningHint
                    else -> strings.tapToSpeak
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (isListening) ZiyaPalette.NeonCyan else ZiyaPalette.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = commandInput,
                onValueChange = onCommandInputChanged,
                placeholder = {
                    Text(
                        text = strings.commandInputPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZiyaPalette.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (commandInput.isNotBlank()) onSubmitCommand(commandInput)
                    }
                ),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (commandInput.isNotBlank()) onSubmitCommand(commandInput)
                        },
                        modifier = Modifier.testTag("run_command_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.runCommand,
                            tint = ZiyaPalette.NeonCyan
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZiyaPalette.NeonCyan,
                    unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                    focusedTextColor = ZiyaPalette.TextPrimary,
                    unfocusedTextColor = ZiyaPalette.TextPrimary,
                    focusedContainerColor = ZiyaPalette.NavyVoid.copy(alpha = 0.55f),
                    unfocusedContainerColor = ZiyaPalette.NavyVoid.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("command_text_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                strings.voiceSamples.forEachIndexed { idx, sample ->
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onSubmitCommand(sample) }
                            .testTag("voice_chip_$idx"),
                        shape = RoundedCornerShape(50),
                        color = ZiyaPalette.NavyElevated,
                        border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZiyaPalette.TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionsGrid(
    strings: ZiyaLocalizedStrings,
    onActionClick: (QuickActionType) -> Unit,
    modifier: Modifier = Modifier
) {
    data class QuickItem(
        val type: QuickActionType,
        val label: String,
        val icon: ImageVector,
        val accent: Color,
        val tag: String
    )

    val items = listOf(
        QuickItem(QuickActionType.CAMERA, strings.actionCamera, Icons.Rounded.CameraAlt, ZiyaPalette.NeonCyan, "quick_action_camera"),
        QuickItem(QuickActionType.GALLERY, strings.actionGallery, Icons.Rounded.PhotoLibrary, ZiyaPalette.NeonPurple, "quick_action_gallery"),
        QuickItem(QuickActionType.FILES, strings.actionFiles, Icons.Rounded.FolderOpen, ZiyaPalette.ElectricBlue, "quick_action_files"),
        QuickItem(QuickActionType.STORIES, strings.actionStories, Icons.Rounded.AutoStories, ZiyaPalette.MagentaGlow, "quick_action_stories"),
        QuickItem(QuickActionType.TRANSLATE, strings.actionTranslate, Icons.Rounded.Translate, ZiyaPalette.EmeraldOnline, "quick_action_translate"),
        QuickItem(QuickActionType.CALCULATOR, strings.actionCalculator, Icons.Rounded.Calculate, ZiyaPalette.AmberActive, "quick_action_calculator")
    )

    Column(modifier = modifier.fillMaxWidth()) {
        ZiyaSectionHeader(
            title = strings.quickActionsTitle,
            accentColor = ZiyaPalette.NeonCyan
        )
        Spacer(modifier = Modifier.height(10.dp))

        items.chunked(3).forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    ZiyaGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.tag),
                        shape = RoundedCornerShape(20.dp),
                        onClick = { onActionClick(item.type) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NeonIconBadge(accentColor = item.accent, size = 44.dp) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = item.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = ZiyaPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartFeaturesGrid(
    strings: ZiyaLocalizedStrings,
    onFeatureClick: (SmartFeatureType) -> Unit,
    modifier: Modifier = Modifier
) {
    data class FeatureItem(
        val type: SmartFeatureType,
        val title: String,
        val subtitle: String,
        val icon: ImageVector,
        val accent: Color,
        val tag: String
    )

    val features = listOf(
        FeatureItem(
            SmartFeatureType.PHONE_CONTROL,
            strings.featurePhoneControl,
            strings.featurePhoneControlSub,
            Icons.Rounded.PhoneAndroid,
            ZiyaPalette.NeonCyan,
            "smart_feature_phone_control"
        ),
        FeatureItem(
            SmartFeatureType.AI_IMAGE,
            strings.featureAiImage,
            strings.featureAiImageSub,
            Icons.Rounded.Image,
            ZiyaPalette.NeonPurple,
            "smart_feature_ai_image"
        ),
        FeatureItem(
            SmartFeatureType.AI_WRITER,
            strings.featureAiWriter,
            strings.featureAiWriterSub,
            Icons.Rounded.EditNote,
            ZiyaPalette.ElectricBlue,
            "smart_feature_ai_writer"
        ),
        FeatureItem(
            SmartFeatureType.STUDY_HELPER,
            strings.featureStudyHelper,
            strings.featureStudyHelperSub,
            Icons.Rounded.School,
            ZiyaPalette.EmeraldOnline,
            "smart_feature_study_helper"
        ),
        FeatureItem(
            SmartFeatureType.SMART_MEMORY,
            strings.featureSmartMemory,
            strings.featureSmartMemorySub,
            Icons.Rounded.Psychology,
            ZiyaPalette.MagentaGlow,
            "smart_feature_smart_memory"
        ),
        FeatureItem(
            SmartFeatureType.DAILY_PLANNER,
            strings.featureDailyPlanner,
            strings.featureDailyPlannerSub,
            Icons.Rounded.EventNote,
            ZiyaPalette.AmberActive,
            "smart_feature_daily_planner"
        )
    )

    Column(modifier = modifier.fillMaxWidth()) {
        ZiyaSectionHeader(
            title = strings.smartFeaturesTitle,
            accentColor = ZiyaPalette.NeonPurple
        )
        Spacer(modifier = Modifier.height(10.dp))

        features.chunked(2).forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    ZiyaGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.tag),
                        shape = RoundedCornerShape(22.dp),
                        onClick = { onFeatureClick(item.type) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeonIconBadge(accentColor = item.accent, size = 44.dp) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ZiyaPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZiyaPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
