package com.example

import com.example.data.local.NotificationEntity
import com.example.data.model.formatPkr
import com.example.notifications.GlamSpotNotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun pkr_formatting_isCorrect() {
    val formatted = formatPkr(15000.0)
    assertEquals("PKR 15,000", formatted)
  }

  @Test
  fun notification_entity_creation() {
    val notif = NotificationEntity(
      id = "notif_test_1",
      recipientPhone = "+92 (300) 123-4567",
      title = "Booking Confirmed",
      body = "Your hydrafacial appointment is set",
      type = "REMINDER",
      appointmentId = "appt_123"
    )
    assertEquals("Booking Confirmed", notif.title)
    assertEquals("REMINDER", notif.type)
    assertEquals(false, notif.isRead)
    assertNotNull(notif.createdAt)
  }

  @Test
  fun notification_channels_constants() {
    assertEquals("glamspot_reminders", GlamSpotNotificationManager.CHANNEL_APPOINTMENT_REMINDERS)
    assertEquals("glamspot_status_updates", GlamSpotNotificationManager.CHANNEL_STATUS_UPDATES)
    assertEquals("glamspot_salon_alerts", GlamSpotNotificationManager.CHANNEL_SALON_ALERTS)
  }
}

