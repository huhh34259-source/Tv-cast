package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MirrorScheduleEntity
import com.example.data.local.TvProfileEntity
import com.example.model.ConnectedHardwareInfo
import com.example.model.MirroringSettings
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.SignalEmerald
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesAndSchedulesScreen(
    profiles: List<TvProfileEntity>,
    schedules: List<MirrorScheduleEntity>,
    currentSettings: MirroringSettings,
    hardwareInfo: ConnectedHardwareInfo,
    onSaveCurrentProfile: (String) -> Unit,
    onApplyProfile: (TvProfileEntity) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onAddSchedule: (String, Int, Int, Int, String, Long?, Boolean) -> Unit,
    onToggleSchedule: (Long, Boolean) -> Unit,
    onDeleteSchedule: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddProfileDialog by remember { mutableStateOf(false) }
    var showAddScheduleDialog by remember { mutableStateOf(false) }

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
            // TV Profiles Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profil TV Tersimpan",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Simpan konfigurasi resolusi, FPS, bitrate & mode per TV",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddProfileDialog = true },
                        modifier = Modifier.testTag("add_tv_profile_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan")
                    }
                }
            }

            if (profiles.isEmpty()) {
                item {
                    ConsoleCard {
                        Text(
                            text = "Belum ada profil TV tersimpan.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Ketuk tombol Simpan untuk menyimpan setelan saat ini (${currentSettings.resolution.shortLabel} • ${currentSettings.fps.fps} FPS • ${currentSettings.bitrateMbps} Mbps) sebagai profil TV.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(profiles, key = { it.id }) { profile ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                        imageVector = Icons.Filled.Tv,
                                        contentDescription = profile.name,
                                        tint = ElectricCyan
                                    )
                                    Column {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = profile.tvModelHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Hapus profil ${profile.name}"
                                    )
                                }
                            }

                            Text(
                                text = buildString {
                                    append(if (profile.resolutionName == "RES_720P") "720p" else "1080p")
                                    append(" • ${profile.fpsValue} FPS • ${profile.bitrateMbps} Mbps")
                                    if (profile.gameMode) append(" • Game")
                                    if (profile.batterySaver) append(" • Hemat Daya")
                                },
                                style = MonoTelemetryStyle,
                                color = SignalEmerald
                            )

                            OutlinedButton(
                                onClick = { onApplyProfile(profile) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Terapkan Profil Ini")
                            }
                        }
                    }
                }
            }

            // Mirroring Schedules Header
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jadwal Mirroring",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Atur jadwal otomatis mulai & auto-stop presentasi atau tontonan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showAddScheduleDialog = true },
                        modifier = Modifier.testTag("add_schedule_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Jadwal")
                    }
                }
            }

            if (schedules.isEmpty()) {
                item {
                    ConsoleCard {
                        Text(
                            text = "Belum ada jadwal mirroring.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tambahkan jadwal untuk pengingat otomatis dan durasi auto-stop saat waktu selesai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(schedules, key = { it.id }) { sched ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = sched.title,
                                    tint = if (sched.isEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column {
                                    Text(
                                        text = sched.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%02d:%02d • %d menit • %s",
                                            sched.hour,
                                            sched.minute,
                                            sched.durationMinutes,
                                            sched.daysSummary
                                        ),
                                        style = MonoTelemetryStyle,
                                        color = if (sched.isEnabled) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (sched.autoStopAfterDuration) {
                                        Text(
                                            text = "Auto-Stop aktif setelah durasi selesai",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = sched.isEnabled,
                                    onCheckedChange = { onToggleSchedule(sched.id, it) }
                                )
                                IconButton(onClick = { onDeleteSchedule(sched.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Hapus jadwal ${sched.title}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAddProfileDialog) {
        var profileName by remember {
            mutableStateOf(
                if (hardwareInfo.isExternalDisplayConnected) {
                    hardwareInfo.externalDisplayName
                } else {
                    "TV Ruang Tamu"
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showAddProfileDialog = false },
            title = { Text("Simpan Profil TV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Setelan aktif (${currentSettings.resolution.shortLabel}, ${currentSettings.fps.fps} FPS, ${currentSettings.bitrateMbps} Mbps) akan disimpan.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Nama Profil TV") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCurrentProfile(profileName)
                    showAddProfileDialog = false
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProfileDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showAddScheduleDialog) {
        var title by remember { mutableStateOf("Presentasi / Nonton TV") }
        var hour by remember { mutableIntStateOf(19) }
        var minute by remember { mutableIntStateOf(0) }
        var durationMin by remember { mutableIntStateOf(60) }
        var daysSummary by remember { mutableStateOf("Setiap Hari") }
        var autoStop by remember { mutableStateOf(true) }
        val selectedProfileId = profiles.firstOrNull()?.id

        AlertDialog(
            onDismissRequest = { showAddScheduleDialog = false },
            title = { Text("Tambah Jadwal Mirroring") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nama Jadwal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = String.format(Locale.US, "Jam Mulai: %02d:%02d", hour, minute),
                        style = MonoTelemetryStyle,
                        color = ElectricCyan
                    )
                    Slider(
                        value = hour.toFloat(),
                        onValueChange = { hour = it.roundToInt() },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                    Slider(
                        value = (minute / 5).toFloat(),
                        onValueChange = { minute = it.roundToInt() * 5 },
                        valueRange = 0f..11f,
                        steps = 10
                    )
                    Text(
                        text = "Durasi: $durationMin menit",
                        style = MonoTelemetryStyle
                    )
                    Slider(
                        value = durationMin.toFloat(),
                        onValueChange = { durationMin = ((it / 15f).roundToInt() * 15).coerceIn(15, 240) },
                        valueRange = 15f..240f
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Setiap Hari", "Senin–Jumat", "Akhir Pekan").forEach { d ->
                            FilterChip(
                                selected = daysSummary == d,
                                onClick = { daysSummary = d },
                                label = { Text(d) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Stop saat selesai", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = autoStop, onCheckedChange = { autoStop = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddSchedule(title, hour, minute, durationMin, daysSummary, selectedProfileId, autoStop)
                    showAddScheduleDialog = false
                }) {
                    Text("Simpan Jadwal")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddScheduleDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
