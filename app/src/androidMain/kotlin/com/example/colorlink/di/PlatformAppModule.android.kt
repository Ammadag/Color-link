package com.example.colorlink.di

import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import com.example.colorlink.feature.settings.notifications.ScheduleNotificationsUseCaseImpl
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { ScheduleNotificationsUseCaseImpl(androidContext()) }
}
