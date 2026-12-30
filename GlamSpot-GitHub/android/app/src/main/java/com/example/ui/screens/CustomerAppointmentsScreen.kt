package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppointmentEntity
import com.example.data.model.formatPkr
import com.example.ui.components.ReviewPromptDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.WhatsAppContact
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.StatusGreen
import com.example.viewmodel.ParlorViewModel

import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.IconButton

@Composable
fun CustomerAppointmentsScreen(
  viewModel: ParlorViewModel,
  onExploreParlors: () -> Unit,
  onOpenNotifications: () -> Unit = {},
  onOpenDemo: () -> Unit = {}
) {
  val appointments by viewModel.customerAppointments.collectAsState()
  val parlors by viewModel.allParlors.collectAsState()
  val reviewTarget by viewModel.reviewTargetAppointment.collectAsState()
  val unreadCount by viewModel.unreadNotificationCount.collectAsState()

  var selectedTab by remember { mutableIntStateOf(0) }
  var bannerMessage by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

  val upcoming = appointments.filter { it.status == "CONFIRMED" || it.status == "REQUESTED" }
  val completed = appointments.filter { it.status == "COMPLETED" }
  val cancelled = appointments.filter { it.status == "CANCELLED" }

  val currentList = when (selectedTab) {
    0 -> upcoming
    1 -> completed
    else -> cancelled
  }

  // Trigger Review Prompt Dialog
  if (reviewTarget != null) {
    ReviewPromptDialog(
      appointment = reviewTarget!!,
      onDismiss = { viewModel.closeReviewDialog() },
      onSubmit = { rating, comment ->
        viewModel.submitReview(reviewTarget!!, rating, comment)
      }
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    OutlinedButton(onClick = onOpenDemo, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) { Text("Open demo booking history") }
    // Header
    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "My Appointments",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Track bookings, get alerts, and rate salons",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        IconButton(
          onClick = onOpenNotifications,
          modifier = Modifier.testTag("appointments_notifications_btn")
        ) {
          BadgedBox(
            badge = {
              if (unreadCount > 0) {
                Badge(containerColor = RoseGoldPrimary) {
                  Text("$unreadCount", color = Color.White)
                }
              }
            }
          ) {
            Icon(
              Icons.Filled.Notifications,
              contentDescription = "Notifications",
              tint = RoseGoldPrimary,
              modifier = Modifier.size(26.dp)
            )
          }
        }
      }
    }

    if (bannerMessage != null) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        shape = RoundedCornerShape(10.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(bannerMessage!!, style = MaterialTheme.typography.labelMedium, color = Color(0xFF1B5E20))
          }
          IconButton(onClick = { bannerMessage = null }, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFF1B5E20), modifier = Modifier.size(14.dp))
          }
        }
      }
    }

    // Tabs
    TabRow(
      selectedTabIndex = selectedTab,
      containerColor = MaterialTheme.colorScheme.surface,
      indicator = { tabPositions ->
        TabRowDefaults.SecondaryIndicator(
          Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
          color = RoseGoldPrimary
        )
      }
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = {
          Text(
            "Upcoming (${upcoming.size})",
            color = if (selectedTab == 0) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
          )
        }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = {
          Text(
            "Completed (${completed.size})",
            color = if (selectedTab == 1) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
          )
        }
      )
      Tab(
        selected = selectedTab == 2,
        onClick = { selectedTab = 2 },
        text = {
          Text(
            "Cancelled (${cancelled.size})",
            color = if (selectedTab == 2) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
          )
        }
      )
    }

    if (currentList.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = RoseGoldPrimary.copy(alpha = 0.5f),
            modifier = Modifier.size(60.dp)
          )
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = when (selectedTab) {
              0 -> "No upcoming appointments"
              1 -> "No completed visits yet"
              else -> "No cancelled appointments"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Discover top parlors and book your pampering session.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = onExploreParlors,
            colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Find Parlors")
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .testTag("appointments_list"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(currentList, key = { it.id }) { appointment ->
          AppointmentCard(
            appointment = appointment,
            onCancel = { viewModel.cancelAppointment(appointment.id) },
            onRemind = {
              viewModel.sendManualReminder(appointment)
              bannerMessage = "Reminder sent: Your ${appointment.serviceName} at ${appointment.timeSlot}!"
            },
            onReviewClick = { viewModel.openReviewDialog(appointment) },
            salonPhone = parlors.find { it.id == appointment.parlorId }?.phone.orEmpty()
          )
        }
      }
    }
  }
}

@Composable
fun AppointmentCard(
  appointment: AppointmentEntity,
  onCancel: () -> Unit,
  onRemind: () -> Unit = {},
  onReviewClick: () -> Unit,
  salonPhone: String = ""
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = appointment.parlorName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = appointment.serviceName,
            style = MaterialTheme.typography.bodyMedium,
            color = RoseGoldPrimary,
            fontWeight = FontWeight.SemiBold
          )
        }
        StatusBadge(status = appointment.status)
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (salonPhone.isNotBlank()) {
        WhatsAppContact(salonPhone, Modifier.fillMaxWidth().testTag("whatsapp_booking_${appointment.id}"), label = "WhatsApp salon")
        Spacer(Modifier.height(8.dp))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = ChampagneGold,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = appointment.date,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = ChampagneGold,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = appointment.timeSlot,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
          )
        }
      }

      if (appointment.customerNotes.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Notes: ${appointment.customerNotes}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = formatPkr(appointment.servicePrice),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = RoseGoldPrimary
          )
          if (appointment.loyaltyPointsEarned > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = ChampagneGold.copy(alpha = 0.15f)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Filled.CardGiftcard,
                  contentDescription = null,
                  tint = ChampagneGold,
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "+${appointment.loyaltyPointsEarned} pts",
                  style = MaterialTheme.typography.labelSmall,
                  color = ChampagneGold,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        // Action Buttons
        when (appointment.status) {
          "CONFIRMED" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = onRemind,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseGoldPrimary),
                modifier = Modifier.testTag("remind_me_btn_${appointment.id}")
              ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp), tint = RoseGoldPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remind", style = MaterialTheme.typography.labelMedium)
              }
              OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("cancel_btn_${appointment.id}")
              ) {
                Text("Cancel", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
          "COMPLETED" -> {
            if (appointment.hasReview) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = StatusGreen.copy(alpha = 0.15f)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(Icons.Filled.Check, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Reviewed", color = StatusGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
              }
            } else {
              Button(
                onClick = onReviewClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
                modifier = Modifier.testTag("rate_review_btn_${appointment.id}")
              ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Rate & Review (+50 pts)", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }
    }
  }
}
