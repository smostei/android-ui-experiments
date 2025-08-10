package com.example.stackcardsexample.presentation.stack

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.zIndex
import com.example.stackcardsexample.presentation.stack.model.ScrollCoordinator
import com.example.stackcardsexample.presentation.stack.model.StackItemContent
import com.example.stackcardsexample.presentation.stack.model.StackingState
import kotlin.math.roundToInt

@Composable
fun <T> StackColumn(
    stackingState: StackingState<T>,
    scrollCoordinator: ScrollCoordinator,
    modifier: Modifier = Modifier,
    lazyItemIndex: Int? = null,
    content: @Composable (StackItemContent<T>) -> Unit,
) {
    LaunchedEffect(scrollCoordinator, lazyItemIndex, stackingState) {
        lazyItemIndex?.let {
            scrollCoordinator.registerStack(it, stackingState)
        }
    }

    Layout(
        modifier = modifier,
        content = {
            stackingState.items.forEachIndexed { index, item ->
                key(item) {
                    StackItem(
                        item = item,
                        index = index,
                        stackingState = stackingState,
                        content = content,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }

        val targetHeight = if (placeables.isEmpty()) {
            0
        } else {
            placeables.foldIndexed(0f) { index, acc, _ ->
                val yOffset = stackingState.getYOffset(index)
                acc.coerceAtLeast(yOffset + stackingState.itemContainerPx)
            }.roundToInt()
        }

        layout(constraints.maxWidth, targetHeight) {
            placeables.forEachIndexed { index, placeable ->
                val yOffset = stackingState.getYOffset(index)
                placeable.placeRelative(0, yOffset.roundToInt())
            }
        }
    }
}

@Composable
fun <T> StackItem(
    item: T,
    index: Int,
    stackingState: StackingState<T>,
    modifier: Modifier = Modifier,
    content: @Composable (StackItemContent<T>) -> Unit,
) {
    val sizeFraction by remember(stackingState, index) {
        derivedStateOf { stackingState.getSizeFraction(index) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(index.toFloat())
            .height(stackingState.properties.itemContainerHeight),
        contentAlignment = Alignment.TopCenter,
    ) {
        content(
            StackItemContent(item, index, sizeFraction),
        )
    }
}