package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AnchorPreset
import com.example.data.model.DeviceTelemetry
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.LiveSceneSettings
import com.example.data.model.MomentTrigger
import com.example.ui.components.LiveCharacterCanvas
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun ControlScreen(
    activeCharacter: LiveCharacterConfig,
    settings: LiveSceneSettings,
    telemetry: DeviceTelemetry,
    onApplyAnchor: (AnchorPreset) -> Unit,
    onUpdatePosition: (Float, Float) -> Unit,
    onUpdateSettings: ((LiveSceneSettings) -> LiveSceneSettings) -> Unit,
    onSelectMoment: (MomentTrigger) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestMusicAccess: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Position & Moments",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Pin exact device coordinates, sensors & permissions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Draggable Phone Screen Position Pad
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DRAG CHARACTER POSITION", style = MaterialTheme.typography.labelMedium, color = VoltLime)
                        Text(
                            "X ${(settings.posX * 100).toInt()}% • Y ${(settings.posY * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = PlasmaCyan
                        )
                    }

                    // Realistic mini phone screen coordinate pad
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(176.dp)
                            .height(280.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(ObsidianVoid)
                            .border(2.dp, PlasmaCyan.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    onUpdatePosition(offset.x / size.width, offset.y / size.height)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    onUpdatePosition(
                                        change.position.x / size.width,
                                        change.position.y / size.height
                                    )
                                }
                            }
                            .testTag("device_position_pad")
                    ) {
                        val wPx = with(LocalDensity.current) { maxWidth.toPx() }
                        val hPx = with(LocalDensity.current) { maxHeight.toPx() }
                        val markerSize = 54.dp
                        val markerPx = with(LocalDensity.current) { markerSize.toPx() }

                        // Notch pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .width(54.dp)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        )
                        // Faint lock clock mockup
                        Text(
                            text = "09:41",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 44.dp)
                        )
                        // Faint dock bar mockup
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        )

                        // Live draggable character marker
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = ((wPx * settings.posX) - markerPx / 2f).roundToInt(),
                                        y = ((hPx * settings.posY) - markerPx / 2f).roundToInt()
                                    )
                                }
                                .size(markerSize)
                                .clip(CircleShape)
                                .background(VoltLime.copy(alpha = 0.16f))
                                .border(1.5.dp, VoltLime, CircleShape)
                        ) {
                            LiveCharacterCanvas(
                                character = activeCharacter,
                                allowRoaming = false,
                                groundFraction = 0.88f,
                                scaleMultiplier = 1.05f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Edge Anchor Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnchorPreset.entries.filter { it != AnchorPreset.CUSTOM }.forEach { preset ->
                            FilterChip(
                                selected = settings.anchorPreset == preset,
                                onClick = { onApplyAnchor(preset) },
                                modifier = Modifier.testTag("anchor_chip_${preset.name.lowercase()}"),
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }
            }
        }

        // Live Physics & Size Sliders
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = ObsidianCard) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("DISPLAY TUNING", style = MaterialTheme.typography.labelMedium, color = VoltLime)

                    SliderRow("Character Scale", "${(settings.scale * 100).toInt()}%", settings.scale, 0.55f..1.85f) { v ->
                        onUpdateSettings { it.copy(scale = v) }
                    }
                    SliderRow("Animation Speed", "${"%.1f".format(settings.speed)}x", settings.speed, 0.35f..2.2f) { v ->
                        onUpdateSettings { it.copy(speed = v) }
                    }
                    SliderRow("Opacity", "${(settings.opacity * 100).toInt()}%", settings.opacity, 0.25f..1.0f) { v ->
                        onUpdateSettings { it.copy(opacity = v) }
                    }
                    SliderRow("Tilt Sensitivity", "${(settings.tiltStrength * 100).toInt()}%", settings.tiltStrength, 0.1f..1.5f) { v ->
                        onUpdateSettings { it.copy(tiltStrength = v) }
                    }

                    ToggleRow("Accelerometer Tilt Physics", settings.tiltPhysicsEnabled) { v ->
                        onUpdateSettings { it.copy(tiltPhysicsEnabled = v) }
                    }
                    ToggleRow("Shake Phone for Backflip", settings.shakeToTrickEnabled) { v ->
                        onUpdateSettings { it.copy(shakeToTrickEnabled = v) }
                    }
                    ToggleRow("Touch-Through Overlay (Pass Taps)", settings.touchThroughEnabled) { v ->
                        onUpdateSettings { it.copy(touchThroughEnabled = v) }
                    }
                    ToggleRow("Show Ground Shadow", settings.showShadow) { v ->
                        onUpdateSettings { it.copy(showShadow = v) }
                    }
                    ToggleRow("Haptic Tap Reactions", settings.hapticsEnabled) { v ->
                        onUpdateSettings { it.copy(hapticsEnabled = v) }
                    }
                    ToggleRow("Wallpaper Pitch Grid", settings.wallpaperShowGrid) { v ->
                        onUpdateSettings { it.copy(wallpaperShowGrid = v) }
                    }
                }
            }
        }

        // Motion, Physics & Battery Power Controls
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = ObsidianCard) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PHYSICS, TELEPORT & POWER", style = MaterialTheme.typography.labelMedium, color = VoltLime)
                        Text(
                            if (telemetry.isScreenOn) "Screen Awake" else "Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telemetry.isScreenOn) MintOnline else TrophyGold
                        )
                    }

                    ToggleRow("Pause When Screen Is Off", settings.pauseWhenScreenOff) { v ->
                        onUpdateSettings { it.copy(pauseWhenScreenOff = v) }
                    }
                    ToggleRow("Rotation Gravity Fall", settings.rotationFallEnabled) { v ->
                        onUpdateSettings { it.copy(rotationFallEnabled = v) }
                    }
                    ToggleRow("Auto Teleport Position", settings.autoTeleportEnabled) { v ->
                        onUpdateSettings { it.copy(autoTeleportEnabled = v) }
                    }
                    if (settings.autoTeleportEnabled) {
                        SliderRow(
                            label = "Teleport Interval",
                            valueText = "${settings.teleportIntervalSec}s",
                            value = settings.teleportIntervalSec.toFloat(),
                            range = 8f..120f
                        ) { v ->
                            onUpdateSettings { it.copy(teleportIntervalSec = v.roundToInt()) }
                        }
                    }
                    ToggleRow("Cross-Screen Run on Wake", settings.crossScreenRunEnabled) { v ->
                        onUpdateSettings { it.copy(crossScreenRunEnabled = v) }
                    }
                    ToggleRow("Music Auto-React", settings.musicAutoReactEnabled) { v ->
                        onUpdateSettings { it.copy(musicAutoReactEnabled = v) }
                    }
                }
            }
        }

        // User-Wanted Moments
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = ObsidianCard) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SMART MOMENTS", style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = MintOnline, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${telemetry.batteryPercent}%${if (telemetry.isCharging) " • Charging" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintOnline
                            )
                        }
                    }

                    MomentTrigger.entries.forEach { trigger ->
                        val selected = settings.momentTrigger == trigger
                        Surface(
                            onClick = { onSelectMoment(trigger) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) VoltLime.copy(alpha = 0.14f) else ObsidianVoid.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) VoltLime else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        trigger.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) VoltLime else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        trigger.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Active moment", tint = VoltLime)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Device Environment & Permissions Checklist
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = ObsidianCard) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("DEVICE ENVIRONMENT & PERMISSIONS", style = MaterialTheme.typography.labelMedium, color = VoltLime)

                    PermissionRow(
                        title = "Display Over Other Apps",
                        subtitle = if (telemetry.canDrawOverlays) "Granted • Ready for floating character" else "Needed for outer screen overlay",
                        granted = telemetry.canDrawOverlays,
                        icon = Icons.Filled.Layers,
                        actionLabel = "Grant",
                        onAction = onRequestOverlayPermission
                    )
                    PermissionRow(
                        title = "Notifications",
                        subtitle = if (telemetry.hasNotificationPermission) "Granted • Shows live stop control" else "Recommended for overlay controls",
                        granted = telemetry.hasNotificationPermission,
                        icon = Icons.Filled.Notifications,
                        actionLabel = "Allow",
                        onAction = onRequestNotificationPermission
                    )
                    PermissionRow(
                        title = "Home & Lock Live Wallpaper",
                        subtitle = if (telemetry.isWallpaperActive) "Active on your device" else "Apply to Home & Lock Screen",
                        granted = telemetry.isWallpaperActive,
                        icon = Icons.Filled.Wallpaper,
                        actionLabel = "Apply",
                        onAction = onOpenWallpaperPicker
                    )
                    PermissionRow(
                        title = "Music Track Access (Optional)",
                        subtitle = if (telemetry.hasNotificationListenerAccess) {
                            "Granted • Reads song titles for act matching"
                        } else {
                            "Optional • Enables artist & track-specific moves"
                        },
                        granted = telemetry.hasNotificationListenerAccess,
                        icon = Icons.Filled.MusicNote,
                        actionLabel = "Enable",
                        onAction = onRequestMusicAccess
                    )
                    PermissionRow(
                        title = "Motion Accelerometer",
                        subtitle = if (telemetry.hasAccelerometer) "Detected • Tilt & shake active" else "Not detected on device",
                        granted = telemetry.hasAccelerometer,
                        icon = Icons.Filled.Sensors,
                        actionLabel = "",
                        onAction = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = VoltLime, activeTrackColor = VoltLime)
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = VoltLime)
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) MintOnline else TrophyGold,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (granted) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Granted", tint = MintOnline, modifier = Modifier.size(22.dp))
        } else if (actionLabel.isNotBlank()) {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel)
            }
        } else {
            Icon(Icons.Filled.Warning, contentDescription = "Unavailable", tint = TrophyGold)
        }
    }
}
