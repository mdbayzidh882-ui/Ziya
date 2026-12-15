package com.example.ui.stories

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ai.StoryCategory
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaAdvancedStringsProvider
import com.example.core.i18n.ZiyaStrings
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.studio.ZiyaStudioViewModel
import com.example.ui.theme.ZiyaPalette

@Composable
fun StoryLibraryScreen(
    studioViewModel: ZiyaStudioViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val uiState by studioViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val advStrings = remember(uiState.language) { ZiyaAdvancedStringsProvider.forLanguage(uiState.language) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = {},
            onSpeakingChanged = { studioViewModel.setSpeakingStory(it) },
            onPartialResult = {},
            onFinalResult = {},
            onErrorMessage = {}
        )
    }

    LaunchedEffect(uiState.storyLanguage, uiState.voiceSpeechRate, uiState.voicePitch, uiState.selectedVoiceName) {
        voiceManager.setLanguage(uiState.storyLanguage)
        voiceManager.setVoiceParams(uiState.voiceSpeechRate, uiState.voicePitch)
        voiceManager.setPreferredVoiceName(uiState.selectedVoiceName)
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val currentStory = uiState.currentStory
    val isFavorite = uiState.favoriteStories.any { it.id == currentStory.id }
    val chapters = currentStory.chapters
    val safeChapterIndex = uiState.currentChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
    val activeChapter = chapters.getOrNull(safeChapterIndex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("story_library_screen"),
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
                        modifier = Modifier.testTag("story_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.closeLabel,
                            tint = ZiyaPalette.NeonCyan
                        )
                    }
                    Column {
                        Text(
                            text = advStrings.storyLibraryTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = ZiyaPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = advStrings.storyLibrarySubtitle,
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
                    border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            val next = if (uiState.storyLanguage == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                            studioViewModel.setStoryLanguage(next)
                        }
                        .testTag("story_language_toggle")
                ) {
                    Text(
                        text = if (uiState.storyLanguage == AppLanguage.EN) "Story: EN" else "গল্প: বাংলা",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZiyaPalette.NeonPurple,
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val tabs = listOf(
                    0 to advStrings.storyAllTab,
                    1 to "${advStrings.storyFavoritesTab} (${uiState.favoriteStories.size})"
                )
                tabs.forEach { (tabIndex, label) ->
                    val selected = uiState.libraryTab == tabIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ZiyaPalette.ElectricBlue.copy(alpha = 0.25f) else ZiyaPalette.NavyElevated,
                        border = BorderStroke(1.dp, if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.ElectricBlue.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { studioViewModel.setLibraryTab(tabIndex) }
                            .testTag("story_tab_$tabIndex")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            if (uiState.libraryTab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = listOf(
                        StoryCategory.MORAL to advStrings.storyCatMoral,
                        StoryCategory.ADVENTURE to advStrings.storyCatAdventure,
                        StoryCategory.MYSTERY to advStrings.storyCatMystery,
                        StoryCategory.EDUCATIONAL to advStrings.storyCatEducational
                    )
                    categories.forEach { (cat, label) ->
                        val selected = uiState.storyCategory == cat
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) ZiyaPalette.NeonPurple.copy(alpha = 0.22f) else ZiyaPalette.NavyElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ZiyaPalette.NeonPurple else ZiyaPalette.ElectricBlue.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { studioViewModel.setStoryCategory(cat) }
                                .testTag("story_cat_${cat.key}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.storyTopicHint,
                    onValueChange = { studioViewModel.updateStoryTopicHint(it) },
                    placeholder = { Text(advStrings.storyTopicHint, color = ZiyaPalette.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZiyaPalette.NeonPurple,
                        unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                        focusedTextColor = ZiyaPalette.TextPrimary,
                        unfocusedTextColor = ZiyaPalette.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_topic_input")
                )

                Button(
                    onClick = { studioViewModel.generateStory() },
                    enabled = !uiState.isGeneratingStory,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZiyaPalette.NeonPurple,
                        contentColor = ZiyaPalette.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("story_generate_button")
                ) {
                    if (uiState.isGeneratingStory) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ZiyaPalette.TextPrimary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(advStrings.storyCreateButton, style = MaterialTheme.typography.titleSmall)
                }

                uiState.storyError?.let { errorMsg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ZiyaPalette.AmberActive.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ZiyaPalette.AmberActive.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_error_card")
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZiyaPalette.AmberActive,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                ZiyaGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_reader_card"),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentStory.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = ZiyaPalette.NeonCyan,
                                    modifier = Modifier.testTag("story_title_text")
                                )
                                if (currentStory.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = currentStory.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZiyaPalette.TextSecondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { studioViewModel.toggleFavoriteStory(currentStory) },
                                modifier = Modifier.testTag("story_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (isFavorite) advStrings.storySavedFavorite else advStrings.storySaveFavorite,
                                    tint = if (isFavorite) ZiyaPalette.AlertCoral else ZiyaPalette.TextSecondary
                                )
                            }
                        }

                        if (activeChapter != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ZiyaPalette.NavyVoid.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, ZiyaPalette.ElectricBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = activeChapter.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ZiyaPalette.NeonPurple,
                                        modifier = Modifier.testTag("story_chapter_title")
                                    )
                                    Text(
                                        text = activeChapter.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZiyaPalette.TextPrimary,
                                        modifier = Modifier.testTag("story_chapter_content")
                                    )
                                }
                            }
                        }

                        if (chapters.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { studioViewModel.selectChapter(safeChapterIndex - 1) },
                                    enabled = safeChapterIndex > 0,
                                    modifier = Modifier.testTag("story_prev_chapter_button")
                                ) {
                                    Text(advStrings.storyPrevChapter)
                                }
                                Text(
                                    text = "${safeChapterIndex + 1} / ${chapters.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ZiyaPalette.NeonCyan,
                                    modifier = Modifier.testTag("story_chapter_indicator")
                                )
                                OutlinedButton(
                                    onClick = { studioViewModel.selectChapter(safeChapterIndex + 1) },
                                    enabled = safeChapterIndex < chapters.lastIndex,
                                    modifier = Modifier.testTag("story_next_chapter_button")
                                ) {
                                    Text(advStrings.storyNextChapter)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    activeChapter?.let { ch ->
                                        voiceManager.speak("${ch.title}. ${ch.content}", currentStory.language)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("story_read_chapter_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(advStrings.storyReadChapter, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (uiState.isSpeakingStory) {
                                OutlinedButton(
                                    onClick = { voiceManager.stopSpeaking() },
                                    border = BorderStroke(1.dp, ZiyaPalette.AlertCoral),
                                    modifier = Modifier.testTag("story_stop_audio_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = strings.stopSpeakingLabel, tint = ZiyaPalette.AlertCoral)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        voiceManager.speak(currentStory.fullNarrationText(), currentStory.language)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("story_read_full_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(advStrings.storyReadFull, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Built-in offline story shelf
                Text(
                    text = if (uiState.language == AppLanguage.BN) "অফলাইন গল্প লাইব্রেরি" else "Offline Story Library",
                    style = MaterialTheme.typography.labelLarge,
                    color = ZiyaPalette.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    studioViewModel.offlineSampleStories.forEachIndexed { idx, sample ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ZiyaPalette.NavyElevated,
                            border = BorderStroke(1.dp, ZiyaPalette.ElectricBlue.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { studioViewModel.openStory(sample) }
                                .testTag("story_offline_sample_$idx")
                        ) {
                            Text(
                                text = sample.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZiyaPalette.TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            } else {
                if (uiState.favoriteStories.isEmpty()) {
                    ZiyaGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_favorites_empty"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = advStrings.storyNoFavorites,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiyaPalette.TextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    uiState.favoriteStories.forEachIndexed { idx, fav ->
                        ZiyaGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_favorite_card_$idx"),
                            onClick = { studioViewModel.openStory(fav) },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, style = MaterialTheme.typography.titleMedium, color = ZiyaPalette.NeonCyan)
                                    if (fav.description.isNotBlank()) {
                                        Text(
                                            text = fav.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZiyaPalette.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${fav.chapters.size} chapters • ${fav.language.code.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZiyaPalette.NeonPurple
                                    )
                                }
                                IconButton(
                                    onClick = { studioViewModel.deleteFavoriteStory(fav.id) },
                                    modifier = Modifier.testTag("story_delete_favorite_$idx")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = if (uiState.language == AppLanguage.BN) "মুছুন" else "Delete",
                                        tint = ZiyaPalette.AlertCoral
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
