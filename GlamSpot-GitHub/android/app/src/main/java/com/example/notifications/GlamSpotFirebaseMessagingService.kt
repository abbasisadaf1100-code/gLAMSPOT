package com.example.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GlamSpotFirebaseMessagingService : FirebaseMessagingService() {

  companion object {
    private const val TAG = "GlamSpotFCM"
    private val _fcmTokenFlow = MutableStateFlow<String?>(null)
    val fcmTokenFlow: StateFlow<String?> = _fcmTokenFlow.asStateFlow()

    fun updateToken(token: String) {
      _fcmTokenFlow.value = token
    }
  }

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Log.d(TAG, "Refreshed FCM registration token: $token")
    _fcmTokenFlow.value = token
  }

  override fun onMessageReceived(remoteMessage: RemoteMessage) {
    super.onMessageReceived(remoteMessage)
    Log.d(TAG, "From: ${remoteMessage.from}")

    // Extract title & body from notification payload or data payload
    val title = remoteMessage.notification?.title
      ?: remoteMessage.data["title"]
      ?: "GlamSpot Beauty Update"

    val body = remoteMessage.notification?.body
      ?: remoteMessage.data["body"]
      ?: "You have a new beauty appointment alert."

    val type = remoteMessage.data["type"] ?: "SYSTEM"
    val recipientPhone = remoteMessage.data["recipientPhone"] ?: "+92 (300) 123-4567"
    val appointmentId = remoteMessage.data["appointmentId"]
    val parlorId = remoteMessage.data["parlorId"]

    val channelId = when (type) {
      "REMINDER" -> GlamSpotNotificationManager.CHANNEL_APPOINTMENT_REMINDERS
      "NEW_BOOKING" -> GlamSpotNotificationManager.CHANNEL_SALON_ALERTS
      else -> GlamSpotNotificationManager.CHANNEL_STATUS_UPDATES
    }

    GlamSpotNotificationManager.notifyGenericAlert(
      context = applicationContext,
      recipientPhone = recipientPhone,
      title = title,
      body = body,
      channelId = channelId,
      type = type,
      appointmentId = appointmentId,
      parlorId = parlorId
    )
  }
}
