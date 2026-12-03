package com.example.colorlink.data.mapper

import com.example.colorlink.data.model.LevelDto
import com.example.colorlink.data.model.PositionDto
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.DotShape
import com.example.colorlink.domain.model.Level

fun LevelDto.toDomain(packId: String = "classic"): Level {
    return Level(
        id = id,
        packId = packId,
        number = number,
        rows = gridSize.rows,
        columns = gridSize.columns,
        difficulty = difficulty,
        date = date,
        dots = pairs.flatMap { pair ->
            val shape = pair.shape?.toDotShape()
            listOf(
                Dot(
                    id = "${pair.id}_start",
                    color = pair.color.toDotColor(),
                    position = pair.start.toDomain(),
                    shape = shape
                ),
                Dot(
                    id = "${pair.id}_end",
                    color = pair.color.toDotColor(),
                    position = pair.end.toDomain(),
                    shape = shape
                )
            )
        },
        parSeconds = parSeconds,
        solutions = solution?.map { solDto ->
            val pair = pairs.find { it.id == solDto.pairId }
                ?: throw IllegalArgumentException("Solution references unknown pair: ${solDto.pairId}")
            ColorPath(
                color = pair.color.toDotColor(),
                cells = solDto.path.map { it.toDomain() },
                isCompleted = true
            )
        } ?: emptyList()
    )
}

fun PositionDto.toDomain(): BoardPosition = BoardPosition(row = row, column = col)

fun String.toDotColor(): DotColor = try {
    DotColor.valueOf(this.lowercase().replaceFirstChar { it.uppercase() })
} catch (e: Exception) {
    throw IllegalArgumentException("Unknown dot color: $this")
}

fun String.toDotShape(): DotShape? = try {
    DotShape.valueOf(this.uppercase())
} catch (e: Exception) {
    null
}
