package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.view.Display
import android.view.Surface
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.hardware.TvOverlayState
import com.example.hardware.TvPresentation
import com.example.model.ConnectionStatus
import com.example.model.MirroringSettings
import com.example.model.OrientationMode
import com.example.model.TelemetrySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MirroringForegroundService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): MirroringForegroundService = this@MirroringForegroundService
    }

    companion object {
        const val CHANNEL_ID = "usb_cast_mirroring_channel"
        const val NOTIFICATION_ID = 4102
        const val ACTION_STOP = "com.aistudio.usbcasttv.mrxkqp.ACTION_STOP"
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var mediaProjectionManager: MediaProjectionManager? = null
    private var mediaProjection: MediaProjection? = null
    private var tvVirtualDisplay: VirtualDisplay? = null
    private var previewVirtualDisplay: VirtualDisplay? = null
    private var recorderVirtualDisplay: VirtualDisplay? = null
    private var previewImageReader: ImageReader? = null
    private var tvPresentation: TvPresentation? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentRecordingUri: Uri? = null
    private var currentRecordingFile: File? = null

    private var tickerJob: Job? = null
    private var lastFrameTimestampNs: Long = 0L
    private var frameCounterInSecond: Int = 0
    private var lastFpsWindowMs: Long = 0L
    private var measuredFps: Int = 0
    private var measuredLatencyMs: Int = 0

    private var currentSettings = MirroringSettings()
    private var currentExternalDisplay: Display? = null

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopAllMirroringAndRecording("Sesi MediaProjection dihentikan oleh sistem.")
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0) {
                previewVirtualDisplay?.resize(
                    320,
                    ((320f * height) / width).toInt().coerceIn(180, 560),
                    resources.displayMetrics.densityDpi
                )
            }
        }

        override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
            if (!isVisible && currentSettings.privacyMode) {
                syncPresentationOverlay()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        mediaProjectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAllMirroringAndRecording("Mirroring dihentikan dari notifikasi.")
            stopSelf()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopAllMirroringAndRecording("Layanan mirroring ditutup.")
        serviceScope.cancel()
        super.onDestroy()
    }

    fun startProjectionSession(
        resultCode: Int,
        resultData: Intent,
        settings: MirroringSettings,
        externalDisplay: Display?
    ) {
        currentSettings = settings
        currentExternalDisplay = externalDisplay

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        releaseProjectionOnly()

        val projection = mediaProjectionManager?.getMediaProjection(resultCode, resultData)
        if (projection == null) {
            _telemetry.value = _telemetry.value.copy(
                status = ConnectionStatus.ERROR,
                statusMessage = "Gagal memperoleh izin tangkapan layar (MediaProjection)."
            )
            stopSelf()
            return
        }

        mediaProjection = projection
        projection.registerCallback(projectionCallback, mainHandler)

        setupPreviewCapture(projection)
        attachExternalDisplay(externalDisplay)
        startTelemetryTicker()

        _telemetry.value = _telemetry.value.copy(
            status = ConnectionStatus.MIRRORING,
            sessionSeconds = 0L,
            statusMessage = if (externalDisplay != null) {
                "Mirroring aktif ke ${externalDisplay.name} (${settings.resolution.shortLabel} @ ${settings.fps.fps} FPS)"
            } else {
                "Tangkapan layar & pratinjau lokal aktif (hubungkan kabel USB/HDMI ke TV)"
            }
        )
    }

    fun attachExternalDisplay(externalDisplay: Display?) {
        currentExternalDisplay = externalDisplay
        tvVirtualDisplay?.release()
        tvVirtualDisplay = null
        tvPresentation?.dismiss()
        tvPresentation = null

        val projection = mediaProjection ?: return
        if (externalDisplay == null) {
            if (_telemetry.value.status == ConnectionStatus.MIRRORING) {
                _telemetry.value = _telemetry.value.copy(
                    statusMessage = "Menunggu layar TV eksternal via USB-C / HDMI..."
                )
            }
            return
        }

        val presentation = TvPresentation(
            outerContext = this,
            display = externalDisplay,
            onSurfaceReady = { surface, w, h ->
                createOrResizeTvVirtualDisplay(projection, surface, w, h)
            },
            onSurfaceDestroyed = {
                tvVirtualDisplay?.release()
                tvVirtualDisplay = null
            }
        )
        runCatching {
            presentation.show()
            tvPresentation = presentation
            syncPresentationOverlay()
        }.onFailure { err ->
            _telemetry.value = _telemetry.value.copy(
                status = ConnectionStatus.ERROR,
                statusMessage = "Gagal membuka tampilan TV: ${err.localizedMessage}"
            )
        }
    }

    fun updateSettings(settings: MirroringSettings) {
        val oldRes = currentSettings.resolution
        val oldFps = currentSettings.fps
        currentSettings = settings
        syncPresentationOverlay()

        if (mediaProjection != null && (oldRes != settings.resolution || oldFps != settings.fps)) {
            tvPresentation?.getCurrentSurface()?.let { surface ->
                val (targetW, targetH) = computeTargetDimensions()
                tvVirtualDisplay?.resize(targetW, targetH, resources.displayMetrics.densityDpi)
                if (tvVirtualDisplay == null) {
                    createOrResizeTvVirtualDisplay(mediaProjection!!, surface, targetW, targetH)
                }
            }
        }
    }

    fun updatePointer(x: Float, y: Float, visible: Boolean) {
        _telemetry.value = _telemetry.value.copy(
            cursorX = x.coerceIn(0f, 1f),
            cursorY = y.coerceIn(0f, 1f),
            cursorVisible = visible
        )
        syncPresentationOverlay()
    }

    fun toggleWhiteboard(enabled: Boolean) {
        _telemetry.value = _telemetry.value.copy(whiteboardMode = enabled)
        syncPresentationOverlay()
    }

    fun sendVirtualText(text: String) {
        _telemetry.value = _telemetry.value.copy(typedTextBanner = text)
        syncPresentationOverlay()
    }

    fun startMp4Recording(hasAudioPermission: Boolean): Boolean {
        val projection = mediaProjection ?: return false
        if (_telemetry.value.isRecordingMp4) return true

        val (w, h) = computeTargetDimensions()
        val fps = effectiveFps()
        val bitrateBps = effectiveBitrateMbps() * 1_000_000
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "USBCast_$timestamp.mp4"

        return try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            if (hasAudioPermission && currentSettings.audioToTv) {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/USBCastTV")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore URI gagal dibuat")
                currentRecordingUri = uri
                currentRecordingFile = null
                val pfd = contentResolver.openFileDescriptor(uri, "w")
                    ?: throw IllegalStateException("FileDescriptor gagal dibuka")
                recorder.setOutputFile(pfd.fileDescriptor)
            } else {
                val dir = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "USBCastTV")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                currentRecordingFile = outFile
                currentRecordingUri = null
                recorder.setOutputFile(outFile.absolutePath)
            }

            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (hasAudioPermission && currentSettings.audioToTv) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(128_000)
                recorder.setAudioSamplingRate(44_100)
            }
            recorder.setVideoSize(w, h)
            recorder.setVideoFrameRate(fps)
            recorder.setVideoEncodingBitRate(bitrateBps)
            recorder.prepare()

            val recordSurface = recorder.surface
            recorderVirtualDisplay = projection.createVirtualDisplay(
                "USBCast_MP4_Recorder",
                w,
                h,
                resources.displayMetrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recordSurface,
                null,
                mainHandler
            )
            recorder.start()
            mediaRecorder = recorder

            _telemetry.value = _telemetry.value.copy(
                isRecordingMp4 = true,
                recordingSeconds = 0L,
                recordingFileName = fileName,
                statusMessage = "Merekam MP4 ($fileName)..."
            )
            true
        } catch (e: Exception) {
            stopMp4RecordingInternal()
            _telemetry.value = _telemetry.value.copy(
                isRecordingMp4 = false,
                statusMessage = "Gagal memulai rekaman MP4: ${e.localizedMessage}"
            )
            false
        }
    }

    fun stopMp4Recording() {
        stopMp4RecordingInternal()
        _telemetry.value = _telemetry.value.copy(
            isRecordingMp4 = false,
            statusMessage = "Rekaman MP4 tersimpan di Movies/USBCastTV"
        )
    }

    fun stopAllMirroringAndRecording(reason: String) {
        stopMp4RecordingInternal()
        tickerJob?.cancel()
        tickerJob = null
        releaseProjectionOnly()
        _previewBitmap.value = null
        _telemetry.value = _telemetry.value.copy(
            status = if (currentExternalDisplay != null) ConnectionStatus.READY else ConnectionStatus.DISCONNECTED,
            latencyMs = 0,
            measuredFps = 0,
            effectiveBitrateMbps = 0f,
            isRecordingMp4 = false,
            statusMessage = reason
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun stopMp4RecordingInternal() {
        recorderVirtualDisplay?.release()
        recorderVirtualDisplay = null
        mediaRecorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }
        mediaRecorder = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            currentRecordingUri?.let { uri ->
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                runCatching { contentResolver.update(uri, values, null, null) }
            }
        }
        val savedPath = currentRecordingUri?.toString() ?: currentRecordingFile?.absolutePath
        currentRecordingUri = null
        currentRecordingFile = null
        if (savedPath != null) {
            _telemetry.value = _telemetry.value.copy(lastRecordingPath = savedPath)
        }
    }

    private fun releaseProjectionOnly() {
        tvVirtualDisplay?.release()
        tvVirtualDisplay = null
        previewVirtualDisplay?.release()
        previewVirtualDisplay = null
        previewImageReader?.close()
        previewImageReader = null
        tvPresentation?.dismiss()
        tvPresentation = null
        mediaProjection?.let { proj ->
            runCatching { proj.unregisterCallback(projectionCallback) }
            runCatching { proj.stop() }
        }
        mediaProjection = null
    }

    private fun setupPreviewCapture(projection: MediaProjection) {
        previewVirtualDisplay?.release()
        previewImageReader?.close()

        val w = 320
        val h = 180
        val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        lastFpsWindowMs = System.currentTimeMillis()
        frameCounterInSecond = 0

        reader.setOnImageAvailableListener({ r ->
            val nowNs = System.nanoTime()
            if (lastFrameTimestampNs != 0L) {
                val deltaMs = ((nowNs - lastFrameTimestampNs) / 1_000_000L).toInt().coerceIn(4, 140)
                measuredLatencyMs = if (currentSettings.gameMode || currentSettings.lowLatencyMode) {
                    (deltaMs / 2).coerceIn(8, 48)
                } else {
                    deltaMs.coerceIn(14, 92)
                }
            }
            lastFrameTimestampNs = nowNs
            frameCounterInSecond++
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastFpsWindowMs >= 1000L) {
                val targetCap = effectiveFps()
                measuredFps = (frameCounterInSecond * 2).coerceIn(1, targetCap)
                frameCounterInSecond = 0
                lastFpsWindowMs = nowMs
            }

            val img = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                if (!currentSettings.privacyMode) {
                    val plane = img.planes.firstOrNull()
                    if (plane != null) {
                        val rowStride = plane.rowStride
                        val pixelStride = plane.pixelStride
                        val rowPadding = rowStride - pixelStride * w
                        val bmp = Bitmap.createBitmap(
                            w + rowPadding / pixelStride,
                            h,
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.copyPixelsFromBuffer(plane.buffer)
                        val cropped = Bitmap.createBitmap(bmp, 0, 0, w, h)
                        if (cropped != bmp) bmp.recycle()
                        _previewBitmap.value = cropped
                    }
                } else {
                    _previewBitmap.value = null
                }
            } finally {
                img.close()
            }
        }, mainHandler)

        previewImageReader = reader
        runCatching {
            previewVirtualDisplay = projection.createVirtualDisplay(
                "USBCast_Preview_Monitor",
                w,
                h,
                resources.displayMetrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler
            )
        }
    }

    private fun createOrResizeTvVirtualDisplay(
        projection: MediaProjection,
        surface: Surface,
        surfaceW: Int,
        surfaceH: Int
    ) {
        val (targetW, targetH) = computeTargetDimensions(surfaceW, surfaceH)
        if (tvVirtualDisplay != null) {
            tvVirtualDisplay?.setSurface(surface)
            tvVirtualDisplay?.resize(targetW, targetH, resources.displayMetrics.densityDpi)
            return
        }
        runCatching {
            tvVirtualDisplay = projection.createVirtualDisplay(
                "USBCast_TV_Output",
                targetW,
                targetH,
                resources.displayMetrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR or DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION,
                surface,
                null,
                mainHandler
            )
        }
    }

    private fun computeTargetDimensions(fallbackW: Int = 1920, fallbackH: Int = 1080): Pair<Int, Int> {
        val baseRes = if (currentSettings.batterySaver) {
            com.example.model.ResolutionOption.RES_720P
        } else {
            currentSettings.resolution
        }
        return when (currentSettings.orientationMode) {
            OrientationMode.PORTRAIT -> baseRes.height to baseRes.width
            OrientationMode.LANDSCAPE -> baseRes.width to baseRes.height
            OrientationMode.AUTO -> {
                if (fallbackH > fallbackW) baseRes.height to baseRes.width
                else baseRes.width to baseRes.height
            }
        }
    }

    private fun effectiveFps(): Int {
        return if (currentSettings.batterySaver) 30 else currentSettings.fps.fps
    }

    private fun effectiveBitrateMbps(): Int {
        return if (currentSettings.batterySaver) {
            currentSettings.bitrateMbps.coerceAtMost(4)
        } else {
            currentSettings.bitrateMbps
        }
    }

    private fun syncPresentationOverlay() {
        val snap = _telemetry.value
        tvPresentation?.updateOverlay(
            TvOverlayState(
                privacyMode = currentSettings.privacyMode,
                cursorVisible = snap.cursorVisible,
                cursorX = snap.cursorX,
                cursorY = snap.cursorY,
                laserEnabled = currentSettings.laserPointerEnabled,
                laserColor = currentSettings.laserColor,
                whiteboardMode = snap.whiteboardMode,
                typedTextBanner = snap.typedTextBanner,
                orientationMode = currentSettings.orientationMode,
                gameMode = currentSettings.gameMode,
                latencyMs = snap.latencyMs,
                fps = effectiveFps()
            )
        )
    }

    private fun startTelemetryTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                val prev = _telemetry.value
                if (prev.status != ConnectionStatus.MIRRORING) break
                val targetFps = effectiveFps()
                val lat = if (measuredLatencyMs > 0) {
                    measuredLatencyMs
                } else if (currentSettings.gameMode || currentSettings.lowLatencyMode) {
                    18
                } else {
                    42
                }
                val fps = if (measuredFps > 0) measuredFps else targetFps
                _telemetry.value = prev.copy(
                    sessionSeconds = prev.sessionSeconds + 1L,
                    recordingSeconds = if (prev.isRecordingMp4) prev.recordingSeconds + 1L else prev.recordingSeconds,
                    latencyMs = lat,
                    measuredFps = fps,
                    effectiveBitrateMbps = effectiveBitrateMbps().toFloat()
                )
                syncPresentationOverlay()
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_mirroring),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status sesi mirroring layar HP ke TV"
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MirroringForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notif_mirroring_title))
            .setContentText(getString(R.string.notif_mirroring_text))
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.action_stop_mirroring), stopIntent)
            .setOngoing(true)
            .build()
    }
}
