package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessoryType
import com.example.data.model.MotionMode
import com.example.data.model.PropType
import com.example.data.model.StickerFilterPreset
import com.example.data.model.StickerMaskShape
import com.example.engine.StickerEditOptions
import com.example.ui.state.StudioMediaState
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalMagenta
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoltLime

@Composable
fun StudioMediaTab(
    mediaState: StudioMediaState,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onUpdateStickerOptions: ((StickerEditOptions) -> StickerEditOptions) -> Unit,
    onUpdateVideoFps: (Int) -> Unit,
    onSaveMediaSticker: (String, MotionMode, AccessoryType, PropType, Boolean) -> Unit,
    onAnalyzeWithAi: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedMotion by remember { mutableStateOf(MotionMode.FOOTBALL) }
    var selectedAccessory by remember { mutableStateOf(AccessoryType.CROWN) }
    var selectedProp by remember { mutableStateOf(PropType.SOCCER_BALL) }

    val outlinePalette = listOf("#FFFFFF", "#C8FF3E", "#38E8FF", "#FF4D8D", "#FFC94A")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Picker Action Buttons (Zero-permission Android Photo Picker)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickImage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("pick_image_button")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Image", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickVideo,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, PlasmaCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PlasmaCyan),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("pick_video_button")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Video", maxLines = 1)
                }
            }
        }

        // Offline Processing Preview Box
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        mediaState.isProcessing -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = VoltLime)
                                Spacer(Modifier.height(10.dp))
                                Text("Processing offline on device…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        mediaState.processedPreview != null -> {
                            Image(
                                bitmap = mediaState.processedPreview.asImageBitmap(),
                                contentDescription = "Processed live sticker preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = PlasmaCyan,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Pick any photo or video to turn it into a live sticker",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "100% offline • No storage permission needed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VoltLime
                                )
                            }
                        }
                    }
                }
            }
        }

        if (mediaState.sourceBitmap != null) {
            item {
                OutlinedButton(
                    onClick = onAnalyzeWithAi,
                    border = BorderStroke(1.5.dp, PlasmaCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PlasmaCyan),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("studio_media_ai_scan_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analyze with Gemini AI for Style & Rig")
                }
            }
        }

        // Extracted video frame strip when video mode is active
        if (mediaState.isVideoMode && mediaState.rawVideoFrames.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "EXTRACTED SPRITE FRAMES (${mediaState.rawVideoFrames.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = PlasmaCyan
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(mediaState.rawVideoFrames) { index, bmp ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Box(modifier = Modifier.size(64.dp)) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Video frame ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sprite Speed", style = MaterialTheme.typography.bodySmall)
                        Text("${mediaState.frameFps} FPS", style = MaterialTheme.typography.labelMedium, color = VoltLime)
                    }
                    Slider(
                        value = mediaState.frameFps.toFloat(),
                        onValueChange = { onUpdateVideoFps(it.toInt()) },
                        valueRange = 2f..16f,
                        colors = SliderDefaults.colors(thumbColor = VoltLime, activeTrackColor = VoltLime)
                    )
                }
            }
        }

        // Error message if any
        if (mediaState.errorMessage != null) {
            item {
                Text(
                    text = mediaState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Sticker Editor Controls
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("STICKER CUTOUT & STYLE", style = MaterialTheme.typography.labelMedium, color = VoltLime)

                    // Background cutout slider
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Background Cutout", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${(mediaState.editOptions.removeBackgroundTolerance * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = PlasmaCyan
                        )
                    }
                    Slider(
                        value = mediaState.editOptions.removeBackgroundTolerance,
                        onValueChange = { v -> onUpdateStickerOptions { it.copy(removeBackgroundTolerance = v) } },
                        valueRange = 0f..0.65f,
                        colors = SliderDefaults.colors(thumbColor = PlasmaCyan, activeTrackColor = PlasmaCyan)
                    )

                    // Outline thickness
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Die-Cut Outline Width", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${mediaState.editOptions.outlineWidthDp.toInt()} dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = VoltLime
                        )
                    }
                    Slider(
                        value = mediaState.editOptions.outlineWidthDp,
                        onValueChange = { v -> onUpdateStickerOptions { it.copy(outlineWidthDp = v) } },
                        valueRange = 0f..12f,
                        colors = SliderDefaults.colors(thumbColor = VoltLime, activeTrackColor = VoltLime)
                    )

                    // Outline Color Swatches
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        outlinePalette.forEach { hex ->
                            val selected = mediaState.editOptions.outlineColorHex.equals(hex, ignoreCase = true)
                            val c = Color(android.graphics.Color.parseColor(hex))
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) RoyalMagenta else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateStickerOptions { it.copy(outlineColorHex = hex) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected outline color",
                                        tint = if (hex == "#FFFFFF" || hex == "#C8FF3E" || hex == "#FFC94A") ObsidianVoid else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Mask Shape Chips
                    Text("Mask Shape", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StickerMaskShape.entries.forEach { shape ->
                            FilterChip(
                                selected = mediaState.editOptions.maskShape == shape,
                                onClick = { onUpdateStickerOptions { it.copy(maskShape = shape) } },
                                label = { Text(shape.label) }
                            )
                        }
                    }

                    // Color Filter Chips
                    Text("Color Filter", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StickerFilterPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = mediaState.editOptions.filterPreset == preset,
                                onClick = { onUpdateStickerOptions { it.copy(filterPreset = preset) } },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }
            }
        }

        // Character Metadata & Live Action
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Sticker Name") },
                    placeholder = { Text("e.g., My Hero Striker") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Motion Moment", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MotionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMotion == mode,
                            onClick = { selectedMotion = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Companion Prop", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PropType.entries.forEach { prop ->
                        FilterChip(
                            selected = selectedProp == prop,
                            onClick = { selectedProp = prop },
                            label = { Text(prop.label) }
                        )
                    }
                }
                Text("Accessory", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccessoryType.entries.forEach { acc ->
                        FilterChip(
                            selected = selectedAccessory == acc,
                            onClick = { selectedAccessory = acc },
                            label = { Text(acc.label) }
                        )
                    }
                }
            }
        }

        // Save & Launch Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveMediaSticker(name, selectedMotion, selectedAccessory, selectedProp, false) },
                    enabled = mediaState.sourceBitmap != null && !mediaState.isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_sticker_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Only")
                }
                Button(
                    onClick = { onSaveMediaSticker(name, selectedMotion, selectedAccessory, selectedProp, true) },
                    enabled = mediaState.sourceBitmap != null && !mediaState.isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = VoltLime, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                        .testTag("save_launch_sticker_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save & Launch")
                }
            }
        }
    }
}
