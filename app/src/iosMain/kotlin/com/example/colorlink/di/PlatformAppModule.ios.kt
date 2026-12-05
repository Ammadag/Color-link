package com.example.colorlink.di

import com.example.colorlink.core.audio.AudioController
import com.example.colorlink.core.audio.IosAudioController
import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import com.example.colorlink.notifications.IosScheduleNotificationsUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { IosScheduleNotificationsUseCase() }
    single<AudioController> { IosAudioController(get()) }
}
