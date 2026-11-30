package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectedHardwareInfo
import com.example.model.FpsOption
import com.example.model.MirroringSettings
import com.example.model.PermissionStatusState
import com.example.model.ResolutionOption
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.AmberVolt
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.SignalEmerald
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndGuideScreen(
    settings: MirroringSettings,
    hardwareInfo: ConnectedHardwareInfo,
    permissions: PermissionStatusState,
    onSelectResolution: (ResolutionOption) -> Unit,
    onSelectFps: (FpsOption) -> Unit,
    onSetBitrate: (Int) -> Unit,
    onToggleLowLatency: (Boolean) -> Unit,
    onToggleGameMode: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleAudioToTv: (Boolean) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onToggleAutoStop: (Boolean) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestMediaProjection: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onScanHardware: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            item {
                Text(
                    text = "Setelan, Izin & Panduan Kabel",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Stream & Performance Settings
            item {
                ConsoleCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Setelan Video & Performa",
                            tint = ElectricCyan
                        )
                        Text(
                            text = "Kualitas Video, Bitrate & Otomasi",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text("Resolusi Output", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResolutionOption.entries.forEach { res ->
                            FilterChip(
                                selected = settings.resolution == res,
                                onClick = { onSelectResolution(res) },
                                label = { Text(res.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Target Frame Rate", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FpsOption.entries.forEach { fps ->
                            FilterChip(
                                selected = settings.fps == fps,
                                onClick = { onSelectFps(fps) },
                                label = { Text(fps.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Kontrol Bitrate", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${settings.bitrateMbps} Mbps",
                            style = MonoTelemetryStyle,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = settings.bitrateMbps.toFloat(),
                        onValueChange = { onSetBitrate(it.roundToInt()) },
                        valueRange = 2f..24f,
                        steps = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bitrate_slider")
                    )

                    SettingSwitchRow(
                        title = "Low Latency (<100ms)",
                        subtitle = "Minimalkan buffer video agar respons instan",
                        checked = settings.lowLatencyMode,
                        onCheckedChange = onToggleLowLatency
                    )
                    SettingSwitchRow(
                        title = "Mode Game (60Hz Prioritas)",
                        subtitle = "Optimasi frame rate untuk game kompetitif di TV",
                        checked = settings.gameMode,
                        onCheckedChange = onToggleGameMode
                    )
                    SettingSwitchRow(
                        title = "Hemat Baterai",
                        subtitle = "Turunkan ke 720p • 30 FPS & bitrate hemat daya",
                        checked = settings.batterySaver,
                        onCheckedChange = onToggleBatterySaver
                    )
                    SettingSwitchRow(
                        title = "Audio HP ke TV",
                        subtitle = "Arahkan suara media & rekaman lewat HDMI/USB",
                        checked = settings.audioToTv,
                        onCheckedChange = onToggleAudioToTv
                    )
                    SettingSwitchRow(
                        title = "Mode Privasi (Sembunyikan Notif Sensitif)",
                        subtitle = "Tutup layar sensitif di TV dengan perisai privasi",
                        checked = settings.privacyMode,
                        onCheckedChange = onTogglePrivacyMode
                    )
                    SettingSwitchRow(
                        title = "Auto-Stop Saat Kabel Dilepas",
                        subtitle = "Hentikan sesi otomatis jika kabel TV terputus",
                        checked = settings.autoStopOnDisconnect,
                        onCheckedChange = onToggleAutoStop
                    )
                    SettingSwitchRow(
                        title = "Auto-Reconnect",
                        subtitle = "Sambungkan ulang otomatis saat TV dipasang kembali",
                        checked = settings.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect
                    )
                    SettingSwitchRow(
                        title = "Tema Studio Gelap",
                        subtitle = "Gunakan tampilan gelap kontras tinggi",
                        checked = settings.darkTheme,
                        onCheckedChange = onToggleDarkTheme
                    )
                }
            }

            // Permissions Status Card
            item {
                ConsoleCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Status Izin",
                            tint = SignalEmerald
                        )
                        Text(
                            text = "Izin USB / Display / Audio / Notifikasi",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    PermissionRow(
                        title = "Izin Display (MediaProjection)",
                        subtitle = "Wajib untuk menangkap & menampilkan layar ke TV / MP4",
                        granted = permissions.hasMediaProjection,
                        buttonLabel = "Izinkan",
                        onGrant = onRequestMediaProjection
                    )
                    PermissionRow(
                        title = "Izin Audio (RECORD_AUDIO)",
                        subtitle = "Diperlukan untuk merekam audio internal/mikrofon ke MP4",
                        granted = permissions.hasRecordAudio,
                        buttonLabel = "Izinkan",
                        onGrant = onRequestAudioPermission
                    )
                    PermissionRow(
                        title = "Izin Notifikasi",
                        subtitle = "Menampilkan status layanan mirroring & kontrol cepat",
                        granted = permissions.hasPostNotifications,
                        buttonLabel = "Izinkan",
                        onGrant = onRequestNotificationPermission
                    )
                    PermissionRow(
                        title = "Izin USB OTG Host",
                        subtitle = if (hardwareInfo.usbDevices.isEmpty()) {
                            "Pasang adapter/hub USB OTG terlebih dahulu"
                        } else {
                            "${hardwareInfo.usbDevices.size} perangkat USB terpasang"
                        },
                        granted = permissions.hasUsbPermission,
                        buttonLabel = "Minta USB",
                        onGrant = onRequestUsbPermission
                    )

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenDndSettings,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Atur Jangan Ganggu (DND) Sistem untuk Privasi Penuh")
                    }
                }
            }

            // Handling Jika TV Tidak Terdeteksi
            item {
                ConsoleCard(
                    borderColor = if (hardwareInfo.isExternalDisplayConnected) {
                        SignalEmerald.copy(alpha = 0.45f)
                    } else {
                        AmberVolt.copy(alpha = 0.45f)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (hardwareInfo.isExternalDisplayConnected) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.WarningAmber
                                },
                                contentDescription = "Diagnostik Koneksi TV",
                                tint = if (hardwareInfo.isExternalDisplayConnected) SignalEmerald else AmberVolt
                            )
                            Text(
                                text = "Penanganan Jika TV Tidak Terdeteksi",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        OutlinedButton(onClick = onScanHardware) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cek")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    DiagnosticStepItem(
                        step = "1",
                        title = "Cek Dukungan Port USB-C HP (DP Alt Mode)",
                        detail = "Tidak semua port USB-C mendukung output HDMI langsung (umumnya USB-C 3.1/3.2 ke atas). Jika HP hanya USB 2.0, gunakan adapter USB OTG + DisplayLink / Video Capture."
                    )
                    DiagnosticStepItem(
                        step = "2",
                        title = "Pastikan Input Source HDMI di TV Sesuai",
                        detail = "Gunakan remote TV dan pindah saluran ke HDMI 1 / HDMI 2 / HDMI 3 tempat kabel terpasang."
                    )
                    DiagnosticStepItem(
                        step = "3",
                        title = "Aktifkan OTG & Pasang Daya Tambahan (PD)",
                        detail = "Sebagian HP butuh mengaktifkan opsi 'Koneksi OTG' di Setelan Sistem, serta daya charger USB-C PD pada hub agar sinyal HDMI stabil tanpa putus-putus."
                    )
                    DiagnosticStepItem(
                        step = "4",
                        title = "Lepas & Pasang Ulang Kabel dengan Layar Menyala",
                        detail = "Buka kunci layar HP saat menyambung kabel agar Android segera mendeteksi Presentation Display eksternal."
                    )

                    if (hardwareInfo.usbDevices.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Perangkat USB OTG Terdeteksi Saat Ini:",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                        hardwareInfo.usbDevices.forEach { usb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Usb, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${usb.productName} (${usb.deviceClassLabel}) • ${if (usb.hasPermission) "Izin OK" else "Perlu Izin"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Panduan Kabel yang Dibutuhkan
            item {
                ConsoleCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cable,
                            contentDescription = "Panduan Kabel",
                            tint = ElectricCyan
                        )
                        Text(
                            text = "Panduan Kabel yang Dibutuhkan",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_cable_guide_diagram),
                        contentDescription = stringResource(id = R.string.cd_cable_diagram),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(12.dp))

                    CableGuideCard(
                        title = "1. Kabel USB-C ke HDMI Langsung (DP Alt Mode)",
                        badge = "Terbaik • <30ms • 1080p@60Hz",
                        description = "Colok langsung dari port USB-C HP ke port HDMI TV. Mendukung video 1080p/4K dan audio digital HDMI tanpa driver tambahan."
                    )
                    Spacer(Modifier.height(8.dp))
                    CableGuideCard(
                        title = "2. USB-C Hub / OTG Multiport + HDMI + Power Delivery",
                        badge = "Mirroring Sambil Cas + Mouse Fisik",
                        description = "Cocok untuk presentasi panjang atau gaming. Hub menyediakan port HDMI ke TV, port USB-A OTG untuk mouse/keyboard fisik, serta port USB-C PD agar baterai HP tidak habis."
                    )
                    Spacer(Modifier.height(8.dp))
                    CableGuideCard(
                        title = "3. Adapter USB OTG (USB-A/Type-C) + DisplayLink / HDMI Converter",
                        badge = "Untuk HP Tanpa DP Alt Mode",
                        description = "Jika HP hanya mendukung USB 2.0/OTG standar tanpa DisplayPort Alt Mode, gunakan adapter berbasis chip DisplayLink / MS2109 dengan kabel OTG."
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonLabel: String,
    onGrant: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (granted) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SignalEmerald.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Aktif",
                        style = MaterialTheme.typography.labelLarge,
                        color = SignalEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } else {
                Button(
                    onClick = onGrant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(buttonLabel)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStepItem(step: String, title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = ElectricCyan.copy(alpha = 0.18f),
            modifier = Modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = step, style = MonoTelemetryStyle, color = ElectricCyan)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CableGuideCard(title: String, badge: String, description: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = badge, style = MonoTelemetryStyle, color = ElectricCyan)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
