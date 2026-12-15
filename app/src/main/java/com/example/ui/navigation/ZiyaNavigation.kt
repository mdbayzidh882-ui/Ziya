package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeSheet
import com.example.ui.home.HomeViewModel
import com.example.ui.message.MessageScreen
import com.example.ui.message.MessageViewModel
import com.example.ui.profile.MyProfileScreen
import com.example.ui.stories.StoryLibraryScreen
import com.example.ui.studio.ZiyaStudioViewModel
import com.example.ui.study.StudyScreen
import com.example.ui.theme.ZiyaAiTheme
import com.example.ui.theme.ZiyaPalette
import com.example.ui.tools.ToolsScreen
import com.example.ui.vision.VisionScreen
import com.example.ui.voice.VoiceScreen
import com.example.ui.voice.VoiceViewModel

object ZiyaStudioRoute {
    const val VISION = "vision"
    const val STUDY = "study"
    const val STORIES = "stories"
}

enum class ZiyaTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    MESSAGE("message", Icons.AutoMirrored.Rounded.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_message"),
    VOICE("voice", Icons.Rounded.Mic, Icons.Outlined.Mic, "nav_voice"),
    TOOLS("tools", Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
    MY("my", Icons.Rounded.Person, Icons.Outlined.Person, "nav_my")
}

@Composable
fun ZiyaAppRoot(
    homeViewModel: HomeViewModel = viewModel(),
    messageViewModel: MessageViewModel = viewModel(),
    voiceViewModel: VoiceViewModel = viewModel(),
    studioViewModel: ZiyaStudioViewModel = viewModel()
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ZiyaTab.HOME.route
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun labelFor(tab: ZiyaTab): String = when (tab) {
        ZiyaTab.HOME -> strings.navHome
        ZiyaTab.MESSAGE -> strings.navMessage
        ZiyaTab.VOICE -> strings.navVoice
        ZiyaTab.TOOLS -> strings.navTools
        ZiyaTab.MY -> strings.navMy
    }

    fun navigateToTab(tab: ZiyaTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToStudioRoute(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        homeViewModel.setCameraActive(false)
        val uri = pendingCameraUri
        if (success && uri != null) {
            homeViewModel.onPhotoSelected(uri)
            navigateToTab(ZiyaTab.TOOLS)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            homeViewModel.setCameraActive(true)
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            homeViewModel.setCameraActive(false)
            homeViewModel.notifyStatus(strings.permissionDeniedMsg)
        }
    }

    fun launchCameraFromTab() {
        val currentState = homeViewModel.uiState.value
        if (currentState.isEmergencyStopped) {
            homeViewModel.notifyStatus(strings.statusEmergencyPaused, addToLog = false)
            return
        }
        if (!currentState.cameraAllowed) {
            homeViewModel.notifyStatus(strings.privacyLockedCamera)
            navigateToTab(ZiyaTab.TOOLS)
            homeViewModel.openSheet(HomeSheet.PRIVACY)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            homeViewModel.setCameraActive(true)
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            homeViewModel.onPhotoSelected(uri)
            navigateToTab(ZiyaTab.TOOLS)
        }
    }

    fun launchGalleryFromTab() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    ZiyaAiTheme(
        isBengali = uiState.language == AppLanguage.BN,
        accentTheme = uiState.accentTheme
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ZiyaPalette.BackgroundGradient)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = ZiyaPalette.NavyVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ZiyaPalette.NavyDeep.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            ZiyaTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = labelFor(tab)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ZiyaPalette.NeonCyan,
                                        selectedTextColor = ZiyaPalette.NeonCyan,
                                        indicatorColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.24f),
                                        unselectedIconColor = ZiyaPalette.TextMuted,
                                        unselectedTextColor = ZiyaPalette.TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = ZiyaPalette.NavyDeep,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ZiyaTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = labelFor(tab)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ZiyaPalette.NeonCyan,
                                        selectedTextColor = ZiyaPalette.NeonCyan,
                                        indicatorColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.24f),
                                        unselectedIconColor = ZiyaPalette.TextMuted,
                                        unselectedTextColor = ZiyaPalette.TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ZiyaTab.HOME.route,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ZiyaTab.HOME.route) {
                            HomeScreen(
                                viewModel = homeViewModel,
                                onNavigateToMessage = { navigateToTab(ZiyaTab.MESSAGE) },
                                onNavigateToVoice = { navigateToTab(ZiyaTab.VOICE) },
                                onOpenVision = { navigateToStudioRoute(ZiyaStudioRoute.VISION) },
                                onOpenStudy = { navigateToStudioRoute(ZiyaStudioRoute.STUDY) },
                                onOpenStories = { navigateToStudioRoute(ZiyaStudioRoute.STORIES) }
                            )
                        }
                        composable(ZiyaTab.MESSAGE.route) {
                            BackHandler { navigateToTab(ZiyaTab.HOME) }
                            MessageScreen(
                                viewModel = messageViewModel,
                                onToggleLanguage = { homeViewModel.toggleLanguage() },
                                onLaunchCamera = { launchCameraFromTab() },
                                onLaunchGallery = { launchGalleryFromTab() },
                                onOpenCalculatorSheet = {
                                    navigateToTab(ZiyaTab.TOOLS)
                                    homeViewModel.openSheet(HomeSheet.CALCULATOR)
                                },
                                onOpenTranslatorSheet = {
                                    navigateToTab(ZiyaTab.TOOLS)
                                    homeViewModel.openSheet(HomeSheet.TRANSLATE)
                                }
                            )
                        }
                        composable(ZiyaTab.VOICE.route) {
                            BackHandler { navigateToTab(ZiyaTab.HOME) }
                            VoiceScreen(
                                viewModel = voiceViewModel,
                                onToggleLanguage = { homeViewModel.toggleLanguage() },
                                onLaunchCamera = { launchCameraFromTab() },
                                onLaunchGallery = { launchGalleryFromTab() },
                                onNavigateToMessage = { navigateToTab(ZiyaTab.MESSAGE) },
                                onOpenStoriesSheet = { navigateToStudioRoute(ZiyaStudioRoute.STORIES) },
                                onOpenCalculatorSheet = {
                                    navigateToTab(ZiyaTab.TOOLS)
                                    homeViewModel.openSheet(HomeSheet.CALCULATOR)
                                },
                                onOpenTranslatorSheet = {
                                    navigateToTab(ZiyaTab.TOOLS)
                                    homeViewModel.openSheet(HomeSheet.TRANSLATE)
                                }
                            )
                        }
                        composable(ZiyaTab.TOOLS.route) {
                            BackHandler { navigateToTab(ZiyaTab.HOME) }
                            ToolsScreen(
                                homeViewModel = homeViewModel,
                                onOpenVision = { navigateToStudioRoute(ZiyaStudioRoute.VISION) },
                                onOpenStudy = { navigateToStudioRoute(ZiyaStudioRoute.STUDY) },
                                onOpenStories = { navigateToStudioRoute(ZiyaStudioRoute.STORIES) }
                            )
                        }
                        composable(ZiyaTab.MY.route) {
                            BackHandler { navigateToTab(ZiyaTab.HOME) }
                            MyProfileScreen(homeViewModel = homeViewModel)
                        }
                        composable(ZiyaStudioRoute.VISION) {
                            VisionScreen(
                                studioViewModel = studioViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onToggleLanguage = { homeViewModel.toggleLanguage() },
                                onOpenPrivacySettings = {
                                    navigateToTab(ZiyaTab.HOME)
                                    homeViewModel.openSheet(HomeSheet.PRIVACY)
                                }
                            )
                        }
                        composable(ZiyaStudioRoute.STUDY) {
                            StudyScreen(
                                studioViewModel = studioViewModel,
                                homeViewModel = homeViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onToggleLanguage = { homeViewModel.toggleLanguage() }
                            )
                        }
                        composable(ZiyaStudioRoute.STORIES) {
                            StoryLibraryScreen(
                                studioViewModel = studioViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
