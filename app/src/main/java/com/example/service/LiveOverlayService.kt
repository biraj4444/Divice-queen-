package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.DeviceQueenApp
import com.example.MainActivity
import com.example.R
import com.example.data.model.CharacterBehaviorMode
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.LiveSceneSettings
import com.example.data.model.MomentTrigger
import com.example.engine.Character3DEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Real foreground service drawing the active live 3D character or sticker over the outer
 * Android screen with drag positioning, music sync, rotation gravity fall, auto-teleport,
 * cross-screen dash, and automatic battery-saving pause when the screen is off.
 */
class LiveOverlayService : Service(), SensorEventListener {

    companion object {
        const val ACTION_START = "com.example.action.START_OVERLAY"
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
        const val ACTION_TELEPORT = "com.example.action.TELEPORT_OVERLAY"
        const val ACTION_FALL = "com.example.action.FALL_OVERLAY"
        const val ACTION_DASH = "com.example.action.DASH_OVERLAY"
        const val CHANNEL_ID = "device_queen_overlay_channel"
        const val NOTIF_ID = 7001

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) = sendCommand(context, ACTION_START)
        fun teleportNow(context: Context) = sendCommand(context, ACTION_TELEPORT)
        fun dropNow(context: Context) = sendCommand(context, ACTION_FALL)
        fun dashNow(context: Context) = sendCommand(context, ACTION_DASH)

