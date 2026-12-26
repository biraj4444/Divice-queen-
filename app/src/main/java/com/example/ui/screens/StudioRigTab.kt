package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessoryType
import com.example.data.model.AiCharacterBlueprint
import com.example.data.model.CharacterKind
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.ModelArchetype
import com.example.data.model.MotionMode
import com.example.data.model.PropType
import com.example.ui.components.LiveCharacterCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalMagenta
import com.example.ui.theme.VoltLime

@Composable
fun StudioRigTab(
    presetBlueprint: AiCharacterBlueprint?,
    onClearPreset: () -> Unit,
    onSaveCustom3D: (String, ModelArchetype, MotionMode, AccessoryType, PropType, String, String, String, Float, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("My Striker 3D") }
    var archetype by remember { mutableStateOf(ModelArchetype.STRIKER) }
    var motionMode by remember { mutableStateOf(MotionMode.FOOTBALL) }
    var accessory by remember { mutableStateOf(AccessoryType.CROWN) }
    var prop by remember { mutableStateOf(PropType.SOCCER_BALL) }
    var primaryHex by remember { mutableStateOf("#C8FF3E") }
    var secondaryHex by remember { mutableStateOf("#38E8FF") }
    var accentHex by remember { mutableStateOf("#FF4D8D") }
    var bounce by remember { mutableFloatStateOf(1.1f) }

    LaunchedEffect(presetBlueprint) {
        if (presetBlueprint != null) {
            name = presetBlueprint.title.removePrefix("Sample: ").trim()
            archetype = presetBlueprint.suggestedArchetype
            motionMode = presetBlueprint.suggestedMotion
            accessory = presetBlueprint.suggestedAccessory
            prop = presetBlueprint.suggestedProp
            primaryHex = presetBlueprint.primaryHex
            secondaryHex = presetBlueprint.secondaryHex
            accentHex = presetBlueprint.accentHex
            onClearPreset()
        }
    }

    val liveDraft = remember(name, archetype, motionMode, accessory, prop, primaryHex, secondaryHex, accentHex, bounce) {
        LiveCharacterConfig(
            id = "draft_preview",
            name = name,
            tagline = "Live 3D Studio Preview",
            kind = if (archetype == ModelArchetype.VOXEL_CUBE) CharacterKind.MODEL_3D else CharacterKind.CARTOON_RIG,
            archetype = archetype,
            motionMode = motionMode,
            accessory = accessory,
            prop = prop,
            primaryColorHex = primaryHex,
            secondaryColorHex = secondaryHex,
            accentColorHex = accentHex,
            bounceStrength = bounce
        )
    }

    val swatches = listOf("#C8FF3E", "#38E8FF", "#FF4D8D", "#FFC94A", "#A78BFA", "#FF6B3D", "#3DFF9C")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real-time 3D interactive preview viewport
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianCard,
                border = BorderStroke(1.5.dp, PlasmaCyan.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    LiveCharacterCanvas(
                        character = liveDraft,
                        allowRoaming = true,
                        groundFraction = 0.82f,
                        onTapReaction = {},
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "LIVE 3D RIG • TAP CHARACTER",
                            style = MaterialTheme.typography.labelSmall,
                            color = VoltLime,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Character Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rig_name_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BODY MODEL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModelArchetype.entries.forEach { item ->
                        FilterChip(
                            selected = archetype == item,
                            onClick = { archetype = item },
                            label = { Text(item.label) }
                        )
                    }
                }

                Text("MOTION STYLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MotionMode.entries.forEach { item ->
                        FilterChip(
                            selected = motionMode == item,
                            onClick = { motionMode = item },
                            label = { Text(item.label) }
                        )
                    }
                }

                Text("ACCESSORY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccessoryType.entries.forEach { item ->
                        FilterChip(
                            selected = accessory == item,
                            onClick = { accessory = item },
                            label = { Text(item.label) }
                        )
                    }
                }

                Text("COMPANION PROP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PropType.entries.forEach { item ->
                        FilterChip(
                            selected = prop == item,
                            onClick = { prop = item },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = ObsidianCard) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("COLOR PALETTE", style = MaterialTheme.typography.labelMedium, color = VoltLime)
                    SwatchPickerRow("Primary", primaryHex, swatches) { primaryHex = it }
                    SwatchPickerRow("Secondary", secondaryHex, swatches) { secondaryHex = it }
                    SwatchPickerRow("Accent", accentHex, swatches) { accentHex = it }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bounce Energy", style = MaterialTheme.typography.bodySmall)
                        Text("${(bounce * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                    }
                    Slider(
                        value = bounce,
                        onValueChange = { bounce = it },
                        valueRange = 0.4f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = VoltLime, activeTrackColor = VoltLime)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSaveCustom3D(name, archetype, motionMode, accessory, prop, primaryHex, secondaryHex, accentHex, bounce, false)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_3d_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Rig")
                }
                Button(
                    onClick = {
                        onSaveCustom3D(name, archetype, motionMode, accessory, prop, primaryHex, secondaryHex, accentHex, bounce, true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VoltLime, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                        .testTag("save_launch_3d_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Build & Launch")
                }
            }
        }
    }
}

@Composable
private fun SwatchPickerRow(
    label: String,
    selectedHex: String,
    swatches: List<String>,
    onPick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { hex ->
                val selected = selectedHex.equals(hex, ignoreCase = true)
                val color = Color(android.graphics.Color.parseColor(hex))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onPick(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = "Selected $label color",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
