package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.AppointmentEntity
import com.example.data.local.NotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

object GlamSpotNotificationManager {

  const val CHANNEL_APPOINTMENT_REMINDERS = "glamspot_reminders"
  const val CHANNEL_STATUS_UPDATES = "glamspot_status_updates"
  const val CHANNEL_SALON_ALERTS = "glamspot_salon_alerts"

  fun createNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

      val reminderChannel = NotificationChannel(
        CHANNEL_APPOINTMENT_REMINDERS,
        "Appointment Reminders",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Reminders for scheduled beauty parlor appointments"
        enableLights(true)
        lightColor = Color.rgb(201, 143, 110) // Rose gold
        enableVibration(true)
        setShowBadge(true)
      }

      val statusChannel = NotificationChannel(
        CHANNEL_STATUS_UPDATES,
        "Booking Status Updates",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Instant alerts for appointment confirmation, completion, and cancellation"
        enableLights(true)
        lightColor = Color.rgb(212, 175, 55) // Champagne gold
        enableVibration(true)
        setShowBadge(true)
      }

      val salonChannel = NotificationChannel(
        CHANNEL_SALON_ALERTS,
        "Salon Partner Alerts",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "New customer booking requests and salon status updates"
        enableLights(true)
        lightColor = Color.rgb(46, 125, 50)
        enableVibration(true)
        setShowBadge(true)
      }

      notificationManager.createNotificationChannels(listOf(reminderChannel, statusChannel, salonChannel))
    }
  }

  fun notifyAppointmentReminder(
    context: Context,
    appointment: AppointmentEntity,
    phone: String,
    customMessage: String? = null
  ) {
    createNotificationChannels(context)
    val title = "⏰ Appointment Reminder: ${appointment.parlorName}"
    val message = customMessage ?: "Reminder for ${appointment.serviceName} scheduled on ${appointment.date} at ${appointment.timeSlot}. We look forward to seeing you!"

    sendSystemNotification(
      context = context,
      channelId = CHANNEL_APPOINTMENT_REMINDERS,
      notificationId = ("remind_" + appointment.id).hashCode(),
      title = title,
      body = message,
      targetScreen = "CUSTOMER_APPOINTMENTS"
    )

    persistNotification(
      context = context,
      recipientPhone = phone,
      title = title,
      body = message,
      type = "REMINDER",
      appointmentId = appointment.id,
      parlorId = appointment.parlorId
    )
  }

  fun notifyStatusUpdate(
    context: Context,
    appointment: AppointmentEntity,
    newStatus: String,
    phone: String
  ) {
    createNotificationChannels(context)
    val title = when (newStatus.uppercase()) {
      "CONFIRMED" -> "✨ Booking Confirmed: ${appointment.parlorName}"
      "COMPLETED" -> "🎉 Service Completed: ${appointment.parlorName}"
      "CANCELLED" -> "⚠️ Booking Cancelled: ${appointment.parlorName}"
      else -> "Status Update: ${appointment.parlorName}"
    }

    val message = when (newStatus.uppercase()) {
      "CONFIRMED" -> "Your booking for ${appointment.serviceName} at ${appointment.timeSlot} on ${appointment.date} is confirmed."
      "COMPLETED" -> "Your appointment for ${appointment.serviceName} is complete! You earned ${appointment.loyaltyPointsEarned} GlamPoints. Tap to rate your experience."
      "CANCELLED" -> "Your booking for ${appointment.serviceName} on ${appointment.date} at ${appointment.timeSlot} has been cancelled."
      else -> "Appointment status changed to $newStatus."
    }

    sendSystemNotification(
      context = context,
      channelId = CHANNEL_STATUS_UPDATES,
      notificationId = ("status_" + appointment.id + "_" + newStatus).hashCode(),
      title = title,
      body = message,
      targetScreen = "CUSTOMER_APPOINTMENTS"
    )

    persistNotification(
      context = context,
      recipientPhone = phone,
      title = title,
      body = message,
      type = "STATUS_CHANGE",
      appointmentId = appointment.id,
      parlorId = appointment.parlorId
    )
  }

  fun notifySalonNewBooking(
    context: Context,
    appointment: AppointmentEntity,
    ownerPhone: String
  ) {
    createNotificationChannels(context)
    val title = "📅 New Booking: ${appointment.customerName}"
    val message = "${appointment.customerName} booked ${appointment.serviceName} on ${appointment.date} at ${appointment.timeSlot}. Review in your parlor dashboard."

    sendSystemNotification(
      context = context,
      channelId = CHANNEL_SALON_ALERTS,
      notificationId = ("salon_new_" + appointment.id).hashCode(),
      title = title,
      body = message,
      targetScreen = "OWNER_DASHBOARD"
    )

    persistNotification(
      context = context,
      recipientPhone = ownerPhone,
      title = title,
      body = message,
      type = "NEW_BOOKING",
      appointmentId = appointment.id,
      parlorId = appointment.parlorId
    )
  }

  fun notifyGenericAlert(
    context: Context,
    recipientPhone: String,
    title: String,
    body: String,
    channelId: String = CHANNEL_STATUS_UPDATES,
    type: String = "SYSTEM",
    appointmentId: String? = null,
    parlorId: String? = null
  ) {
    createNotificationChannels(context)
    sendSystemNotification(
      context = context,
      channelId = channelId,
      notificationId = System.currentTimeMillis().toInt(),
      title = title,
      body = body,
      targetScreen = "CUSTOMER_APPOINTMENTS"
    )

    persistNotification(
      context = context,
      recipientPhone = recipientPhone,
      title = title,
      body = body,
      type = type,
      appointmentId = appointmentId,
      parlorId = parlorId
    )
  }

  private fun sendSystemNotification(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String,
    targetScreen: String
  ) {
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra("TARGET_SCREEN", targetScreen)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notificationBuilder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("GlamSpot")
      .setContentText("You have an update. Open GlamSpot to view it.")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .setColor(Color.rgb(201, 143, 110))

    try {
      NotificationManagerCompat.from(context).notify(notificationId, notificationBuilder.build())
    } catch (_: SecurityException) {
      // Handled if runtime POST_NOTIFICATIONS permission has not yet been granted
    }
  }

  private fun persistNotification(
    context: Context,
    recipientPhone: String,
    title: String,
    body: String,
    type: String,
    appointmentId: String?,
    parlorId: String?
  ) {
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val dao = AppDatabase.getDatabase(context).parlorDao()
        dao.insertNotification(
          NotificationEntity(
            id = "notif_${UUID.randomUUID().toString().take(10)}",
            recipientPhone = recipientPhone,
            title = title,
            body = body,
            type = type,
            appointmentId = appointmentId,
            parlorId = parlorId,
            isRead = false,
            createdAt = System.currentTimeMillis()
          )
        )
      } catch (_: Exception) {
      }
    }
  }
}
