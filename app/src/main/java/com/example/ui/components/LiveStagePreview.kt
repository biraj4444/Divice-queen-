package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.CharacterBehaviorMode
import com.example.data.model.FullScreenFxStyle
import com.example.data.model.LiveCharacterConfig
import com.example.engine.Character3DEngine
import com.example.engine.FullScreenFxRenderer

/**
 * Composable viewport rendering the exact same [Character3DEngine] and [FullScreenFxRenderer]
 * used by the Live Wallpaper and Floating Overlay Services, guaranteeing WYSIWYG fidelity.
 */
@Composable
fun LiveCharacterCanvas(
    character: LiveCharacterConfig,
    modifier: Modifier = Modifier,
    speedMultiplier: Float = 1f,
    scaleMultiplier: Float = 1f,
    opacity: Float = 1f,
    showShadow: Boolean = true,
    allowRoaming: Boolean = true,
    groundFraction: Float = 0.84f,
    anchorXFraction: Float = 0.5f,
    fullScreenFxStyle: FullScreenFxStyle = FullScreenFxStyle.NONE,
    behaviorMode: CharacterBehaviorMode = CharacterBehaviorMode.ACTIVE,
    isMusicActive: Boolean = false,
    musicBpm: Int = 118,
    onTapReaction: (() -> Unit)? = null,
    externalTriggerCount: Int = 0,
    fallTriggerCount: Int = 0,
    teleportTriggerCount: Int = 0,
    dashTriggerCount: Int = 0
) {
    val engine = remember { Character3DEngine() }
    val fxRenderer = remember { FullScreenFxRenderer() }
    var frameTick by remember { mutableFloatStateOf(0f) }
    var lastHandledTrigger by remember { mutableIntStateOf(0) }
    var lastHandledFall by remember { mutableIntStateOf(0) }
    var lastHandledTeleport by remember { mutableIntStateOf(0) }
    var lastHandledDash by remember { mutableIntStateOf(0) }

    LaunchedEffect(externalTriggerCount) {
        if (externalTriggerCount != lastHandledTrigger) {
            lastHandledTrigger = externalTriggerCount
            engine.triggerReaction("GOAL! ★")
        }
    }
    LaunchedEffect(fallTriggerCount) {
        if (fallTriggerCount != lastHandledFall) {
            lastHandledFall = fallTriggerCount
            engine.triggerGravityFall()
        }
    }
    LaunchedEffect(teleportTriggerCount) {
        if (teleportTriggerCount != lastHandledTeleport) {
            lastHandledTeleport = teleportTriggerCount
            engine.triggerTeleportFx()
        }
    }
    LaunchedEffect(dashTriggerCount) {
        if (dashTriggerCount != lastHandledDash) {
            lastHandledDash = dashTriggerCount
            engine.triggerCrossScreenDash()
        }
    }

    LaunchedEffect(character.id, speedMultiplier, allowRoaming, isMusicActive, musicBpm, behaviorMode) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                    engine.step(
                        dtSeconds = dt,
                        config = character,
                        speedMultiplier = speedMultiplier,
                        allowRoaming = allowRoaming,
                        isMusicActive = isMusicActive,
                        musicBpm = musicBpm,
                        behaviorMode = behaviorMode
                    )
                    frameTick += dt
                }
                lastNs = now
            }
        }
    }

    Canvas(
        modifier = modifier.then(
            if (onTapReaction != null) {
                Modifier.pointerInput(character.id) {
                    detectTapGestures {
                        engine.triggerReaction("NICE! ★")
                        onTapReaction()
                    }
                }
            } else {
                Modifier
            }
        )
    ) {
        if (frameTick >= 0f) {
            val native = drawContext.canvas.nativeCanvas
            if (fullScreenFxStyle != FullScreenFxStyle.NONE && behaviorMode != CharacterBehaviorMode.PAUSED) {
                val p = runCatching { android.graphics.Color.parseColor(character.primaryColorHex) }.getOrDefault(android.graphics.Color.parseColor("#C8FF3E"))
                val s = runCatching { android.graphics.Color.parseColor(character.secondaryColorHex) }.getOrDefault(android.graphics.Color.parseColor("#38E8FF"))
                val a = runCatching { android.graphics.Color.parseColor(character.accentColorHex) }.getOrDefault(android.graphics.Color.parseColor("#FF4D8D"))
                fxRenderer.drawFx(
                    canvas = native,
                    style = fullScreenFxStyle,
                    width = size.width,
                    height = size.height,
                    timeSec = engine.simTime,
                    beatPulse = engine.currentBeatPulse,
                    primaryColor = p,
                    secondaryColor = s,
                    accentColor = a
                )
            }
            if (behaviorMode != CharacterBehaviorMode.PAUSED) {
                val unitSize = (minOf(size.width, size.height) * 0.52f * scaleMultiplier)
                    .coerceIn(36f, size.height * 0.78f)
                engine.drawCharacter(
                    canvas = native,
                    config = character,
                    centerX = size.width * anchorXFraction,
                    groundY = size.height * groundFraction,
                    unitSize = unitSize,
                    stageHalfWidth = size.width * 0.34f,
                    showShadow = showShadow,
                    opacity = opacity,
                    allowHorizontalRoam = allowRoaming,
                    behaviorMode = behaviorMode,
                    isMusicActive = isMusicActive
                )
            }
        }
    }
}
