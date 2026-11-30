package com.example.model

enum class ResolutionOption(
    val width: Int,
    val height: Int,
    val label: String,
    val shortLabel: String
) {
    RES_720P(1280, 720, "720p HD (1280×720)", "720p"),
    RES_1080P(1920, 1080, "1080p Full HD (1920×1080)", "1080p")
}

enum class FpsOption(val fps: Int, val label: String) {
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS")
}

enum class OrientationMode(val label: String) {
    AUTO("Otomatis"),
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait")
}

enum class LaserColor(val label: String, val argb: Long) {
    CRIMSON("Merah Laser", 0xFFFF3D57),
    CYAN("Cyan Terang", 0xFF00E5FF),
    EMERALD("Hijau Neon", 0xFF00E676),
    AMBER("Kuning Sorot", 0xFFFFB300)
}

enum class ConnectionStatus(val label: String) {
    DISCONNECTED("TV Tidak Terdeteksi"),
    READY("Siap Mirroring"),
    MIRRORING("Mirroring Aktif"),
    RECONNECTING("Menyambungkan Ulang..."),
    ERROR("Kendala Koneksi")
}

data class UsbDeviceSummary(
    val deviceId: Int,
    val productName: String,
    val manufacturerName: String,
    val vendorId: Int,
    val productId: Int,
    val deviceClassLabel: String,
    val hasPermission: Boolean,
    val isOtgCapable: Boolean
)

data class ConnectedHardwareInfo(
    val isExternalDisplayConnected: Boolean = false,
    val externalDisplayId: Int? = null,
    val externalDisplayName: String = "Belum ada TV terhubung",
    val externalWidth: Int = 0,
    val externalHeight: Int = 0,
    val externalRefreshRateHz: Float = 0f,
    val isUsbOtgDetected: Boolean = false,
    val usbDevices: List<UsbDeviceSummary> = emptyList(),
    val audioOutputLabel: String = "Speaker HP",
    val isHdmiOrUsbAudioActive: Boolean = false,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val supportsDpAltModeHint: String = "USB-C / HDMI Wired"
)

data class MirroringSettings(
    val resolution: ResolutionOption = ResolutionOption.RES_1080P,
    val fps: FpsOption = FpsOption.FPS_60,
    val bitrateMbps: Int = 12,
    val lowLatencyMode: Boolean = true,
    val gameMode: Boolean = false,
    val batterySaver: Boolean = false,
    val audioToTv: Boolean = true,
    val privacyMode: Boolean = false,
    val autoStopOnDisconnect: Boolean = true,
    val autoReconnect: Boolean = true,
    val orientationMode: OrientationMode = OrientationMode.AUTO,
    val laserPointerEnabled: Boolean = false,
    val laserColor: LaserColor = LaserColor.CRIMSON,
    val touchpadSensitivity: Float = 1.4f,
    val darkTheme: Boolean = true,
    val appMirrorPackage: String? = null,
    val appMirrorLabel: String? = null
)

data class TelemetrySnapshot(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val latencyMs: Int = 0,
    val measuredFps: Int = 0,
    val effectiveBitrateMbps: Float = 0f,
    val sessionSeconds: Long = 0L,
    val isRecordingMp4: Boolean = false,
    val recordingSeconds: Long = 0L,
    val recordingFileName: String? = null,
    val lastRecordingPath: String? = null,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val cursorVisible: Boolean = false,
    val whiteboardMode: Boolean = false,
    val typedTextBanner: String = "",
    val statusMessage: String = "Hubungkan kabel USB-C ke HDMI atau USB OTG ke TV untuk memulai."
)

data class LaunchableAppInfo(
    val packageName: String,
    val label: String
)

data class RecordingClip(
    val id: String,
    val name: String,
    val uriString: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val durationMs: Long
)

data class PermissionStatusState(
    val hasRecordAudio: Boolean = false,
    val hasPostNotifications: Boolean = false,
    val hasMediaProjection: Boolean = false,
    val hasUsbPermission: Boolean = false
)
