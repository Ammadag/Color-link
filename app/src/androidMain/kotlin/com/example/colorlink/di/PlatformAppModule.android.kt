package com.example.colorlink.di

import com.example.colorlink.core.audio.AndroidAudioController
import com.example.colorlink.core.audio.AudioController
import com.example.colorlink.core.haptics.AndroidHapticsController
import com.example.colorlink.core.haptics.HapticsController
import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import com.example.colorlink.feature.settings.notifications.ScheduleNotificationsUseCaseImpl
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { ScheduleNotificationsUseCaseImpl(androidContext()) }
    single<AudioController> { AndroidAudioController(androidContext(), get()) }
    single<HapticsController> { AndroidHapticsController(androidContext(), get()) }
}
