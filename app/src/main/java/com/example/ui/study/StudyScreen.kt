package com.example.ui.study

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.ai.StudyFocusMode
import com.example.core.ai.StudyQuizQuestion
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaAdvancedStrings
import com.example.core.i18n.ZiyaAdvancedStringsProvider
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.home.HomeViewModel
import com.example.ui.studio.ZiyaStudioViewModel
import com.example.ui.theme.ZiyaPalette

@Composable
fun StudyScreen(
    studioViewModel: ZiyaStudioViewModel,
    homeViewModel: HomeViewModel,
    onNavigateBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val uiState by studioViewModel.uiState.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val advStrings = remember(uiState.language) { ZiyaAdvancedStringsProvider.forLanguage(uiState.language) }
    val context = LocalContext.current
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var saveNoteFeedback by remember { mutableStateOf<String?>(null) }

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = {},
            onSpeakingChanged = {},
            onPartialResult = {},
            onFinalResult = {},
            onErrorMessage = {}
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

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            studioViewModel.selectStudyImage(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            studioViewModel.selectStudyImage(uri)
        }
    }

    fun launchStudyCamera() {
        if (!uiState.cameraAllowed) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("study_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("study_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.closeLabel,
                            tint = ZiyaPalette.NeonCyan
                        )
                    }
                    Column {
                        Text(
                            text = advStrings.studyPageTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = advStrings.studyPageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZiyaPalette.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ZiyaPalette.NavyElevated,
                    border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("study_language_toggle")
                ) {
                    Text(
                        text = if (uiState.language == AppLanguage.EN) "EN • বাং" else "বাং • EN",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZiyaPalette.NeonCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    StudyFocusMode.EXPLAIN to advStrings.studyModeExplain,
                    StudyFocusMode.MATH_STEPS to advStrings.studyModeMath,
                    StudyFocusMode.SHORT_NOTES to advStrings.studyModeNotes,
                    StudyFocusMode.PRACTICE_QUIZ to advStrings.studyModeQuiz
                )
                modes.forEach { (mode, label) ->
                    val selected = uiState.studyMode == mode
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) ZiyaPalette.NeonCyan.copy(alpha = 0.2f) else ZiyaPalette.NavyElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.ElectricBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { studioViewModel.setStudyMode(mode) }
                            .testTag("study_mode_${mode.key}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickSubjects = if (uiState.language == AppLanguage.BN) {
                    listOf(
                        "সালোকসংশ্লেষণ (Science)" to StudyFocusMode.EXPLAIN,
                        "সাধারণ জ্ঞান: সৌরজগৎ (GK)" to StudyFocusMode.SHORT_NOTES,
                        "24 * 5 + 18" to StudyFocusMode.MATH_STEPS
                    )
                } else {
                    listOf(
                        "Photosynthesis (Science)" to StudyFocusMode.EXPLAIN,
                        "Solar System Facts (GK)" to StudyFocusMode.SHORT_NOTES,
                        "24 * 5 + 18" to StudyFocusMode.MATH_STEPS
                    )
                }
                quickSubjects.forEachIndexed { idx, (topicLabel, suggestedMode) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ZiyaPalette.NavyElevated,
                        border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                studioViewModel.setStudyMode(suggestedMode)
                                studioViewModel.updateStudyTopicInput(topicLabel)
                            }
                            .testTag("study_subject_chip_$idx")
                    ) {
                        Text(
                            text = topicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ZiyaPalette.TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            ZiyaGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.studyTopicInput,
                        onValueChange = { studioViewModel.updateStudyTopicInput(it) },
                        placeholder = {
                            Text(advStrings.studyTopicPlaceholder, color = ZiyaPalette.TextMuted)
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZiyaPalette.NeonCyan,
                            unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                            focusedTextColor = ZiyaPalette.TextPrimary,
                            unfocusedTextColor = ZiyaPalette.TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_topic_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("study_attach_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ZiyaPalette.NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(advStrings.studyAttachImage, color = ZiyaPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (uiState.cameraAllowed) {
                            OutlinedButton(
                                onClick = { launchStudyCamera() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("study_attach_camera_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = advStrings.visionCaptureCamera, tint = ZiyaPalette.NeonPurple, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    uiState.studyImageUri?.let { uri ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = advStrings.studyAttachImage,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("study_image_preview")
                            )
                            OutlinedButton(
                                onClick = { studioViewModel.removeStudyImage() },
                                border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("study_remove_image_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = advStrings.visionRemoveImage, tint = ZiyaPalette.AlertCoral, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(advStrings.visionRemoveImage, color = ZiyaPalette.AlertCoral)
                            }
                        }
                    }

                    Button(
                        onClick = { studioViewModel.submitStudyRequest() },
                        enabled = !uiState.isStudyLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZiyaPalette.EmeraldOnline,
                            contentColor = ZiyaPalette.NavyVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("study_ask_button")
                    ) {
                        if (uiState.isStudyLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ZiyaPalette.NavyVoid,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(advStrings.studyGenerateButton, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            if (uiState.studyMode == StudyFocusMode.PRACTICE_QUIZ || uiState.studyQuizQuestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZiyaPalette.AmberActive.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZiyaPalette.AmberActive.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_quiz_disclaimer")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = ZiyaPalette.AmberActive)
                        Text(
                            text = advStrings.studyQuizDisclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZiyaPalette.AmberActive
                        )
                    }
                }
            }

            uiState.studyError?.let { errorMsg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZiyaPalette.AlertCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_error_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ZiyaPalette.AlertCoral)
                        Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = ZiyaPalette.TextPrimary)
                    }
                }
            }

            if (uiState.studyMode == StudyFocusMode.PRACTICE_QUIZ && uiState.studyQuizQuestions.isNotEmpty()) {
                uiState.studyQuizQuestions.forEachIndexed { qIdx, question ->
                    StudyQuizQuestionCard(
                        index = qIdx,
                        question = question,
                        selectedOption = uiState.selectedQuizAnswers[qIdx],
                        isChecked = qIdx in uiState.checkedQuizQuestions,
                        advStrings = advStrings,
                        onSelectOption = { optIdx -> studioViewModel.selectQuizOption(qIdx, optIdx) },
                        onCheckAnswer = { studioViewModel.checkQuizAnswer(qIdx) }
                    )
                }
            } else {
                uiState.studyResult?.let { resultText ->
                    ZiyaGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_result_card"),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = advStrings.studyPageTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ZiyaPalette.EmeraldOnline
                                )
                                Row {
                                    IconButton(
                                        onClick = { voiceManager.speak(resultText, uiState.language) },
                                        modifier = Modifier.testTag("study_speak_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = strings.speakResponse, tint = ZiyaPalette.NeonCyan)
                                    }
                                    IconButton(
                                        onClick = { DeviceIntentHelper.copyToClipboard(context, strings.appName, resultText) },
                                        modifier = Modifier.testTag("study_copy_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyText, tint = ZiyaPalette.TextSecondary)
                                    }
                                    IconButton(
                                        onClick = {
                                            studioViewModel.saveStudyResultToMemory { msg -> saveNoteFeedback = msg }
                                        },
                                        modifier = Modifier.testTag("study_save_memory_button")
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.featureSmartMemory, tint = ZiyaPalette.NeonPurple)
                                    }
                                }
                            }
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZiyaPalette.TextPrimary,
                                modifier = Modifier.testTag("study_result_text")
                            )
                            saveNoteFeedback?.let { feedback ->
                                Text(
                                    text = feedback,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZiyaPalette.EmeraldOnline
                                )
                            }
                        }
                    }
                }
            }

            // Focus Timer card preserved cleanly inside Study page
            ZiyaGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_focus_timer_card"),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = ZiyaPalette.NeonCyan)
                        val mins = homeState.studySecondsRemaining / 60
                        val secs = homeState.studySecondsRemaining % 60
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.titleLarge,
                            color = ZiyaPalette.TextPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { homeViewModel.toggleStudyTimer() }) {
                            Text(if (homeState.isStudyTimerRunning) strings.stopLabel else strings.startTimer)
                        }
                        OutlinedButton(onClick = { homeViewModel.resetStudyTimer() }) {
                            Text(strings.resetTimer)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun StudyQuizQuestionCard(
    index: Int,
    question: StudyQuizQuestion,
    selectedOption: Int?,
    isChecked: Boolean,
    advStrings: ZiyaAdvancedStrings,
    onSelectOption: (Int) -> Unit,
    onCheckAnswer: () -> Unit
) {
    ZiyaGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_quiz_card_$index"),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Q${index + 1}. ${question.question}",
                style = MaterialTheme.typography.titleSmall,
                color = ZiyaPalette.TextPrimary
            )
            question.options.forEachIndexed { optIdx, optionText ->
                val isSelected = selectedOption == optIdx
                val isRight = isChecked && optIdx == question.correctIndex
                val isWrongSelected = isChecked && isSelected && optIdx != question.correctIndex
                val borderColor = when {
                    isRight -> ZiyaPalette.EmeraldOnline
                    isWrongSelected -> ZiyaPalette.AlertCoral
                    isSelected -> ZiyaPalette.NeonCyan
                    else -> ZiyaPalette.ElectricBlue.copy(alpha = 0.3f)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = borderColor.copy(alpha = if (isSelected || isRight) 0.14f else 0.05f),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isChecked) { onSelectOption(optIdx) }
                        .testTag("study_quiz_option_${index}_$optIdx")
                ) {
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            if (!isChecked) {
                Button(
                    onClick = onCheckAnswer,
                    enabled = selectedOption != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.ElectricBlue),
                    modifier = Modifier.testTag("study_quiz_check_$index")
                ) {
                    Text(advStrings.studyQuizCheckAnswer, color = ZiyaPalette.TextPrimary)
                }
            } else {
                val correct = selectedOption == question.correctIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (correct) ZiyaPalette.EmeraldOnline else ZiyaPalette.AmberActive,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (correct) advStrings.studyQuizCorrect else advStrings.studyQuizTryAgain,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (correct) ZiyaPalette.EmeraldOnline else ZiyaPalette.AmberActive
                    )
                }
                if (question.explanation.isNotBlank()) {
                    Text(
                        text = question.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZiyaPalette.TextSecondary
                    )
                }
            }
        }
    }
}
