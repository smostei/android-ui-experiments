package com.example.stackcardsexample.presentation.stack

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import com.example.stackcardsexample.presentation.stack.model.ScrollCoordinator
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun CoordinatorView(
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
    sectionsKey: Any? = null,
    content: @Composable (scrollCoordinator: ScrollCoordinator, modifier: Modifier) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollCoordinator = remember(sectionsKey) { ScrollCoordinator() }
    val layoutInfo = remember(sectionsKey) { derivedStateOf { lazyListState.layoutInfo } }

    LaunchedEffect(layoutInfo, scrollCoordinator) {
        snapshotFlow {
            runCatching {
                val viewportHeight = layoutInfo.value.viewportEndOffset - layoutInfo.value.viewportStartOffset
                val viewportCenter = viewportHeight / 2

                // find the section closest to center
                val closestToCenterIndex = layoutInfo.value.visibleItemsInfo.minByOrNull { itemInfo ->
                    val itemCenter = itemInfo.offset + itemInfo.size / 2
                    abs(itemCenter - viewportCenter)
                }?.index

                // check if current active stack has ongoing scroll activity
                val currentActiveStack = scrollCoordinator.getActiveStack()
                val hasActiveScroll = currentActiveStack?.let { stack ->
                    // consider stack "busy" if scroll position is not at a clean item boundary
                    val scrollPosition = if (stack.itemContainerPx > 0f) {
                        stack.scrollY.value / stack.itemContainerPx
                    } else {
                        0f
                    }

                    // validation in order to prevent "gaps" between items if nested scrolls ends
                    val boundaryThreshold = if (scrollPosition <= 0.2f) {
                        0.02f // strict near item 0 (2% tolerance)
                    } else {
                        0.1f // standard tolerance for other positions
                    }

                    val isAtItemBoundary = abs(scrollPosition - scrollPosition.toInt()) < boundaryThreshold
                    !isAtItemBoundary
                } ?: false

                // only change active stack if no ongoing scroll activity
                if (!hasActiveScroll) {
                    closestToCenterIndex
                } else {
                    // keep current active stack index during ongoing scroll
                    scrollCoordinator.getActiveStackIndex()
                }
            }
        }
            .distinctUntilChanged()
            .collect { centerIndex ->
                scrollCoordinator.setActiveStack(centerIndex.getOrNull())
            }
    }

    val nestedScrollConnection = remember(scrollCoordinator) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val activeStack = scrollCoordinator.getActiveStack() ?: return Offset.Zero
                val delta = available.y

                // skip processing for very small deltas to improve performance
                if (abs(delta) < MIN_SCROLL_DELTA_THRESHOLD) return Offset.Zero

                val maxScroll = activeStack.getMaxScroll()
                val currentScroll = activeStack.scrollY.value

                // only consume scroll when we can still scroll in the active stack
                return if (delta < 0 && currentScroll < maxScroll) {
                    val maxDragAmount = activeStack.itemContainerPx + activeStack.stackingOffsetPx
                    val drag = delta.coerceIn(-maxDragAmount, maxDragAmount)

                    coroutineScope.launch {
                        val newScroll = (currentScroll - drag * activeStack.properties.scrollSpeed)
                            .coerceIn(0f, maxScroll)
                        activeStack.snapScrollTo(newScroll)
                    }

                    Offset(0f, delta)
                } else if (delta > 0 && currentScroll > 0f) {
                    val maxDragAmount = activeStack.itemContainerPx + activeStack.stackingOffsetPx
                    val drag = delta.coerceIn(-maxDragAmount, maxDragAmount)

                    coroutineScope.launch {
                        val newScroll = (currentScroll - drag * activeStack.properties.scrollSpeed)
                            .coerceIn(0f, maxScroll)
                        activeStack.snapScrollTo(newScroll)

                        // force exact completion to item 0 if very close
                        if (newScroll <= activeStack.itemContainerPx * 0.03f) { // within 3% of item height
                            activeStack.snapScrollTo(0f)
                        }
                    }

                    Offset(0f, delta)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val activeStack = scrollCoordinator.getActiveStack() ?: return Offset.Zero
                val delta = available.y

                // skip processing for very small deltas
                if (abs(delta) < MIN_SCROLL_DELTA_THRESHOLD) return Offset.Zero

                val maxScroll = activeStack.getMaxScroll()
                val currentScroll = activeStack.scrollY.value

                val isScrollingDown = delta < 0
                val isScrollingUp = delta > 0

                if (isScrollingDown && currentScroll >= maxScroll) {
                    return Offset.Zero
                } else if (isScrollingUp && currentScroll <= 0f) {
                    return Offset.Zero
                }

                // we can consume scroll
                val maxDragAmount = activeStack.itemContainerPx + activeStack.stackingOffsetPx
                val drag = delta.coerceIn(-maxDragAmount, maxDragAmount)

                coroutineScope.launch {
                    val newScroll = (currentScroll - drag * activeStack.properties.scrollSpeed)
                        .coerceIn(0f, maxScroll)
                    activeStack.snapScrollTo(newScroll)

                    // force exact completion to item 0 if very close
                    if (newScroll <= activeStack.itemContainerPx * 0.03f) { // within 3% of item height
                        activeStack.snapScrollTo(0f)
                    }
                }

                return Offset(0f, delta)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val activeStack = scrollCoordinator.getActiveStack()
                    ?: return super.onPostFling(consumed, available)

                coroutineScope.launch {
                    val currentScroll = activeStack.scrollY.value
                    val itemStep = activeStack.itemContainerPx

                    if (itemStep <= 0f || activeStack.items.isEmpty()) return@launch

                    // calculate which item index we're closest to
                    val potentialIndex = (currentScroll / itemStep)
                    val currentItemIndex = potentialIndex.toInt().coerceIn(0, activeStack.items.size - 1)
                    val nextItemIndex = (currentItemIndex + 1).coerceIn(0, activeStack.items.size - 1)

                    // calculate distances to current and next item
                    val currentItemScroll = currentItemIndex * itemStep
                    val nextItemScroll = nextItemIndex * itemStep

                    val distanceToCurrent = abs(currentScroll - currentItemScroll)
                    val distanceToNext = abs(currentScroll - nextItemScroll)

                    // snap to the closest item - always execute snap for better UX
                    val targetIndex = if (distanceToCurrent <= distanceToNext) {
                        currentItemIndex
                    } else {
                        nextItemIndex
                    }

                    // aggressive snapping to item 0 to eliminate any gap
                    val targetScroll = targetIndex * itemStep
                    val snapThreshold = if (targetIndex == 0) {
                        activeStack.itemContainerPx * 0.1f // 10% of item height
                    } else {
                        1f // standard threshold for other items
                    }

                    if (abs(currentScroll - targetScroll) > snapThreshold) {
                        activeStack.animateScrollTo(targetIndex)
                    }
                }
                return super.onPostFling(consumed, available)
            }
        }
    }

    content(
        scrollCoordinator,
        modifier.nestedScroll(nestedScrollConnection),
    )
}

private const val MIN_SCROLL_DELTA_THRESHOLD = 0.5f