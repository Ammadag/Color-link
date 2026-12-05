package com.example.colorlink.notifications

import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter
import platform.Foundation.NSDateComponents

class IosScheduleNotificationsUseCase : ScheduleNotificationsUseCase {
    @OptIn(ExperimentalForeignApi::class)
    override fun invoke(enabled: Boolean) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        val notificationId = "daily_reminder"

        if (enabled) {
            val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound
            center.requestAuthorizationWithOptions(options) { granted, error ->
                if (granted && error == null) {
                    center.removePendingNotificationRequestsWithIdentifiers(listOf(notificationId))

                    val content = UNMutableNotificationContent().apply {
                        setTitle("Color Link")
                        setBody("Today's Color Link puzzle is ready!")
                    }

                    val dateComponents = NSDateComponents().apply {
                        hour = 19
                        minute = 0
                    }

                    val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                        dateComponents = dateComponents,
                        repeats = true
                    )

                    val request = UNNotificationRequest.requestWithIdentifier(
                        identifier = notificationId,
                        content = content,
                        trigger = trigger
                    )

                    center.addNotificationRequest(request, withCompletionHandler = null)
                }
            }
        } else {
            center.removePendingNotificationRequestsWithIdentifiers(listOf(notificationId))
        }
    }
}
