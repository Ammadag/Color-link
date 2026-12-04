package com.example.colorlink.data.mapper

import com.example.colorlink.data.model.LevelDto
import com.example.colorlink.data.model.PositionDto
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.DotShape
import com.example.colorlink.domain.model.Level

fun LevelDto.toDomain(packId: String = "classic"): Level {
    val mixerPositions = mixers?.map { it.position.toDomain() }?.toSet() ?: emptySet()

    val endpointDots = pairs.flatMap { pair ->
        val shape = pair.shape?.toDotShape()
        val startPos = pair.start.toDomain()
        val endPos = pair.end.toDomain()

        val startDot = Dot(
            id = "${pair.id}_start",
            color = pair.color.toDotColor(),
            position = startPos,
            shape = shape,
            kind = DotKind.Endpoint
        )

        if (endPos in mixerPositions) {
            listOf(startDot)
        } else {
            listOf(
                startDot,
                Dot(
                    id = "${pair.id}_end",
                    color = pair.color.toDotColor(),
                    position = endPos,
                    shape = shape,
                    kind = DotKind.Endpoint
                )
            )
        }
    }

    val mixerDots = mixers?.map { mixer ->
        Dot(
            id = mixer.id,
            color = mixer.output.toDotColor(),
            position = mixer.position.toDomain(),
            kind = DotKind.Mixer,
            inputs = mixer.inputs.map { it.toDotColor() }.toSet()
        )
    } ?: emptyList()

    return Level(
        id = id,
        packId = packId,
        number = number,
        rows = gridSize.rows,
        columns = gridSize.columns,
        difficulty = difficulty,
        date = date,
        dots = endpointDots + mixerDots,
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
