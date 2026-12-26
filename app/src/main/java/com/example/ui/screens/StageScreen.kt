package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DeviceTelemetry
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.LiveSceneSettings
import com.example.data.model.MotionMode
import com.example.ui.components.LiveCharacterCanvas
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalMagenta
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoltLime

@Composable
fun StageScreen(
    activeCharacter: LiveCharacterConfig,
    characters: List<LiveCharacterConfig>,
    settings: LiveSceneSettings,
    telemetry: DeviceTelemetry,
    isOverlayRunning: Boolean,
    onSelectCharacter: (LiveCharacterConfig) -> Unit,
    onSelectMotion: (MotionMode) -> Unit,
    onToggleTiltPhysics: (Boolean) -> Unit,
    onLaunchOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var triggerCount by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top brand bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Live 3D & Sticker Stage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    isLive = isOverlayRunning,
                    isOfflineReady = true
                )
            }
        }

        // Interactive Hero Live Stage Card
        item {
            HeroStageCard(
                character = activeCharacter,
                settings = settings,
                triggerCount = triggerCount,
                onTapStage = {
                    if (settings.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    triggerCount++
                }
            )
        }

        // Primary Launch Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedContent(
                    targetState = isOverlayRunning,
                    modifier = Modifier.weight(1.25f),
                    label = "overlay_cta"
                ) { running ->
                    if (running) {
                        Button(
                            onClick = onStopOverlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("stop_overlay_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMagenta,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Stop Overlay", maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onLaunchOverlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("launch_overlay_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltLime,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Launch Live", maxLines = 1)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenWallpaper,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("set_wallpaper_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, PlasmaCyan.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PlasmaCyan)
                ) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wallpaper", maxLines = 1)
                }
            }
        }

        // Instant Action Moment Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LIVE ACTION MOMENT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MotionMode.entries.forEach { mode ->
                        val selected = activeCharacter.motionMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMotion(mode) },
                            modifier = Modifier.testTag("motion_chip_${mode.name.lowercase()}"),
                            label = { Text(mode.label, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    imageVector = motionIcon(mode),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VoltLime.copy(alpha = 0.2f),
                                selectedLabelColor = VoltLime,
                                selectedLeadingIconColor = VoltLime
                            )
                        )
                    }
                }
            }
        }

        // Featured Characters Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "READY CHARACTERS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        onClick = onOpenStudio,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("stage_create_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Create New",
                                style = MaterialTheme.typography.labelLarge,
                                color = VoltLime
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(characters, key = { it.id }) { char ->
                        CharacterThumbCard(
                            character = char,
                            isSelected = char.id == activeCharacter.id,
                            onClick = { onSelectCharacter(char) }
                        )
                    }
                }
            }
        }

        // Quick Physics & Device Moment Bar
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PlasmaCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Sensors, contentDescription = null, tint = PlasmaCyan)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Tilt Physics & Shake Tricks",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Battery ${telemetry.batteryPercent}% • ${if (telemetry.isCharging) "Charging" else settings.momentTrigger.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.tiltPhysicsEnabled,
                        onCheckedChange = onToggleTiltPhysics,
                        modifier = Modifier.testTag("stage_tilt_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = VoltLime
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStageCard(
    character: LiveCharacterConfig,
    settings: LiveSceneSettings,
    triggerCount: Int,
    onTapStage: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_stage)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10.5f)
            .clip(RoundedCornerShape(26.dp))
            .border(1.5.dp, VoltLime.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_hero_stage,
            contentDescription = stringResource(R.string.cd_hero_stage),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Atmospheric dark scrim so character pops crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x880B0E18),
                            Color(0x440B0E18),
                            Color(0xCC0B0E18)
                        )
                    )
                )
        )

        // Live animated character canvas right on top of holographic pitch!
        LiveCharacterCanvas(
            character = character,
            speedMultiplier = settings.speed,
            scaleMultiplier = settings.scale * 0.96f,
            opacity = settings.opacity,
            showShadow = settings.showShadow,
            allowRoaming = true,
            groundFraction = 0.80f,
            fullScreenFxStyle = settings.fullScreenFxStyle,
            behaviorMode = settings.behaviorMode,
            isMusicActive = settings.testBeatEnabled,
            musicBpm = settings.musicBpm,
            onTapReaction = onTapStage,
            externalTriggerCount = triggerCount,
            modifier = Modifier
                .fillMaxSize()
                .testTag("hero_live_canvas")
        )

        // Top HUD chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianVoid.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, PlasmaCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${character.kind.label.uppercase()} • ${character.motionMode.label.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PlasmaCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianVoid.copy(alpha = 0.72f)
            ) {
                Text(
                    text = "TAP TO KICK",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltLime,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        // Bottom character caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = character.name,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Anchor: ${settings.anchorPreset.label} (${(settings.posX * 100).toInt()}%, ${(settings.posY * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = VoltLime
            )
        }
    }
}

@Composable
private fun CharacterThumbCard(
    character: LiveCharacterConfig,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val drawableRes = when (character.previewDrawableKey) {
        "striker" -> R.drawable.img_preset_striker
        "queenie" -> R.drawable.img_preset_queenie
        "cyberbot" -> R.drawable.img_preset_cyberbot
        else -> null
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) ObsidianCardHigh else ObsidianCard,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) VoltLime else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(136.dp)
            .testTag("character_card_${character.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianVoid),
                contentAlignment = Alignment.Center
            ) {
                if (drawableRes != null) {
                    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
                    AsyncImage(
                        model = drawableRes,
                        contentDescription = character.name,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LiveCharacterCanvas(
                        character = character,
                        allowRoaming = false,
                        groundFraction = 0.85f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!character.isDownloaded) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianVoid.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "GET",
                            style = MaterialTheme.typography.labelSmall,
                            color = TrophyGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = character.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = character.kind.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) VoltLime else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusBadge(isLive: Boolean, isOfflineReady: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (isLive) MintOnline.copy(alpha = 0.16f) else ObsidianCard,
        border = BorderStroke(
            1.dp,
            if (isLive) MintOnline.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isLive) MintOnline else PlasmaCyan)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isLive) "LIVE" else if (isOfflineReady) "OFFLINE READY" else "IDLE",
                style = MaterialTheme.typography.labelSmall,
                color = if (isLive) MintOnline else PlasmaCyan
            )
        }
    }
}

fun motionIcon(mode: MotionMode) = when (mode) {
    MotionMode.FOOTBALL -> Icons.Filled.SportsSoccer
    MotionMode.RUN_LOOP -> Icons.Filled.DirectionsRun
    MotionMode.DANCE -> Icons.Filled.MusicNote
    MotionMode.BACKFLIP -> Icons.Filled.Refresh
    MotionMode.HOVER_WAVE -> Icons.Filled.WavingHand
    MotionMode.PERCH -> Icons.Outlined.Chair
    MotionMode.GUITAR_PLAY -> Icons.Filled.MusicNote
    MotionMode.WEB_SWING -> Icons.Filled.Bolt
    MotionMode.HERO_ENTRY -> Icons.Filled.Bolt
    MotionMode.SIUU_GOAL -> Icons.Filled.SportsSoccer
}
