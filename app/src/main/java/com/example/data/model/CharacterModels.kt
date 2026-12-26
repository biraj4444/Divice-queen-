package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CharacterKind(val label: String) {
    MODEL_3D("3D Model"),
    CARTOON_RIG("Cartoon Rig"),
    IMAGE_STICKER("Live Sticker"),
    VIDEO_SPRITE("Video Sprite")
}

enum class ModelArchetype(val label: String) {
    STRIKER("Striker"),
    QUEENIE("Royale"),
    CYBER_BOT("Cyber Bot"),
    SKATER("Skater"),
    ASTRO_BUNNY("Astro Bunny"),
    VOXEL_CUBE("Voxel Cube")
}

enum class MotionMode(val label: String, val iconName: String) {
    FOOTBALL("Football", "sports_soccer"),
    RUN_LOOP("Sprint", "directions_run"),
    DANCE("Dance", "music_note"),
    BACKFLIP("Flip", "refresh"),
    HOVER_WAVE("Hover", "waving_hand"),
    PERCH("Perch", "chair"),
    GUITAR_PLAY("Guitar Jam", "music_note"),
    WEB_SWING("Web Swing", "public"),
    HERO_ENTRY("Hero Entry", "flash_on"),
    SIUU_GOAL("Siuu Leap", "emoji_events")
}

enum class FullScreenFxStyle(val label: String) {
    NONE("Clean"),
    CONCERT_EQUALIZER("Concert EQ"),
    STADIUM_LIGHTS("Stadium"),
    COMIC_SPEEDLINES("Hero Lines"),
    CYBER_RAIN("Cyber Rain"),
    STARFIELD_WARP("Star Warp")
}

enum class CharacterBehaviorMode(val label: String) {
    ACTIVE("Active"),
    SLEEP("Sleep"),
    PLAY_TTT("Tic-Tac-Toe"),
    PLAY_HIDE_SEEK("Hide & Seek"),
    PAUSED("Stopped")
}

enum class AccessoryType(val label: String) {
    NONE("None"),
    CROWN("Crown"),
    HALO("Halo"),
    CAP("Cap"),
    ANTENNA("Antenna"),
    EARS("Bunny Ears")
}

enum class PropType(val label: String) {
    NONE("None"),
    SOCCER_BALL("Football"),
    STAR_ORB("Star Orb"),
    HOVERBOARD("Hoverboard"),
    MINI_DRONE("Mini Drone"),
    GUITAR("Guitar")
}

enum class StickerMaskShape(val label: String) {
    ORIGINAL("Original"),
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    SHIELD("Shield"),
    HEXAGON("Hexagon")
}

enum class StickerFilterPreset(val label: String) {
    ORIGINAL("Original"),
    CARTOON_POP("Pop"),
    HOLOGRAM("Holo"),
    RETRO_ARCADE("Retro"),
    NEON_CYBER("Cyber"),
    SOFT_PASTEL("Pastel")
}

enum class AnchorPreset(val label: String, val posX: Float, val posY: Float) {
    CUSTOM("Free Drag", 0.5f, 0.72f),
    DOCK("Bottom Dock", 0.5f, 0.84f),
    NOTCH("Top Notch", 0.5f, 0.14f),
    LEFT_EDGE("Left Rail", 0.16f, 0.55f),
    RIGHT_EDGE("Right Rail", 0.84f, 0.55f),
    LOCK_CLOCK("Lock Clock", 0.5f, 0.34f),
    CENTER("Center Stage", 0.5f, 0.52f)
}

enum class MomentTrigger(val label: String, val subtitle: String) {
    ALWAYS_ON("Always On", "Active across every moment"),
    MORNING("Morning Boost", "Energetic run & kick (6 AM–11 AM)"),
    FOCUS("Focus Calm", "Gentle perch & hover (11 AM–5 PM)"),
    EVENING("Evening Chill", "Playful dance & glow (5 PM–11 PM)"),
    CHARGING("While Charging", "Boosts animations on charger"),
    LOW_BATTERY("Battery Saver", "Slow idle rest below 20%"),
    MUSIC_SYNC("Music Sync", "Auto-acts when any music player runs")
}

