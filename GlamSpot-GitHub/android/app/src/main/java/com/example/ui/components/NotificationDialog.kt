package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.NotificationEntity
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalNavy
import com.example.ui.theme.MutedGray
import com.example.ui.theme.RoseGoldLight
import com.example.ui.theme.RoseGoldPrimary
import com.example.viewmodel.ParlorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationDialog(
  viewModel: ParlorViewModel,
  onDismiss: () -> Unit
) {
  val notifications by viewModel.userNotifications.collectAsState()
  val unreadCount by viewModel.unreadNotificationCount.collectAsState()
  val fcmToken by viewModel.fcmToken.collectAsState()

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("notification_dialog"),
    title = null,
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp)
      ) {
        // Top Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(RoseGoldLight),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Filled.NotificationsActive,
                contentDescription = null,
                tint = RoseGoldPrimary,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                "Notifications",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CharcoalNavy
              )
              Text(
                if (unreadCount > 0) "$unreadCount unread alerts" else "All caught up",
                style = MaterialTheme.typography.labelSmall,
                color = MutedGray
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp).testTag("close_notifications_btn")
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = CharcoalNavy)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // FCM Status Banner
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF2E7D32))
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  "Firebase Cloud Messaging Active",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF1B5E20)
                )
                Text(
                  "Token: ${fcmToken?.take(18) ?: "Loading..."}...",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF33691E),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            OutlinedButton(
              onClick = { viewModel.sendTestNotification() },
              modifier = Modifier
                .height(32.dp)
                .testTag("send_test_notification_btn"),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2E7D32)),
              shape = RoundedCornerShape(8.dp),
              contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
              Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(12.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Test", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Actions row
        if (notifications.isNotEmpty() && unreadCount > 0) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
          ) {
            TextButton(
              onClick = { viewModel.markAllNotificationsAsRead() },
              modifier = Modifier.testTag("mark_all_read_btn")
            ) {
              Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(14.dp), tint = RoseGoldPrimary)
              Spacer(modifier = Modifier.width(4.dp))
              Text("Mark all as read", style = MaterialTheme.typography.labelSmall, color = RoseGoldPrimary)
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Notifications List
        if (notifications.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(160.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                Icons.Filled.NotificationsOff,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MutedGray.copy(alpha = 0.5f)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                "No alerts right now",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = CharcoalNavy
              )
              Text(
                "Booking reminders and status updates will appear here in real-time.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray,
                modifier = Modifier.padding(horizontal = 16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            items(notifications, key = { it.id }) { notif ->
              NotificationItemCard(
                notification = notif,
                onClick = { viewModel.markNotificationAsRead(notif.id) }
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_notification_dialog")) {
        Text("Done", color = RoseGoldPrimary, fontWeight = FontWeight.Bold)
      }
    },
    shape = RoundedCornerShape(20.dp),
    containerColor = MaterialTheme.colorScheme.surface
  )
}

@Composable
fun NotificationItemCard(
  notification: NotificationEntity,
  onClick: () -> Unit
) {
  val icon = when (notification.type) {
    "REMINDER" -> Icons.Filled.NotificationsActive
    "NEW_BOOKING" -> Icons.Filled.Storefront
    "STATUS_CHANGE" -> {
      if (notification.title.contains("Cancelled", ignoreCase = true)) {
        Icons.Filled.Cancel
      } else {
        Icons.Filled.CheckCircle
      }
    }
    else -> Icons.Filled.Info
  }

  val iconColor = when {
    notification.type == "REMINDER" -> RoseGoldPrimary
    notification.title.contains("Cancelled", ignoreCase = true) -> Color(0xFFC62828)
    notification.title.contains("Completed", ignoreCase = true) || notification.type == "NEW_BOOKING" -> Color(0xFF2E7D32)
    else -> ChampagneGold
  }

  val iconBg = iconColor.copy(alpha = 0.12f)

  Card(
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (!notification.isRead) RoseGoldLight.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() }
      .testTag("notification_item_${notification.id}")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.Top
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(iconBg),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          icon,
          contentDescription = null,
          tint = iconColor,
          modifier = Modifier.size(18.dp)
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            notification.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold,
            color = CharcoalNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )

          Spacer(modifier = Modifier.width(6.dp))

          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              formatTimeAgo(notification.createdAt),
              style = MaterialTheme.typography.labelSmall,
              color = MutedGray,
              fontSize = 10.sp
            )
            if (!notification.isRead) {
              Spacer(modifier = Modifier.width(4.dp))
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(RoseGoldPrimary)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
          notification.body,
          style = MaterialTheme.typography.bodySmall,
          color = CharcoalNavy.copy(alpha = 0.85f),
          fontSize = 12.sp,
          lineHeight = 16.sp
        )
      }
    }
  }
}

private fun formatTimeAgo(timestamp: Long): String {
  val diff = System.currentTimeMillis() - timestamp
  val seconds = diff / 1000
  val minutes = seconds / 60
  val hours = minutes / 60
  val days = hours / 24

  return when {
    minutes < 1 -> "Just now"
    minutes < 60 -> "${minutes}m ago"
    hours < 24 -> "${hours}h ago"
    days < 7 -> "${days}d ago"
    else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
  }
}
