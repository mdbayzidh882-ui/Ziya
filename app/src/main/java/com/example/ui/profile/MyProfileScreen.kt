package com.example.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.privacy.NeonAccentTheme
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.NeonIconBadge
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.ZiyaPalette

@Composable
fun MyProfileScreen(
    homeViewModel: HomeViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val context = LocalContext.current

    var showEditDialog by remember { mutableStateOf(false) }
    var draftName by remember(uiState.userName) { mutableStateOf(uiState.userName) }
    var draftEmail by remember(uiState.userEmail) { mutableStateOf(uiState.userEmail) }
    var isTestingVoice by remember { mutableStateOf(false) }
    var hasOfflineBengaliTts by remember { mutableStateOf(false) }

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = {},
            onSpeakingChanged = { isTestingVoice = it },
            onPartialResult = {},
            onFinalResult = {},
            onErrorMessage = {},
            onCapabilitiesUpdated = { info -> hasOfflineBengaliTts = info.hasOfflineBengaliTts }
        )
    }

    LaunchedEffect(uiState.language, uiState.voiceSpeechRate, uiState.voicePitch) {
        voiceManager.setLanguage(uiState.language)
        voiceManager.setVoiceParams(uiState.voiceSpeechRate, uiState.voicePitch)
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val hasMicPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    val hasCameraPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            homeViewModel.setProfilePhotoUri(uri.toString())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("profile_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.profilePageTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = ZiyaPalette.TextPrimary
            )

            // User Profile Card
            ZiyaGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_hero_card"),
                shape = RoundedCornerShape(26.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .border(2.dp, ZiyaPalette.NeonAccentGradient, CircleShape)
                            .background(ZiyaPalette.NavyElevated)
                            .clickable {
                                profilePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_photo_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!uiState.profilePhotoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = uiState.profilePhotoUri,
                                contentDescription = strings.changePhotoLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_ziya_avatar),
                                contentDescription = strings.changePhotoLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(ZiyaPalette.NavyVoid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = strings.changePhotoLabel,
                                tint = ZiyaPalette.NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.userName,
                            style = MaterialTheme.typography.titleLarge,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_user_name")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiyaPalette.NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_user_email")
                        )
                    }

                    IconButton(
                        onClick = {
                            draftName = uiState.userName
                            draftEmail = uiState.userEmail
                            showEditDialog = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editProfileLabel,
                            tint = ZiyaPalette.NeonCyan
                        )
                    }
                }
            }

            // Language Settings
            ZiyaGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Rounded.Language,
                        title = strings.languageLabel,
                        accent = ZiyaPalette.NeonCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = uiState.language == lang
                            FilledTonalButton(
                                onClick = { homeViewModel.setLanguage(lang) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.NavyElevated,
                                    contentColor = if (selected) ZiyaPalette.NavyVoid else ZiyaPalette.TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_lang_${lang.code}")
                            ) {
                                Text(lang.displayName, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Voice Settings
            ZiyaGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = strings.voiceSettingsTitle,
                        accent = ZiyaPalette.NeonPurple
                    )

                    Text(
                        text = strings.speechSpeedLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ZiyaPalette.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.8f to "0.8x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (rate, label) ->
                            val selected = kotlin.math.abs(uiState.voiceSpeechRate - rate) < 0.05f
                            FilledTonalButton(
                                onClick = {
                                    homeViewModel.setVoiceParams(rate, uiState.voicePitch, uiState.autoSpeakReplies)
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (selected) ZiyaPalette.NeonPurple else ZiyaPalette.NavyElevated,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Text(
                        text = strings.voicePitchLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ZiyaPalette.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.85f to "Deep", 1.0f to "Normal", 1.15f to "Bright").forEach { (pitch, label) ->
                            val selected = kotlin.math.abs(uiState.voicePitch - pitch) < 0.05f
                            FilledTonalButton(
                                onClick = {
                                    homeViewModel.setVoiceParams(uiState.voiceSpeechRate, pitch, uiState.autoSpeakReplies)
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (selected) ZiyaPalette.ElectricBlue else ZiyaPalette.NavyElevated,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.autoSpeakLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiyaPalette.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.autoSpeakReplies,
                            onCheckedChange = {
                                homeViewModel.setVoiceParams(uiState.voiceSpeechRate, uiState.voicePitch, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ZiyaPalette.NavyVoid,
                                checkedTrackColor = ZiyaPalette.NeonCyan
                            ),
                            modifier = Modifier.testTag("profile_autospeak_switch")
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            if (isTestingVoice) {
                                voiceManager.stopSpeaking()
                            } else {
                                voiceManager.speak(strings.voiceTestSample, uiState.language)
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ZiyaPalette.NeonPurple.copy(alpha = 0.2f),
                            contentColor = ZiyaPalette.NeonCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = strings.testVoiceLabel,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isTestingVoice) strings.stopReading else strings.testVoiceLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Text(
                        text = if (hasOfflineBengaliTts) strings.offlineBengaliTtsReady else strings.offlineBengaliTtsCheck,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasOfflineBengaliTts) ZiyaPalette.EmeraldOnline else ZiyaPalette.TextSecondary
                    )

                    OutlinedButton(
                        onClick = { DeviceIntentHelper.openTtsSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_tts_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = strings.openTtsSettingsLabel, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.openTtsSettingsLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Theme Settings
            ZiyaGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Rounded.Palette,
                        title = strings.themeSettingsTitle,
                        accent = ZiyaPalette.ElectricBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(NeonAccentTheme.CYAN, strings.accentCyan, ZiyaPalette.NeonCyan),
                            Triple(NeonAccentTheme.PURPLE, strings.accentPurple, ZiyaPalette.NeonPurple),
                            Triple(NeonAccentTheme.BLUE, strings.accentBlue, ZiyaPalette.ElectricBlue)
                        ).forEach { (theme, label, color) ->
                            val selected = uiState.accentTheme == theme
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { homeViewModel.setAccentTheme(theme) }
                                    .testTag("profile_theme_${theme.key}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) color.copy(alpha = 0.22f) else ZiyaPalette.NavyElevated,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (selected) color else Color.Transparent
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) color else ZiyaPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Notification Settings
            ZiyaGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Rounded.Notifications,
                        title = strings.notificationSettingsTitle,
                        accent = ZiyaPalette.AmberActive
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.enableActivityLogLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = ZiyaPalette.TextPrimary
                            )
                            Text(
                                text = strings.enableActivityLogDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZiyaPalette.TextSecondary
                            )
                        }
                        Switch(
                            checked = uiState.notificationsEnabled,
                            onCheckedChange = { homeViewModel.setNotificationsEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ZiyaPalette.NavyVoid,
                                checkedTrackColor = ZiyaPalette.NeonCyan
                            ),
                            modifier = Modifier.testTag("profile_notifications_switch")
                        )
                    }
                }
            }

            // Privacy and Permissions
            ZiyaGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = strings.privacyTitle,
                        accent = ZiyaPalette.EmeraldOnline
                    )

                    PermissionSummaryRow(
                        label = "${strings.navVoice} (Mic)",
                        granted = hasMicPermission,
                        strings = strings
                    )
                    PermissionSummaryRow(
                        label = strings.actionCamera,
                        granted = hasCameraPermission,
                        strings = strings
                    )

                    HorizontalDivider(color = ZiyaPalette.GlassBorder.copy(alpha = 0.25f))

                    ProfileSwitchItem(
                        title = strings.privacyMicToggle,
                        checked = uiState.micAllowed,
                        onCheckedChange = { homeViewModel.setMicAllowed(it) }
                    )
                    ProfileSwitchItem(
                        title = strings.privacyCameraToggle,
                        checked = uiState.cameraAllowed,
                        onCheckedChange = { homeViewModel.setCameraAllowed(it) }
                    )
                    ProfileSwitchItem(
                        title = strings.privacyMemoryToggle,
                        checked = uiState.memoryEnabled,
                        onCheckedChange = { homeViewModel.setMemoryEnabled(it) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { DeviceIntentHelper.openAppDetailsSettings(context) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.openAppSettingsLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { homeViewModel.clearAllLocalData() },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.clearNotifications,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZiyaPalette.AlertCoral,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // About Ziya AI & Version
            ZiyaGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_about_card"),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileSectionHeader(
                        icon = Icons.Rounded.Info,
                        title = strings.aboutZiyaTitle,
                        accent = ZiyaPalette.NeonCyan
                    )
                    Text(
                        text = strings.aboutZiyaDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ZiyaPalette.NavyElevated
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.appVersionLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = ZiyaPalette.TextPrimary
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ZiyaPalette.NeonCyan,
                                modifier = Modifier.testTag("profile_app_version")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ZiyaPalette.ElectricBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ZiyaPalette.NeonCyan.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_session_badge")
                    ) {
                        Text(
                            text = strings.localSessionBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = ZiyaPalette.NeonCyan,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { homeViewModel.resetProfile() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.resetProfileLabel)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ZiyaPalette.NavySurface,
            titleContentColor = ZiyaPalette.NeonCyan,
            textContentColor = ZiyaPalette.TextPrimary,
            title = { Text(strings.editProfileLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text(strings.nameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )
                    OutlinedTextField(
                        value = draftEmail,
                        onValueChange = { draftEmail = it },
                        label = { Text(strings.emailLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_email_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        homeViewModel.updateProfile(draftName, draftEmail)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.NeonCyan),
                    modifier = Modifier.testTag("edit_profile_save_button")
                ) {
                    Text(strings.saveLabel, color = ZiyaPalette.NavyVoid)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(strings.closeLabel, color = ZiyaPalette.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NeonIconBadge(accentColor = accent, size = 34.dp, shape = RoundedCornerShape(10.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ZiyaPalette.TextPrimary
        )
    }
}

@Composable
private fun PermissionSummaryRow(
    label: String,
    granted: Boolean,
    strings: com.example.core.i18n.ZiyaLocalizedStrings
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ZiyaPalette.TextSecondary)
        Text(
            text = if (granted) strings.permissionGrantedLabel else strings.permissionNotGrantedLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) ZiyaPalette.EmeraldOnline else ZiyaPalette.AmberActive
        )
    }
}

@Composable
private fun ProfileSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = ZiyaPalette.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ZiyaPalette.NavyVoid,
                checkedTrackColor = ZiyaPalette.NeonCyan
            )
        )
    }
}
