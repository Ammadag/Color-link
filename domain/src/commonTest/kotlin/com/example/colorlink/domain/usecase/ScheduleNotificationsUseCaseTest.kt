package com.example.colorlink.domain.usecase

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakeScheduleNotificationsUseCase : ScheduleNotificationsUseCase {
    var lastEnabledState: Boolean? = null

    override fun invoke(enabled: Boolean) {
        lastEnabledState = enabled
    }
}

class ScheduleNotificationsUseCaseTest {

    @Test
    fun enablesAndDisablesNotifications() {
        val useCase = FakeScheduleNotificationsUseCase()

        useCase(true)
        assertTrue(useCase.lastEnabledState == true)

        useCase(false)
        assertFalse(useCase.lastEnabledState == true)
    }
}
