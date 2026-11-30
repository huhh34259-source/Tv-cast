package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.OrientationMode
import com.example.model.RecordingClip
import com.example.ui.components.NavRoute
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProfilesAndSchedulesScreen
import com.example.ui.screens.RemoteAndRecordScreen
import com.example.ui.screens.SettingsAndGuideScreen
import com.example.ui.theme.UsbCastTheme
import com.example.ui.viewmodel.MirroringViewModel
import com.example.ui.viewmodel.UiToastEvent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MirroringViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
            val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
            val previewBitmap by viewModel.previewBitmap.collectAsStateWithLifecycle()
            val launchableApps by viewModel.launchableApps.collectAsStateWithLifecycle()
            val recordedClips by viewModel.recordedClips.collectAsStateWithLifecycle()
            val tvProfiles by viewModel.tvProfiles.collectAsStateWithLifecycle()
            val schedules by viewModel.schedules.collectAsStateWithLifecycle()
            val permissions by viewModel.permissions.collectAsStateWithLifecycle()
            val mediaVolumeRatio by viewModel.mediaVolumeRatio.collectAsStateWithLifecycle()

            var isImmersiveFullscreen by remember { mutableStateOf(false) }

            // Apply Privacy Mode FLAG_SECURE & Battery Saver screen dimming on phone window
            LaunchedEffect(settings.privacyMode, settings.batterySaver) {
                if (settings.privacyMode) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                val lp = window.attributes
                lp.screenBrightness = if (settings.batterySaver) 0.12f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
            }

            // Apply Orientation lock when selected
            LaunchedEffect(settings.orientationMode) {
                requestedOrientation = when (settings.orientationMode) {
                    OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            // Toggle immersive fullscreen bars on phone when requested
            LaunchedEffect(isImmersiveFullscreen) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (isImmersiveFullscreen) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val projectionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.onMediaProjectionResult(result.resultCode, result.data)
                } else {
                    viewModel.onMediaProjectionResult(result.resultCode, null)
                }
            }

            val audioPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.refreshPermissions()
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (granted) "Izin Audio diaktifkan untuk TV & MP4."
                        else "Izin Audio ditolak. Rekaman MP4 hanya akan menyimpan video."
                    )
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.refreshPermissions()
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (granted) "Izin Notifikasi aktif."
                        else "Izin Notifikasi ditolak."
                    )
                }
            }

            fun launchMediaProjectionPrompt() {
                val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    mpm.createScreenCaptureIntent(MediaProjectionConfig.createConfigForUserChoice())
                } else {
                    mpm.createScreenCaptureIntent()
                }
                projectionLauncher.launch(intent)
            }

            LaunchedEffect(Unit) {
                viewModel.uiEvents.collectLatest { event ->
                    when (event) {
                        is UiToastEvent.Message -> {
                            snackbarHostState.showSnackbar(event.text)
                        }
                        UiToastEvent.RequestMediaProjection -> {
                            launchMediaProjectionPrompt()
                        }
                    }
                }
            }

            UsbCastTheme(darkTheme = settings.darkTheme) {
                UsbCastRootShell(
                    snackbarHostState = snackbarHostState,
                    onOpenClip = { clip -> openRecordingClip(clip) },
                    onShareClip = { clip -> shareRecordingClip(clip) },
                    onStartMirroring = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.hasPostNotifications) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        if (settings.audioToTv && !permissions.hasRecordAudio) {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        launchMediaProjectionPrompt()
                    },
                    onRequestAudioPermission = {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onRequestMediaProjection = { launchMediaProjectionPrompt() },
                    onOpenDndSettings = { openDndPolicySettings() },
                    onDispatchLocalKey = { keyCode ->
                        dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                        dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                    },
                    onToggleFullscreenPhone = {
                        isImmersiveFullscreen = !isImmersiveFullscreen
                        val nextOrient = if (settings.orientationMode == OrientationMode.LANDSCAPE) {
                            OrientationMode.PORTRAIT
                        } else {
                            OrientationMode.LANDSCAPE
                        }
                        viewModel.setOrientation(nextOrient)
                    },
                    viewModel = viewModel,
                    hardwareInfo = hardwareInfo,
                    settings = settings,
                    telemetry = telemetry,
                    previewBitmap = previewBitmap,
                    launchableApps = launchableApps,
                    recordedClips = recordedClips,
                    tvProfiles = tvProfiles,
                    schedules = schedules,
                    permissions = permissions,
                    mediaVolumeRatio = mediaVolumeRatio
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.scanHardwareNow()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
        viewModel.scanHardwareNow()
    }

    private fun resolveClipUri(clip: RecordingClip): Uri {
        return if (clip.uriString.startsWith("content://")) {
            Uri.parse(clip.uriString)
        } else {
            FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                File(clip.uriString)
            )
        }
    }

    private fun openRecordingClip(clip: RecordingClip) {
        runCatching {
            val uri = resolveClipUri(clip)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Putar Rekaman MP4"))
        }
    }

    private fun shareRecordingClip(clip: RecordingClip) {
        runCatching {
            val uri = resolveClipUri(clip)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Bagikan Rekaman MP4"))
        }
    }

    private fun openDndPolicySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }.onFailure {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun UsbCastRootShell(
    snackbarHostState: SnackbarHostState,
    onOpenClip: (RecordingClip) -> Unit,
    onShareClip: (RecordingClip) -> Unit,
    onStartMirroring: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestMediaProjection: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onDispatchLocalKey: (Int) -> Unit,
    onToggleFullscreenPhone: () -> Unit,
    viewModel: MirroringViewModel,
    hardwareInfo: com.example.model.ConnectedHardwareInfo,
    settings: com.example.model.MirroringSettings,
    telemetry: com.example.model.TelemetrySnapshot,
    previewBitmap: android.graphics.Bitmap?,
    launchableApps: List<com.example.model.LaunchableAppInfo>,
    recordedClips: List<RecordingClip>,
    tvProfiles: List<com.example.data.local.TvProfileEntity>,
    schedules: List<com.example.data.local.MirrorScheduleEntity>,
    permissions: com.example.model.PermissionStatusState,
    mediaVolumeRatio: Float
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoute.DASHBOARD.route

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(NavRoute.DASHBOARD.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoute.DASHBOARD.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoute.DASHBOARD.route) {
                        DashboardScreen(
                            hardwareInfo = hardwareInfo,
                            settings = settings,
                            telemetry = telemetry,
                            previewBitmap = previewBitmap,
                            launchableApps = launchableApps,
                            mediaVolumeRatio = mediaVolumeRatio,
                            onStartMirroring = onStartMirroring,
                            onStopMirroring = { viewModel.stopMirroring() },
                            onScanHardware = { viewModel.scanHardwareNow() },
                            onRequestUsbPermission = { viewModel.requestUsbOtgPermission() },
                            onOpenCableGuide = { navigateTo(NavRoute.SETTINGS_GUIDE.route) },
                            onToggleMp4Recording = { viewModel.toggleMp4Recording() },
                            onToggleGameMode = { viewModel.setGameMode(it) },
                            onToggleLowLatency = { viewModel.setLowLatency(it) },
                            onToggleBatterySaver = { viewModel.setBatterySaver(it) },
                            onTogglePrivacyMode = { viewModel.setPrivacyMode(it) },
                            onToggleAudioToTv = { viewModel.setAudioToTv(it) },
                            onSelectOrientation = { viewModel.setOrientation(it) },
                            onSelectResolution = { viewModel.setResolution(it) },
                            onSelectFps = { viewModel.setFps(it) },
                            onVolumeChange = { viewModel.setMediaVolume(it) },
                            onLaunchApp = { viewModel.launchAppOnTvOrPhone(it) },
                            onClearAppFilter = { viewModel.clearAppMirrorFilter() },
                            onToggleFullscreenPhone = onToggleFullscreenPhone
                        )
                    }

                    composable(NavRoute.REMOTE_RECORD.route) {
                        RemoteAndRecordScreen(
                            settings = settings,
                            telemetry = telemetry,
                            recordedClips = recordedClips,
                            onMovePointerDelta = { dx, dy -> viewModel.movePointerNormalized(dx, dy) },
                            onSetPointerAbsolute = { x, y -> viewModel.setPointerAbsolute(x, y) },
                            onMouseClick = { right -> viewModel.triggerMouseClick(right) },
                            onSendKeyboardText = { txt -> viewModel.sendKeyboardText(txt) },
                            onAdjustVolume = { raise -> viewModel.adjustMediaVolume(raise) },
                            onToggleLaser = { enabled -> viewModel.setLaserEnabled(enabled) },
                            onSelectLaserColor = { color -> viewModel.setLaserColor(color) },
                            onSetTouchpadSensitivity = { sens -> viewModel.setTouchpadSensitivity(sens) },
                            onToggleWhiteboard = { wb -> viewModel.toggleWhiteboardMode(wb) },
                            onToggleMp4Recording = { viewModel.toggleMp4Recording() },
                            onRefreshRecordings = { viewModel.refreshRecordings() },
                            onPlayClip = onOpenClip,
                            onShareClip = onShareClip,
                            onDispatchLocalKey = onDispatchLocalKey
                        )
                    }

                    composable(NavRoute.PROFILES.route) {
                        ProfilesAndSchedulesScreen(
                            profiles = tvProfiles,
                            schedules = schedules,
                            currentSettings = settings,
                            hardwareInfo = hardwareInfo,
                            onSaveCurrentProfile = { name -> viewModel.saveCurrentAsTvProfile(name) },
                            onApplyProfile = { profile -> viewModel.applyTvProfile(profile) },
                            onDeleteProfile = { id -> viewModel.deleteTvProfile(id) },
                            onAddSchedule = { title, h, m, dur, days, pid, stop ->
                                viewModel.addMirrorSchedule(title, h, m, dur, days, pid, stop)
                            },
                            onToggleSchedule = { id, enabled -> viewModel.toggleSchedule(id, enabled) },
                            onDeleteSchedule = { id -> viewModel.deleteSchedule(id) }
                        )
                    }

                    composable(NavRoute.SETTINGS_GUIDE.route) {
                        SettingsAndGuideScreen(
                            settings = settings,
                            hardwareInfo = hardwareInfo,
                            permissions = permissions,
                            onSelectResolution = { viewModel.setResolution(it) },
                            onSelectFps = { viewModel.setFps(it) },
                            onSetBitrate = { viewModel.setBitrate(it) },
                            onToggleLowLatency = { viewModel.setLowLatency(it) },
                            onToggleGameMode = { viewModel.setGameMode(it) },
                            onToggleBatterySaver = { viewModel.setBatterySaver(it) },
                            onToggleAudioToTv = { viewModel.setAudioToTv(it) },
                            onTogglePrivacyMode = { viewModel.setPrivacyMode(it) },
                            onToggleAutoStop = { viewModel.setAutoStop(it) },
                            onToggleAutoReconnect = { viewModel.setAutoReconnect(it) },
                            onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                            onRequestAudioPermission = onRequestAudioPermission,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onRequestMediaProjection = onRequestMediaProjection,
                            onRequestUsbPermission = { viewModel.requestUsbOtgPermission() },
                            onOpenDndSettings = onOpenDndSettings,
                            onScanHardware = { viewModel.scanHardwareNow() }
                        )
                    }
                }
            }
        }
    }
}
