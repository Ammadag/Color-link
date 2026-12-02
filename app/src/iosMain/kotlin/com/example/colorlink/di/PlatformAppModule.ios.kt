package com.example.colorlink.di

import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

/** TODO(ios-notifications): implement daily reminder with UNUserNotificationCenter. */
private class NoOpScheduleNotificationsUseCase : ScheduleNotificationsUseCase {
    override fun invoke(enabled: Boolean) = Unit
}

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { NoOpScheduleNotificationsUseCase() }
}
