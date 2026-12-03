package com.example.colorlink.domain.model

data class Level(
    val id: String,
    val packId: String = "classic",
    val number: Int,
    val rows: Int,
    val columns: Int,
    val dots: List<Dot>,
    val difficulty: String? = null,
    val date: String? = null,
    val blockedCells: List<BoardPosition> = emptyList(),
    val optimalMoves: Int? = null,
    val parSeconds: Int? = null,
    val solutions: List<ColorPath> = emptyList()
)
