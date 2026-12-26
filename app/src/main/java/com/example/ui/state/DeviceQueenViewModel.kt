package com.example.ui.state

import android.app.Application
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DeviceQueenApp
import com.example.data.db.BuiltInCatalog
import com.example.data.model.AccessoryType
import com.example.data.model.AiCharacterBlueprint
import com.example.data.model.AnchorPreset
import com.example.data.model.CharacterKind
import com.example.data.model.CharacterPack
import com.example.data.model.DeviceTelemetry
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.LiveSceneSettings
import com.example.data.model.ModelArchetype
import com.example.data.model.MomentTrigger
import com.example.data.model.MotionMode
import com.example.data.model.PropType
import com.example.engine.StickerEditOptions
import com.example.service.DeviceQueenWallpaperService
import com.example.service.LiveOverlayService
import com.example.service.MusicReactorState
import com.example.data.model.NowPlayingInfo
import android.os.PowerManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val blueprint: AiCharacterBlueprint, val notice: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class StudioMediaState(
    val sourceBitmap: Bitmap? = null,
    val rawVideoFrames: List<Bitmap> = emptyList(),
    val processedPreview: Bitmap? = null,
    val isVideoMode: Boolean = false,
    val isProcessing: Boolean = false,
    val editOptions: StickerEditOptions = StickerEditOptions(),
    val frameFps: Int = 8,
    val errorMessage: String? = null
)

class DeviceQueenViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DeviceQueenApp
    private val dao = app.database.characterDao()
    private val settingsStore = app.settingsStore
    private val mediaProcessor = app.mediaProcessor
    val aiRepository = app.aiRepository

    val characters: StateFlow<List<LiveCharacterConfig>> = dao.observeAllCharacters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuiltInCatalog.defaultCharacters)

    val settings: StateFlow<LiveSceneSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiveSceneSettings())

    val activeCharacter: StateFlow<LiveCharacterConfig> = combine(characters, settings) { list, s ->
        list.find { it.id == s.activeCharacterId }
            ?: list.firstOrNull()
            ?: BuiltInCatalog.defaultCharacters.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuiltInCatalog.defaultCharacters.first())

    val isOverlayRunning: StateFlow<Boolean> = LiveOverlayService.isRunning
    val nowPlaying: StateFlow<NowPlayingInfo> = MusicReactorState.nowPlaying

    val packs: List<CharacterPack> = BuiltInCatalog.packs

    private val _telemetry = MutableStateFlow(readDeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _studioMedia = MutableStateFlow(StudioMediaState())
    val studioMedia: StateFlow<StudioMediaState> = _studioMedia.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun refreshTelemetry() {
        MusicReactorState.pollAudioManager(getApplication())
        _telemetry.value = readDeviceTelemetry()
    }

    private fun readDeviceTelemetry(): DeviceTelemetry {
        val ctx = getApplication<Application>()
        val batteryIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val hasAccel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val canOverlay = Settings.canDrawOverlays(ctx)
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val wm = WallpaperManager.getInstance(ctx)
        val activeWall = runCatching {
            wm.wallpaperInfo?.packageName == ctx.packageName
        }.getOrDefault(false)

        return DeviceTelemetry(
            batteryPercent = batteryPct.coerceIn(0, 100),
            isCharging = isCharging,
            hasAccelerometer = hasAccel,
            canDrawOverlays = canOverlay,
            hasNotificationPermission = hasNotif,
            hasNotificationListenerAccess = MusicReactorState.hasNotificationListenerAccess(ctx),
            isWallpaperActive = activeWall,
            isScreenOn = pm.isInteractive
        )
    }

    fun selectCharacter(character: LiveCharacterConfig) {
        viewModelScope.launch {
            if (!character.isDownloaded) {
                dao.setPackDownloaded(character.packId, true)
                _messages.emit("Downloaded ${character.name}'s pack for offline use!")
            }
            settingsStore.update { it.copy(activeCharacterId = character.id) }
        }
    }

    fun downloadPack(packId: String, title: String) {
        viewModelScope.launch {
            dao.setPackDownloaded(packId, true)
            _messages.emit("$title saved for offline use.")
        }
    }

    fun setMotionMode(mode: MotionMode) {
        viewModelScope.launch {
            val current = activeCharacter.value
            dao.update(current.copy(motionMode = mode, updatedAt = System.currentTimeMillis()))
        }
    }

    fun toggleFavorite(character: LiveCharacterConfig) {
        viewModelScope.launch {
            dao.setFavorite(character.id, !character.isFavorite)
        }
    }

    fun deleteCharacter(character: LiveCharacterConfig) {
        if (character.isBuiltIn) return
        viewModelScope.launch {
            dao.deleteCustomById(character.id)
            if (settings.value.activeCharacterId == character.id) {
                settingsStore.update { it.copy(activeCharacterId = BuiltInCatalog.defaultCharacters.first().id) }
            }
            _messages.emit("Removed ${character.name}")
        }
    }

    fun duplicateCharacter(character: LiveCharacterConfig) {
        viewModelScope.launch {
            val copy = character.copy(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = "${character.name} Remix",
                isBuiltIn = false,
                isFavorite = false,
                packId = "custom",
                updatedAt = System.currentTimeMillis()
            )
            dao.insert(copy)
            settingsStore.update { it.copy(activeCharacterId = copy.id) }
            _messages.emit("Created ${copy.name}")
        }
    }

    fun updateSettings(transform: (LiveSceneSettings) -> LiveSceneSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun applyAnchor(preset: AnchorPreset) {
        viewModelScope.launch {
            settingsStore.update {
                it.copy(anchorPreset = preset, posX = preset.posX, posY = preset.posY)
            }
        }
    }

    fun updateCustomPosition(x: Float, y: Float) {
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    anchorPreset = AnchorPreset.CUSTOM,
                    posX = x.coerceIn(0.08f, 0.92f),
                    posY = y.coerceIn(0.08f, 0.92f)
                )
            }
        }
    }

    fun updateMoment(trigger: MomentTrigger) {
        viewModelScope.launch {
            settingsStore.update { it.copy(momentTrigger = trigger) }
            _messages.emit("Moment trigger: ${trigger.label}")
        }
    }

    // ---- Studio Media Processing ----
    fun importImageFromUri(uri: Uri) {
        viewModelScope.launch {
            _studioMedia.value = _studioMedia.value.copy(isProcessing = true, errorMessage = null, isVideoMode = false)
            val bmp = mediaProcessor.loadSampledBitmapFromUri(uri)
            if (bmp == null) {
                _studioMedia.value = _studioMedia.value.copy(
                    isProcessing = false,
                    errorMessage = "Could not load selected image."
                )
                return@launch
            }
            val processed = mediaProcessor.processSticker(bmp, _studioMedia.value.editOptions)
            _studioMedia.value = _studioMedia.value.copy(
                sourceBitmap = bmp,
                rawVideoFrames = emptyList(),
                processedPreview = processed,
                isVideoMode = false,
                isProcessing = false
            )
            _messages.emit("Image loaded! Adjust cutout, mask & outline.")
        }
    }

    fun importVideoFromUri(uri: Uri) {
        viewModelScope.launch {
            _studioMedia.value = _studioMedia.value.copy(isProcessing = true, errorMessage = null, isVideoMode = true)
            val frames = mediaProcessor.extractVideoFrames(uri, frameCount = 6, maxDim = 340)
            if (frames.isEmpty()) {
                _studioMedia.value = _studioMedia.value.copy(
                    isProcessing = false,
                    errorMessage = "Could not extract frames from selected video."
                )
                return@launch
            }
            val firstProcessed = mediaProcessor.processSticker(frames.first(), _studioMedia.value.editOptions)
            _studioMedia.value = _studioMedia.value.copy(
                sourceBitmap = frames.first(),
                rawVideoFrames = frames,
                processedPreview = firstProcessed,
                isVideoMode = true,
                isProcessing = false
            )
            _messages.emit("Extracted ${frames.size} live animation frames offline!")
        }
    }

    fun updateStickerOptions(transform: (StickerEditOptions) -> StickerEditOptions) {
        val nextOptions = transform(_studioMedia.value.editOptions)
        _studioMedia.value = _studioMedia.value.copy(editOptions = nextOptions)
        val source = _studioMedia.value.sourceBitmap ?: return
        viewModelScope.launch {
            val processed = mediaProcessor.processSticker(source, nextOptions)
            _studioMedia.value = _studioMedia.value.copy(processedPreview = processed)
        }
    }

    fun updateVideoFps(fps: Int) {
        _studioMedia.value = _studioMedia.value.copy(frameFps = fps.coerceIn(2, 16))
    }

    fun saveMediaSticker(
        name: String,
        motionMode: MotionMode,
        accessory: AccessoryType,
        prop: PropType,
        launchNow: Boolean
    ) {
        val state = _studioMedia.value
        val baseSource = state.sourceBitmap
        if (baseSource == null) {
            viewModelScope.launch { _messages.emit("Pick an image or video first!") }
            return
        }
        viewModelScope.launch {
            _studioMedia.value = state.copy(isProcessing = true)
            val id = "sticker_${UUID.randomUUID().toString().take(8)}"
            val framesToSave = if (state.isVideoMode && state.rawVideoFrames.isNotEmpty()) {
                state.rawVideoFrames.map { frame -> mediaProcessor.processSticker(frame, state.editOptions) }
            } else {
                listOf(mediaProcessor.processSticker(baseSource, state.editOptions))
            }
            val paths = mediaProcessor.saveFramesToInternalStorage(id, framesToSave)
            val entity = LiveCharacterConfig(
                id = id,
                name = name.ifBlank { if (state.isVideoMode) "Video Sprite" else "Custom Sticker" },
                tagline = if (state.isVideoMode) "${paths.size}-frame animated video sprite" else "Custom die-cut live sticker",
                kind = if (state.isVideoMode) CharacterKind.VIDEO_SPRITE else CharacterKind.IMAGE_STICKER,
                archetype = ModelArchetype.STRIKER,
                motionMode = motionMode,
                accessory = accessory,
                prop = prop,
                outlineColorHex = state.editOptions.outlineColorHex,
                outlineWidthDp = state.editOptions.outlineWidthDp,
                stickerFramePathsCsv = paths.joinToString("|"),
                packId = "custom",
                isBuiltIn = false,
                isFavorite = true,
                isDownloaded = true,
                frameFps = state.frameFps,
                updatedAt = System.currentTimeMillis()
            )
            dao.insert(entity)
            settingsStore.update { it.copy(activeCharacterId = entity.id) }
            _studioMedia.value = _studioMedia.value.copy(isProcessing = false)
            _messages.emit("Saved \"${entity.name}\" to your offline library!")
            if (launchNow) {
                startOverlayIfPermitted()
            }
        }
    }

    fun saveCustom3DCharacter(
        name: String,
        archetype: ModelArchetype,
        motionMode: MotionMode,
        accessory: AccessoryType,
        prop: PropType,
        primaryHex: String,
        secondaryHex: String,
        accentHex: String,
        bounceStrength: Float,
        launchNow: Boolean
    ) {
        viewModelScope.launch {
            val id = "rig_${UUID.randomUUID().toString().take(8)}"
            val entity = LiveCharacterConfig(
                id = id,
                name = name.ifBlank { "${archetype.label} Custom" },
                tagline = "Custom ${archetype.label} • ${motionMode.label}",
                kind = if (archetype == ModelArchetype.VOXEL_CUBE || archetype == ModelArchetype.CYBER_BOT) {
                    CharacterKind.MODEL_3D
                } else {
                    CharacterKind.CARTOON_RIG
                },
                archetype = archetype,
                motionMode = motionMode,
                accessory = accessory,
                prop = prop,
                primaryColorHex = primaryHex,
                secondaryColorHex = secondaryHex,
                accentColorHex = accentHex,
                packId = "custom",
                isBuiltIn = false,
                isFavorite = true,
                isDownloaded = true,
                bounceStrength = bounceStrength,
                updatedAt = System.currentTimeMillis()
            )
            dao.insert(entity)
            settingsStore.update { it.copy(activeCharacterId = entity.id) }
            _messages.emit("Created \"${entity.name}\"!")
            if (launchNow) {
                startOverlayIfPermitted()
            }
        }
    }

    // ---- Live Gemini AI Studio (Firebase AI Logic) ----
    fun requestAiBlueprint(prompt: String) {
        if (prompt.isBlank()) {
            viewModelScope.launch { _messages.emit("Enter a character idea first.") }
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val blueprint = aiRepository.generateCharacterBlueprint(prompt.trim())
                _aiState.value = AiUiState.Success(blueprint, aiRepository.statusNotice)
            } catch (e: TimeoutCancellationException) {
                Log.e("DeviceQueenVM", "Gemini blueprint generation timed out", e)
                _aiState.value = AiUiState.Error("Generation timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DeviceQueenVM", "Gemini blueprint generation failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: "Gemini generation failed. Please try again."
                )
            }
        }
    }

    fun analyzeSelectedImageWithAi(hint: String = "") {
        val bmp = _studioMedia.value.sourceBitmap
        if (bmp == null) {
            viewModelScope.launch { _messages.emit("Pick an image or video first!") }
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val blueprint = aiRepository.analyzeImageForCharacter(bmp, hint)
                _aiState.value = AiUiState.Success(blueprint, aiRepository.statusNotice)
                _messages.emit("Gemini analyzed your image! Open AI Lab or 3D Builder to apply.")
            } catch (e: TimeoutCancellationException) {
                Log.e("DeviceQueenVM", "Gemini image analysis timed out", e)
                _aiState.value = AiUiState.Error("Image analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DeviceQueenVM", "Gemini image analysis failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: "Image analysis failed. Please try again."
                )
            }
        }
    }

    // ---- System Launching Helpers ----
    fun startOverlayIfPermitted(): Boolean {
        val ctx = getApplication<Application>()
        refreshTelemetry()
        return if (Settings.canDrawOverlays(ctx)) {
            LiveOverlayService.start(ctx)
            viewModelScope.launch { _messages.emit("Live overlay launched on device screen!") }
            true
        } else {
            viewModelScope.launch { _messages.emit("Enable 'Display over other apps' first.") }
            false
        }
    }

    fun stopOverlay() {
        LiveOverlayService.stop(getApplication())
        viewModelScope.launch { _messages.emit("Live overlay stopped.") }
    }

    fun createOverlayPermissionIntent(): Intent {
        val ctx = getApplication<Application>()
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${ctx.packageName}")
        )
    }

    fun createLiveWallpaperIntent(): Intent {
        val ctx = getApplication<Application>()
        return Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(ctx, DeviceQueenWallpaperService::class.java)
            )
        }
    }

    fun createNotificationListenerIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    fun teleportOverlayNow() {
        val ctx = getApplication<Application>()
        if (isOverlayRunning.value) {
            LiveOverlayService.teleportNow(ctx)
        } else {
            viewModelScope.launch { _messages.emit("Teleport portal triggered on stage!") }
        }
    }

    fun dropOverlayNow() {
        val ctx = getApplication<Application>()
        if (isOverlayRunning.value) {
            LiveOverlayService.dropNow(ctx)
        } else {
            viewModelScope.launch { _messages.emit("Gravity fall triggered on stage!") }
        }
    }

    fun dashOverlayNow() {
        val ctx = getApplication<Application>()
        if (isOverlayRunning.value) {
            LiveOverlayService.dashNow(ctx)
        } else {
            viewModelScope.launch { _messages.emit("Cross-screen dash triggered on stage!") }
        }
    }
}
