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
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.rememberUpdatedState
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
 * Continuous proportional scrollbar slider + A-Z quick index with GPU-accelerated teardrop bubble.
 *
 * - Slides pixel-by-pixel via [onFractionChanged] (no choppy letter-to-letter jumping!).
 * - Shows a sleek Lucian.lab scrollbar track & thumb that tracks list scroll progress in real time.
 * - Teardrop bubble tracks the finger directly beside the rail with 0 recompositions on GPU.
 */
@Composable
fun AlphabetScrubber(
    availableLetters: List<Char>,
    hapticEnabled: Boolean,
    sensitivity: Float,
    isOnRight: Boolean = true,
    scrollProgress: () -> Float = { 0f },
    activeLetterOverride: Char? = null,
    onFractionChanged: ((Float) -> Unit)? = null,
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
    var internalLetter by remember { mutableStateOf<Char?>(null) }
    var targetTouchY by remember { mutableFloatStateOf(0f) }

    val bubbleSizeDp = 52.dp
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
    val thumbHeightDp = 42.dp
    val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
    val horizontalGapPx = with(density) { 46.dp.toPx() }

    val displayLetter = activeLetterOverride ?: internalLetter

    val smoothYState = animateFloatAsState(
        targetValue = targetTouchY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scrubber_y"
    )
    val bubbleScaleState = animateFloatAsState(
        targetValue = if (isTouching && displayLetter != null) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scrubber_scale"
    )
    val bubbleAlphaState = animateFloatAsState(
        targetValue = if (isTouching && displayLetter != null) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "scrubber_alpha"
    )

    fun fractionForY(y: Float): Float {
        val raw = (y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return (0.5f + (raw - 0.5f) * sensitivity.coerceIn(0.6f, 1.6f)).coerceIn(0f, 1f)
    }

    val currentOnFractionChanged by rememberUpdatedState(onFractionChanged)
    val currentOnLetterSelected by rememberUpdatedState(onLetterSelected)

    fun updateAtY(y: Float) {
        val half = bubbleSizePx / 2f
        targetTouchY = y.coerceIn(half, (containerHeightPx - half).coerceAtLeast(half))
        val fraction = fractionForY(y)

        val fractionCb = currentOnFractionChanged
        if (fractionCb != null) {
            fractionCb(fraction)
        }

        val idx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val letter = letters[idx]
        if (letter != internalLetter) {
            internalLetter = letter
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (fractionCb == null) {
                currentOnLetterSelected(letter)
            }
        }
    }

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = if (isOnRight) Alignment.TopEnd else Alignment.TopStart
    ) {
        // Touch area + sleek vertical scrollbar track + thumb + subtle A-Z marks
        Box(
            modifier = Modifier
                .width(36.dp)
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
        ) {
            // Subtle scrollbar track on outer edge
            Box(
                modifier = Modifier
                    .align(if (isOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f))
            )

            // Smooth GPU-tracked scrollbar thumb pill
            Box(
                modifier = Modifier
                    .align(if (isOnRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 3.dp)
                    .graphicsLayer {
                        val maxTravel = (containerHeightPx - thumbHeightPx).coerceAtLeast(0f)
                        val progress = if (isTouching) {
                            ((smoothYState.value - bubbleSizePx / 2f) /
                                (containerHeightPx - bubbleSizePx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        } else {
                            scrollProgress().coerceIn(0f, 1f)
                        }
                        translationY = progress * maxTravel
                        scaleX = if (isTouching) 1.35f else 1f
                    }
                    .width(5.dp)
                    .height(thumbHeightDp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )

            // Compact A-Z guide letters beside the track
            Column(
                modifier = Modifier
                    .align(if (isOnRight) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(
                        start = if (isOnRight) 4.dp else 12.dp,
                        end = if (isOnRight) 12.dp else 4.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    )
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                letters.forEach { ch ->
                    val isSelected = isTouching && ch == displayLetter
                    Text(
                        text = ch.toString(),
                        fontSize = if (isSelected) 12.sp else 9.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            flowColors.wallpaperTextSecondary.copy(alpha = 0.72f)
                        }
                    )
                }
            }
        }

        // GPU-only teardrop indicator right beside the finger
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

        if (displayLetter != null) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = if (isOnRight) -horizontalGapPx else horizontalGapPx
                        translationY = smoothYState.value - bubbleSizePx / 2f
                        scaleX = bubbleScaleState.value
                        scaleY = bubbleScaleState.value
                        alpha = bubbleAlphaState.value
                    }
                    .size(bubbleSizeDp)
                    .clip(teardropShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), teardropShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayLetter.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
