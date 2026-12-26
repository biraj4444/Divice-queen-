package com.example.service

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.Display
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import com.example.DeviceQueenApp
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.LiveSceneSettings
import com.example.engine.Character3DEngine
import com.example.engine.FullScreenFxRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Real Android Live Wallpaper service rendering the active character, full-screen FX styles,
 * music beat pulse, rotation gravity fall, and sleep mode on Home & Lock Screen.
 */
class DeviceQueenWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = LiveStageEngine()

    private inner class LiveStageEngine : Engine(), SensorEventListener {
        private val handler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val characterEngine = Character3DEngine()
        private val fxRenderer = FullScreenFxRenderer()
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 56, 232, 255)
            strokeWidth = 2f
        }

        private var visible = false
        private var lastTimeNs = System.nanoTime()
        private var currentCharacter: LiveCharacterConfig? = null
        private var currentSettings = LiveSceneSettings()
        private var isMusicActive = false
        private var tiltX = 0f
        private var tiltY = 0f
        private var lastRotation = Surface.ROTATION_0
        private var sensorManager: SensorManager? = null

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 16L)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

            val app = application as DeviceQueenApp
            scope.launch {
                combine(
                    app.settingsStore.settingsFlow,
                    app.database.characterDao().observeAllCharacters(),
                    MusicReactorState.nowPlaying
                ) { settings, list, nowPlaying ->
                    Triple(settings, list.find { it.id == settings.activeCharacterId } ?: list.firstOrNull(), nowPlaying)
                }.collect { (settings, char, nowPlaying) ->
                    currentSettings = settings
                    currentCharacter = char
                    isMusicActive = settings.testBeatEnabled || (settings.musicAutoReactEnabled && nowPlaying.isAudioPlaying)
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                lastTimeNs = System.nanoTime()
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                }
                handler.post(drawRunnable)
            } else {
                sensorManager?.unregisterListener(this)
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onTouchEvent(event: MotionEvent?) {
            if (event?.action == MotionEvent.ACTION_DOWN) {
                characterEngine.triggerReaction("GOAL! ★")
            }
            super.onTouchEvent(event)
        }

        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
            val displayManager = getSystemService(DisplayManager::class.java)
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            if (rotation != lastRotation) {
                lastRotation = rotation
                if (currentSettings.rotationFallEnabled) {
                    characterEngine.triggerGravityFall()
                }
            }
            val rawX = event.values[0]
            val rawY = event.values[1]
            tiltX = (when (rotation) {
                Surface.ROTATION_90 -> -rawY
                Surface.ROTATION_270 -> rawY
                Surface.ROTATION_180 -> rawX
                else -> -rawX
            } / 9.81f).coerceIn(-1f, 1f)
            tiltY = ((when (rotation) {
                Surface.ROTATION_90 -> rawX
                Surface.ROTATION_270 -> -rawX
                Surface.ROTATION_180 -> -rawY
                else -> rawY
            } - 6f) / 9.81f).coerceIn(-1f, 1f)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val w = canvas.width.toFloat()
                    val h = canvas.height.toFloat()
                    val now = System.nanoTime()
                    val dt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                    lastTimeNs = now

                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(
                            Color.parseColor("#0B0E18"),
                            Color.parseColor("#11172D"),
                            Color.parseColor("#0A1320")
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                    bgPaint.shader = null

                    val groundY = h * currentSettings.posY.coerceIn(0.18f, 0.90f)
                    if (currentSettings.wallpaperShowGrid) {
                        val horizonY = (groundY - h * 0.08f).coerceAtLeast(h * 0.1f)
                        for (i in 0..8) {
                            val t = i / 8f
                            val y = horizonY + t * t * (h * 0.22f)
                            canvas.drawLine(0f, y, w, y, gridPaint)
                        }
                        for (i in -5..5) {
                            canvas.drawLine(w / 2f + i * (w * 0.07f), horizonY, w / 2f + i * (w * 0.22f), h, gridPaint)
                        }
                    }

                    currentCharacter?.let { cfg ->
                        val tX = if (currentSettings.tiltPhysicsEnabled) tiltX * currentSettings.tiltStrength else 0f
                        val tY = if (currentSettings.tiltPhysicsEnabled) tiltY * currentSettings.tiltStrength else 0f
                        characterEngine.step(
                            dtSeconds = dt,
                            config = cfg,
                            speedMultiplier = currentSettings.speed,
                            tiltX = tX,
                            tiltY = tY,
                            allowRoaming = true,
                            isMusicActive = isMusicActive,
                            musicBpm = currentSettings.musicBpm,
                            behaviorMode = currentSettings.behaviorMode
                        )
                        val primary = runCatching { Color.parseColor(cfg.primaryColorHex) }.getOrDefault(Color.parseColor("#C8FF3E"))
                        val secondary = runCatching { Color.parseColor(cfg.secondaryColorHex) }.getOrDefault(Color.parseColor("#38E8FF"))
                        val accent = runCatching { Color.parseColor(cfg.accentColorHex) }.getOrDefault(Color.parseColor("#FF4D8D"))
                        fxRenderer.drawFx(
                            canvas = canvas,
                            style = currentSettings.fullScreenFxStyle,
                            width = w,
                            height = h,
                            timeSec = characterEngine.simTime,
                            beatPulse = characterEngine.currentBeatPulse,
                            tiltX = tX,
                            primaryColor = primary,
                            secondaryColor = secondary,
                            accentColor = accent
                        )
                        val unitSize = (w * 0.30f * currentSettings.scale).coerceIn(110f, w * 0.56f)
                        characterEngine.drawCharacter(
                            canvas = canvas,
                            config = cfg,
                            centerX = w * currentSettings.posX,
                            groundY = groundY,
                            unitSize = unitSize,
                            stageHalfWidth = w * 0.38f,
                            showShadow = currentSettings.showShadow,
                            opacity = currentSettings.opacity,
                            allowHorizontalRoam = true,
                            behaviorMode = currentSettings.behaviorMode,
                            isMusicActive = isMusicActive
                        )
                    }
                }
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(drawRunnable)
            sensorManager?.unregisterListener(this)
            scope.cancel()
            super.onDestroy()
        }
    }
}
