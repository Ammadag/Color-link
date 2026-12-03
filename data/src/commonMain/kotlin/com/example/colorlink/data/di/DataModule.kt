package com.example.colorlink.data.di

import com.example.colorlink.data.assets.ComposeResourcesLevelAssetReader
import com.example.colorlink.data.assets.LevelAssetReader
import com.example.colorlink.data.repository.LevelRepositoryImpl
import com.example.colorlink.data.repository.ProgressRepositoryImpl
import com.example.colorlink.data.repository.SettingsRepositoryImpl
import com.example.colorlink.data.repository.UserStatsRepositoryImpl
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.SettingsRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.serialization.json.Json
import org.koin.dsl.module

val dataModule = module {
    includes(platformDataModule)

    single {
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
        }
    }
    single<LevelAssetReader> { ComposeResourcesLevelAssetReader() }
    single<ProgressRepository> { ProgressRepositoryImpl(get(), get()) }
    single<LevelRepository> { LevelRepositoryImpl(get(), get(), get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single<UserStatsRepository> { UserStatsRepositoryImpl(get()) }
}
