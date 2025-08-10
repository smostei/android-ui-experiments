package com.example.stackcardsexample.presentation.stack.model

data class StackItemContent<T>(
    val item: T,
    val index: Int,
    val sizeFraction: Float
)