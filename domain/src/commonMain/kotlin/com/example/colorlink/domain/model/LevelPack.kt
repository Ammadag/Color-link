package com.example.colorlink.domain.model

data class LevelPack(
    val id: String,
    val title: String,
    val unlockAfter: String? = null,
    val isUnlocked: Boolean = true
)
