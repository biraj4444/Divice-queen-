package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CharacterBehaviorMode
import com.example.data.model.DeviceTelemetry
import com.example.data.model.FullScreenFxStyle
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.LiveSceneSettings
import com.example.data.model.MotionMode
import com.example.data.model.NowPlayingInfo
import com.example.ui.components.LiveCharacterCanvas
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalMagenta
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoltLime

@Composable
fun PlayScreen(
    activeCharacter: LiveCharacterConfig,
    settings: LiveSceneSettings,
    nowPlaying: NowPlayingInfo,
    telemetry: DeviceTelemetry,
    onSelectMotion: (MotionMode) -> Unit,
    onUpdateSettings: ((LiveSceneSettings) -> LiveSceneSettings) -> Unit,
    onGrantMusicAccess: () -> Unit,
    onTeleportNow: () -> Unit,
    onDropFallNow: () -> Unit,
    onCrossDashNow: () -> Unit,
    onOpenReplaceCharacter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fallTrigger by remember { mutableIntStateOf(0) }
    var teleportTrigger by remember { mutableIntStateOf(0) }
    var dashTrigger by remember { mutableIntStateOf(0) }

    val musicActive = settings.testBeatEnabled || (settings.musicAutoReactEnabled && nowPlaying.isAudioPlaying)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Music & Play Hub",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Beat-reactive acts, full-screen FX, sleep & mini-games",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live Stage FX + Action Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ObsidianVoid)
            ) {
                LiveCharacterCanvas(
                    character = activeCharacter,
                    speedMultiplier = settings.speed,
                    scaleMultiplier = settings.scale * 0.95f,
                    fullScreenFxStyle = settings.fullScreenFxStyle,
                    behaviorMode = settings.behaviorMode,
                    isMusicActive = musicActive,
                    musicBpm = settings.musicBpm,
                    fallTriggerCount = fallTrigger,
                    teleportTriggerCount = teleportTrigger,
                    dashTriggerCount = dashTrigger,
                    onTapReaction = {},
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianVoid.copy(alpha = 0.78f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (musicActive) MintOnline else TrophyGold)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (musicActive) "BEAT ACTIVE ${settings.musicBpm} BPM" else "MODE: ${settings.behaviorMode.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (musicActive) MintOnline else TrophyGold
                            )
                        }
                    }
                }
            }
        }

        // Action Triggers: Teleport, Gravity Fall, Cross Dash, Replace
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        teleportTrigger++
                        onTeleportNow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlasmaCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("play_teleport_button")
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Teleport")
                }
                Button(
                    onClick = {
                        fallTrigger++
                        onDropFallNow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMagenta, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("play_fall_button")
                ) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Drop Fall")
                }
                OutlinedButton(
                    onClick = {
                        dashTrigger++
                        onCrossDashNow()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Screen Dash")
                }
                OutlinedButton(
                    onClick = onOpenReplaceCharacter,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Replace")
                }
            }
        }

        // Music Player Live Sync Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, if (musicActive) MintOnline.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MintOnline)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("MUSIC PLAYER LIVE SYNC", style = MaterialTheme.typography.labelMedium, color = MintOnline)
                                Text(
                                    text = when {
                                        nowPlaying.trackTitle.isNotBlank() -> "${nowPlaying.trackTitle} • ${nowPlaying.artistName}"
                                        nowPlaying.isAudioPlaying -> "Audio detected from active music app!"
                                        settings.testBeatEnabled -> "Test beat groove active"
                                        else -> "Play any music app or enable Test Beat"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Auto-react when music plays", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.musicAutoReactEnabled,
                            onCheckedChange = { en -> onUpdateSettings { it.copy(musicAutoReactEnabled = en) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = MintOnline)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Test Beat Sync (Demo Groove)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.testBeatEnabled,
                            onCheckedChange = { en -> onUpdateSettings { it.copy(testBeatEnabled = en) } },
                            modifier = Modifier.testTag("music_test_beat_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = VoltLime)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Beat Tempo (BPM)", style = MaterialTheme.typography.bodySmall)
                        Text("${settings.musicBpm} BPM", style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                    }
                    Slider(
                        value = settings.musicBpm.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(musicBpm = v.toInt()) } },
                        valueRange = 70f..180f,
                        colors = SliderDefaults.colors(thumbColor = VoltLime, activeTrackColor = VoltLime)
                    )

                    if (!telemetry.hasNotificationListenerAccess) {
                        OutlinedButton(
                            onClick = onGrantMusicAccess,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_music_access_button")
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Enable Other-App Track Detection (Optional)")
                        }
                    } else {
                        Text(
                            text = "Track detection enabled • Reads song title & auto-picks Guitar/Hero/Goal act!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintOnline
                        )
                    }
                }
            }
        }

        // Signature Acts & Full-Screen Style FX
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = ObsidianCard) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SIGNATURE ACTS", style = MaterialTheme.typography.labelMedium, color = VoltLime)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            MotionMode.GUITAR_PLAY,
                            MotionMode.WEB_SWING,
                            MotionMode.HERO_ENTRY,
                            MotionMode.SIUU_GOAL,
                            MotionMode.DANCE
                        ).forEach { act ->
                            FilterChip(
                                selected = activeCharacter.motionMode == act,
                                onClick = { onSelectMotion(act) },
                                modifier = Modifier.testTag("sig_act_${act.name.lowercase()}"),
                                label = { Text(act.label) }
                            )
                        }
                    }

                    Text("FULL-SCREEN FX STYLE", style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FullScreenFxStyle.entries.forEach { fx ->
                            FilterChip(
                                selected = settings.fullScreenFxStyle == fx,
                                onClick = { onUpdateSettings { it.copy(fullScreenFxStyle = fx) } },
                                label = { Text(fx.label) }
                            )
                        }
                    }

                    Text("COMPANION MODE", style = MaterialTheme.typography.labelMedium, color = RoyalMagenta)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            CharacterBehaviorMode.ACTIVE to Icons.Filled.PlayArrow,
                            CharacterBehaviorMode.SLEEP to Icons.Filled.Bedtime,
                            CharacterBehaviorMode.PAUSED to Icons.Filled.Stop
                        ).forEach { (mode, icon) ->
                            FilterChip(
                                selected = settings.behaviorMode == mode,
                                onClick = { onUpdateSettings { it.copy(behaviorMode = mode) } },
                                label = { Text(mode.label) },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Interactive Mini-Games
        item {
            TicTacToeCard(character = activeCharacter)
        }
        item {
            HideAndSeekCard(character = activeCharacter)
        }
    }
}
