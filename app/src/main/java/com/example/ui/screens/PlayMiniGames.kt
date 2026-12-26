package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveCharacterConfig
import com.example.ui.components.LiveCharacterCanvas
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalMagenta
import com.example.ui.theme.VoltLime
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun TicTacToeCard(
    character: LiveCharacterConfig,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var board by remember { mutableStateOf(List(9) { "" }) }
    var status by remember { mutableStateOf("Your turn (X) vs ${character.name} (O)") }
    var wins by remember { mutableIntStateOf(0) }
    var losses by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    fun checkWinner(b: List<String>): String? {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (line in lines) {
            val a = b[line[0]]
            if (a.isNotEmpty() && a == b[line[1]] && a == b[line[2]]) return a
        }
        return if (b.all { it.isNotEmpty() }) "DRAW" else null
    }

    fun pickBotMove(b: List<String>): Int {
        // 1. Win if possible
        for (i in 0..8) {
            if (b[i].isEmpty()) {
                val test = b.toMutableList().also { it[i] = "O" }
                if (checkWinner(test) == "O") return i
            }
        }
        // 2. Block player win
        for (i in 0..8) {
            if (b[i].isEmpty()) {
                val test = b.toMutableList().also { it[i] = "X" }
                if (checkWinner(test) == "X") return i
            }
        }
        // 3. Center or random open
        if (b[4].isEmpty()) return 4
        val open = (0..8).filter { b[it].isEmpty() }
        return open.random()
    }

    fun tapCell(index: Int) {
        if (gameOver || board[index].isNotEmpty()) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val afterPlayer = board.toMutableList().also { it[index] = "X" }
        val result1 = checkWinner(afterPlayer)
        if (result1 != null) {
            board = afterPlayer
            gameOver = true
            when (result1) {
                "X" -> { wins++; status = "You win! ${character.name} claps!" }
                "DRAW" -> status = "It's a draw! Rematch?"
            }
            return
        }
        val botMove = pickBotMove(afterPlayer)
        afterPlayer[botMove] = "O"
        val result2 = checkWinner(afterPlayer)
        board = afterPlayer
        if (result2 != null) {
            gameOver = true
            when (result2) {
                "O" -> { losses++; status = "${character.name} wins with a SUUUU flip!" }
                "DRAW" -> status = "It's a draw! Rematch?"
            }
        } else {
            status = "Your turn (X) vs ${character.name} (O)"
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TIC-TAC-TOE", style = MaterialTheme.typography.labelMedium, color = VoltLime)
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "W $wins • L $losses",
                    style = MaterialTheme.typography.labelMedium,
                    color = PlasmaCyan
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0..2) {
                            val idx = row * 3 + col
                            val value = board[idx]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.25f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (value.isEmpty()) ObsidianVoid else ObsidianCardHigh)
                                    .clickable { tapCell(idx) }
                                    .testTag("ttt_cell_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (value == "X") VoltLime else RoyalMagenta
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    board = List(9) { "" }
                    gameOver = false
                    status = "Your turn (X) vs ${character.name} (O)"
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ttt_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("New Match")
            }
        }
    }
}

@Composable
fun HideAndSeekCard(
    character: LiveCharacterConfig,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var active by remember { mutableStateOf(false) }
    var hidingSpot by remember { mutableIntStateOf(Random.nextInt(6)) }
    var score by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("Tap Start to catch ${character.name} peeking!") }

    LaunchedEffect(active, hidingSpot) {
        if (active) {
            delay(1850L)
            hidingSpot = (hidingSpot + Random.nextInt(1, 6)) % 6
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, PlasmaCyan.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("HIDE & SEEK", style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "Caught: $score",
                    style = MaterialTheme.typography.labelMedium,
                    color = MintOnline
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0..2) {
                            val spot = row * 3 + col
                            val isHere = active && spot == hidingSpot
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isHere) ObsidianCardHigh else ObsidianVoid)
                                    .clickable {
                                        if (!active) {
                                            active = true
                                            message = "Find ${character.name} before it teleports!"
                                            return@clickable
                                        }
                                        if (isHere) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            score++
                                            message = "GOTCHA! Streak $score • Misses $misses"
                                            hidingSpot = (hidingSpot + Random.nextInt(1, 6)) % 6
                                        } else {
                                            misses++
                                            message = "Nope! Try another portal spot!"
                                        }
                                    }
                                    .testTag("hs_spot_$spot"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isHere) {
                                    LiveCharacterCanvas(
                                        character = character,
                                        allowRoaming = false,
                                        groundFraction = 0.88f,
                                        scaleMultiplier = 1.15f,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = if (active) "✦" else "PORTAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PlasmaCyan.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    active = !active
                    if (active) {
                        score = 0
                        misses = 0
                        hidingSpot = Random.nextInt(6)
                        message = "Find ${character.name} before it teleports!"
                    } else {
                        message = "Paused • Final caught score: $score"
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("hs_toggle_button")
            ) {
                Text(if (active) "Stop Hide & Seek" else "Start Hide & Seek")
            }
        }
    }
}
