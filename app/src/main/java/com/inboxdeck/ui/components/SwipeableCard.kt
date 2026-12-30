package com.inboxdeck.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.inboxdeck.triage.SwipeDirection
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Drag-to-swipe wrapper for the top card of the stack.
 * Right = Done, Left = Later (Todo), Down = Trash.
 *
 * The live offset is plain snapshot state so drag updates land on the next
 * frame without coroutine hops. Spring-back and fling-away animations run
 * frame-synced through [Animatable], and a haptic tick fires when the drag
 * crosses the commit threshold.
 */
@Composable
fun SwipeableCard(
    onSwipe: (SwipeDirection) -> Unit,
    modifier: Modifier = Modifier,
    onDragProgress: (Float) -> Unit = {},
    content: @Composable (dx: Float, dy: Float) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 96.dp.toPx() }
    val flingVelocity = with(density) { 900.dp.toPx() }
    val haptic = LocalHapticFeedback.current

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var armed by remember { mutableStateOf<SwipeDirection?>(null) }
    val velocityTracker = remember { VelocityTracker() }

    fun directionFor(x: Float, y: Float): SwipeDirection? = when {
        abs(x) > thresholdPx && abs(x) >= abs(y) -> if (x > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
        y > thresholdPx -> SwipeDirection.DOWN
        else -> null
    }

    suspend fun settleToZero() {
        val springSpec = spring<Float>(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        )
        val ax = Animatable(offsetX)
        val ay = Animatable(offsetY)
        coroutineScope {
            launch { ax.animateTo(0f, springSpec) { offsetX = value } }
            launch { ay.animateTo(0f, springSpec) { offsetY = value } }
        }
        onDragProgress(0f)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = offsetX
                translationY = offsetY
                rotationZ = offsetX / 55f
                val drag = (abs(offsetX).coerceAtLeast(abs(offsetY)) / thresholdPx).coerceIn(0f, 1f)
                val scale = 1f - 0.025f * drag
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        armed = null
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                        val dir = directionFor(offsetX, offsetY)
                        if (dir != armed) {
                            armed = dir
                            if (dir != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                        onDragProgress((abs(offsetX).coerceAtLeast(abs(offsetY)) / thresholdPx).coerceIn(0f, 1f))
                    },
                    onDragEnd = {
                        val velocity = velocityTracker.calculateVelocity()
                        val x = offsetX
                        val y = offsetY
                        val direction = when {
                            abs(velocity.x) > flingVelocity && abs(x) > thresholdPx * 0.3f ->
                                if (velocity.x > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
                            abs(x) > thresholdPx && abs(x) >= abs(y) ->
                                if (x > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
                            velocity.y > flingVelocity && y > thresholdPx * 0.3f -> SwipeDirection.DOWN
                            y > thresholdPx -> SwipeDirection.DOWN
                            else -> null
                        }
                        armed = null
                        if (direction != null) {
                            scope.launch {
                                val targetX = when (direction) {
                                    SwipeDirection.RIGHT -> 1600f
                                    SwipeDirection.LEFT -> -1600f
                                    else -> offsetX
                                }
                                val targetY = if (direction == SwipeDirection.DOWN) 1600f else offsetY
                                val ax = Animatable(offsetX)
                                val ay = Animatable(offsetY)
                                val exitTween = tween<Float>(170, easing = FastOutLinearInEasing)
                                coroutineScope {
                                    launch { ax.animateTo(targetX, exitTween) { offsetX = value } }
                                    launch { ay.animateTo(targetY, exitTween) { offsetY = value } }
                                }
                                onDragProgress(0f)
                                onSwipe(direction)
                            }
                        } else {
                            scope.launch { settleToZero() }
                        }
                    },
                    onDragCancel = {
                        armed = null
                        scope.launch { settleToZero() }
                    },
                )
            },
    ) {
        content(offsetX, offsetY)
    }
}

