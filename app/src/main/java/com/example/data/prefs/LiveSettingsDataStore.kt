package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AnchorPreset
import com.example.data.model.CharacterBehaviorMode
import com.example.data.model.FullScreenFxStyle
import com.example.data.model.LiveSceneSettings
import com.example.data.model.MomentTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.liveSettingsStore by preferencesDataStore(name = "device_queen_settings")

class LiveSettingsDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_CHAR_ID = stringPreferencesKey("active_character_id")
        val ANCHOR_PRESET = stringPreferencesKey("anchor_preset")
        val POS_X = floatPreferencesKey("pos_x")
        val POS_Y = floatPreferencesKey("pos_y")
        val SCALE = floatPreferencesKey("scale")
        val SPEED = floatPreferencesKey("speed")
        val OPACITY = floatPreferencesKey("opacity")
        val TILT_ENABLED = booleanPreferencesKey("tilt_enabled")
        val TILT_STRENGTH = floatPreferencesKey("tilt_strength")
        val ROTATION_FALL = booleanPreferencesKey("rotation_fall")
        val SHAKE_TRICK = booleanPreferencesKey("shake_trick")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SHOW_SHADOW = booleanPreferencesKey("show_shadow")
        val TOUCH_THROUGH = booleanPreferencesKey("touch_through")
        val MOMENT_TRIGGER = stringPreferencesKey("moment_trigger")
        val WALLPAPER_GRID = booleanPreferencesKey("wallpaper_grid")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
        val MUSIC_AUTO_REACT = booleanPreferencesKey("music_auto_react")
        val MUSIC_BPM = intPreferencesKey("music_bpm")
        val TEST_BEAT = booleanPreferencesKey("test_beat")
        val FULLSCREEN_FX = stringPreferencesKey("fullscreen_fx")
        val BEHAVIOR_MODE = stringPreferencesKey("behavior_mode")
        val AUTO_TELEPORT = booleanPreferencesKey("auto_teleport")
        val TELEPORT_INTERVAL = intPreferencesKey("teleport_interval_sec")
        val CROSS_SCREEN_RUN = booleanPreferencesKey("cross_screen_run")
        val PAUSE_SCREEN_OFF = booleanPreferencesKey("pause_screen_off")
    }

    val settingsFlow: Flow<LiveSceneSettings> = context.liveSettingsStore.data.map { readSettings(it) }

    suspend fun update(transform: (LiveSceneSettings) -> LiveSceneSettings) {
        context.liveSettingsStore.edit { p ->
            val next = transform(readSettings(p))
            p[Keys.ACTIVE_CHAR_ID] = next.activeCharacterId
            p[Keys.ANCHOR_PRESET] = next.anchorPreset.name
            p[Keys.POS_X] = next.posX.coerceIn(0.08f, 0.92f)
            p[Keys.POS_Y] = next.posY.coerceIn(0.08f, 0.92f)
            p[Keys.SCALE] = next.scale.coerceIn(0.55f, 1.85f)
            p[Keys.SPEED] = next.speed.coerceIn(0.35f, 2.2f)
            p[Keys.OPACITY] = next.opacity.coerceIn(0.25f, 1.0f)
            p[Keys.TILT_ENABLED] = next.tiltPhysicsEnabled
            p[Keys.TILT_STRENGTH] = next.tiltStrength.coerceIn(0.1f, 1.5f)
            p[Keys.ROTATION_FALL] = next.rotationFallEnabled
            p[Keys.SHAKE_TRICK] = next.shakeToTrickEnabled
            p[Keys.HAPTICS] = next.hapticsEnabled
            p[Keys.SHOW_SHADOW] = next.showShadow
            p[Keys.TOUCH_THROUGH] = next.touchThroughEnabled
            p[Keys.MOMENT_TRIGGER] = next.momentTrigger.name
            p[Keys.WALLPAPER_GRID] = next.wallpaperShowGrid
            p[Keys.OFFLINE_ONLY] = next.offlineOnlyMode
            p[Keys.MUSIC_AUTO_REACT] = next.musicAutoReactEnabled
            p[Keys.MUSIC_BPM] = next.musicBpm.coerceIn(70, 180)
            p[Keys.TEST_BEAT] = next.testBeatEnabled
            p[Keys.FULLSCREEN_FX] = next.fullScreenFxStyle.name
            p[Keys.BEHAVIOR_MODE] = next.behaviorMode.name
            p[Keys.AUTO_TELEPORT] = next.autoTeleportEnabled
            p[Keys.TELEPORT_INTERVAL] = next.teleportIntervalSec.coerceIn(8, 120)
            p[Keys.CROSS_SCREEN_RUN] = next.crossScreenRunEnabled
            p[Keys.PAUSE_SCREEN_OFF] = next.pauseWhenScreenOff
        }
    }

    private fun readSettings(p: Preferences): LiveSceneSettings {
        return LiveSceneSettings(
            activeCharacterId = p[Keys.ACTIVE_CHAR_ID] ?: "striker_nova",
            anchorPreset = runCatching {
                AnchorPreset.valueOf(p[Keys.ANCHOR_PRESET] ?: AnchorPreset.DOCK.name)
            }.getOrDefault(AnchorPreset.DOCK),
            posX = (p[Keys.POS_X] ?: 0.5f).coerceIn(0.08f, 0.92f),
            posY = (p[Keys.POS_Y] ?: 0.80f).coerceIn(0.08f, 0.92f),
            scale = (p[Keys.SCALE] ?: 1.0f).coerceIn(0.55f, 1.85f),
            speed = (p[Keys.SPEED] ?: 1.0f).coerceIn(0.35f, 2.2f),
            opacity = (p[Keys.OPACITY] ?: 1.0f).coerceIn(0.25f, 1.0f),
            tiltPhysicsEnabled = p[Keys.TILT_ENABLED] ?: true,
            tiltStrength = (p[Keys.TILT_STRENGTH] ?: 0.75f).coerceIn(0.1f, 1.5f),
            rotationFallEnabled = p[Keys.ROTATION_FALL] ?: true,
            shakeToTrickEnabled = p[Keys.SHAKE_TRICK] ?: true,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            showShadow = p[Keys.SHOW_SHADOW] ?: true,
            touchThroughEnabled = p[Keys.TOUCH_THROUGH] ?: false,
            momentTrigger = runCatching {
                MomentTrigger.valueOf(p[Keys.MOMENT_TRIGGER] ?: MomentTrigger.ALWAYS_ON.name)
            }.getOrDefault(MomentTrigger.ALWAYS_ON),
            wallpaperShowGrid = p[Keys.WALLPAPER_GRID] ?: true,
            offlineOnlyMode = p[Keys.OFFLINE_ONLY] ?: false,
            musicAutoReactEnabled = p[Keys.MUSIC_AUTO_REACT] ?: true,
            musicBpm = (p[Keys.MUSIC_BPM] ?: 118).coerceIn(70, 180),
            testBeatEnabled = p[Keys.TEST_BEAT] ?: false,
            fullScreenFxStyle = runCatching {
                FullScreenFxStyle.valueOf(p[Keys.FULLSCREEN_FX] ?: FullScreenFxStyle.CONCERT_EQUALIZER.name)
            }.getOrDefault(FullScreenFxStyle.CONCERT_EQUALIZER),
            behaviorMode = runCatching {
                CharacterBehaviorMode.valueOf(p[Keys.BEHAVIOR_MODE] ?: CharacterBehaviorMode.ACTIVE.name)
            }.getOrDefault(CharacterBehaviorMode.ACTIVE),
            autoTeleportEnabled = p[Keys.AUTO_TELEPORT] ?: false,
            teleportIntervalSec = (p[Keys.TELEPORT_INTERVAL] ?: 25).coerceIn(8, 120),
            crossScreenRunEnabled = p[Keys.CROSS_SCREEN_RUN] ?: true,
            pauseWhenScreenOff = p[Keys.PAUSE_SCREEN_OFF] ?: true
        )
    }
}
