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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CharacterKind
import com.example.data.model.CharacterPack
import com.example.data.model.LiveCharacterConfig
import com.example.ui.components.LiveCharacterCanvas
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalMagenta
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoltLime

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    RIGS("3D & Rigs"),
    STICKERS("Stickers"),
    CUSTOM("My Creations"),
    FAVORITES("Favorites")
}

@Composable
fun LibraryScreen(
    characters: List<LiveCharacterConfig>,
    packs: List<CharacterPack>,
    activeCharacterId: String,
    onSelectAndApply: (LiveCharacterConfig) -> Unit,
    onDownloadPack: (String, String) -> Unit,
    onToggleFavorite: (LiveCharacterConfig) -> Unit,
    onDuplicate: (LiveCharacterConfig) -> Unit,
    onDelete: (LiveCharacterConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }

    val filtered = remember(characters, filter) {
        when (filter) {
            LibraryFilter.ALL -> characters
            LibraryFilter.RIGS -> characters.filter { it.kind == CharacterKind.MODEL_3D || it.kind == CharacterKind.CARTOON_RIG }
            LibraryFilter.STICKERS -> characters.filter { it.kind == CharacterKind.IMAGE_STICKER || it.kind == CharacterKind.VIDEO_SPRITE }
            LibraryFilter.CUSTOM -> characters.filter { !it.isBuiltIn }
            LibraryFilter.FAVORITES -> characters.filter { it.isFavorite }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Character Library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${characters.size} ready • Offline packs & custom creations",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Offline Packs Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OFFLINE PACKS", style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                packs.forEach { pack ->
                    val packChars = characters.filter { it.packId == pack.id }
                    val allReady = packChars.isNotEmpty() && packChars.all { it.isDownloaded }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(pack.title, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(android.graphics.Color.parseColor(pack.accentColorHex)).copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = if (allReady) "READY OFFLINE" else pack.sizeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(android.graphics.Color.parseColor(pack.accentColorHex)),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = pack.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            if (allReady) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Pack downloaded offline",
                                    tint = MintOnline,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                Button(
                                    onClick = { onDownloadPack(pack.id, pack.title) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VoltLime, contentColor = ObsidianVoid),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Get")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryFilter.entries.forEach { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        modifier = Modifier.testTag("lib_filter_${item.name.lowercase()}"),
                        label = { Text(item.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No characters here yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Create a live sticker, video sprite, or 3D rig in Studio!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { char ->
                LibraryCharacterCard(
                    character = char,
                    isActive = char.id == activeCharacterId,
                    onApply = { onSelectAndApply(char) },
                    onToggleFavorite = { onToggleFavorite(char) },
                    onDuplicate = { onDuplicate(char) },
                    onDelete = { onDelete(char) }
                )
            }
        }
    }
}

@Composable
private fun LibraryCharacterCard(
    character: LiveCharacterConfig,
    isActive: Boolean,
    onApply: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val drawableRes = when (character.previewDrawableKey) {
        "striker" -> R.drawable.img_preset_striker
        "queenie" -> R.drawable.img_preset_queenie
        "cyberbot" -> R.drawable.img_preset_cyberbot
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isActive) ObsidianCardHigh else ObsidianCard,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) VoltLime else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianVoid),
                    contentAlignment = Alignment.Center
                ) {
                    if (drawableRes != null) {
                        val preview = if (LocalInspectionMode.current) painterResource(drawableRes) else null
                        AsyncImage(
                            model = drawableRes,
                            contentDescription = character.name,
                            placeholder = preview,
                            error = preview,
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
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = VoltLime.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VoltLime,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = character.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${character.kind.label} • ${character.motionMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PlasmaCyan
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (character.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite_character),
                            tint = if (character.isFavorite) RoyalMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Duplicate character",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (!character.isBuiltIn) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.cd_delete_character),
                                tint = TrophyGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Button(
                    onClick = onApply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (character.isDownloaded) VoltLime else PlasmaCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = if (character.isDownloaded) Icons.Filled.PlayArrow else Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isActive) "Selected" else if (character.isDownloaded) "Use Live" else "Download")
                }
            }
        }
    }
}
