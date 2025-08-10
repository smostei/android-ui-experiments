package com.example.stackcardsexample.presentation.stack.model

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlin.math.abs
import kotlin.math.max

@Immutable
class StackingState<T>(
    private val sourceList: MutableList<T>,
    val properties: StackingProperties,
    val itemContainerPx: Float,
    val stackingOffsetPx: Float,
    val scrollY: Animatable<Float, AnimationVector1D> = Animatable(0f),
) {
    private val _items: SnapshotStateList<T> = mutableStateListOf<T>().also { it.addAll(sourceList) }
    val items: List<T> get() = _items

    private val cachedMaxScroll by derivedStateOf {
        val lastItemIndex = items.size - 1
        val baseScroll = lastItemIndex * itemContainerPx
        val maxStackingOffset = lastItemIndex * stackingOffsetPx
        max(0f, baseScroll + maxStackingOffset)
    }

    private val expandedItemIndex by derivedStateOf {
        if (itemContainerPx == 0f) {
            0
        } else {
            (scrollY.value / itemContainerPx).toInt().coerceIn(0, max(0, items.size - 1))
        }
    }

    fun getYOffset(index: Int): Float {
        if (index == 0 || items.isEmpty()) return 0f // first item must be static

        val currentScrollY = scrollY.value
        val currentScrollPosition = if (itemContainerPx == 0f) 0f else currentScrollY / itemContainerPx

        // calculate cascade offset: items that are stacked get progressively less offset
        val cascadeOffset = calculateCascadeOffset(index, currentScrollPosition)

        val baseOffset = (index * itemContainerPx) + cascadeOffset
        val maxScrollForIndex = index * itemContainerPx
        val constrainedScroll = currentScrollY.coerceIn(0f, maxScrollForIndex)

        return baseOffset - constrainedScroll
    }

    private fun calculateCascadeOffset(index: Int, currentScrollPosition: Float): Float {
        // distance from the currently expanded item
        val distanceFromExpanded = currentScrollPosition - index

        return when {
            // items that are expanded or about to be expanded keep full offset
            distanceFromExpanded <= 0f -> stackingOffsetPx * index

            // first 3 items maintain their offset, cascade starts from 4th item onwards
            distanceFromExpanded <= CASCADE_TRANSITION_THRESHOLD -> {
                val cascadeProgress = distanceFromExpanded / CASCADE_TRANSITION_THRESHOLD
                val remainingOffset = 1f - cascadeProgress
                stackingOffsetPx * index * remainingOffset
            }

            // items that are fully stacked have no offset (complete overlap)
            else -> 0f
        }
    }

    fun getSizeFraction(index: Int): Float {
        if (items.isEmpty() || itemContainerPx == 0f) return 1f

        val currentScrollPosition = scrollY.value / itemContainerPx
        val distanceFromExpanded = currentScrollPosition - index

        return when {
            distanceFromExpanded < -1f -> 1f
            else -> {
                val scaleReduction = distanceFromExpanded * 0.05f
                (1f - scaleReduction).coerceAtLeast(0.5f)
            }
        }
    }

    suspend fun animateScrollTo(targetIndex: Int) {
        if (items.isEmpty()) return

        val destination = targetIndex * itemContainerPx
        val currentScroll = scrollY.value

        // skip animation if we're already at the target
        if (abs(destination - currentScroll) < 1f) return

        scrollY.animateTo(destination, tween(500))
    }

    suspend fun snapScrollTo(newScroll: Float) {
        val clampedScroll = newScroll.coerceIn(0f, cachedMaxScroll)
        if (abs(scrollY.value - clampedScroll) > SCROLL_STARTING_VALUE) {
            scrollY.snapTo(clampedScroll)
        }
    }

    suspend fun removeItem(index: Int) {
        if (index >= _items.size) return

        val currentScrollPosition = scrollY.value / itemContainerPx

        _items.removeAt(index).also {
            sourceList.removeAt(index)
        }

        val newScrollPosition = when {
            // if removed item was before the current scroll position, shift scroll back
            index < currentScrollPosition -> {
                (currentScrollPosition - 1f).coerceAtLeast(0f)
            }
            // if removed item was at the current position and it was the last item, adjust
            index.toFloat() == currentScrollPosition && index >= _items.size -> {
                (_items.size - 1).toFloat().coerceAtLeast(0f)
            }
            // otherwise maintain relative position
            else -> currentScrollPosition.coerceAtMost((_items.size - 1).toFloat().coerceAtLeast(0f))
        }

        // snap to the new adjusted position
        val newScrollValue = newScrollPosition * itemContainerPx
        scrollY.snapTo(newScrollValue.coerceIn(0f, getMaxScroll()))
    }

    fun getMaxScroll(): Float = cachedMaxScroll

    fun isExpanded(index: Int): Boolean {
        if (items.isEmpty()) return false
        return index == expandedItemIndex
    }

    companion object {
        private const val SCROLL_STARTING_VALUE = 0.1f
        private const val CASCADE_TRANSITION_THRESHOLD = 2f
    }
}