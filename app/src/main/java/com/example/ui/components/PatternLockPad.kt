package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceWhite
import kotlin.math.hypot

/**
 * Reusable 3x3 Android-style pattern lock canvas with intermediate dot snapping,
 * haptic feedback, and dynamic sizing.
 */
@Composable
fun PatternLockPad(
    isError: Boolean = false,
    isSuccess: Boolean = false,
    showPattern: Boolean = true,
    resetKey: Int = 0,
    onPatternStart: () -> Unit = {},
    onPatternComplete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val selectedDots = remember { mutableStateListOf<Int>() }
    var dragPosition by remember { mutableStateOf<Offset?>(null) }

    val latestOnStart by rememberUpdatedState(onPatternStart)
    val latestOnComplete by rememberUpdatedState(onPatternComplete)

    LaunchedEffect(resetKey) {
        selectedDots.clear()
        dragPosition = null
    }

    val activeColor: Color = when {
        isError -> DangerRed
        isSuccess -> SuccessGreen
        else -> RoyalBlue
    }
    val borderColor: Color = when {
        isError -> DangerRed.copy(alpha = 0.5f)
        isSuccess -> SuccessGreen.copy(alpha = 0.5f)
        else -> BorderSlate
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 264.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceWhite)
            .border(1.2.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(8.dp)
            .testTag("pattern_lock_pad"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    fun dotCenter(index: Int): Offset {
                        val row = index / 3
                        val col = index % 3
                        val cellW = size.width / 3f
                        val cellH = size.height / 3f
                        return Offset(
                            x = col * cellW + cellW / 2f,
                            y = row * cellH + cellH / 2f
                        )
                    }

                    fun hitDot(position: Offset): Int? {
                        val hitRadius = minOf(size.width, size.height) / 6.5f
                        for (i in 0..8) {
                            val center = dotCenter(i)
                            if (hypot(position.x - center.x, position.y - center.y) <= hitRadius) {
                                return i
                            }
                        }
                        return null
                    }

                    fun intermediateDot(from: Int, to: Int): Int? {
                        val r1 = from / 3
                        val c1 = from % 3
                        val r2 = to / 3
                        val c2 = to % 3
                        val dr = kotlin.math.abs(r2 - r1)
                        val dc = kotlin.math.abs(c2 - c1)
                        return if ((dr == 2 && dc == 0) || (dr == 0 && dc == 2) || (dr == 2 && dc == 2)) {
                            ((r1 + r2) / 2) * 3 + ((c1 + c2) / 2)
                        } else {
                            null
                        }
                    }

                    fun addDot(index: Int) {
                        if (index in selectedDots) return
                        val prev = selectedDots.lastOrNull()
                        if (prev != null) {
                            val mid = intermediateDot(prev, index)
                            if (mid != null && mid !in selectedDots) {
                                selectedDots.add(mid)
                            }
                        }
                        selectedDots.add(index)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    detectDragGestures(
                        onDragStart = { startOffset ->
                            selectedDots.clear()
                            latestOnStart()
                            dragPosition = startOffset
                            hitDot(startOffset)?.let { addDot(it) }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pos = change.position
                            dragPosition = pos
                            hitDot(pos)?.let { addDot(it) }
                        },
                        onDragEnd = {
                            dragPosition = null
                            if (selectedDots.isNotEmpty()) {
                                latestOnComplete(selectedDots.joinToString("-"))
                            }
                        },
                        onDragCancel = {
                            dragPosition = null
                            selectedDots.clear()
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { /* keep taps consumed smoothly */ }
                }
        ) {
            val cellW = size.width / 3f
            val cellH = size.height / 3f
            val dotCenters = List(9) { idx ->
                val row = idx / 3
                val col = idx % 3
                Offset(col * cellW + cellW / 2f, row * cellH + cellH / 2f)
            }

            val baseRadius = minOf(size.width, size.height) * 0.032f
            val outerRingRadius = minOf(size.width, size.height) * 0.095f
            val strokeW = minOf(size.width, size.height) * 0.022f

            // Connecting lines between selected dots (hidden in stealth mode)
            if (showPattern) {
                for (i in 0 until selectedDots.size - 1) {
                    drawLine(
                        color = activeColor.copy(alpha = 0.72f),
                        start = dotCenters[selectedDots[i]],
                        end = dotCenters[selectedDots[i + 1]],
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                // Active trailing line while dragging
                val currentPos = dragPosition
                val lastDot = selectedDots.lastOrNull()
                if (currentPos != null && lastDot != null) {
                    drawLine(
                        color = activeColor.copy(alpha = 0.4f),
                        start = dotCenters[lastDot],
                        end = currentPos,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 9 grid dots
            dotCenters.forEachIndexed { idx, center ->
                val isSelected = showPattern && (idx in selectedDots)
                if (isSelected) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.16f),
                        radius = outerRingRadius,
                        center = center
                    )
                    drawCircle(
                        color = activeColor,
                        radius = baseRadius * 1.25f,
                        center = center
                    )
                } else {
                    drawCircle(
                        color = SkyBlueSoft,
                        radius = outerRingRadius * 0.78f,
                        center = center
                    )
                    drawCircle(
                        color = BorderSlate,
                        radius = baseRadius,
                        center = center
                    )
                }
            }
        }
    }
}
