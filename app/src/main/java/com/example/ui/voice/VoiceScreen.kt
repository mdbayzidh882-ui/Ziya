package com.example.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ai.OperatingMode
import com.example.core.i18n.ZiyaAdvancedStrings
import com.example.core.i18n.ZiyaAdvancedStringsProvider
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.voice.VoiceCommandAction
import com.example.core.voice.VoiceHardwareManager
import com.example.core.voice.VoiceOption
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.theme.ZiyaPalette
import kotlin.math.sin

@Composable
fun VoiceScreen(
    viewModel: VoiceViewModel,
    onToggleLanguage: () -> Unit,
    onLaunchCamera: () -> Unit,
    onLaunchGallery: () -> Unit = {},
    onNavigateToMessage: () -> Unit,
    onOpenStoriesSheet: () -> Unit,
    onOpenCalculatorSheet: () -> Unit,
    onOpenTranslatorSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val advStrings = remember(uiState.language) { ZiyaAdvancedStringsProvider.forLanguage(uiState.language) }
    val context = LocalContext.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = { viewModel.onListeningChanged(it) },
            onSpeakingChanged = { viewModel.onSpeakingChanged(it) },
            onPartialResult = { viewModel.onPartialTranscript(it) },
            onFinalResult = { final -> viewModel.processSpokenOrTypedInput(final) },
            onErrorMessage = { msg -> viewModel.showFeedback(msg) },
            onCapabilitiesUpdated = { info -> viewModel.onCapabilitiesUpdated(info) }
        )
    }

    LaunchedEffect(uiState.language, uiState.voiceSpeechRate, uiState.voicePitch, uiState.selectedVoiceName) {
        voiceManager.setLanguage(uiState.language)
        voiceManager.setVoiceParams(uiState.voiceSpeechRate, uiState.voicePitch)
        voiceManager.setPreferredVoiceName(uiState.selectedVoiceName)
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            voiceManager.startListening(
                language = uiState.language,
                preferOffline = uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI
            )
        } else {
            viewModel.onListeningChanged(false)
            viewModel.showFeedback(strings.permissionDeniedMsg)
        }
    }

    fun handleMicTap() {
        if (uiState.phase == VoiceSessionPhase.LISTENING) {
            voiceManager.stopListening()
            return
        }
        if (!uiState.micAllowed) {
            viewModel.notifyMicLocked()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        if (granted) {
            voiceManager.startListening(
                language = uiState.language,
                preferOffline = uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI
            )
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is VoiceEffect.SpeakText -> voiceManager.speak(effect.text, effect.language)
                VoiceEffect.StopAllAudioAndMic -> voiceManager.emergencyStop()
                VoiceEffect.StopSpeakingOnly -> voiceManager.stopSpeaking()
                is VoiceEffect.ExecuteCommand -> {
                    when (effect.action) {
                        VoiceCommandAction.OpenCamera,
                        VoiceCommandAction.TakePicture -> onLaunchCamera()
                        VoiceCommandAction.OpenGallery -> onLaunchGallery()
                        VoiceCommandAction.OpenYouTube -> {
                            if (!DeviceIntentHelper.openYouTube(context)) {
                                viewModel.showFeedback(strings.appLaunchFailedError)
                            }
                        }
                        VoiceCommandAction.OpenSettings -> {
                            if (!DeviceIntentHelper.openSystemSettings(context, Settings.ACTION_SETTINGS)) {
                                viewModel.showFeedback(strings.appLaunchFailedError)
                            }
                        }
                        VoiceCommandAction.TellStory -> onOpenStoriesSheet()
                        VoiceCommandAction.StartConversation -> onNavigateToMessage()
                        VoiceCommandAction.OpenCalculator -> {
                            if (!DeviceIntentHelper.openSystemCalculator(context)) {
                                onOpenCalculatorSheet()
                            }
                        }
                        is VoiceCommandAction.OpenGoogleSearch -> {
                            if (!DeviceIntentHelper.openGoogleSearch(context, effect.action.query)) {
                                viewModel.showFeedback(strings.appLaunchFailedError)
                            }
                        }
                        is VoiceCommandAction.OpenTranslate -> onOpenTranslatorSheet()
                        else -> Unit
                    }
                }
            }
        }
    }

    val isOfflineOrCooldown = uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI

    val statusColor = when {
        !uiState.micAllowed -> ZiyaPalette.AlertCoral
        uiState.phase == VoiceSessionPhase.LISTENING -> ZiyaPalette.NeonCyan
        uiState.phase == VoiceSessionPhase.THINKING -> ZiyaPalette.NeonPurple
        uiState.phase == VoiceSessionPhase.SPEAKING -> ZiyaPalette.EmeraldOnline
        uiState.isMuted -> ZiyaPalette.AmberActive
        uiState.hybridStatus.operatingMode == OperatingMode.QUOTA_COOLDOWN -> ZiyaPalette.AlertCoral
        isOfflineOrCooldown -> ZiyaPalette.AmberActive
        else -> ZiyaPalette.ElectricBlue
    }

    val statusLabel = when {
        !uiState.micAllowed -> strings.micPrivacyLocked
        uiState.phase == VoiceSessionPhase.LISTENING -> strings.statusListening
        uiState.phase == VoiceSessionPhase.THINKING -> strings.statusThinking
        uiState.phase == VoiceSessionPhase.SPEAKING -> strings.statusSpeaking
        uiState.isMuted -> strings.statusMuted
        uiState.hybridStatus.operatingMode == OperatingMode.QUOTA_COOLDOWN -> strings.modeQuotaCooldownBadge
        isOfflineOrCooldown -> strings.statusOfflineMode
        else -> strings.statusOnlineReady
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("voice_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.voicePageTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ZiyaPalette.TextPrimary
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor,
                        modifier = Modifier.testTag("voice_status_label")
                    )
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("voice_language_toggle"),
                    shape = RoundedCornerShape(50),
                    color = ZiyaPalette.NavyElevated,
                    border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (uiState.language.code == "en") "EN • বাং" else "বাং • EN",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZiyaPalette.NeonCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            VoiceAvatarAndWaveCard(
                strings = strings,
                phase = uiState.phase,
                statusColor = statusColor,
                statusLabel = statusLabel
            )

            ZiyaGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.partialTranscript.isNotBlank()) {
                        Text(
                            text = "${strings.voiceLiveTranscriptLabel}: ${uiState.partialTranscript}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ZiyaPalette.NeonCyan
                        )
                    } else if (uiState.lastUserTranscript.isNotBlank()) {
                        Text(
                            text = "${strings.voiceLiveTranscriptLabel}: \"${uiState.lastUserTranscript}\"",
                            style = MaterialTheme.typography.labelLarge,
                            color = ZiyaPalette.TextSecondary
                        )
                    }

                    Text(
                        text = when {
                            uiState.feedbackMessage != null -> uiState.feedbackMessage!!
                            uiState.lastAssistantReply.isNotBlank() -> uiState.lastAssistantReply
                            else -> strings.voiceReadyPrompt
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZiyaPalette.TextPrimary,
                        modifier = Modifier.testTag("voice_reply_text")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.toggleMute() },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isMuted) ZiyaPalette.AmberActive else ZiyaPalette.ElectricBlue.copy(alpha = 0.55f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (uiState.isMuted) ZiyaPalette.AmberActive.copy(alpha = 0.16f) else ZiyaPalette.NavyElevated,
                        contentColor = if (uiState.isMuted) ZiyaPalette.AmberActive else ZiyaPalette.TextPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_page_mute_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (uiState.isMuted) strings.unmuteLabel else strings.muteLabel,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isMuted) strings.unmuteLabel else strings.muteLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                GlowingVoiceMicButton(
                    isListening = uiState.phase == VoiceSessionPhase.LISTENING,
                    isThinking = uiState.phase == VoiceSessionPhase.THINKING,
                    contentDescription = if (uiState.phase == VoiceSessionPhase.LISTENING) strings.tapToStop else strings.tapToSpeak,
                    onClick = { handleMicTap() }
                )

                OutlinedButton(
                    onClick = { viewModel.stopAll() },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ZiyaPalette.EmergencyRed.copy(alpha = 0.14f),
                        contentColor = ZiyaPalette.AlertCoral
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_page_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = strings.stopSpeakingLabel,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.phase == VoiceSessionPhase.SPEAKING) strings.stopSpeakingLabel else strings.stopLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            VoicePlaybackControlCard(
                strings = strings,
                advStrings = advStrings,
                hasReplyToRepeat = uiState.lastAssistantReply.isNotBlank() || uiState.feedbackMessage != null,
                speechRate = uiState.voiceSpeechRate,
                selectedVoiceName = uiState.selectedVoiceName,
                availableVoices = uiState.availableVoices,
                onRepeatClick = { viewModel.repeatLastReply() },
                onStopSpeakingClick = { viewModel.stopAll() },
                onSelectSpeed = { viewModel.setSpeechSpeed(it) },
                onSelectVoice = { viewModel.selectVoice(it) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.hasOfflineBengaliTts) strings.offlineBengaliTtsReady else strings.offlineBengaliTtsCheck,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.hasOfflineBengaliTts) ZiyaPalette.EmeraldOnline else ZiyaPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_bengali_tts_status")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ZiyaPalette.NavyElevated,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (isOfflineOrCooldown) viewModel.retryOnlineMode()
                            else viewModel.toggleManualOfflineMode()
                        }
                        .testTag("voice_mode_toggle_chip")
                ) {
                    Text(
                        text = if (isOfflineOrCooldown) strings.retryOnlineLabel else strings.modeOnlineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = uiState.commandInput,
                onValueChange = { viewModel.updateCommandInput(it) },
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
                    onSend = { viewModel.processSpokenOrTypedInput(uiState.commandInput) }
                ),
                trailingIcon = {
                    IconButton(
                        onClick = { viewModel.processSpokenOrTypedInput(uiState.commandInput) },
                        modifier = Modifier.testTag("voice_command_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.sendLabel,
                            tint = ZiyaPalette.NeonCyan
                        )
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZiyaPalette.NeonCyan,
                    unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                    focusedTextColor = ZiyaPalette.TextPrimary,
                    unfocusedTextColor = ZiyaPalette.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_command_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                strings.voiceSamples.forEachIndexed { idx, sample ->
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.processSpokenOrTypedInput(sample) }
                            .testTag("voice_sample_chip_$idx"),
                        shape = RoundedCornerShape(50),
                        color = ZiyaPalette.NavyElevated,
                        border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.45f))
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

            MicPermissionControlCard(
                strings = strings,
                hasMicPermission = hasMicPermission,
                micAllowed = uiState.micAllowed,
                onToggleMicAllowed = { viewModel.setMicAllowed(it) },
                onRequestPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                onOpenAppSettings = { DeviceIntentHelper.openAppDetailsSettings(context) }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun VoiceAvatarAndWaveCard(
    strings: ZiyaLocalizedStrings,
    phase: VoiceSessionPhase,
    statusColor: Color,
    statusLabel: String
) {
    val transition = rememberInfiniteTransition(label = "voice_orb")
    val orbitalAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbital"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )
    val auraScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (phase == VoiceSessionPhase.IDLE) 1.01f else 1.09f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "aura_scale"
    )

    ZiyaGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_avatar_card"),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZiyaPalette.HeroAuraGradient)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (phase) {
                            VoiceSessionPhase.THINKING -> Icons.Rounded.Psychology
                            VoiceSessionPhase.SPEAKING,
                            VoiceSessionPhase.LISTENING -> Icons.Rounded.GraphicEq
                            VoiceSessionPhase.IDLE -> Icons.Rounded.Mic
                        },
                        contentDescription = statusLabel,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier.size(188.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(auraScale)
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                statusColor.copy(alpha = 0.32f),
                                ZiyaPalette.NeonPurple.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    rotate(orbitalAngle) {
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
                            topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                            size = Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_ziya_avatar),
                    contentDescription = strings.assistantTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(156.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, ZiyaPalette.NeonAccentGradient, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            SoundWaveVisualizer(
                isActive = phase == VoiceSessionPhase.LISTENING || phase == VoiceSessionPhase.SPEAKING,
                isThinking = phase == VoiceSessionPhase.THINKING,
                phaseAngle = wavePhase,
                accentColor = statusColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("voice_sound_wave")
            )
        }
    }
}

