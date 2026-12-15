package com.example.ui.vision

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import com.example.core.ai.OperatingMode
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaAdvancedStringsProvider
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.studio.ZiyaStudioViewModel
import com.example.ui.theme.ZiyaPalette

@Composable
fun VisionScreen(
    studioViewModel: ZiyaStudioViewModel,
    onNavigateBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val uiState by studioViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val advStrings = remember(uiState.language) { ZiyaAdvancedStringsProvider.forLanguage(uiState.language) }
    val context = LocalContext.current
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }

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
            studioViewModel.selectVisionImage(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } else {
            studioViewModel.setVisionError(strings.permissionDeniedMsg)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            studioViewModel.selectVisionImage(uri)
        }
    }

    fun launchCameraSafely() {
        if (!uiState.cameraAllowed) {
            studioViewModel.setVisionError(strings.privacyLockedCamera)
            onOpenPrivacySettings()
            return
        }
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

    val isOnline = uiState.hybridStatus.operatingMode == OperatingMode.ONLINE_AI

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("vision_screen"),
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
                        modifier = Modifier.testTag("vision_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.closeLabel,
                            tint = ZiyaPalette.NeonCyan
                        )
                    }
                    Column {
                        Text(
                            text = advStrings.visionPageTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = advStrings.visionSubtitle,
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
                        .testTag("vision_language_toggle")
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

            if (!isOnline) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZiyaPalette.AmberActive.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZiyaPalette.AmberActive.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vision_offline_notice")
                ) {
                    Text(
                        text = uiState.hybridStatus.lastStatusBanner ?: strings.statusOfflineMode,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZiyaPalette.AmberActive,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            ZiyaGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("vision_pick_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ZiyaPalette.NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(advStrings.visionPickGallery, color = ZiyaPalette.TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { launchCameraSafely() },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("vision_capture_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = ZiyaPalette.NeonPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(advStrings.visionCaptureCamera, color = ZiyaPalette.TextPrimary)
                        }
                    }

                    val selectedUri = uiState.visionImageUri
                    if (selectedUri != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(ZiyaPalette.NavyVoid)
                                    .testTag("vision_image_preview")
                            ) {
                                AsyncImage(
                                    model = selectedUri,
                                    contentDescription = advStrings.visionResultTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            OutlinedButton(
                                onClick = { studioViewModel.removeVisionImage() },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("vision_remove_image_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = advStrings.visionRemoveImage, tint = ZiyaPalette.AlertCoral, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(advStrings.visionRemoveImage, color = ZiyaPalette.AlertCoral)
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ZiyaPalette.NavyVoid.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, ZiyaPalette.ElectricBlue.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vision_empty_image_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ImageSearch,
                                    contentDescription = null,
                                    tint = ZiyaPalette.NeonCyan,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = advStrings.visionNoImageHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZiyaPalette.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickPrompts = listOf(
                    advStrings.visionIdentifyObjectsChip to "vision_chip_objects",
                    advStrings.visionExplainBnChip to "vision_chip_bn",
                    advStrings.visionExplainEnChip to "vision_chip_en",
                    advStrings.visionExtractTextChip to "vision_chip_ocr"
                )
                quickPrompts.forEach { (label, tag) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ZiyaPalette.NavyElevated,
                        border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                studioViewModel.updateVisionQuestion(label)
                                if (uiState.visionImageUri != null) {
                                    studioViewModel.analyzeVisionImage(label)
                                }
                            }
                            .testTag(tag)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZiyaPalette.NeonCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.visionQuestion,
                onValueChange = { studioViewModel.updateVisionQuestion(it) },
                placeholder = {
                    Text(advStrings.visionQuestionHint, color = ZiyaPalette.TextMuted)
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZiyaPalette.NeonCyan,
                    unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                    focusedTextColor = ZiyaPalette.TextPrimary,
                    unfocusedTextColor = ZiyaPalette.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_image_prompt_input")
            )

            Button(
                onClick = { studioViewModel.analyzeVisionImage() },
                enabled = !uiState.isAnalyzingVision,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZiyaPalette.NeonCyan,
                    contentColor = ZiyaPalette.NavyVoid
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("ai_image_run_button")
            ) {
                if (uiState.isAnalyzingVision) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ZiyaPalette.NavyVoid,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(advStrings.visionAnalyzeButton, style = MaterialTheme.typography.titleSmall)
            }

            uiState.visionError?.let { errorText ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ZiyaPalette.AlertCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vision_error_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ZiyaPalette.AlertCoral)
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZiyaPalette.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { studioViewModel.setVisionError(null) }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel, tint = ZiyaPalette.AlertCoral)
                        }
                    }
                }
            }

            uiState.visionResult?.let { resultText ->
                ZiyaGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vision_result_card"),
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
                                text = advStrings.visionResultTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = ZiyaPalette.NeonCyan
                            )
                            Row {
                                IconButton(
                                    onClick = { voiceManager.speak(resultText, uiState.language) },
                                    modifier = Modifier.testTag("vision_speak_result_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = strings.speakResponse,
                                        tint = ZiyaPalette.NeonCyan
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        DeviceIntentHelper.copyToClipboard(context, strings.appName, resultText)
                                        copiedNotice = true
                                    },
                                    modifier = Modifier.testTag("vision_copy_result_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.copyText,
                                        tint = ZiyaPalette.TextSecondary
                                    )
                                }
                            }
                        }
                        Text(
                            text = resultText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiyaPalette.TextPrimary,
                            modifier = Modifier.testTag("vision_result_text")
                        )
                        if (copiedNotice) {
                            Text(
                                text = strings.copiedToast,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZiyaPalette.EmeraldOnline
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
