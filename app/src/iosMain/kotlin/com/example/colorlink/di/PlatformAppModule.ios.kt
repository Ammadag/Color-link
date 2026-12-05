package com.example.colorlink.di

import com.example.colorlink.core.audio.AudioController
import com.example.colorlink.core.audio.IosAudioController
import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

private class NoOpScheduleNotificationsUseCase : ScheduleNotificationsUseCase {
    override fun invoke(enabled: Boolean) = Unit
}

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { NoOpScheduleNotificationsUseCase() }
    single<AudioController> { IosAudioController(get()) }
}
