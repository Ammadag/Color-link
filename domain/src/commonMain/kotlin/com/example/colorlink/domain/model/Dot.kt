package com.example.colorlink.domain.model

data class Dot(
    val id: String,
    val color: DotColor,
    val position: BoardPosition,
    val shape: DotShape? = null
)
