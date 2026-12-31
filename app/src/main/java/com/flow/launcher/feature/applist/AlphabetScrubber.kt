package com.flow.launcher.feature.applist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.core.designsystem.LocalFlowColors
import kotlin.math.roundToInt

/**
 * Custom one-handed vertical Alphabet Navigation scrubber with a teardrop bubble
 * that tracks the user's finger directly beside the scrollbar (never blocking the screen center).
 *
 * Uses placement-only Modifier.offset { IntOffset(...) } for 60fps zero-recomposition tracking.
 */
@Composable
fun AlphabetScrubber(
    availableLetters: List<Char>,
    hapticEnabled: Boolean,
    sensitivity: Float,
    isOnRight: Boolean = true,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val letters = remember(availableLetters) {
        if (availableLetters.isEmpty()) listOf('#') + ('A'..'Z').toList() else availableLetters
    }
    val haptic = LocalHapticFeedback.current
    val flowColors = LocalFlowColors.current
    val density = LocalDensity.current

    var containerHeightPx by remember { mutableFloatStateOf(1f) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var activeTouchY by remember { mutableFloatStateOf(0f) }

    val bubbleSizeDp = 54.dp
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
    val horizontalGapPx = with(density) { 42.dp.toPx() }

    fun indexForY(y: Float): Int {
        val normalized = (y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.9999f)
        val adjusted = (0.5f + (normalized - 0.5f) * sensitivity.coerceIn(0.6f, 1.6f))
            .coerceIn(0f, 0.9999f)
        return (adjusted * letters.size).toInt().coerceIn(0, letters.lastIndex)
    }

    fun emitAtY(y: Float) {
        activeTouchY = y.coerceIn(bubbleSizePx / 2f, (containerHeightPx - bubbleSizePx / 2f).coerceAtLeast(bubbleSizePx / 2f))
        val letter = letters[indexForY(y)]
        if (letter != activeLetter) {
            activeLetter = letter
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onLetterSelected(letter)
        }
    }

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = if (isOnRight) Alignment.TopEnd else Alignment.TopStart
    ) {
        // Vertical A-Z rail
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .onSizeChanged { containerHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(letters, sensitivity, hapticEnabled) {
                    detectTapGestures(
                        onPress = { offset ->
                            emitAtY(offset.y)
                            tryAwaitRelease()
                            activeLetter = null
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
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null }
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

        // Teardrop indicator right beside the finger (to the left when rail is on the right, or vice versa)
        activeLetter?.let { ch ->
            val teardropShape = remember(isOnRight) {
                if (isOnRight) {
                    // Pointed bottom-right tail pointing straight toward the right-hand thumb
                    RoundedCornerShape(
                        topStart = 28.dp,
                        topEnd = 28.dp,
                        bottomStart = 28.dp,
                        bottomEnd = 4.dp
                    )
                } else {
                    // Pointed bottom-left tail pointing straight toward the left-hand thumb
                    RoundedCornerShape(
                        topStart = 28.dp,
                        topEnd = 28.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 28.dp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset {
                        val x = if (isOnRight) -horizontalGapPx.roundToInt() else horizontalGapPx.roundToInt()
                        val y = (activeTouchY - bubbleSizePx / 2f).roundToInt()
                        IntOffset(x, y)
                    }
                    .size(bubbleSizeDp)
                    .clip(teardropShape)
                    .background(flowColors.panelSurface.copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), teardropShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
