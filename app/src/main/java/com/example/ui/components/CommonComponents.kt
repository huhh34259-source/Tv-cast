package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectionStatus
import com.example.model.MirroringSettings
import com.example.model.OrientationMode
import com.example.model.TelemetrySnapshot
import com.example.ui.theme.AmberVolt
import com.example.ui.theme.CrimsonLaser
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.SignalEmerald
import java.util.Locale

enum class NavRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Beranda", Icons.Filled.Cast, Icons.Outlined.Cast),
    REMOTE_RECORD("remote_record", "Kontrol", Icons.Filled.Gamepad, Icons.Outlined.Gamepad),
    PROFILES("profiles", "Profil", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    SETTINGS_GUIDE("settings_guide", "Kabel", Icons.Filled.Cable, Icons.Outlined.Cable)
}

@Composable
fun ConsoleCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPulseBadge(
    status: ConnectionStatus,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when (status) {
            ConnectionStatus.MIRRORING -> SignalEmerald
            ConnectionStatus.READY -> ElectricCyan
            ConnectionStatus.RECONNECTING -> AmberVolt
            ConnectionStatus.DISCONNECTED -> AmberVolt
            ConnectionStatus.ERROR -> CrimsonLaser
        },
        label = "statusColor"
    )
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (status == ConnectionStatus.MIRRORING || status == ConnectionStatus.RECONNECTING) {
                            dotColor.copy(alpha = alpha)
                        } else {
                            dotColor
                        }
                    )
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelLarge,
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TelemetryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MonoTelemetryStyle,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiveScreenPreviewMonitor(
    bitmap: Bitmap?,
    telemetry: TelemetrySnapshot,
    settings: MirroringSettings,
    modifier: Modifier = Modifier
) {
    val ratio = if (settings.orientationMode == OrientationMode.PORTRAIT) 9f / 16f else 16f / 9f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (settings.orientationMode == OrientationMode.PORTRAIT) {
                    Modifier.height(260.dp)
                } else {
                    Modifier.aspectRatio(ratio)
                }
            )
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF050914)),
        contentAlignment = Alignment.Center
    ) {
        when {
            settings.privacyMode -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Mode Privasi Aktif",
                        tint = ElectricCyan,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Mode Privasi Aktif",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Pratinjau & notifikasi sensitif disembunyikan dari layar TV",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            telemetry.whiteboardMode -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0B1426), Color(0xFF142442))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PAPAN PRESENTASI TV",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricCyan
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Gerakkan pointer laser dari tab Kontrol",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            bitmap != null && telemetry.status == ConnectionStatus.MIRRORING -> {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Preview layar mirroring langsung",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_usb_cast_hero),
                    contentDescription = stringResource(id = R.string.cd_hero_banner),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color(0xFF080D1A).copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (telemetry.status == ConnectionStatus.MIRRORING) {
                            "Output TV Aktif (${settings.resolution.shortLabel} @ ${settings.fps.fps} FPS)"
                        } else {
                            "Monitor Preview Layar"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = telemetry.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Overlay live cursor / laser pointer on preview monitor
        if ((telemetry.cursorVisible || settings.laserPointerEnabled) && !settings.privacyMode) {
            val laserArgb = Color(settings.laserColor.argb)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = telemetry.cursorX.coerceIn(0f, 1f) * size.width
                val cy = telemetry.cursorY.coerceIn(0f, 1f) * size.height
                if (settings.laserPointerEnabled) {
                    drawCircle(
                        color = laserArgb.copy(alpha = 0.35f),
                        radius = 18.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = laserArgb,
                        radius = 7.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                } else {
                    drawCircle(
                        color = Color.White,
                        radius = 5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        // Live REC badge if recording MP4
        if (telemetry.isRecordingMp4) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = RoundedCornerShape(50),
                color = CrimsonLaser
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Text(
                        text = "REC ${formatDuration(telemetry.recordingSeconds)}",
                        style = MonoTelemetryStyle,
                        color = Color.White
                    )
                }
            }
        }
    }
}

fun formatDuration(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
