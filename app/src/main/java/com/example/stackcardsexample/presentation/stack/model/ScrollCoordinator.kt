package com.example.stackcardsexample.presentation.stack.model

import androidx.compose.runtime.mutableStateMapOf

class ScrollCoordinator {
    private val stackingStates = mutableStateMapOf<Int, StackingState<*>>()
    private var activeStackIndex: Int? = null

    fun registerStack(sectionIndex: Int, stackingState: StackingState<*>) {
        stackingStates[sectionIndex] = stackingState
    }

    fun unregisterStack(sectionIndex: Int) {
        stackingStates.remove(sectionIndex)
    }

    fun getActiveStack(): StackingState<*>? = activeStackIndex?.let { stackingStates[it] }

    fun getActiveStackIndex(): Int? = activeStackIndex

    fun setActiveStack(sectionIndex: Int?) {
        activeStackIndex = sectionIndex
    }
}