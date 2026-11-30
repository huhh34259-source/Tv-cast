package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ConnectedHardwareInfo
import com.example.model.ConnectionStatus
import com.example.model.FpsOption
import com.example.model.LaunchableAppInfo
import com.example.model.MirroringSettings
import com.example.model.OrientationMode
import com.example.model.ResolutionOption
import com.example.model.TelemetrySnapshot
import com.example.ui.components.ConsoleCard
import com.example.ui.components.LiveScreenPreviewMonitor
import com.example.ui.components.StatusPulseBadge
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.components.formatDuration
import com.example.ui.theme.AmberVolt
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.SignalEmerald

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    hardwareInfo: ConnectedHardwareInfo,
    settings: MirroringSettings,
    telemetry: TelemetrySnapshot,
    previewBitmap: Bitmap?,
    launchableApps: List<LaunchableAppInfo>,
    mediaVolumeRatio: Float,
    onStartMirroring: () -> Unit,
    onStopMirroring: () -> Unit,
    onScanHardware: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onOpenCableGuide: () -> Unit,
    onToggleMp4Recording: () -> Unit,
    onToggleGameMode: (Boolean) -> Unit,
    onToggleLowLatency: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onToggleAudioToTv: (Boolean) -> Unit,
    onSelectOrientation: (OrientationMode) -> Unit,
    onSelectResolution: (ResolutionOption) -> Unit,
    onSelectFps: (FpsOption) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onLaunchApp: (LaunchableAppInfo) -> Unit,
    onClearAppFilter: () -> Unit,
    onToggleFullscreenPhone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAppPickerSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header & Live Status Hero
            item {
                ConsoleCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = if (telemetry.status == ConnectionStatus.MIRRORING) {
                        SignalEmerald.copy(alpha = 0.55f)
                    } else if (hardwareInfo.isExternalDisplayConnected) {
                        ElectricCyan.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "USB Cast TV",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = hardwareInfo.supportsDpAltModeHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPulseBadge(status = telemetry.status)
                    }

                    Spacer(Modifier.height(14.dp))

                    // Primary Start / Stop CTA + Fullscreen + Record
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isMirroring = telemetry.status == ConnectionStatus.MIRRORING
                        Button(
                            onClick = if (isMirroring) onStopMirroring else onStartMirroring,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("start_stop_mirroring_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMirroring) CrimsonLaser else ElectricCyan,
                                contentColor = if (isMirroring) Color.White else Color(0xFF080D1A)
                            )
                        ) {
                            Icon(
                                imageVector = if (isMirroring) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isMirroring) {
                                    "Berhenti (${formatDuration(telemetry.sessionSeconds)})"
                                } else {
                                    "Mulai Mirroring"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(54.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("record_mp4_quick_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (telemetry.isRecordingMp4) {
                                CrimsonLaser.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (telemetry.isRecordingMp4) CrimsonLaser else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            IconButton(onClick = onToggleMp4Recording) {
                                Icon(
                                    imageVector = Icons.Filled.FiberManualRecord,
                                    contentDescription = if (telemetry.isRecordingMp4) "Hentikan Rekam MP4" else "Rekam Layar MP4",
                                    tint = if (telemetry.isRecordingMp4) CrimsonLaser else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(54.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("fullscreen_toggle_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(onClick = onToggleFullscreenPhone) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = "Fullscreen Landscape atau Portrait",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Warning / Diagnostic banner when TV is NOT detected
                    if (!hardwareInfo.isExternalDisplayConnected) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberVolt.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, AmberVolt.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = "Peringatan TV belum terdeteksi",
                                        tint = AmberVolt
                                    )
                                    Text(
                                        text = if (hardwareInfo.isUsbOtgDetected) {
                                            "USB OTG Terdeteksi (${hardwareInfo.usbDevices.size}), Sinyal HDMI TV Belum Muncul"
                                        } else {
                                            "TV Belum Terdeteksi via Kabel USB / HDMI"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AmberVolt
                                    )
                                }
                                Text(
                                    text = "Pastikan kabel USB-C ke HDMI (DP Alt Mode) atau hub OTG terpasang erat dan pilih sumber input HDMI yang sesuai di TV.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onScanHardware,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("scan_usb_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Scan USB", maxLines = 1)
                                    }
                                    if (hardwareInfo.isUsbOtgDetected) {
                                        OutlinedButton(
                                            onClick = onRequestUsbPermission,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("grant_usb_permission_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Usb,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Izin USB", maxLines = 1)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onOpenCableGuide,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("open_cable_guide_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Cable,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Panduan Kabel", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SignalEmerald.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tv,
                                    contentDescription = "TV Terhubung",
                                    tint = SignalEmerald
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hardwareInfo.externalDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Resolusi fisik ${hardwareInfo.externalWidth}×${hardwareInfo.externalHeight} • ${hardwareInfo.externalRefreshRateHz.toInt()} Hz",
                                        style = MonoTelemetryStyle,
                                        color = SignalEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Preview Layar Card
            item {
                ConsoleCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Preview Layar & Output TV",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${if (settings.batterySaver) "720p" else settings.resolution.shortLabel} • ${if (settings.batterySaver) 30 else settings.fps.fps} FPS",
                            style = MonoTelemetryStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LiveScreenPreviewMonitor(
                        bitmap = previewBitmap,
                        telemetry = telemetry,
                        settings = settings
                    )
                }
            }

            // Real-Time Telemetry Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Telemetri Koneksi & Hardware",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Filled.Bolt,
                            label = "Latensi",
                            value = if (telemetry.status == ConnectionStatus.MIRRORING) {
                                "${telemetry.latencyMs} ms"
                            } else if (settings.lowLatencyMode || settings.gameMode) {
                                "< 40 ms"
                            } else {
                                "Standar"
                            },
                            accent = SignalEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            icon = Icons.Filled.Speed,
                            label = "Frame Rate",
                            value = if (telemetry.status == ConnectionStatus.MIRRORING) {
                                "${telemetry.measuredFps} FPS"
                            } else {
                                "${settings.fps.fps} FPS"
                            },
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Filled.Hd,
                            label = "Bitrate",
                            value = "${if (settings.batterySaver) settings.bitrateMbps.coerceAtMost(4) else settings.bitrateMbps} Mbps",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            icon = Icons.Filled.BatteryChargingFull,
                            label = if (hardwareInfo.isCharging) "Daya (Cas)" else "Baterai",
                            value = "${hardwareInfo.batteryPercent}%",
                            accent = if (hardwareInfo.batteryPercent <= 20) CrimsonLaser else SignalEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Mode Pills + Resolution/FPS + Orientation + Audio Volume
            item {
                ConsoleCard {
                    Text(
                        text = "Kontrol Cepat & Mode",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))

                    // Quick resolution + FPS selector
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResolutionOption.entries.forEach { res ->
                            FilterChip(
                                selected = !settings.batterySaver && settings.resolution == res,
                                onClick = { onSelectResolution(res) },
                                label = { Text(res.shortLabel) },
                                modifier = Modifier.testTag("chip_res_${res.shortLabel}")
                            )
                        }
                        FpsOption.entries.forEach { fps ->
                            FilterChip(
                                selected = !settings.batterySaver && settings.fps == fps,
                                onClick = { onSelectFps(fps) },
                                label = { Text(fps.label) },
                                modifier = Modifier.testTag("chip_fps_${fps.fps}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Orientation selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ScreenRotation,
                            contentDescription = "Orientasi Layar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Orientasi:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        OrientationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.orientationMode == mode,
                                onClick = { onSelectOrientation(mode) },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier.testTag("chip_orient_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Mode Cards Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickModeTile(
                            title = "Mode Game",
                            subtitle = "<100ms • 60Hz",
                            icon = Icons.Filled.Gamepad,
                            active = settings.gameMode,
                            activeColor = SignalEmerald,
                            onClick = { onToggleGameMode(!settings.gameMode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_mode_game")
                        )
                        QuickModeTile(
                            title = "Mode Privasi",
                            subtitle = "Sembunyi Notif",
                            icon = Icons.Filled.Lock,
                            active = settings.privacyMode,
                            activeColor = ElectricCyan,
                            onClick = { onTogglePrivacyMode(!settings.privacyMode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_mode_privacy")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickModeTile(
                            title = "Low Latency",
                            subtitle = "Zero Buffer",
                            icon = Icons.Filled.Bolt,
                            active = settings.lowLatencyMode,
                            activeColor = ElectricCyan,
                            onClick = { onToggleLowLatency(!settings.lowLatencyMode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_mode_low_latency")
                        )
                        QuickModeTile(
                            title = "Hemat Baterai",
                            subtitle = "720p • 30 FPS",
                            icon = Icons.Filled.BatterySaver,
                            active = settings.batterySaver,
                            activeColor = AmberVolt,
                            onClick = { onToggleBatterySaver(!settings.batterySaver) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_mode_battery_saver")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Audio HP ke TV control
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Audio ke TV",
                                tint = if (settings.audioToTv) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(
                                    text = "Audio HP ke TV (${hardwareInfo.audioOutputLabel})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (hardwareInfo.isHdmiOrUsbAudioActive) {
                                        "Jalur audio kabel HDMI / USB aktif"
                                    } else {
                                        "Volume output media perangkat"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilterChip(
                            selected = settings.audioToTv,
                            onClick = { onToggleAudioToTv(!settings.audioToTv) },
                            label = { Text(if (settings.audioToTv) "Aktif" else "Bisukan") },
                            modifier = Modifier.testTag("toggle_audio_tv_chip")
                        )
                    }
                    Slider(
                        value = mediaVolumeRatio,
                        onValueChange = onVolumeChange,
                        enabled = settings.audioToTv,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_audio_volume_slider")
                    )
                }
            }

            // App Mirroring Card
            item {
                ConsoleCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Apps,
                                contentDescription = "App Mirroring",
                                tint = ElectricCyan
                            )
                            Column {
                                Text(
                                    text = "App Mirroring",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = settings.appMirrorLabel?.let { "Target aplikasi: $it" }
                                        ?: "Mirroring seluruh layar atau pilih 1 aplikasi khusus di TV",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (settings.appMirrorPackage != null) {
                            IconButton(onClick = onClearAppFilter) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Hapus filter aplikasi"
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showAppPickerSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_app_mirroring_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih Aplikasi untuk Ditampilkan ke TV (${launchableApps.size})")
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAppPickerSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val filteredApps = remember(launchableApps, searchQuery) {
            if (searchQuery.isBlank()) launchableApps
            else launchableApps.filter { it.label.contains(searchQuery, ignoreCase = true) }
        }

        ModalBottomSheet(
            onDismissRequest = { showAppPickerSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Aplikasi (App Mirroring)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(onClick = {
                        onClearAppFilter()
                        showAppPickerSheet = false
                    }) {
                        Text("Semua Layar")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari aplikasi terpasang...") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLaunchApp(app)
                                    showAppPickerSheet = false
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.Tv,
                                    contentDescription = "Buka di TV",
                                    tint = ElectricCyan
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (active) {
            activeColor.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) activeColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        brush = Brush.linearGradient(
                            if (active) {
                                listOf(activeColor.copy(alpha = 0.35f), activeColor.copy(alpha = 0.12f))
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainer,
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            }
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (active) activeColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