@Entity(tableName = "characters")
data class LiveCharacterConfig(
    @PrimaryKey val id: String,
    val name: String,
    val tagline: String,
    val kind: CharacterKind,
    val archetype: ModelArchetype = ModelArchetype.STRIKER,
    val motionMode: MotionMode = MotionMode.FOOTBALL,
    val accessory: AccessoryType = AccessoryType.CROWN,
    val prop: PropType = PropType.SOCCER_BALL,
    val primaryColorHex: String = "#C8FF3E",
    val secondaryColorHex: String = "#38E8FF",
    val accentColorHex: String = "#FF4D8D",
    val outlineColorHex: String = "#FFFFFF",
    val outlineWidthDp: Float = 4f,
    val stickerFramePathsCsv: String = "",
    val previewDrawableKey: String = "",
    val packId: String = "core",
    val isBuiltIn: Boolean = false,
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = true,
    val frameFps: Int = 8,
    val bounceStrength: Float = 1.0f,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val stickerFramePaths: List<String>
        get() = if (stickerFramePathsCsv.isBlank()) emptyList()
        else stickerFramePathsCsv.split("|").filter { it.isNotBlank() }
}

data class LiveSceneSettings(
    val activeCharacterId: String = "striker_nova",
    val anchorPreset: AnchorPreset = AnchorPreset.DOCK,
    val posX: Float = 0.5f,
    val posY: Float = 0.80f,
    val scale: Float = 1.0f,
    val speed: Float = 1.0f,
    val opacity: Float = 1.0f,
    val tiltPhysicsEnabled: Boolean = true,
    val tiltStrength: Float = 0.75f,
    val rotationFallEnabled: Boolean = true,
    val shakeToTrickEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showShadow: Boolean = true,
    val touchThroughEnabled: Boolean = false,
    val momentTrigger: MomentTrigger = MomentTrigger.ALWAYS_ON,
    val wallpaperShowGrid: Boolean = true,
    val offlineOnlyMode: Boolean = false,
    val musicAutoReactEnabled: Boolean = true,
    val musicBpm: Int = 118,
    val testBeatEnabled: Boolean = false,
    val fullScreenFxStyle: FullScreenFxStyle = FullScreenFxStyle.CONCERT_EQUALIZER,
    val behaviorMode: CharacterBehaviorMode = CharacterBehaviorMode.ACTIVE,
    val autoTeleportEnabled: Boolean = false,
    val teleportIntervalSec: Int = 25,
    val crossScreenRunEnabled: Boolean = true,
    val pauseWhenScreenOff: Boolean = true
)

data class NowPlayingInfo(
    val isAudioPlaying: Boolean = false,
    val isFromNotificationAccess: Boolean = false,
    val trackTitle: String = "",
    val artistName: String = "",
    val appPackage: String = "",
    val suggestedMotion: MotionMode = MotionMode.DANCE
)

data class CharacterPack(
    val id: String,
    val title: String,
    val description: String,
    val badge: String,
    val sizeLabel: String,
    val accentColorHex: String
)

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val hasAccelerometer: Boolean = true,
    val canDrawOverlays: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val hasNotificationListenerAccess: Boolean = false,
    val isWallpaperActive: Boolean = false,
    val isScreenOn: Boolean = true
)

data class AiCharacterBlueprint(
    val title: String,
    val concept: String,
    val suggestedArchetype: ModelArchetype,
    val suggestedMotion: MotionMode,
    val suggestedAccessory: AccessoryType,
    val suggestedProp: PropType,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val stickerPromptTip: String,
    val isPlaceholder: Boolean = true
)
