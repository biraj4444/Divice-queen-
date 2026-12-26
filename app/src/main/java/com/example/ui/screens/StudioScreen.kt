package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccessoryType
import com.example.data.model.AiCharacterBlueprint
import com.example.data.model.ModelArchetype
import com.example.data.model.MotionMode
import com.example.data.model.PropType
import com.example.engine.StickerEditOptions
import com.example.ui.state.AiUiState
import com.example.ui.state.StudioMediaState
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.VoltLime
import com.example.ui.theme.WarmCoralError

@Composable
fun StudioScreen(
    mediaState: StudioMediaState,
    aiState: AiUiState,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onUpdateStickerOptions: ((StickerEditOptions) -> StickerEditOptions) -> Unit,
    onUpdateVideoFps: (Int) -> Unit,
    onSaveMediaSticker: (String, MotionMode, AccessoryType, PropType, Boolean) -> Unit,
    onSaveCustom3D: (String, ModelArchetype, MotionMode, AccessoryType, PropType, String, String, String, Float, Boolean) -> Unit,
    onRequestAiIdea: (String) -> Unit,
    onAnalyzeMediaWithAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var presetRigFromAi by remember { mutableStateOf<AiCharacterBlueprint?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Creation Studio",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Build live stickers, video sprites & AI 3D rigs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val tabs = listOf("Sticker/Video", "3D Builder", "AI Lab")
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = VoltLime,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.testTag("studio_tab_$index"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (index) {
                                    0 -> Icons.Filled.Image
                                    1 -> Icons.Filled.Brush
                                    else -> Icons.Filled.AutoAwesome
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(title, maxLines = 1)
                        }
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> StudioMediaTab(
                mediaState = mediaState,
                onPickImage = onPickImage,
                onPickVideo = onPickVideo,
                onUpdateStickerOptions = onUpdateStickerOptions,
                onUpdateVideoFps = onUpdateVideoFps,
                onSaveMediaSticker = onSaveMediaSticker,
                onAnalyzeWithAi = {
                    onAnalyzeMediaWithAi()
                    selectedTab = 2
                }
            )
            1 -> StudioRigTab(
                presetBlueprint = presetRigFromAi,
                onClearPreset = { presetRigFromAi = null },
                onSaveCustom3D = onSaveCustom3D
            )
            2 -> AiIdeaLabTab(
                aiState = aiState,
                hasSelectedImage = mediaState.sourceBitmap != null,
                onRequestAiIdea = onRequestAiIdea,
                onAnalyzeSelectedImage = onAnalyzeMediaWithAi,
                onApplyBlueprintToBuilder = { bp ->
                    presetRigFromAi = bp
                    selectedTab = 1
                }
            )
        }
    }
}

@Composable
private fun AiIdeaLabTab(
    aiState: AiUiState,
    hasSelectedImage: Boolean,
    onRequestAiIdea: (String) -> Unit,
    onAnalyzeSelectedImage: () -> Unit,
    onApplyBlueprintToBuilder: (AiCharacterBlueprint) -> Unit
) {
    var prompt by rememberSaveable { mutableStateOf("Cartoon footballer kicking a neon ball") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Gemini status banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MintOnline.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MintOnline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MintOnline,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.ai_firebase_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe your character or moment") },
                placeholder = { Text("e.g., Galaxy queen with crown hovering by clock") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_prompt_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onRequestAiIdea(prompt) },
                    enabled = aiState !is AiUiState.Loading,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(52.dp)
                        .testTag("ai_generate_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (aiState is AiUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ObsidianVoid,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Designing…", maxLines = 1)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Design with AI", maxLines = 1)
                    }
                }
                if (hasSelectedImage) {
                    OutlinedButton(
                        onClick = onAnalyzeSelectedImage,
                        enabled = aiState !is AiUiState.Loading,
                        border = BorderStroke(1.5.dp, PlasmaCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PlasmaCyan),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("ai_analyze_photo_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Photo", maxLines = 1)
                    }
                }
            }
        }

        when (aiState) {
            is AiUiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = WarmCoralError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarmCoralError.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = WarmCoralError,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Gemini Request Error",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmCoralError
                                )
                                Text(
                                    aiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            is AiUiState.Success -> {
                val bp = aiState.blueprint
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.5.dp, VoltLime.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MintOnline.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "LIVE GEMINI BLUEPRINT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintOnline,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(bp.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(bp.concept, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "Rig: ${bp.suggestedArchetype.label} • Motion: ${bp.suggestedMotion.label} • Prop: ${bp.suggestedProp.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PlasmaCyan
                            )
                            Text(bp.stickerPromptTip, style = MaterialTheme.typography.bodySmall, color = VoltLime)
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { onApplyBlueprintToBuilder(bp) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltLime,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("apply_ai_sample_button")
                            ) {
                                Text("Open in 3D Builder")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
