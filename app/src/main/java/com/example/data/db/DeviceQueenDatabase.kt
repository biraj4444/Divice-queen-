package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.AccessoryType
import com.example.data.model.CharacterKind
import com.example.data.model.CharacterPack
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.ModelArchetype
import com.example.data.model.MotionMode
import com.example.data.model.PropType

class EnumConverters {
    @TypeConverter fun fromKind(v: CharacterKind): String = v.name
    @TypeConverter fun toKind(v: String): CharacterKind = runCatching { CharacterKind.valueOf(v) }.getOrDefault(CharacterKind.CARTOON_RIG)

    @TypeConverter fun fromArchetype(v: ModelArchetype): String = v.name
    @TypeConverter fun toArchetype(v: String): ModelArchetype = runCatching { ModelArchetype.valueOf(v) }.getOrDefault(ModelArchetype.STRIKER)

    @TypeConverter fun fromMotion(v: MotionMode): String = v.name
    @TypeConverter fun toMotion(v: String): MotionMode = runCatching { MotionMode.valueOf(v) }.getOrDefault(MotionMode.FOOTBALL)

    @TypeConverter fun fromAccessory(v: AccessoryType): String = v.name
    @TypeConverter fun toAccessory(v: String): AccessoryType = runCatching { AccessoryType.valueOf(v) }.getOrDefault(AccessoryType.NONE)

    @TypeConverter fun fromProp(v: PropType): String = v.name
    @TypeConverter fun toProp(v: String): PropType = runCatching { PropType.valueOf(v) }.getOrDefault(PropType.NONE)
}

@Database(entities = [LiveCharacterConfig::class], version = 1, exportSchema = false)
@TypeConverters(EnumConverters::class)
abstract class DeviceQueenDatabase : RoomDatabase() {
    abstract fun characterDao(): DeviceQueenDao