@Composable
private fun SoundWaveVisualizer(
    isActive: Boolean,
    isThinking: Boolean,
    phaseAngle: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 24
        val totalWidth = size.width
        val slotWidth = totalWidth / barCount
        val barWidth = slotWidth * 0.52f
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val amplitude = when {
                isActive -> (0.28f + 0.68f * ((sin(phaseAngle + i * 0.55f) + 1f) / 2f))
                isThinking -> (0.20f + 0.35f * ((sin(phaseAngle * 0.7f + i * 0.8f) + 1f) / 2f))
                else -> 0.14f + 0.08f * ((sin(i * 0.7f) + 1f) / 2f)
            }
            val barHeight = (size.height * amplitude).coerceAtLeast(6.dp.toPx())
            val x = i * slotWidth + (slotWidth - barWidth) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        accentColor,
                        ZiyaPalette.NeonPurple.copy(alpha = 0.85f)
                    )
                ),
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun GlowingVoiceMicButton(
    isListening: Boolean,
    isThinking: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "voice_mic_glow")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.15f else 1.03f,
        animationSpec = infiniteRepeatable(
            tween(if (isListening) 550 else 1800),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(contentAlignment = Alignment.Center) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(ZiyaPalette.NeonCyan.copy(alpha = 0.22f))
            )
        }
        Surface(
            modifier = Modifier
                .size(84.dp)
                .scale(if (isListening) pulse else 1f)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag("voice_page_mic_button"),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.5.dp, ZiyaPalette.NeonAccentGradient)
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.linearGradient(
                        if (isListening) listOf(ZiyaPalette.NeonCyan, ZiyaPalette.ElectricBlue)
                        else listOf(ZiyaPalette.ElectricBlue, ZiyaPalette.DeepViolet)
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isListening -> Icons.Rounded.GraphicEq
                        isThinking -> Icons.Rounded.Psychology
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}

