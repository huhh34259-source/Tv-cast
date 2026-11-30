package com.example.hardware

import android.app.Presentation
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.Gravity
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import com.example.model.LaserColor
import com.example.model.OrientationMode

data class TvOverlayState(
    val privacyMode: Boolean = false,
    val cursorVisible: Boolean = false,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val laserEnabled: Boolean = false,
    val laserColor: LaserColor = LaserColor.CRIMSON,
    val whiteboardMode: Boolean = false,
    val typedTextBanner: String = "",
    val orientationMode: OrientationMode = OrientationMode.AUTO,
    val gameMode: Boolean = false,
    val latencyMs: Int = 0,
    val fps: Int = 60
)

class TvPresentation(
    outerContext: Context,
    display: Display,
    private val onSurfaceReady: (Surface, Int, Int) -> Unit,
    private val onSurfaceDestroyed: () -> Unit
) : Presentation(outerContext, display) {

    private lateinit var surfaceView: SurfaceView
    private lateinit var overlayView: TvOverlayView

    private var surfaceWidth = 1920
    private var surfaceHeight = 1080

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
        }

        surfaceView = SurfaceView(context).apply {
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    val frame = holder.surfaceFrame
                    surfaceWidth = if (frame.width() > 0) frame.width() else 1920
                    surfaceHeight = if (frame.height() > 0) frame.height() else 1080
                    onSurfaceReady(holder.surface, surfaceWidth, surfaceHeight)
                }

                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                    surfaceWidth = width.coerceAtLeast(1)
                    surfaceHeight = height.coerceAtLeast(1)
                    onSurfaceReady(holder.surface, surfaceWidth, surfaceHeight)
                }

                override fun surfaceDestroyed(holder: SurfaceHolder) {
                    onSurfaceDestroyed()
                }
            })
        }

        overlayView = TvOverlayView(context)

        root.addView(
            surfaceView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        )
        root.addView(
            overlayView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
    }

    fun updateOverlay(state: TvOverlayState) {
        if (!::overlayView.isInitialized) return
        overlayView.updateState(state)
        if (::surfaceView.isInitialized) {
            surfaceView.visibility = if (state.privacyMode || state.whiteboardMode) {
                View.INVISIBLE
            } else {
                View.VISIBLE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    val targetRate = state.fps.toFloat()
                    surfaceView.holder.surface?.setFrameRate(
                        targetRate,
                        Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                    )
                }
            }
        }
    }

    fun getCurrentSurface(): Surface? {
        return if (::surfaceView.isInitialized && surfaceView.holder.surface.isValid) {
            surfaceView.holder.surface
        } else null
    }
}

private class TvOverlayView(context: Context) : View(context) {
    private var state = TvOverlayState()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#080D1A")
    }
    private val shieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#152038")
        style = Paint.Style.FILL
    }
    private val shieldStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 48f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val laserGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val laserCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val cursorBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#080D1A")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC0F172A")
        style = Paint.Style.FILL
    }
    private val bannerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        textSize = 36f
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
    }
    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E676")
        textSize = 22f
        textAlign = Paint.Align.RIGHT
        isFakeBoldText = true
    }

    fun updateState(newState: TvOverlayState) {
        state = newState
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (state.privacyMode) {
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            val cardRect = RectF(w * 0.2f, h * 0.34f, w * 0.8f, h * 0.66f)
            canvas.drawRoundRect(cardRect, 28f, 28f, shieldPaint)
            canvas.drawRoundRect(cardRect, 28f, 28f, shieldStrokePaint)
            canvas.drawText("MODE PRIVASI AKTIF", w * 0.5f, h * 0.48f, titlePaint)
            canvas.drawText(
                "Notifikasi sensitif & pratinjau layar HP disembunyikan dari TV",
                w * 0.5f,
                h * 0.56f,
                subtitlePaint
            )
        } else if (state.whiteboardMode) {
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            canvas.drawText("MODE PRESENTASI TV", w * 0.5f, h * 0.14f, titlePaint)
            canvas.drawText(
                "Gunakan touchpad & pointer laser dari HP untuk menyorot area presentasi",
                w * 0.5f,
                h * 0.20f,
                subtitlePaint
            )
        }

        if (state.typedTextBanner.isNotBlank()) {
            val box = RectF(w * 0.08f, h * 0.82f, w * 0.92f, h * 0.93f)
            canvas.drawRoundRect(box, 20f, 20f, bannerPaint)
            canvas.drawRoundRect(box, 20f, 20f, shieldStrokePaint)
            canvas.drawText(state.typedTextBanner, w * 0.11f, h * 0.89f, bannerTextPaint)
        }

        if (state.gameMode) {
            canvas.drawText(
                "GAME LOW-LATENCY  ${state.fps} FPS  |  ${state.latencyMs} ms",
                w - 32f,
                42f,
                hudPaint
            )
        }

        val cx = (state.cursorX.coerceIn(0f, 1f)) * w
        val cy = (state.cursorY.coerceIn(0f, 1f)) * h

        if (state.laserEnabled) {
            val baseColor = state.laserColor.argb.toInt()
            laserGlowPaint.color = (baseColor and 0x00FFFFFF) or 0x55000000
            canvas.drawCircle(cx, cy, 42f, laserGlowPaint)
            laserGlowPaint.color = baseColor
            canvas.drawCircle(cx, cy, 18f, laserGlowPaint)
            canvas.drawCircle(cx, cy, 7f, laserCorePaint)
        } else if (state.cursorVisible) {
            canvas.drawCircle(cx, cy, 14f, cursorPaint)
            canvas.drawCircle(cx, cy, 14f, cursorBorderPaint)
        }
    }
}
