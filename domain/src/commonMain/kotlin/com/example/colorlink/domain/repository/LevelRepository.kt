package com.example.colorlink.domain.repository

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelPack

interface LevelRepository {
    suspend fun getLevel(levelId: String): Level
    suspend fun getLevelsByPack(packId: String): List<Level>
    suspend fun getPackIds(): List<String>
    suspend fun getPacks(): List<LevelPack>
    suspend fun getDailyLevel(epochDay: Long): Level
}
