package com.example.stackcardsexample

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.forEachGesture
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex

@OptIn(ExperimentalMotionApi::class)
@Composable
fun LazySwipeStack(cards: List<Card>) {
    var stack by remember { mutableStateOf(listOf(0)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        itemsIndexed(cards, key = { index, _ -> index }) { index, card ->
            val isInStack = stack.contains(index)
            val depth = stack.indexOf(index)

            val transitionProgress = remember { Animatable(0f) }

            LaunchedEffect(isInStack) {
                transitionProgress.animateTo(
                    targetValue = if (isInStack) 1f else 0f,
                    animationSpec = tween(400)
                )
            }

            val gestureModifier = if (index != 0) {
                Modifier.pointerInput(stack) {
                    forEachGesture {
                        awaitPointerEventScope {
                            val down = awaitFirstDown()
                            val velocityTracker = VelocityTracker()

                            val drag = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                                velocityTracker.addPosition(
                                    change.uptimeMillis,
                                    change.position
                                )
                            }

                            if (drag != null) {
                                var isDragging = true
                                while (isDragging) {
                                    val event = awaitPointerEvent()
                                    val dragChange = event.changes.firstOrNull { it.id == down.id }
                                    if (dragChange != null && dragChange.pressed) {
                                        velocityTracker.addPosition(
                                            dragChange.uptimeMillis,
                                            dragChange.position
                                        )
                                        dragChange.consume()
                                    } else {
                                        isDragging = false
                                    }
                                }

                                val velocity = velocityTracker.calculateVelocity().y

                                if (velocity < -300) {
                                    if (stack.lastOrNull() == index - 1 && !stack.contains(index)) {
                                        stack = stack + index
                                    }
                                } else if (velocity > 300) {
                                    if (stack.lastOrNull() == index) {
                                        stack = stack.dropLast(1)
                                    }
                                }
                            }
                        }
                    }
                }
            } else Modifier

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp) // espacio reservado en LazyColumn
            ) {
                MotionLayout(
                    motionScene = getCardScene(index, depth),
                    progress = transitionProgress.value,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (isInStack) (10f + depth) else index.toFloat())
                ) {
                    Card(
                        modifier = Modifier
                            .layoutId("card")
                            .fillMaxWidth()
                            .height(200.dp)
                            .then(gestureModifier),
                        colors = CardDefaults.cardColors(containerColor = card.color),
                        elevation = CardDefaults.cardElevation(8.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = card.text,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMotionApi::class)
@Composable
fun getCardScene(index: Int, depth: Int): MotionScene {
    val startY = 32 + (index * 220)
    val stackedY = 32 + (depth * 12)

    return MotionScene(
        """
        {
          ConstraintSets: {
            start: {
              card: {
                width: "spread",
                height: 200,
                start: ['parent', 'start', 24],
                end: ['parent', 'end', 24],
                top: ['parent', 'top', $startY],
                scaleX: 1,
                scaleY: 1
              }
            },
            end: {
              card: {
                width: "spread",
                height: 200,
                start: ['parent', 'start', 24],
                end: ['parent', 'end', 24],
                top: ['parent', 'top', $stackedY],
                scaleX: ${1 - (depth * 0.02)},
                scaleY: ${1 - (depth * 0.02)}
              }
            }
          },
          Transitions: {
            default: {
              from: 'start',
              to: 'end'
            }
          }
        }
        """.trimIndent()
    )
}

data class Card(
    val text: String,
    val color: Color
)