        private fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, LiveOverlayService::class.java).apply { this.action = action }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LiveOverlayService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var sensorManager: SensorManager
    private lateinit var powerManager: PowerManager
    private var accelerometer: Sensor? = null

    private var overlayView: OverlayCharacterView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentSettings = LiveSceneSettings()
    private var currentCharacter: LiveCharacterConfig? = null

    private var isScreenInteractive = true
    private var lastRotation = Surface.ROTATION_0
    private var tiltX = 0f
    private var tiltY = 0f
    private var lastShakeTime = 0L
    private var lastTeleportAtMs = System.currentTimeMillis()
    private var backgroundJobsStarted = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (currentSettings.pauseWhenScreenOff) {
                        isScreenInteractive = false
                        sensorManager.unregisterListener(this@LiveOverlayService)
                        overlayView?.setPaused(true)
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                    overlayView?.setPaused(false)
                    accelerometer?.let {
                        sensorManager.registerListener(this@LiveOverlayService, it, SensorManager.SENSOR_DELAY_GAME)
                    }
                    if (currentSettings.crossScreenRunEnabled && intent.action == Intent.ACTION_USER_PRESENT) {
                        overlayView?.triggerDash()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        isScreenInteractive = powerManager.isInteractive
        lastRotation = readDisplayRotation()
        createNotificationChannel()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TELEPORT -> {
                performTeleport()
                return START_STICKY
            }
            ACTION_FALL -> {
                overlayView?.triggerFall()
                return START_STICKY
            }
            ACTION_DASH -> {
                overlayView?.triggerDash()
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        attachOverlayIfNeeded()
        if (isScreenInteractive) {
            accelerometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
        if (!backgroundJobsStarted) {
            backgroundJobsStarted = true
            observeState()
            startMusicAndTeleportLoops()
        }
        _isRunning.value = true
        return START_STICKY
    }

    private fun observeState() {
        val app = application as DeviceQueenApp
        scope.launch {
            combine(
                app.settingsStore.settingsFlow,
                app.database.characterDao().observeAllCharacters(),
                MusicReactorState.nowPlaying
            ) { settings, list, nowPlaying ->
                Triple(settings, list.find { it.id == settings.activeCharacterId } ?: list.firstOrNull(), nowPlaying)
            }.collect { (settings, character, nowPlaying) ->
                currentSettings = settings
                currentCharacter = character
                val shouldPause = (settings.pauseWhenScreenOff && !isScreenInteractive) ||
                    settings.behaviorMode == CharacterBehaviorMode.PAUSED
                val musicActive = settings.testBeatEnabled || (settings.musicAutoReactEnabled && nowPlaying.isAudioPlaying)
                overlayView?.updateConfig(character, settings, musicActive)
                overlayView?.setPaused(shouldPause)
                updateOverlayParams(settings)
            }
        }
    }

    private fun startMusicAndTeleportLoops() {
        scope.launch {
            while (isActive) {
                delay(1500L)
                if (currentSettings.pauseWhenScreenOff && !isScreenInteractive) continue
                MusicReactorState.pollAudioManager(this@LiveOverlayService)
                val now = System.currentTimeMillis()
                if (currentSettings.autoTeleportEnabled &&
                    now - lastTeleportAtMs >= currentSettings.teleportIntervalSec * 1000L
                ) {
                    lastTeleportAtMs = now
                    performTeleport()
                }
            }
        }
    }

    private fun performTeleport() {
        val app = application as DeviceQueenApp
        val nx = (0.14f + Random.nextFloat() * 0.72f)
        val ny = (0.18f + Random.nextFloat() * 0.68f)
        lastTeleportAtMs = System.currentTimeMillis()
        scope.launch {
            app.settingsStore.update { it.copy(posX = nx, posY = ny) }
        }
        overlayView?.triggerTeleport()
    }

    private fun attachOverlayIfNeeded() {
        if (overlayView != null) return
        val metrics = resources.displayMetrics
        val boxW = (metrics.widthPixels * 0.56f).toInt().coerceIn(260, 620)
        val boxH = (boxW * 0.78f).toInt()

        val params = WindowManager.LayoutParams(
            boxW,
            boxH,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((metrics.widthPixels - boxW) * currentSettings.posX).toInt()
            y = ((metrics.heightPixels - boxH) * currentSettings.posY).toInt()
        }

        val view = OverlayCharacterView(
            context = this,
            onTapReaction = { performHaptic() },
            onPositionDragged = { normX, normY ->
                val app = application as DeviceQueenApp
                scope.launch { app.settingsStore.update { it.copy(posX = normX, posY = normY) } }
            }
        )
        overlayView = view
        layoutParams = params
        runCatching { windowManager.addView(view, params) }
    }

    private fun updateOverlayParams(settings: LiveSceneSettings) {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val metrics = resources.displayMetrics
        val baseSize = (metrics.widthPixels * 0.52f * settings.scale)
            .toInt().coerceIn(180, (metrics.widthPixels * 0.92f).toInt())
        params.width = baseSize
        params.height = (baseSize * 0.78f).toInt()

        val hidden = settings.behaviorMode == CharacterBehaviorMode.PAUSED
        view.visibility = if (hidden) View.GONE else View.VISIBLE

        params.flags = if (settings.touchThroughEnabled) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }
        params.x = ((metrics.widthPixels - params.width) * settings.posX).toInt()
        params.y = ((metrics.heightPixels - params.height) * settings.posY).toInt()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun readDisplayRotation(): Int {
        val displayManager = getSystemService(DisplayManager::class.java)
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (currentSettings.pauseWhenScreenOff && !isScreenInteractive) return

        val rawX = event.values[0]
        val rawY = event.values[1]
        val rawZ = event.values[2]
        val rotation = readDisplayRotation()

        // Detect device rotation change -> trigger gravity fall!
        if (rotation != lastRotation) {
            lastRotation = rotation
            if (currentSettings.rotationFallEnabled) {
                overlayView?.triggerFall()
            }
        }

        val mappedX = when (rotation) {
            Surface.ROTATION_90 -> -rawY
            Surface.ROTATION_270 -> rawY
            Surface.ROTATION_180 -> rawX
            else -> -rawX
        }
        val mappedY = when (rotation) {
            Surface.ROTATION_90 -> rawX
            Surface.ROTATION_270 -> -rawX
            Surface.ROTATION_180 -> -rawY
            else -> rawY
        }

        tiltX = (mappedX / 9.81f).coerceIn(-1f, 1f)
        tiltY = ((mappedY - 6f) / 9.81f).coerceIn(-1f, 1f)

        val gForce = sqrt(rawX * rawX + rawY * rawY + rawZ * rawZ) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (currentSettings.shakeToTrickEnabled && gForce > 2.2f && now - lastShakeTime > 1200L) {
            lastShakeTime = now
            if (currentSettings.rotationFallEnabled && abs(tiltX) > 0.72f) {
                overlayView?.triggerFall()
            } else {
                overlayView?.triggerTrick("SUUUU! ★")
            }
            performHaptic()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun performHaptic() {
        if (!currentSettings.hapticsEnabled) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(32L)
        }
    }

    private fun isBatteryLow(): Boolean {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return level in 1..20
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, LiveOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val teleportIntent = PendingIntent.getService(
            this, 2, Intent(this, LiveOverlayService::class.java).apply { action = ACTION_TELEPORT },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText("Pauses automatically when screen is off")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openIntent)
            .addAction(0, "Teleport", teleportIntent)
            .addAction(0, getString(R.string.overlay_notif_stop), stopIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        _isRunning.value = false
        runCatching { unregisterReceiver(screenReceiver) }
        sensorManager.unregisterListener(this)
        overlayView?.let { runCatching { windowManager.removeView(it) } }
        overlayView = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private inner class OverlayCharacterView(
        context: Context,
        private val onTapReaction: () -> Unit,
        private val onPositionDragged: (Float, Float) -> Unit
    ) : View(context) {

        private val engine = Character3DEngine()
        private var config: LiveCharacterConfig? = null
        private var settings: LiveSceneSettings = LiveSceneSettings()
        private var isMusicActive: Boolean = false
        private var paused: Boolean = false
        private var lastFrameNs = System.nanoTime()

        private var initialX = 0
        private var initialY = 0
        private var touchStartX = 0f
        private var touchStartY = 0f
        private var isDragging = false

        fun updateConfig(cfg: LiveCharacterConfig?, s: LiveSceneSettings, musicActive: Boolean) {
            config = cfg
            settings = s
            isMusicActive = musicActive
        }

        fun setPaused(shouldPause: Boolean) {
            if (paused != shouldPause) {
                paused = shouldPause
                if (!paused) {
                    lastFrameNs = System.nanoTime()
                    postInvalidateOnAnimation()
                }
            }
        }

        fun triggerTrick(label: String) {
            engine.triggerReaction(label)
            postInvalidateOnAnimation()
        }

        fun triggerFall() {
            engine.triggerGravityFall()
            postInvalidateOnAnimation()
        }

        fun triggerTeleport() {
            engine.triggerTeleportFx()
            postInvalidateOnAnimation()
        }

        fun triggerDash() {
            engine.triggerCrossScreenDash()
            postInvalidateOnAnimation()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (paused) return

            val now = System.nanoTime()
            val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
            lastFrameNs = now

            val cfg = config
            if (cfg != null) {
                val effectiveSpeed = when {
                    settings.momentTrigger == MomentTrigger.LOW_BATTERY && isBatteryLow() -> settings.speed * 0.4f
                    settings.momentTrigger == MomentTrigger.FOCUS -> settings.speed * 0.65f
                    else -> settings.speed
                }
                val appliedTiltX = if (settings.tiltPhysicsEnabled) tiltX * settings.tiltStrength else 0f
                val appliedTiltY = if (settings.tiltPhysicsEnabled) tiltY * settings.tiltStrength else 0f
                engine.step(
                    dtSeconds = dt,
                    config = cfg,
                    speedMultiplier = effectiveSpeed,
                    tiltX = appliedTiltX,
                    tiltY = appliedTiltY,
                    allowRoaming = true,
                    isMusicActive = isMusicActive,
                    musicBpm = settings.musicBpm,
                    behaviorMode = settings.behaviorMode
                )
                engine.drawCharacter(
                    canvas = canvas,
                    config = cfg,
                    centerX = width / 2f,
                    groundY = height * 0.88f,
                    unitSize = height * 0.62f,
                    stageHalfWidth = width * 0.36f,
                    showShadow = settings.showShadow,
                    opacity = settings.opacity,
                    allowHorizontalRoam = true,
                    behaviorMode = settings.behaviorMode,
                    isMusicActive = isMusicActive
                )
            }
            if (!paused) {
                postInvalidateOnAnimation()
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val params = this@LiveOverlayService.layoutParams ?: return false
            val metrics = resources.displayMetrics
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchStartX
                    val dy = event.rawY - touchStartY
                    if (abs(dx) > 10f || abs(dy) > 10f) {
                        isDragging = true
                        params.x = (initialX + dx.toInt()).coerceIn(0, (metrics.widthPixels - params.width).coerceAtLeast(1))
                        params.y = (initialY + dy.toInt()).coerceIn(0, (metrics.heightPixels - params.height).coerceAtLeast(1))
                        runCatching { windowManager.updateViewLayout(this, params) }
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        engine.triggerReaction("NICE! ★")
                        onTapReaction()
                        performClick()
                    } else {
                        val normX = (params.x.toFloat() / (metrics.widthPixels - params.width).coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        val normY = (params.y.toFloat() / (metrics.heightPixels - params.height).coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        onPositionDragged(normX, normY)
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }
}