@Composable
private fun MicPermissionControlCard(
    strings: ZiyaLocalizedStrings,
    hasMicPermission: Boolean,
    micAllowed: Boolean,
    onToggleMicAllowed: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    ZiyaGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_permission_card"),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (hasMicPermission && micAllowed) Icons.Rounded.Shield else Icons.Rounded.MicOff,
                    contentDescription = strings.privacyMicToggle,
                    tint = if (hasMicPermission && micAllowed) ZiyaPalette.EmeraldOnline else ZiyaPalette.AmberActive,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasMicPermission) strings.micPermissionGranted else strings.micPermissionMissing,
                        style = MaterialTheme.typography.titleSmall,
                        color = ZiyaPalette.TextPrimary
                    )
                    Text(
                        text = strings.privacyMicDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZiyaPalette.TextSecondary
                    )
                }
                Switch(
                    checked = micAllowed,
                    onCheckedChange = onToggleMicAllowed,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ZiyaPalette.NavyVoid,
                        checkedTrackColor = ZiyaPalette.NeonCyan
                    ),
                    modifier = Modifier.testTag("voice_mic_privacy_switch")
                )
            }

            if (!hasMicPermission) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onRequestPermission,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ZiyaPalette.NeonCyan.copy(alpha = 0.2f),
                            contentColor = ZiyaPalette.NeonCyan
                        ),
                        modifier = Modifier.testTag("voice_grant_permission_button")
                    ) {
                        Text(strings.grantMicPermission, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.openAppSettingsLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun VoicePlaybackControlCard(
    strings: ZiyaLocalizedStrings,
    advStrings: ZiyaAdvancedStrings,
    hasReplyToRepeat: Boolean,
    speechRate: Float,
    selectedVoiceName: String?,
    availableVoices: List<VoiceOption>,
    onRepeatClick: () -> Unit,
    onStopSpeakingClick: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectVoice: (String?) -> Unit
) {
    ZiyaGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_playback_controls_card"),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRepeatClick,
                    enabled = hasReplyToRepeat,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("voice_page_repeat_button")
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = advStrings.voiceRepeatLabel, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(advStrings.voiceRepeatLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onStopSpeakingClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("voice_stop_speaking_button")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = strings.stopSpeakingLabel, tint = ZiyaPalette.AlertCoral, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.stopSpeakingLabel, color = ZiyaPalette.AlertCoral, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Text(
                text = "${advStrings.voiceSpeedTitle}: ${"%.2fx".format(speechRate)}",
                style = MaterialTheme.typography.labelLarge,
                color = ZiyaPalette.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                speeds.forEach { rate ->
                    val active = kotlin.math.abs(speechRate - rate) < 0.08f
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) ZiyaPalette.NeonCyan.copy(alpha = 0.22f) else ZiyaPalette.NavyElevated,
                        border = BorderStroke(
                            1.dp,
                            if (active) ZiyaPalette.NeonCyan else ZiyaPalette.ElectricBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectSpeed(rate) }
                            .testTag("voice_speed_chip_${(rate * 100).toInt()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = "${rate}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ZiyaPalette.NeonCyan else ZiyaPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            Text(
                text = advStrings.voicePickerTitle,
                style = MaterialTheme.typography.labelLarge,
                color = ZiyaPalette.TextSecondary
            )

            if (availableVoices.isEmpty()) {
                Text(
                    text = advStrings.voicePickerUnavailable,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZiyaPalette.TextMuted,
                    modifier = Modifier.testTag("voice_picker_unavailable_text")
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("voice_picker_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val autoSelected = selectedVoiceName == null
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (autoSelected) ZiyaPalette.NeonPurple.copy(alpha = 0.22f) else ZiyaPalette.NavyElevated,
                        border = BorderStroke(
                            1.dp,
                            if (autoSelected) ZiyaPalette.NeonPurple else ZiyaPalette.ElectricBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectVoice(null) }
                            .testTag("voice_picker_auto")
                    ) {
                        Text(
                            text = advStrings.voiceDefaultOption,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (autoSelected) ZiyaPalette.NeonCyan else ZiyaPalette.TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    availableVoices.forEachIndexed { idx, voice ->
                        val active = selectedVoiceName == voice.name
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) ZiyaPalette.NeonPurple.copy(alpha = 0.22f) else ZiyaPalette.NavyElevated,
                            border = BorderStroke(
                                1.dp,
                                if (active) ZiyaPalette.NeonPurple else ZiyaPalette.ElectricBlue.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectVoice(voice.name) }
                                .testTag("voice_picker_option_$idx")
                        ) {
                            Text(
                                text = voice.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ZiyaPalette.NeonCyan else ZiyaPalette.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
