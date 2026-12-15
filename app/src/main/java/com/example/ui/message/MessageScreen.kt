package com.example.ui.message

import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ai.OperatingMode
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.privacy.ChatMessage
import com.example.core.privacy.ChatSession
import com.example.core.voice.VoiceCommandAction
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.theme.ZiyaPalette
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageScreen(
    viewModel: MessageViewModel,
    onToggleLanguage: () -> Unit,
    onLaunchCamera: () -> Unit,
    onLaunchGallery: () -> Unit = {},
    onOpenCalculatorSheet: () -> Unit,
    onOpenTranslatorSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = { viewModel.setListening(it) },
            onSpeakingChanged = { viewModel.setSpeaking(it) },
            onPartialResult = { partial -> viewModel.updateInput(partial) },
            onFinalResult = { final -> viewModel.sendMessage(final) },
            onErrorMessage = { msg -> viewModel.showFeedback(msg) }
        )
    }

    LaunchedEffect(uiState.language, uiState.voiceSpeechRate, uiState.voicePitch) {
        voiceManager.setLanguage(uiState.language)
        voiceManager.setVoiceParams(uiState.voiceSpeechRate, uiState.voicePitch)
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening(
                language = uiState.language,
                preferOffline = uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI
            )
        } else {
            viewModel.setListening(false)
            viewModel.showFeedback(strings.permissionDeniedMsg)
        }
    }

    fun startOrStopVoiceInput() {
        if (uiState.isListening) {
            voiceManager.stopListening()
            return
        }
        if (!uiState.micAllowed) {
            viewModel.showFeedback(strings.privacyLockedMic)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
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
                is MessageEffect.CopyText -> DeviceIntentHelper.copyToClipboard(
                    context,
                    strings.appName,
                    effect.text
                )
                is MessageEffect.SpeakMessage -> voiceManager.speak(effect.text, effect.language)
                MessageEffect.StopSpeaking -> voiceManager.stopSpeaking()
                is MessageEffect.ExecuteDeviceCommand -> {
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

    LaunchedEffect(uiState.messages.size, uiState.isTyping) {
        val total = uiState.messages.size + if (uiState.isTyping) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("message_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            MessageTopBar(
                strings = strings,
                language = uiState.language,
                historyCount = uiState.sessions.size,
                onToggleLanguage = onToggleLanguage,
                onOpenHistory = { viewModel.toggleHistorySheet(true) },
                onNewChat = { viewModel.startNewChat() }
            )

            Spacer(modifier = Modifier.height(8.dp))

            val bannerColor = when (uiState.hybridStatus.operatingMode) {
                OperatingMode.ONLINE_AI -> ZiyaPalette.NeonCyan
                OperatingMode.QUOTA_COOLDOWN -> ZiyaPalette.AlertCoral
                OperatingMode.OFFLINE_LOCAL -> ZiyaPalette.AmberActive
            }
            val bannerText = when (uiState.hybridStatus.operatingMode) {
                OperatingMode.ONLINE_AI -> "${strings.connectionOnlineLabel} • ${strings.freeApiUsageFormat.format(uiState.hybridStatus.freeTierRequestsToday)}"
                OperatingMode.QUOTA_COOLDOWN -> strings.connectionQuotaLabel
                OperatingMode.OFFLINE_LOCAL -> strings.connectionOfflineLabel
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("message_ai_notice"),
                shape = RoundedCornerShape(14.dp),
                color = bannerColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ZiyaPalette.NavyElevated,
                            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.retryOnlineMode() }
                                .testTag("message_retry_online_button")
                        ) {
                            Text(
                                text = strings.retryOnlineLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = bannerColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = uiState.feedbackBanner != null) {
                uiState.feedbackBanner?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("message_feedback_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = ZiyaPalette.NeonPurple.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZiyaPalette.TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (uiState.messages.isEmpty() && !uiState.isTyping) {
                    EmptyChatWelcome(
                        strings = strings,
                        onSuggestionClick = { viewModel.sendMessage(it) }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("message_list"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(uiState.messages, key = { it.id }) { msg ->
                            ChatMessageBubble(
                                message = msg,
                                strings = strings,
                                isSpeakingThis = uiState.isSpeaking && uiState.speakingMessageId == msg.id,
                                onCopy = { viewModel.copyMessage(msg) },
                                onSpeak = { viewModel.speakMessage(msg) }
                            )
                        }
                        if (uiState.isTyping) {
                            if (uiState.streamingReplyText.isNotBlank()) {
                                item(key = "streaming_bubble") {
                                    ChatMessageBubble(
                                        message = ChatMessage(
                                            id = "streaming",
                                            isFromUser = false,
                                            text = uiState.streamingReplyText,
                                            timestampMillis = System.currentTimeMillis()
                                        ),
                                        strings = strings,
                                        isSpeakingThis = false,
                                        onCopy = {},
                                        onSpeak = {}
                                    )
                                }
                            } else {
                                item(key = "typing_indicator") {
                                    TypingIndicatorBubble(label = strings.ziyaTypingLabel)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            MessageComposerBar(
                strings = strings,
                inputText = uiState.inputText,
                isListening = uiState.isListening,
                isTyping = uiState.isTyping,
                onInputChanged = { viewModel.updateInput(it) },
                onVoiceClick = { startOrStopVoiceInput() },
                onSendClick = { viewModel.sendMessage() }
            )
        }
    }

    if (uiState.showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.toggleHistorySheet(false) },
            sheetState = sheetState,
            containerColor = ZiyaPalette.NavySurface,
            contentColor = ZiyaPalette.TextPrimary
        ) {
            ChatHistorySheetContent(
                strings = strings,
                sessions = uiState.sessions,
                activeSessionId = uiState.activeSessionId,
                onSelectSession = { viewModel.selectSession(it) },
                onDeleteSession = { viewModel.deleteSession(it.id) },
                onNewChat = { viewModel.startNewChat() }
            )
        }
    }
}

@Composable
private fun MessageTopBar(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    historyCount: Int,
    onToggleLanguage: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewChat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Image(
                painter = painterResource(id = R.drawable.img_ziya_avatar),
                contentDescription = strings.messagePageTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, ZiyaPalette.NeonAccentGradient, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = strings.messagePageTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = ZiyaPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.statusOnlineReady,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZiyaPalette.EmeraldOnline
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
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleLanguage)
                    .testTag("message_language_toggle"),
                shape = RoundedCornerShape(50),
                color = ZiyaPalette.NavyElevated,
                border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = language.toggleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZiyaPalette.NeonCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("message_history_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = strings.chatHistoryLabel,
                        tint = ZiyaPalette.TextPrimary
                    )
                    if (historyCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ZiyaPalette.NeonCyan)
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onNewChat,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = ZiyaPalette.NeonPurple.copy(alpha = 0.24f),
                    contentColor = ZiyaPalette.NeonCyan
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("message_new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = strings.newChatLabel,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.newChatLabel,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun EmptyChatWelcome(
    strings: ZiyaLocalizedStrings,
    onSuggestionClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ZiyaGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ziya_avatar),
                    contentDescription = strings.chatWelcomeTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .border(2.dp, ZiyaPalette.NeonAccentGradient, CircleShape)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.chatWelcomeTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ZiyaPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.chatWelcomeSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZiyaPalette.TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    strings.chatSuggestions.forEachIndexed { index, prompt ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { onSuggestionClick(prompt) }
                                .testTag("chat_suggestion_$index"),
                            shape = RoundedCornerShape(50),
                            color = ZiyaPalette.NavyElevated,
                            border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZiyaPalette.NeonCyan,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    strings: ZiyaLocalizedStrings,
    isSpeakingThis: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isFromUser) {
            Image(
                painter = painterResource(id = R.drawable.img_ziya_avatar),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(1.dp, ZiyaPalette.NeonCyan, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        val bubbleShape = RoundedCornerShape(
            topStart = if (message.isFromUser) 20.dp else 6.dp,
            topEnd = if (message.isFromUser) 6.dp else 20.dp,
            bottomStart = 20.dp,
            bottomEnd = 20.dp
        )

        Surface(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .testTag(if (message.isFromUser) "user_message_bubble" else "ziya_message_bubble"),
            shape = bubbleShape,
            color = if (message.isFromUser) {
                ZiyaPalette.ElectricBlue.copy(alpha = 0.28f)
            } else {
                ZiyaPalette.GlassCard
            },
            border = BorderStroke(
                width = 1.dp,
                brush = if (message.isFromUser) {
                    Brush.linearGradient(listOf(ZiyaPalette.ElectricBlue, ZiyaPalette.NeonPurple))
                } else {
                    Brush.linearGradient(listOf(ZiyaPalette.NeonCyan.copy(alpha = 0.6f), ZiyaPalette.NavyElevated))
                }
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ZiyaPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("copy_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.copyText,
                            tint = ZiyaPalette.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (!message.isFromUser) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("tts_message_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = if (isSpeakingThis) strings.stopReading else strings.speakResponse,
                                tint = if (isSpeakingThis) ZiyaPalette.AlertCoral else ZiyaPalette.NeonCyan,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble(label: String) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480, delayMillis = 150), RepeatMode.Reverse),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480, delayMillis = 300), RepeatMode.Reverse),
        label = "dot3"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("typing_indicator"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ZiyaPalette.GlassCard,
            border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZiyaPalette.NeonCyan
                )
                listOf(dot1, dot2, dot3).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(alpha)
                            .clip(CircleShape)
                            .background(ZiyaPalette.NeonPurple)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageComposerBar(
    strings: ZiyaLocalizedStrings,
    inputText: String,
    isListening: Boolean,
    isTyping: Boolean,
    onInputChanged: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onSendClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onVoiceClick)
                .testTag("message_voice_input_button"),
            shape = CircleShape,
            color = if (isListening) ZiyaPalette.NeonCyan.copy(alpha = 0.28f) else ZiyaPalette.NavyElevated,
            border = BorderStroke(
                1.dp,
                if (isListening) ZiyaPalette.NeonCyan else ZiyaPalette.NeonPurple.copy(alpha = 0.5f)
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = if (isListening) strings.tapToStop else strings.tapToSpeak,
                    tint = if (isListening) ZiyaPalette.NeonCyan else ZiyaPalette.TextPrimary
                )
            }
        }

        OutlinedTextField(
            value = inputText,
            onValueChange = onInputChanged,
            placeholder = {
                Text(
                    text = strings.messageInputPlaceholder,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZiyaPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSendClick() }),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZiyaPalette.NeonCyan,
                unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.4f),
                focusedContainerColor = ZiyaPalette.NavySurface,
                unfocusedContainerColor = ZiyaPalette.NavySurface,
                focusedTextColor = ZiyaPalette.TextPrimary,
                unfocusedTextColor = ZiyaPalette.TextPrimary
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("message_input_field")
        )

        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = !isTyping, onClick = onSendClick)
                .testTag("message_send_button"),
            shape = CircleShape,
            color = if (inputText.isNotBlank() && !isTyping) ZiyaPalette.NeonCyan else ZiyaPalette.NavyElevated
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = strings.sendLabel,
                    tint = if (inputText.isNotBlank() && !isTyping) ZiyaPalette.NavyVoid else ZiyaPalette.TextMuted
                )
            }
        }
    }
}

@Composable
private fun ChatHistorySheetContent(
    strings: ZiyaLocalizedStrings,
    sessions: List<ChatSession>,
    activeSessionId: String,
    onSelectSession: (ChatSession) -> Unit,
    onDeleteSession: (ChatSession) -> Unit,
    onNewChat: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.chatHistoryLabel,
                style = MaterialTheme.typography.headlineSmall,
                color = ZiyaPalette.NeonCyan
            )
            FilledTonalButton(onClick = onNewChat) {
                Text(strings.newChatLabel)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (sessions.isEmpty()) {
            Text(
                text = strings.chatHistoryEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = ZiyaPalette.TextSecondary,
                modifier = Modifier.padding(vertical = 20.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isCurrent = session.id == activeSessionId
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelectSession(session) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) ZiyaPalette.ElectricBlue.copy(alpha = 0.24f) else ZiyaPalette.NavyElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) ZiyaPalette.NeonCyan else Color.Transparent
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ZiyaPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(session.updatedAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZiyaPalette.TextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteSession(session) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = ZiyaPalette.AlertCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
