package com.example.colorlink.ui.accessibility

import com.example.colorlink.domain.logic.GameplayValidator
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelWithProgress

fun boardDescription(level: Level, paths: List<ColorPath>): String {
    val completed = paths.count { it.isCompleted }
    val total = level.dots.filter { it.kind == DotKind.Endpoint }.map { it.color }.distinct().size
    var desc = "${level.rows} by ${level.columns} board, $completed of $total links connected"

    val firstMixer = level.dots.find { it.kind == DotKind.Mixer }
    if (firstMixer != null) {
        val isFilled = GameplayValidator.isMixerFilled(level, firstMixer, paths)
        val mixerColorName = firstMixer.color.name.lowercase()
        desc += if (isFilled) ", $mixerColorName mixer filled" else ", $mixerColorName mixer empty"
    }
    return desc
}

fun levelTileDescription(levelWithProgress: LevelWithProgress, isPackUnlocked: Boolean, isNextToPlay: Boolean): String {
    val num = levelWithProgress.level.number
    if (!isPackUnlocked) {
        return "Level $num, locked"
    }
    val progress = levelWithProgress.progress
    if (progress?.isCompleted == true) {
        return "Level $num, ${progress.stars} stars"
    }
    if (isNextToPlay) {
        return "Level $num, next to play"
    }
    return "Level $num, not played"
}
