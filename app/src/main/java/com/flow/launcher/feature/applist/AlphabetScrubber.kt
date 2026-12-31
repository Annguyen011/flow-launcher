package com.flow.launcher.feature.applist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.core.designsystem.LocalFlowColors

/**
 * Custom one-handed vertical Alphabet Navigation scrubber.
 * Supports left/right handedness, sensitivity scaling, haptic feedback,
 * and Vietnamese diacritic bucket mapping via '#' + A..Z.
 */
@Composable
fun AlphabetScrubber(
    availableLetters: List<Char>,
    hapticEnabled: Boolean,
    sensitivity: Float,
    onLetterSelected: (Char) -> Unit,
    onScrubActiveChanged: (Char?) -> Unit,
    modifier: Modifier = Modifier
) {
    val letters = remember(availableLetters) {
        if (availableLetters.isEmpty()) listOf('#') + ('A'..'Z').toList() else availableLetters
    }
    val haptic = LocalHapticFeedback.current
    val flowColors = LocalFlowColors.current

    var containerHeightPx by remember { mutableFloatStateOf(1f) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    fun indexForY(y: Float): Int {
        val normalized = (y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.9999f)
        // Apply sensitivity around center
        val adjusted = (0.5f + (normalized - 0.5f) * sensitivity.coerceIn(0.6f, 1.6f))
            .coerceIn(0f, 0.9999f)
        return (adjusted * letters.size).toInt().coerceIn(0, letters.lastIndex)
    }

    fun emitAtY(y: Float) {
        val letter = letters[indexForY(y)]
        if (letter != activeLetter) {
            activeLetter = letter
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onLetterSelected(letter)
            onScrubActiveChanged(letter)
        }
    }

    Column(
        modifier = modifier
            .width(34.dp)
            .fillMaxHeight()
            .onSizeChanged { containerHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(letters, sensitivity, hapticEnabled) {
                detectTapGestures(
                    onPress = { offset ->
                        emitAtY(offset.y)
                        tryAwaitRelease()
                        activeLetter = null
                        onScrubActiveChanged(null)
                    }
                )
            }
            .pointerInput(letters, sensitivity, hapticEnabled) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> emitAtY(offset.y) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        emitAtY(change.position.y)
                    },
                    onDragEnd = {
                        activeLetter = null
                        onScrubActiveChanged(null)
                    },
                    onDragCancel = {
                        activeLetter = null
                        onScrubActiveChanged(null)
                    }
                )
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        letters.forEach { ch ->
            val isSelected = ch == activeLetter
            Text(
                text = ch.toString(),
                fontSize = if (isSelected) 13.sp else 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else flowColors.wallpaperTextSecondary
            )
        }
    }
}

@Composable
fun AlphabetBubbleOverlay(
    letter: Char,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(flowColors.panelSurface.copy(alpha = 0.88f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
