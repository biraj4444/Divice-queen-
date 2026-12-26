package com.example.ui.navigation

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.StageScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.state.DeviceQueenViewModel
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.VoltLime

private sealed class AppDest(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Stage : AppDest("stage", R.string.nav_stage, Icons.Filled.PlayArrow, Icons.Outlined.PlayArrow)
    data object Library : AppDest("library", R.string.nav_library, Icons.Filled.Collections, Icons.Outlined.Collections)
    data object Studio : AppDest("studio", R.string.nav_studio, Icons.Filled.Create, Icons.Outlined.Create)
    data object Play : AppDest("play", R.string.nav_play, Icons.Filled.MusicNote, Icons.Outlined.MusicNote)
    data object Control : AppDest("control", R.string.nav_control, Icons.Filled.Tune, Icons.Outlined.Tune)

    companion object {
        val items: List<AppDest>
            get() = listOf(Stage, Library, Studio, Play, Control)
    }
}

@Composable
fun DeviceQueenAppShell(viewModel: DeviceQueenViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AppDest.Stage.route
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val activeCharacter by viewModel.activeCharacter.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlaying.collectAsStateWithLifecycle()
    val studioMedia by viewModel.studioMedia.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshTelemetry()
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission Android Photo Pickers (Google Play compliant!)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importImageFromUri(uri)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importVideoFromUri(uri)
    }

    // Overlay Settings launcher
    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshTelemetry()
    }

    // Notifications runtime permission (API 33+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshTelemetry()
    }

    val launchWallpaper: () -> Unit = {
        runCatching {
            context.startActivity(viewModel.createLiveWallpaperIntent())
        }.onFailure {
            viewModel.refreshTelemetry()
        }
    }

    val launchOverlay: () -> Unit = {
        if (!viewModel.startOverlayIfPermitted()) {
            runCatching { overlaySettingsLauncher.launch(viewModel.createOverlayPermissionIntent()) }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        AppDest.items.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(AppDest.Stage.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = VoltLime,
                                    indicatorColor = VoltLime
                                )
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
                if (isWide) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        AppDest.items.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(AppDest.Stage.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = VoltLime,
                                    indicatorColor = VoltLime
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppDest.Stage.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(AppDest.Stage.route) {
                            StageScreen(
                                activeCharacter = activeCharacter,
                                characters = characters,
                                settings = settings,
                                telemetry = telemetry,
                                isOverlayRunning = isOverlayRunning,
                                onSelectCharacter = { viewModel.selectCharacter(it) },
                                onSelectMotion = { viewModel.setMotionMode(it) },
                                onToggleTiltPhysics = { en ->
                                    viewModel.updateSettings { it.copy(tiltPhysicsEnabled = en) }
                                },
                                onLaunchOverlay = launchOverlay,
                                onStopOverlay = { viewModel.stopOverlay() },
                                onOpenWallpaper = launchWallpaper,
                                onOpenStudio = {
                                    navController.navigate(AppDest.Studio.route) {
                                        popUpTo(AppDest.Stage.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable(AppDest.Library.route) {
                            LibraryScreen(
                                characters = characters,
                                packs = viewModel.packs,
                                activeCharacterId = activeCharacter.id,
                                onSelectAndApply = { char ->
                                    viewModel.selectCharacter(char)
                                    navController.navigate(AppDest.Stage.route) {
                                        popUpTo(AppDest.Stage.route) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onDownloadPack = { id, title -> viewModel.downloadPack(id, title) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onDuplicate = { viewModel.duplicateCharacter(it) },
                                onDelete = { viewModel.deleteCharacter(it) }
                            )
                        }
                        composable(AppDest.Studio.route) {
                            StudioScreen(
                                mediaState = studioMedia,
                                aiState = aiState,
                                onPickImage = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onPickVideo = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onUpdateStickerOptions = { viewModel.updateStickerOptions(it) },
                                onUpdateVideoFps = { viewModel.updateVideoFps(it) },
                                onSaveMediaSticker = { name, motion, acc, prop, launch ->
                                    viewModel.saveMediaSticker(name, motion, acc, prop, launch)
                                },
                                onSaveCustom3D = { name, arch, motion, acc, prop, p, s, a, bounce, launch ->
                                    viewModel.saveCustom3DCharacter(name, arch, motion, acc, prop, p, s, a, bounce, launch)
                                },
                                onRequestAiIdea = { viewModel.requestAiBlueprint(it) },
                                onAnalyzeMediaWithAi = { viewModel.analyzeSelectedImageWithAi() }
                            )
                        }
                        composable(AppDest.Play.route) {
                            PlayScreen(
                                activeCharacter = activeCharacter,
                                settings = settings,
                                nowPlaying = nowPlaying,
                                telemetry = telemetry,
                                onSelectMotion = { viewModel.setMotionMode(it) },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onGrantMusicAccess = {
                                    runCatching {
                                        overlaySettingsLauncher.launch(viewModel.createNotificationListenerIntent())
                                    }
                                },
                                onTeleportNow = { viewModel.teleportOverlayNow() },
                                onDropFallNow = { viewModel.dropOverlayNow() },
                                onCrossDashNow = { viewModel.dashOverlayNow() },
                                onOpenReplaceCharacter = {
                                    navController.navigate(AppDest.Library.route) {
                                        popUpTo(AppDest.Stage.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable(AppDest.Control.route) {
                            ControlScreen(
                                activeCharacter = activeCharacter,
                                settings = settings,
                                telemetry = telemetry,
                                onApplyAnchor = { viewModel.applyAnchor(it) },
                                onUpdatePosition = { x, y -> viewModel.updateCustomPosition(x, y) },
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onSelectMoment = { viewModel.updateMoment(it) },
                                onRequestOverlayPermission = {
                                    runCatching { overlaySettingsLauncher.launch(viewModel.createOverlayPermissionIntent()) }
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onRequestMusicAccess = {
                                    runCatching {
                                        overlaySettingsLauncher.launch(viewModel.createNotificationListenerIntent())
                                    }
                                },
                                onOpenWallpaperPicker = launchWallpaper
                            )
                        }
                    }
                }
            }
        }
    }
}
