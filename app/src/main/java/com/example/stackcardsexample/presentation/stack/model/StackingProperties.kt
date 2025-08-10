package com.example.stackcardsexample.presentation.stack.model

import androidx.compose.ui.unit.Dp

data class StackingProperties(
    val itemContainerHeight: Dp,
    val itemOffset: Dp,
    val scrollSpeed: Float = 2f,
)