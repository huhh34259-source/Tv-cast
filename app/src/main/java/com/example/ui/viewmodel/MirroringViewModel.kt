package com.example.ui.viewmodel

import android.Manifest
import android.app.ActivityOptions
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.MirrorScheduleEntity
import com.example.data.local.TvProfileEntity
import com.example.data.repository.MirroringRepository
import com.example.hardware.HardwareEvent
import com.example.hardware.UsbDisplayMonitor
import com.example.model.ConnectedHardwareInfo
import com.example.model.ConnectionStatus
import com.example.model.FpsOption
import com.example.model.LaserColor
import com.example.model.LaunchableAppInfo
import com.example.model.MirroringSettings
import com.example.model.OrientationMode
import com.example.model.PermissionStatusState
import com.example.model.RecordingClip
import com.example.model.ResolutionOption
import com.example.model.TelemetrySnapshot
import com.example.service.MirroringForegroundService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiToastEvent {
    data class Message(val text: String) : UiToastEvent
    data object RequestMediaProjection : UiToastEvent
}

class MirroringViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val repository = MirroringRepository(appContext, db.tvProfileDao(), db.mirrorScheduleDao())
    private val usbDisplayMonitor = UsbDisplayMonitor(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var boundService: MirroringForegroundService? = null
    private var isServiceBound = false
    private var lastProjectionResultCode: Int? = null
    private var lastProjectionResultData: Intent? = null
    private var pendingAutoStartAfterPermission = false

    val settings: StateFlow<MirroringSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MirroringSettings())

    val hardwareInfo: StateFlow<ConnectedHardwareInfo> = usbDisplayMonitor.hardwareInfo

    val tvProfiles: StateFlow<List<TvProfileEntity>> = repository.tvProfilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<MirrorScheduleEntity>> = repository.schedulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _serviceTelemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = combine(
        _serviceTelemetry,
        hardwareInfo,
        settings
    ) { svc, hw, cfg ->
        val effectiveStatus = when {
            svc.status == ConnectionStatus.MIRRORING -> ConnectionStatus.MIRRORING
            svc.status == ConnectionStatus.RECONNECTING -> ConnectionStatus.RECONNECTING
            svc.status == ConnectionStatus.ERROR -> ConnectionStatus.ERROR
            hw.isExternalDisplayConnected -> ConnectionStatus.READY
            else -> ConnectionStatus.DISCONNECTED
        }
        val statusMsg = when (effectiveStatus) {
            ConnectionStatus.MIRRORING -> svc.statusMessage
            ConnectionStatus.READY ->
                "TV ${hw.externalDisplayName} terdeteksi (${hw.externalWidth}×${hw.externalHeight}). Ketuk Mulai Mirroring."
            ConnectionStatus.RECONNECTING -> "Kabel tersambung kembali — memulihkan sesi ke TV..."
            ConnectionStatus.DISCONNECTED ->
                if (hw.isUsbOtgDetected) {
                    "USB OTG terdeteksi (${hw.usbDevices.size} perangkat), namun sinyal display TV belum aktif."
                } else {
                    "TV tidak terdeteksi. Hubungkan kabel USB-C ke HDMI atau USB OTG."
                }
            ConnectionStatus.ERROR -> svc.statusMessage
        }
        svc.copy(
            status = effectiveStatus,
            statusMessage = statusMsg,
            effectiveBitrateMbps = if (effectiveStatus == ConnectionStatus.MIRRORING) {
                (if (cfg.batterySaver) cfg.bitrateMbps.coerceAtMost(4) else cfg.bitrateMbps).toFloat()
            } else {
                0f
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TelemetrySnapshot())

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _launchableApps = MutableStateFlow<List<LaunchableAppInfo>>(emptyList())
    val launchableApps: StateFlow<List<LaunchableAppInfo>> = _launchableApps.asStateFlow()

    private val _recordedClips = MutableStateFlow<List<RecordingClip>>(emptyList())
    val recordedClips: StateFlow<List<RecordingClip>> = _recordedClips.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionStatusState())
    val permissions: StateFlow<PermissionStatusState> = _permissions.asStateFlow()

    private val _mediaVolumeRatio = MutableStateFlow(readCurrentVolumeRatio())
    val mediaVolumeRatio: StateFlow<Float> = _mediaVolumeRatio.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiToastEvent>(extraBufferCapacity = 16)
    val uiEvents: SharedFlow<UiToastEvent> = _uiEvents.asSharedFlow()

    private var lastTriggeredScheduleMinute = -1

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val localBinder = service as? MirroringForegroundService.LocalBinder ?: return
            val svc = localBinder.getService()
            boundService = svc
            isServiceBound = true

            viewModelScope.launch {
                svc.telemetry.collectLatest { _serviceTelemetry.value = it }
            }
            viewModelScope.launch {
                svc.previewBitmap.collectLatest { _previewBitmap.value = it }
            }

            if (pendingAutoStartAfterPermission && lastProjectionResultCode != null && lastProjectionResultData != null) {
                pendingAutoStartAfterPermission = false
                svc.startProjectionSession(
                    lastProjectionResultCode!!,
                    lastProjectionResultData!!,
                    settings.value,
                    usbDisplayMonitor.findExternalDisplay()
                )
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            boundService = null
            isServiceBound = false
        }
    }

    init {
        usbDisplayMonitor.start()
        refreshPermissions()
        refreshInstalledApps()
        refreshRecordings()
        bindMirroringService()
        observeHardwareEvents()
        startScheduleWatcher()
    }

    override fun onCleared() {
        usbDisplayMonitor.stop()
        if (isServiceBound) {
            runCatching { appContext.unbindService(serviceConnection) }
            isServiceBound = false
        }
        super.onCleared()
    }

    private fun bindMirroringService() {
        val intent = Intent(appContext, MirroringForegroundService::class.java)
        appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun observeHardwareEvents() {
        viewModelScope.launch {
            usbDisplayMonitor.events.collectLatest { event ->
                when (event) {
                    is HardwareEvent.ExternalDisplayAttached -> {
                        refreshPermissions()
                        val cfg = settings.value
                        if (_serviceTelemetry.value.status == ConnectionStatus.MIRRORING) {
                            boundService?.attachExternalDisplay(usbDisplayMonitor.findExternalDisplay())
                        } else if (cfg.autoReconnect && lastProjectionResultCode != null && lastProjectionResultData != null) {
                            _serviceTelemetry.value = _serviceTelemetry.value.copy(
                                status = ConnectionStatus.RECONNECTING
                            )
                            delay(500L)
                            startServiceWithStoredProjection()
                        }
                        _uiEvents.tryEmit(UiToastEvent.Message("TV terdeteksi: ${event.name}"))
                    }

                    HardwareEvent.ExternalDisplayDetached -> {
                        val cfg = settings.value
                        if (_serviceTelemetry.value.status == ConnectionStatus.MIRRORING && cfg.autoStopOnDisconnect) {
                            stopMirroring("Auto-Stop: Kabel USB/HDMI TV terputus.")
                            _uiEvents.tryEmit(UiToastEvent.Message("Kabel TV terputus — Auto-Stop aktif."))
                        } else {
                            boundService?.attachExternalDisplay(null)
                        }
                    }

                    is HardwareEvent.UsbDeviceAttached -> {
                        refreshPermissions()
                        _uiEvents.tryEmit(UiToastEvent.Message("Perangkat USB terdeteksi: ${event.deviceName}"))
                    }

                    HardwareEvent.UsbDeviceDetached -> {
                        refreshPermissions()
                    }

                    is HardwareEvent.UsbPermissionResult -> {
                        refreshPermissions()
                        val msg = if (event.granted) {
                            "Izin akses USB OTG diberikan."
                        } else {
                            "Izin USB OTG ditolak oleh pengguna."
                        }
                        _uiEvents.tryEmit(UiToastEvent.Message(msg))
                    }
                }
            }
        }
    }

    private fun startScheduleWatcher() {
        viewModelScope.launch {
            while (true) {
                delay(20_000L)
                val now = Calendar.getInstance()
                val currentMinuteKey = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                if (currentMinuteKey == lastTriggeredScheduleMinute) continue

                val matching = schedules.value.firstOrNull { sched ->
                    sched.isEnabled &&
                        sched.hour == now.get(Calendar.HOUR_OF_DAY) &&
                        sched.minute == now.get(Calendar.MINUTE)
                }
                if (matching != null) {
                    lastTriggeredScheduleMinute = currentMinuteKey
                    val matchingProfile = matching.profileId?.let { pid ->
                        tvProfiles.value.firstOrNull { it.id == pid }
                    }
                    if (matchingProfile != null) {
                        repository.applyTvProfile(matchingProfile)
                    }
                    _uiEvents.tryEmit(
                        UiToastEvent.Message("Jadwal aktif: ${matching.title} (${matching.durationMinutes} mnt)")
                    )
                    if (hardwareInfo.value.isExternalDisplayConnected &&
                        _serviceTelemetry.value.status != ConnectionStatus.MIRRORING
                    ) {
                        _uiEvents.tryEmit(UiToastEvent.RequestMediaProjection)
                    }
                    if (matching.autoStopAfterDuration && matching.durationMinutes > 0) {
                        launch {
                            delay(matching.durationMinutes * 60_000L)
                            if (_serviceTelemetry.value.status == ConnectionStatus.MIRRORING) {
                                stopMirroring("Jadwal '${matching.title}' selesai (Auto-Stop).")
                            }
                        }
                    }
                }
            }
        }
    }

    fun refreshPermissions() {
        val audioGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val usbDevices = hardwareInfo.value.usbDevices
        val usbPerm = usbDevices.isNotEmpty() && usbDevices.all { it.hasPermission }
        _permissions.value = PermissionStatusState(
            hasRecordAudio = audioGranted,
            hasPostNotifications = notifGranted,
            hasMediaProjection = lastProjectionResultCode != null && lastProjectionResultData != null,
            hasUsbPermission = usbPerm
        )
    }

    fun scanHardwareNow() {
        usbDisplayMonitor.refreshHardwareState(emitDisplayEvents = true)
        refreshPermissions()
        val hw = usbDisplayMonitor.hardwareInfo.value
        val msg = when {
            hw.isExternalDisplayConnected -> "TV terhubung: ${hw.externalDisplayName}"
            hw.isUsbOtgDetected -> "${hw.usbDevices.size} perangkat USB OTG ditemukan."
            else -> "Tidak ada kabel HDMI atau USB OTG yang terdeteksi."
        }
        _uiEvents.tryEmit(UiToastEvent.Message(msg))
    }

    fun requestUsbOtgPermission(deviceId: Int? = null) {
        val requested = usbDisplayMonitor.requestUsbPermission(deviceId)
        if (!requested) {
            _uiEvents.tryEmit(UiToastEvent.Message("Tidak ada perangkat USB OTG yang terpasang."))
        }
    }

    fun onMediaProjectionResult(resultCode: Int, data: Intent?) {
        if (data == null) {
            _uiEvents.tryEmit(UiToastEvent.Message("Izin tangkapan layar dibatalkan."))
            return
        }
        lastProjectionResultCode = resultCode
        lastProjectionResultData = data
        refreshPermissions()
        startServiceWithStoredProjection()
    }

    private fun startServiceWithStoredProjection() {
        val code = lastProjectionResultCode ?: return
        val data = lastProjectionResultData ?: return
        val serviceIntent = Intent(appContext, MirroringForegroundService::class.java)
        ContextCompat.startForegroundService(appContext, serviceIntent)
        val svc = boundService
        if (svc != null) {
            svc.startProjectionSession(
                resultCode = code,
                resultData = data,
                settings = settings.value,
                externalDisplay = usbDisplayMonitor.findExternalDisplay()
            )
        } else {
            pendingAutoStartAfterPermission = true
            bindMirroringService()
        }
    }

    fun stopMirroring(reason: String = "Mirroring dihentikan oleh pengguna.") {
        boundService?.stopAllMirroringAndRecording(reason)
        refreshRecordings()
    }

    fun toggleMp4Recording() {
        val svc = boundService
        if (svc == null || _serviceTelemetry.value.status != ConnectionStatus.MIRRORING) {
            _uiEvents.tryEmit(UiToastEvent.Message("Mulai mirroring terlebih dahulu sebelum merekam MP4."))
            return
        }
        if (_serviceTelemetry.value.isRecordingMp4) {
            svc.stopMp4Recording()
            viewModelScope.launch {
                delay(400L)
                refreshRecordings()
            }
            _uiEvents.tryEmit(UiToastEvent.Message("Rekaman MP4 disimpan ke Movies/USBCastTV."))
        } else {
            val started = svc.startMp4Recording(_permissions.value.hasRecordAudio)
            if (started) {
                _uiEvents.tryEmit(UiToastEvent.Message("Mulai merekam layar ke format MP4..."))
            }
        }
    }

    fun refreshRecordings() {
        viewModelScope.launch {
            _recordedClips.value = repository.loadRecordedClips()
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _launchableApps.value = repository.loadLaunchableApps()
        }
    }

    fun launchAppOnTvOrPhone(app: LaunchableAppInfo) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(appMirrorPackage = app.packageName, appMirrorLabel = app.label)
            }
        }
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent == null) {
            _uiEvents.tryEmit(UiToastEvent.Message("Aplikasi ${app.label} tidak dapat dibuka."))
            return
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val extDisplay = usbDisplayMonitor.findExternalDisplay()
        if (extDisplay != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val opts = ActivityOptions.makeBasic().setLaunchDisplayId(extDisplay.displayId)
            runCatching {
                appContext.startActivity(launchIntent, opts.toBundle())
                _uiEvents.tryEmit(UiToastEvent.Message("Membuka ${app.label} langsung ke layar TV..."))
            }.onFailure {
                appContext.startActivity(launchIntent)
                _uiEvents.tryEmit(UiToastEvent.Message("Membuka ${app.label} untuk App Mirroring..."))
            }
        } else {
            appContext.startActivity(launchIntent)
            _uiEvents.tryEmit(UiToastEvent.Message("Membuka ${app.label} untuk App Mirroring..."))
        }
    }

    fun clearAppMirrorFilter() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(appMirrorPackage = null, appMirrorLabel = null) }
        }
    }

    // Settings updates
    fun setResolution(res: ResolutionOption) = updateSetting { it.copy(resolution = res, batterySaver = false) }
    fun setFps(fps: FpsOption) = updateSetting { it.copy(fps = fps, batterySaver = false) }
    fun setBitrate(mbps: Int) = updateSetting { it.copy(bitrateMbps = mbps.coerceIn(2, 24)) }
    fun setLowLatency(enabled: Boolean) = updateSetting { it.copy(lowLatencyMode = enabled) }
    fun setGameMode(enabled: Boolean) = updateSetting {
        it.copy(
            gameMode = enabled,
            lowLatencyMode = if (enabled) true else it.lowLatencyMode,
            fps = if (enabled) FpsOption.FPS_60 else it.fps,
            batterySaver = if (enabled) false else it.batterySaver
        )
    }
    fun setBatterySaver(enabled: Boolean) = updateSetting {
        it.copy(
            batterySaver = enabled,
            gameMode = if (enabled) false else it.gameMode
        )
    }
    fun setAudioToTv(enabled: Boolean) = updateSetting { it.copy(audioToTv = enabled) }
    fun setPrivacyMode(enabled: Boolean) = updateSetting { it.copy(privacyMode = enabled) }
    fun setAutoStop(enabled: Boolean) = updateSetting { it.copy(autoStopOnDisconnect = enabled) }
    fun setAutoReconnect(enabled: Boolean) = updateSetting { it.copy(autoReconnect = enabled) }
    fun setOrientation(mode: OrientationMode) = updateSetting { it.copy(orientationMode = mode) }
    fun setLaserEnabled(enabled: Boolean) = updateSetting { it.copy(laserPointerEnabled = enabled) }
    fun setLaserColor(color: LaserColor) = updateSetting { it.copy(laserColor = color) }
    fun setTouchpadSensitivity(sens: Float) = updateSetting { it.copy(touchpadSensitivity = sens.coerceIn(0.6f, 2.5f)) }
    fun setDarkTheme(dark: Boolean) = updateSetting { it.copy(darkTheme = dark) }

    private fun updateSetting(transform: (MirroringSettings) -> MirroringSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
            boundService?.updateSettings(settings.value)
        }
    }

    // Touchpad & Presentation Controls
    fun movePointerNormalized(dxNorm: Float, dyNorm: Float) {
        val current = _serviceTelemetry.value
        val sens = settings.value.touchpadSensitivity
        val nextX = (current.cursorX + dxNorm * sens).coerceIn(0f, 1f)
        val nextY = (current.cursorY + dyNorm * sens).coerceIn(0f, 1f)
        _serviceTelemetry.value = current.copy(cursorX = nextX, cursorY = nextY, cursorVisible = true)
        boundService?.updatePointer(nextX, nextY, true)
    }

    fun setPointerAbsolute(xNorm: Float, yNorm: Float) {
        val nextX = xNorm.coerceIn(0f, 1f)
        val nextY = yNorm.coerceIn(0f, 1f)
        _serviceTelemetry.value = _serviceTelemetry.value.copy(cursorX = nextX, cursorY = nextY, cursorVisible = true)
        boundService?.updatePointer(nextX, nextY, true)
    }

    fun triggerMouseClick(rightClick: Boolean = false) {
        val label = if (rightClick) "Klik Kanan TV" else "Klik Kiri TV"
        _uiEvents.tryEmit(UiToastEvent.Message("$label dikirim ke kursor aktif"))
    }

    fun toggleWhiteboardMode(enabled: Boolean) {
        _serviceTelemetry.value = _serviceTelemetry.value.copy(whiteboardMode = enabled)
        boundService?.toggleWhiteboard(enabled)
    }

    fun sendKeyboardText(text: String) {
        _serviceTelemetry.value = _serviceTelemetry.value.copy(typedTextBanner = text)
        boundService?.sendVirtualText(text)
    }

    fun setMediaVolume(ratio: Float) {
        val clamped = ratio.coerceIn(0f, 1f)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (clamped * max).toInt().coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _mediaVolumeRatio.value = clamped
    }

    fun adjustMediaVolume(raise: Boolean) {
        val dir = if (raise) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
        _mediaVolumeRatio.value = readCurrentVolumeRatio()
    }

    private fun readCurrentVolumeRatio(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    // TV Profiles CRUD
    fun saveCurrentAsTvProfile(name: String) {
        val cfg = settings.value
        val hw = hardwareInfo.value
        viewModelScope.launch {
            repository.saveTvProfile(
                TvProfileEntity(
                    name = name.trim().ifBlank { "Profil TV Baru" },
                    tvModelHint = if (hw.isExternalDisplayConnected) hw.externalDisplayName else "USB-C / HDMI TV",
                    resolutionName = cfg.resolution.name,
                    fpsValue = cfg.fps.fps,
                    bitrateMbps = cfg.bitrateMbps,
                    orientationName = cfg.orientationMode.name,
                    lowLatencyMode = cfg.lowLatencyMode,
                    gameMode = cfg.gameMode,
                    audioToTv = cfg.audioToTv,
                    batterySaver = cfg.batterySaver,
                    autoReconnect = cfg.autoReconnect
                )
            )
            _uiEvents.tryEmit(UiToastEvent.Message("Profil TV '$name' tersimpan."))
        }
    }

    fun applyTvProfile(profile: TvProfileEntity) {
        viewModelScope.launch {
            repository.applyTvProfile(profile)
            boundService?.updateSettings(settings.value)
            _uiEvents.tryEmit(UiToastEvent.Message("Profil '${profile.name}' diterapkan."))
        }
    }

    fun deleteTvProfile(id: Long) {
        viewModelScope.launch {
            repository.deleteTvProfile(id)
        }
    }

    // Schedules CRUD
    fun addMirrorSchedule(
        title: String,
        hour: Int,
        minute: Int,
        durationMinutes: Int,
        daysSummary: String,
        profileId: Long?,
        autoStop: Boolean
    ) {
        viewModelScope.launch {
            repository.saveSchedule(
                MirrorScheduleEntity(
                    title = title.trim().ifBlank { "Jadwal Mirroring" },
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    durationMinutes = durationMinutes.coerceIn(5, 360),
                    daysSummary = daysSummary.ifBlank { "Setiap Hari" },
                    profileId = profileId,
                    autoStopAfterDuration = autoStop,
                    isEnabled = true
                )
            )
            _uiEvents.tryEmit(UiToastEvent.Message("Jadwal '$title' berhasil disimpan."))
        }
    }

    fun toggleSchedule(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleSchedule(id, enabled)
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch {
            repository.deleteSchedule(id)
        }
    }
}
