package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.MirrorScheduleDao
import com.example.data.local.MirrorScheduleEntity
import com.example.data.local.TvProfileDao
import com.example.data.local.TvProfileEntity
import com.example.model.FpsOption
import com.example.model.LaserColor
import com.example.model.LaunchableAppInfo
import com.example.model.MirroringSettings
import com.example.model.OrientationMode
import com.example.model.RecordingClip
import com.example.model.ResolutionOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "usb_cast_settings")

class MirroringRepository(
    private val context: Context,
    private val tvProfileDao: TvProfileDao,
    private val mirrorScheduleDao: MirrorScheduleDao
) {
    private object Keys {
        val RESOLUTION = stringPreferencesKey("resolution")
        val FPS = intPreferencesKey("fps")
        val BITRATE_MBPS = intPreferencesKey("bitrate_mbps")
        val LOW_LATENCY = booleanPreferencesKey("low_latency")
        val GAME_MODE = booleanPreferencesKey("game_mode")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val AUDIO_TO_TV = booleanPreferencesKey("audio_to_tv")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val AUTO_STOP = booleanPreferencesKey("auto_stop")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val ORIENTATION = stringPreferencesKey("orientation")
        val LASER_ENABLED = booleanPreferencesKey("laser_enabled")
        val LASER_COLOR = stringPreferencesKey("laser_color")
        val TOUCHPAD_SENSITIVITY = floatPreferencesKey("touchpad_sensitivity")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val APP_MIRROR_PKG = stringPreferencesKey("app_mirror_pkg")
        val APP_MIRROR_LABEL = stringPreferencesKey("app_mirror_label")
    }

    val settingsFlow: Flow<MirroringSettings> = context.settingsDataStore.data.map { prefs ->
        MirroringSettings(
            resolution = prefs[Keys.RESOLUTION]?.let { name ->
                ResolutionOption.entries.firstOrNull { it.name == name }
            } ?: ResolutionOption.RES_1080P,
            fps = if (prefs[Keys.FPS] == 30) FpsOption.FPS_30 else FpsOption.FPS_60,
            bitrateMbps = prefs[Keys.BITRATE_MBPS] ?: 12,
            lowLatencyMode = prefs[Keys.LOW_LATENCY] ?: true,
            gameMode = prefs[Keys.GAME_MODE] ?: false,
            batterySaver = prefs[Keys.BATTERY_SAVER] ?: false,
            audioToTv = prefs[Keys.AUDIO_TO_TV] ?: true,
            privacyMode = prefs[Keys.PRIVACY_MODE] ?: false,
            autoStopOnDisconnect = prefs[Keys.AUTO_STOP] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            orientationMode = prefs[Keys.ORIENTATION]?.let { name ->
                OrientationMode.entries.firstOrNull { it.name == name }
            } ?: OrientationMode.AUTO,
            laserPointerEnabled = prefs[Keys.LASER_ENABLED] ?: false,
            laserColor = prefs[Keys.LASER_COLOR]?.let { name ->
                LaserColor.entries.firstOrNull { it.name == name }
            } ?: LaserColor.CRIMSON,
            touchpadSensitivity = prefs[Keys.TOUCHPAD_SENSITIVITY] ?: 1.4f,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            appMirrorPackage = prefs[Keys.APP_MIRROR_PKG],
            appMirrorLabel = prefs[Keys.APP_MIRROR_LABEL]
        )
    }

    val tvProfilesFlow: Flow<List<TvProfileEntity>> = tvProfileDao.observeProfiles()
    val schedulesFlow: Flow<List<MirrorScheduleEntity>> = mirrorScheduleDao.observeSchedules()

    suspend fun updateSettings(transform: (MirroringSettings) -> MirroringSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = MirroringSettings(
                resolution = prefs[Keys.RESOLUTION]?.let { n -> ResolutionOption.entries.firstOrNull { it.name == n } } ?: ResolutionOption.RES_1080P,
                fps = if (prefs[Keys.FPS] == 30) FpsOption.FPS_30 else FpsOption.FPS_60,
                bitrateMbps = prefs[Keys.BITRATE_MBPS] ?: 12,
                lowLatencyMode = prefs[Keys.LOW_LATENCY] ?: true,
                gameMode = prefs[Keys.GAME_MODE] ?: false,
                batterySaver = prefs[Keys.BATTERY_SAVER] ?: false,
                audioToTv = prefs[Keys.AUDIO_TO_TV] ?: true,
                privacyMode = prefs[Keys.PRIVACY_MODE] ?: false,
                autoStopOnDisconnect = prefs[Keys.AUTO_STOP] ?: true,
                autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
                orientationMode = prefs[Keys.ORIENTATION]?.let { n -> OrientationMode.entries.firstOrNull { it.name == n } } ?: OrientationMode.AUTO,
                laserPointerEnabled = prefs[Keys.LASER_ENABLED] ?: false,
                laserColor = prefs[Keys.LASER_COLOR]?.let { n -> LaserColor.entries.firstOrNull { it.name == n } } ?: LaserColor.CRIMSON,
                touchpadSensitivity = prefs[Keys.TOUCHPAD_SENSITIVITY] ?: 1.4f,
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
                appMirrorPackage = prefs[Keys.APP_MIRROR_PKG],
                appMirrorLabel = prefs[Keys.APP_MIRROR_LABEL]
            )
            val updated = transform(current)
            prefs[Keys.RESOLUTION] = updated.resolution.name
            prefs[Keys.FPS] = updated.fps.fps
            prefs[Keys.BITRATE_MBPS] = updated.bitrateMbps.coerceIn(2, 24)
            prefs[Keys.LOW_LATENCY] = updated.lowLatencyMode
            prefs[Keys.GAME_MODE] = updated.gameMode
            prefs[Keys.BATTERY_SAVER] = updated.batterySaver
            prefs[Keys.AUDIO_TO_TV] = updated.audioToTv
            prefs[Keys.PRIVACY_MODE] = updated.privacyMode
            prefs[Keys.AUTO_STOP] = updated.autoStopOnDisconnect
            prefs[Keys.AUTO_RECONNECT] = updated.autoReconnect
            prefs[Keys.ORIENTATION] = updated.orientationMode.name
            prefs[Keys.LASER_ENABLED] = updated.laserPointerEnabled
            prefs[Keys.LASER_COLOR] = updated.laserColor.name
            prefs[Keys.TOUCHPAD_SENSITIVITY] = updated.touchpadSensitivity
            prefs[Keys.DARK_THEME] = updated.darkTheme
            if (updated.appMirrorPackage != null) {
                prefs[Keys.APP_MIRROR_PKG] = updated.appMirrorPackage
            } else {
                prefs.remove(Keys.APP_MIRROR_PKG)
            }
            if (updated.appMirrorLabel != null) {
                prefs[Keys.APP_MIRROR_LABEL] = updated.appMirrorLabel
            } else {
                prefs.remove(Keys.APP_MIRROR_LABEL)
            }
        }
    }

    suspend fun saveTvProfile(profile: TvProfileEntity): Long = tvProfileDao.insertProfile(profile)

    suspend fun deleteTvProfile(id: Long) = tvProfileDao.deleteProfileById(id)

    suspend fun applyTvProfile(profile: TvProfileEntity) {
        tvProfileDao.touchProfile(profile.id)
        updateSettings { current ->
            current.copy(
                resolution = ResolutionOption.entries.firstOrNull { it.name == profile.resolutionName }
                    ?: ResolutionOption.RES_1080P,
                fps = if (profile.fpsValue == 30) FpsOption.FPS_30 else FpsOption.FPS_60,
                bitrateMbps = profile.bitrateMbps,
                orientationMode = OrientationMode.entries.firstOrNull { it.name == profile.orientationName }
                    ?: OrientationMode.AUTO,
                lowLatencyMode = profile.lowLatencyMode,
                gameMode = profile.gameMode,
                audioToTv = profile.audioToTv,
                batterySaver = profile.batterySaver,
                autoReconnect = profile.autoReconnect
            )
        }
    }

    suspend fun saveSchedule(schedule: MirrorScheduleEntity): Long = mirrorScheduleDao.insertSchedule(schedule)

    suspend fun toggleSchedule(id: Long, enabled: Boolean) = mirrorScheduleDao.setScheduleEnabled(id, enabled)

    suspend fun deleteSchedule(id: Long) = mirrorScheduleDao.deleteScheduleById(id)

    suspend fun loadLaunchableApps(): List<LaunchableAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, 0)
        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                LaunchableAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun loadRecordedClips(): List<RecordingClip> = withContext(Dispatchers.IO) {
        val clips = mutableListOf<RecordingClip>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.RELATIVE_PATH
            )
            val selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf("%USBCastTV%")
            val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
            runCatching {
                context.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        clips.add(
                            RecordingClip(
                                id = id.toString(),
                                name = cursor.getString(nameCol) ?: "USBCast_Clip.mp4",
                                uriString = contentUri.toString(),
                                sizeBytes = cursor.getLong(sizeCol),
                                dateAddedSec = cursor.getLong(dateCol),
                                durationMs = cursor.getLong(durCol)
                            )
                        )
                    }
                }
            }
        }
        // Also check app-specific Movies/USBCastTV directory (used on API < 29 or fallback)
        val localDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "USBCastTV")
        if (localDir.exists() && localDir.isDirectory) {
            localDir.listFiles()
                ?.filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) && it.length() > 0 }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { file ->
                    clips.add(
                        RecordingClip(
                            id = file.absolutePath,
                            name = file.name,
                            uriString = file.absolutePath,
                            sizeBytes = file.length(),
                            dateAddedSec = file.lastModified() / 1000L,
                            durationMs = 0L
                        )
                    )
                }
        }
        clips
    }
}
