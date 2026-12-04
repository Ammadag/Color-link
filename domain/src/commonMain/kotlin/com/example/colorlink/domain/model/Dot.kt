package com.example.colorlink.domain.model

data class Dot(
    val id: String,
    val color: DotColor,
    val position: BoardPosition,
    val shape: DotShape? = null,
    val kind: DotKind = DotKind.Endpoint,
    val inputs: Set<DotColor> = emptySet()
)