    companion object {
        @Volatile
        private var INSTANCE: DeviceQueenDatabase? = null

        fun getInstance(context: Context): DeviceQueenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeviceQueenDatabase::class.java,
                    "device_queen_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object BuiltInCatalog {
    val packs = listOf(
        CharacterPack(
            id = "core",
            title = "Core Champions",
            description = "Striker Nova, Crown Queenie & Voxel Bot ready offline",
            badge = "BUNDLED",
            sizeLabel = "0.8 MB",
            accentColorHex = "#C8FF3E"
        ),
        CharacterPack(
            id = "arcade",
            title = "Neon Arcade Pack",
            description = "Hoverboard Skater, Astro Bunny & Hyper Cube 3D",
            badge = "FREE PACK",
            sizeLabel = "1.2 MB",
            accentColorHex = "#38E8FF"
        ),
        CharacterPack(
            id = "showstoppers",
            title = "Stage & Hero Acts",
            description = "Guitar Rockstar, Web Hero & Siuu Legend FX",
            badge = "NEW ACTS",
            sizeLabel = "1.4 MB",
            accentColorHex = "#FF4D8D"
        )
    )

    val defaultCharacters: List<LiveCharacterConfig> = listOf(
        LiveCharacterConfig(
            id = "striker_nova",
            name = "Striker Nova",
            tagline = "Runs & juggles a 3D football across your screen",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.STRIKER,
            motionMode = MotionMode.FOOTBALL,
            accessory = AccessoryType.NONE,
            prop = PropType.SOCCER_BALL,
            primaryColorHex = "#C8FF3E",
            secondaryColorHex = "#38E8FF",
            accentColorHex = "#FF6B3D",
            previewDrawableKey = "striker",
            packId = "core",
            isBuiltIn = true,
            isFavorite = true,
            isDownloaded = true,
            bounceStrength = 1.15f
        ),
        LiveCharacterConfig(
            id = "crown_queenie",
            name = "Crown Queenie",
            tagline = "Royal mascot with floating crown & glowing cape",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.QUEENIE,
            motionMode = MotionMode.HOVER_WAVE,
            accessory = AccessoryType.CROWN,
            prop = PropType.STAR_ORB,
            primaryColorHex = "#FF4D8D",
            secondaryColorHex = "#38E8FF",
            accentColorHex = "#FFC94A",
            previewDrawableKey = "queenie",
            packId = "core",
            isBuiltIn = true,
            isFavorite = true,
            isDownloaded = true,
            bounceStrength = 1.0f
        ),
        LiveCharacterConfig(
            id = "cyber_bot_k9",
            name = "Cyber Bot K-9",
            tagline = "Hovering LED visor bot with orbiting star ring",
            kind = CharacterKind.MODEL_3D,
            archetype = ModelArchetype.CYBER_BOT,
            motionMode = MotionMode.HOVER_WAVE,
            accessory = AccessoryType.ANTENNA,
            prop = PropType.MINI_DRONE,
            primaryColorHex = "#38E8FF",
            secondaryColorHex = "#C8FF3E",
            accentColorHex = "#FF4D8D",
            previewDrawableKey = "cyberbot",
            packId = "core",
            isBuiltIn = true,
            isFavorite = false,
            isDownloaded = true,
            bounceStrength = 0.9f
        ),
        LiveCharacterConfig(
            id = "rockstar_melody",
            name = "Stage Guitarist",
            tagline = "Sings & strums live guitar to your music player beats",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.SKATER,
            motionMode = MotionMode.GUITAR_PLAY,
            accessory = AccessoryType.CAP,
            prop = PropType.GUITAR,
            primaryColorHex = "#FF4D8D",
            secondaryColorHex = "#FFC94A",
            accentColorHex = "#38E8FF",
            packId = "showstoppers",
            isBuiltIn = true,
            isFavorite = true,
            isDownloaded = true,
            bounceStrength = 1.1f
        ),
        LiveCharacterConfig(
            id = "web_hero_x",
            name = "Sky Web Hero",
            tagline = "Swings across your screen on glowing energy webs",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.QUEENIE,
            motionMode = MotionMode.WEB_SWING,
            accessory = AccessoryType.NONE,
            prop = PropType.STAR_ORB,
            primaryColorHex = "#FF3B5C",
            secondaryColorHex = "#2E6BFF",
            accentColorHex = "#38E8FF",
            packId = "showstoppers",
            isBuiltIn = true,
            isFavorite = false,
            isDownloaded = true,
            bounceStrength = 1.25f
        ),
        LiveCharacterConfig(
            id = "siuu_champion",
            name = "Goal Legend 7",
            tagline = "Performs iconic leaping celebration with stadium lights",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.STRIKER,
            motionMode = MotionMode.SIUU_GOAL,
            accessory = AccessoryType.CROWN,
            prop = PropType.SOCCER_BALL,
            primaryColorHex = "#FFC94A",
            secondaryColorHex = "#3DFF9C",
            accentColorHex = "#FF4D8D",
            packId = "showstoppers",
            isBuiltIn = true,
            isFavorite = false,
            isDownloaded = true,
            bounceStrength = 1.3f
        ),
        LiveCharacterConfig(
            id = "skater_blaze",
            name = "Skater Blaze",
            tagline = "Cruises your bottom dock on a neon hoverboard",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.SKATER,
            motionMode = MotionMode.RUN_LOOP,
            accessory = AccessoryType.CAP,
            prop = PropType.HOVERBOARD,
            primaryColorHex = "#FF9F43",
            secondaryColorHex = "#38E8FF",
            accentColorHex = "#C8FF3E",
            packId = "arcade",
            isBuiltIn = true,
            isDownloaded = false,
            bounceStrength = 1.0f
        ),
        LiveCharacterConfig(
            id = "astro_bunny",
            name = "Astro Bunny",
            tagline = "Low-gravity bunny dancing to your phone tilt",
            kind = CharacterKind.CARTOON_RIG,
            archetype = ModelArchetype.ASTRO_BUNNY,
            motionMode = MotionMode.DANCE,
            accessory = AccessoryType.EARS,
            prop = PropType.STAR_ORB,
            primaryColorHex = "#A78BFA",
            secondaryColorHex = "#FF4D8D",
            accentColorHex = "#38E8FF",
            packId = "arcade",
            isBuiltIn = true,
            isDownloaded = false,
            bounceStrength = 1.3f
        ),
        LiveCharacterConfig(
            id = "voxel_cube_3d",
            name = "Hyper Cube 3D",
            tagline = "True 3D rotating cube mascot with backflip tricks",
            kind = CharacterKind.MODEL_3D,
            archetype = ModelArchetype.VOXEL_CUBE,
            motionMode = MotionMode.BACKFLIP,
            accessory = AccessoryType.HALO,
            prop = PropType.SOCCER_BALL,
            primaryColorHex = "#C8FF3E",
            secondaryColorHex = "#FF4D8D",
            accentColorHex = "#38E8FF",
            packId = "arcade",
            isBuiltIn = true,
            isDownloaded = false,
            bounceStrength = 1.2f
        )
    )
}
