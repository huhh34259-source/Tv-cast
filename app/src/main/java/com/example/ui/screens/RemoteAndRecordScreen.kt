package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CoPresent
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ConnectionStatus
import com.example.model.LaserColor
import com.example.model.MirroringSettings
import com.example.model.RecordingClip
import com.example.model.TelemetrySnapshot
import com.example.ui.components.ConsoleCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoTelemetryLargeStyle
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.SignalEmerald
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteAndRecordScreen(
    settings: MirroringSettings,
    telemetry: TelemetrySnapshot,
    recordedClips: List<RecordingClip>,
    onMovePointerDelta: (Float, Float) -> Unit,
    onSetPointerAbsolute: (Float, Float) -> Unit,
    onMouseClick: (Boolean) -> Unit,
    onSendKeyboardText: (String) -> Unit,
    onAdjustVolume: (Boolean) -> Unit,
    onToggleLaser: (Boolean) -> Unit,
    onSelectLaserColor: (LaserColor) -> Unit,
    onSetTouchpadSensitivity: (Float) -> Unit,
    onToggleWhiteboard: (Boolean) -> Unit,
    onToggleMp4Recording: () -> Unit,
    onRefreshRecordings: () -> Unit,
    onPlayClip: (RecordingClip) -> Unit,
    onShareClip: (RecordingClip) -> Unit,
    onDispatchLocalKey: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var virtualText by remember { mutableStateOf(telemetry.typedTextBanner) }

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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Kontrol TV, Presentasi & Rekam",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    val tabs = listOf("Touchpad", "Laser", "Rekam MP4")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                                modifier = Modifier.testTag("remote_subtab_$index")
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                // Touchpad Mouse + Virtual Keyboard
                item {
                    ConsoleCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mouse,
                                    contentDescription = "Touchpad Mouse TV",
                                    tint = ElectricCyan
                                )
                                Text(
                                    text = "Touchpad Mouse TV",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "X:${(telemetry.cursorX * 100).roundToInt()}% Y:${(telemetry.cursorY * 100).roundToInt()}%",
                                style = MonoTelemetryStyle,
                                color = ElectricCyan
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // Interactive Touchpad Surface
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            Color(0xFF1A2947),
                                            Color(0xFF0A1120)
                                        )
                                    )
                                )
                                .pointerInput(settings.touchpadSensitivity) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val dx = dragAmount.x / size.width.coerceAtLeast(1)
                                        val dy = dragAmount.y / size.height.coerceAtLeast(1)
                                        onMovePointerDelta(dx, dy)
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            val nx = offset.x / size.width.coerceAtLeast(1)
                                            val ny = offset.y / size.height.coerceAtLeast(1)
                                            onSetPointerAbsolute(nx, ny)
                                            onMouseClick(false)
                                        }
                                    )
                                }
                                .testTag("touchpad_surface")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Subtle technical grid
                                val stepX = size.width / 6f
                                val stepY = size.height / 4f
                                val gridColor = Color(0xFF283B63).copy(alpha = 0.45f)
                                for (i in 1..5) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(stepX * i, 0f),
                                        end = Offset(stepX * i, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                                for (j in 1..3) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, stepY * j),
                                        end = Offset(size.width, stepY * j),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                                val cx = telemetry.cursorX.coerceIn(0f, 1f) * size.width
                                val cy = telemetry.cursorY.coerceIn(0f, 1f) * size.height
                                drawCircle(
                                    color = ElectricCyan.copy(alpha = 0.25f),
                                    radius = 22.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = ElectricCyan,
                                    radius = 7.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                            Text(
                                text = "Geser untuk gerakkan kursor • Ketuk untuk klik kiri",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onMouseClick(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("mouse_left_click_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Klik Kiri")
                            }
                            OutlinedButton(
                                onClick = { onMouseClick(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("mouse_right_click_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Klik Kanan")
                            }
                        }
                    }
                }

                // Virtual Keyboard & D-Pad
                item {
                    ConsoleCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "Keyboard Virtual",
                                tint = ElectricCyan
                            )
                            Text(
                                text = "Keyboard Virtual & Navigasi TV",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = virtualText,
                            onValueChange = { virtualText = it },
                            label = { Text("Ketik teks untuk tampil di TV") },
                            placeholder = { Text("Contoh: Buka slide berikutnya...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSendKeyboardText(virtualText) }),
                            trailingIcon = {
                                Row {
                                    if (virtualText.isNotEmpty()) {
                                        IconButton(onClick = {
                                            virtualText = ""
                                            onSendKeyboardText("")
                                        }) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Hapus teks TV")
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSendKeyboardText(virtualText) },
                                        modifier = Modifier.testTag("send_virtual_text_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim teks ke TV")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("virtual_keyboard_input"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(Modifier.height(12.dp))

                        // Quick Virtual Keys & D-Pad
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_DPAD_UP) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Atas")
                            }
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_DPAD_DOWN) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Bawah")
                            }
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_DPAD_LEFT) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kiri")
                            }
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_DPAD_RIGHT) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Kanan")
                            }
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_ENTER) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = "Enter")
                                Spacer(Modifier.width(4.dp))
                                Text("Enter")
                            }
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_DEL) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Hapus")
                            }
                            OutlinedButton(
                                onClick = { onDispatchLocalKey(KeyEvent.KEYCODE_HOME) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = "Beranda")
                            }
                            OutlinedButton(
                                onClick = { onAdjustVolume(false) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Turun")
                            }
                            OutlinedButton(
                                onClick = { onAdjustVolume(true) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Naik")
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // Mode Presentasi (Pointer Laser)
                item {
                    ConsoleCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CoPresent,
                                    contentDescription = "Mode Presentasi Pointer Laser",
                                    tint = CrimsonLaser
                                )
                                Column {
                                    Text(
                                        text = "Mode Presentasi (Pointer Laser)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Sorot area penting langsung di layar TV",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.laserPointerEnabled,
                                onCheckedChange = onToggleLaser,
                                modifier = Modifier.testTag("laser_pointer_switch")
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Laser color picker
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LaserColor.entries.forEach { colorOption ->
                                val swatch = Color(colorOption.argb)
                                FilterChip(
                                    selected = settings.laserColor == colorOption,
                                    onClick = { onSelectLaserColor(colorOption) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                        )
                                    },
                                    label = { Text(colorOption.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Interactive Laser Pad
                        val activeLaserColor = Color(settings.laserColor.argb)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0A1120))
                                .pointerInput(settings.touchpadSensitivity) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        if (!settings.laserPointerEnabled) onToggleLaser(true)
                                        val dx = dragAmount.x / size.width.coerceAtLeast(1)
                                        val dy = dragAmount.y / size.height.coerceAtLeast(1)
                                        onMovePointerDelta(dx, dy)
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        if (!settings.laserPointerEnabled) onToggleLaser(true)
                                        onSetPointerAbsolute(
                                            offset.x / size.width.coerceAtLeast(1),
                                            offset.y / size.height.coerceAtLeast(1)
                                        )
                                    }
                                }
                                .testTag("laser_pad_surface")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = telemetry.cursorX.coerceIn(0f, 1f) * size.width
                                val cy = telemetry.cursorY.coerceIn(0f, 1f) * size.height
                                drawCircle(
                                    color = activeLaserColor.copy(alpha = 0.28f),
                                    radius = 28.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = activeLaserColor,
                                    radius = 10.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 4.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                            Text(
                                text = "Sentuh & geser untuk mengarahkan titik laser di TV",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Layar Papan Presentasi TV",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Tampilkan kanvas gelap bersih di TV untuk presentasi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = telemetry.whiteboardMode,
                                onCheckedChange = onToggleWhiteboard,
                                modifier = Modifier.testTag("whiteboard_switch")
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Sensitivitas Kursor (${String.format("%.1fx", settings.touchpadSensitivity)})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = settings.touchpadSensitivity,
                            onValueChange = onSetTouchpadSensitivity,
                            valueRange = 0.6f..2.5f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // Rekam Layar ke MP4 + Galeri Rekaman
                item {
                    ConsoleCard(
                        borderColor = if (telemetry.isRecordingMp4) CrimsonLaser else MaterialTheme.colorScheme.outlineVariant
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "Rekam Layar ke MP4",
                                    tint = CrimsonLaser
                                )
                                Column {
                                    Text(
                                        text = "Rekam Layar ke MP4",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${settings.resolution.shortLabel} • ${settings.fps.fps} FPS • ${settings.bitrateMbps} Mbps H.264",
                                        style = MonoTelemetryStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = formatDuration(telemetry.recordingSeconds),
                                style = MonoTelemetryLargeStyle,
                                color = if (telemetry.isRecordingMp4) CrimsonLaser else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = onToggleMp4Recording,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("mp4_record_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (telemetry.isRecordingMp4) CrimsonLaser else ElectricCyan,
                                contentColor = if (telemetry.isRecordingMp4) Color.White else Color(0xFF080D1A)
                            )
                        ) {
                            Icon(
                                imageVector = if (telemetry.isRecordingMp4) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (telemetry.isRecordingMp4) "Hentikan & Simpan MP4" else "Mulai Rekam MP4",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (telemetry.status != ConnectionStatus.MIRRORING) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Catatan: Mulai sesi Mirroring di tab Beranda terlebih dahulu agar tangkapan layar aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daftar Rekaman MP4 (${recordedClips.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = onRefreshRecordings) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang daftar rekaman")
                        }
                    }
                }

                if (recordedClips.isEmpty()) {
                    item {
                        ConsoleCard {
                            Text(
                                text = "Belum ada rekaman MP4 di folder Movies/USBCastTV.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(recordedClips, key = { it.id }) { clip ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = clip.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatBytes(clip.sizeBytes),
                                        style = MonoTelemetryStyle,
                                        color = SignalEmerald
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onPlayClip(clip) }) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Putar video MP4",
                                            tint = ElectricCyan
                                        )
                                    }
                                    IconButton(onClick = { onShareClip(clip) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "Bagikan video MP4"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
