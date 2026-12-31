package com.flow.launcher.feature.applist

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.core.designsystem.LocalFlowColors

/**
 * Ultra-smooth 60fps one-handed Alphabet Navigation scrubber:
 * - Single unified awaitEachGesture loop (zero gesture conflict / zero first-frame hitch).
 * - GPU-accelerated graphicsLayer translationY + spring scale/alpha (zero layout pass on drag).
 * - Teardrop bubble tracks the finger directly beside the rail.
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
    var isTouching by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var targetTouchY by remember { mutableFloatStateOf(0f) }

    val bubbleSizeDp = 52.dp
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
    val horizontalGapPx = with(density) { 44.dp.toPx() }

    // State objects read ONLY inside graphicsLayer -> ZERO recomposition at 60/120fps!
    val smoothYState = animateFloatAsState(
        targetValue = targetTouchY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scrubber_y"
    )
    val bubbleScaleState = animateFloatAsState(
        targetValue = if (isTouching && activeLetter != null) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scrubber_scale"
    )
    val bubbleAlphaState = animateFloatAsState(
        targetValue = if (isTouching && activeLetter != null) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "scrubber_alpha"
    )

    fun indexForY(y: Float): Int {
        val normalized = (y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.9999f)
        val adjusted = (0.5f + (normalized - 0.5f) * sensitivity.coerceIn(0.6f, 1.6f))
            .coerceIn(0f, 0.9999f)
        return (adjusted * letters.size).toInt().coerceIn(0, letters.lastIndex)
    }

    fun updateAtY(y: Float) {
        val half = bubbleSizePx / 2f
        targetTouchY = y.coerceIn(half, (containerHeightPx - half).coerceAtLeast(half))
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
        // Unified single-pass gesture rail — never conflicts or drops frames
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .onSizeChanged { containerHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(letters, sensitivity, hapticEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isTouching = true
                        updateAtY(down.position.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            updateAtY(change.position.y)
                        }
                        isTouching = false
                    }
                }
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            letters.forEach { ch ->
                val isSelected = isTouching && ch == activeLetter
                Text(
                    text = ch.toString(),
                    fontSize = if (isSelected) 13.sp else 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else flowColors.wallpaperTextSecondary
                )
            }
        }

        // GPU-only teardrop indicator (zero relayout while sliding)
        val teardropShape = remember(isOnRight) {
            if (isOnRight) {
                RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = 28.dp,
                    bottomEnd = 4.dp
                )
            } else {
                RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 28.dp
                )
            }
        }

        val displayChar = activeLetter
        if (displayChar != null) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val a = bubbleAlphaState.value
                        translationX = if (isOnRight) -horizontalGapPx else horizontalGapPx
                        translationY = smoothYState.value - bubbleSizePx / 2f
                        scaleX = bubbleScaleState.value
                        scaleY = bubbleScaleState.value
                        alpha = a
                    }
                    .size(bubbleSizeDp)
                    .clip(teardropShape)
                    .background(flowColors.panelSurface.copy(alpha = 0.94f))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), teardropShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayChar.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
