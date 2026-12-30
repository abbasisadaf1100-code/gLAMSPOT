package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppointmentEntity
import com.example.ui.components.WhatsAppContact
import com.example.data.local.ReviewEntity
import com.example.data.local.ServiceEntity
import com.example.data.model.UserRole
import com.example.data.model.formatPkr
import com.example.ui.components.ReviewItemCard
import com.example.ui.components.StarRatingBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.viewmodel.ParlorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ParlorOwnerDashboard(
  viewModel: ParlorViewModel,
  onOpenNewStoreClick: () -> Unit,
  onSwitchToCustomerMode: () -> Unit,
  onOpenNotifications: () -> Unit = {}
) {
  val context = LocalContext.current
  val activeParlor by viewModel.activeOwnerParlor.collectAsState()
  val ownerAppointments by viewModel.ownerAppointments.collectAsState()
  val ownerServices by viewModel.ownerServices.collectAsState()
  val ownerReviews by viewModel.ownerReviews.collectAsState()
  val ownerSlots by viewModel.ownerRealTimeSlots.collectAsState()
  val selectedDate by viewModel.ownerSelectedDate.collectAsState()
  val ownerPhone by viewModel.currentUserPhone.collectAsState()
  val unreadCount by viewModel.unreadNotificationCount.collectAsState()

  var selectedTab by remember { mutableIntStateOf(0) }
  var showAddServiceDialog by remember { mutableStateOf(false) }

  // Generate next 7 days for slot management
  val upcomingDates = remember {
    val list = mutableListOf<Pair<String, String>>()
    val cal = Calendar.getInstance()
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val labelFormat = SimpleDateFormat("EEE, MMM dd", Locale.getDefault())
    for (i in 0 until 7) {
      val iso = isoFormat.format(cal.time)
      val label = if (i == 0) "Today" else if (i == 1) "Tomorrow" else labelFormat.format(cal.time)
      list.add(iso to label)
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    list
  }

  // If no parlor registered for this owner
  if (activeParlor == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      contentAlignment = Alignment.Center
    ) {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            imageVector = Icons.Filled.Storefront,
            contentDescription = null,
            tint = RoseGoldPrimary,
            modifier = Modifier.size(64.dp)
          )
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = "Open Your Beauty Parlor",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "List your beauty services, set working hours, and receive real-time bookings from customers.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(20.dp))
          Button(
            onClick = onOpenNewStoreClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Launch Storefront Now", fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = onSwitchToCustomerMode,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Switch to Customer Mode")
          }
        }
      }
    }
    return
  }

  val parlor = activeParlor!!

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("parlor_owner_dashboard"),
    contentPadding = PaddingValues(bottom = 90.dp)
  ) {
    // Top Bar Header
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = parlor.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Partner Hub • ${parlor.city}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("owner_notifications_btn")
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
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Salon Alerts",
                    tint = RoseGoldPrimary,
                    modifier = Modifier.size(24.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.width(4.dp))

              // Quick Switch to Customer View
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, RoseGoldPrimary.copy(alpha = 0.5f)),
                modifier = Modifier
                  .clickable(onClick = onSwitchToCustomerMode)
                  .testTag("switch_to_customer_btn")
              ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Filled.Person,
                  contentDescription = null,
                  tint = RoseGoldPrimary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Client View",
                  style = MaterialTheme.typography.labelSmall,
                  color = RoseGoldPrimary,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

          Spacer(modifier = Modifier.height(14.dp))

          // Live Metrics Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            val totalRevenue = ownerAppointments
              .filter { it.status == "COMPLETED" || it.status == "CONFIRMED" }
              .sumOf { it.servicePrice }

            MetricTile(
              title = "Appointments",
              value = "${ownerAppointments.count { it.status == "CONFIRMED" }}",
              subtitle = "Upcoming",
              modifier = Modifier.weight(1f)
            )
            MetricTile(
              title = "Est. Revenue",
              value = formatPkr(totalRevenue),
              subtitle = "Booked",
              modifier = Modifier.weight(1f)
            )
            MetricTile(
              title = "Store Rating",
              value = "${parlor.rating}★",
              subtitle = "${ownerReviews.size} reviews",
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }

    // Tab Navigation
    item {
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
              "Bookings (${ownerAppointments.size})",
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
              "Real-Time Slots",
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
              "Services (${ownerServices.size})",
              color = if (selectedTab == 2) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
            )
          }
        )
        Tab(
          selected = selectedTab == 3,
          onClick = { selectedTab = 3 },
          text = {
            Text(
              "Reviews (${ownerReviews.size})",
              color = if (selectedTab == 3) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal
            )
          }
        )
      }
    }

    // Tab 0: Real-time Appointments Queue
    if (selectedTab == 0) {
      if (ownerAppointments.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "No appointments booked yet. Customers will see your services on the marketplace!",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      items(ownerAppointments, key = { it.id }) { appt ->
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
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
                Column {
                  Text(
                    text = appt.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = appt.customerPhone,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                StatusBadge(status = appt.status)
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Service: ${appt.serviceName}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = RoseGoldPrimary
                )
                Text(
                  text = formatPkr(appt.servicePrice),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Date: ${appt.date} at ${appt.timeSlot}",
                  style = MaterialTheme.typography.bodySmall
                )
              }

              if (appt.customerNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Client Note: \"${appt.customerNotes}\"",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Spacer(modifier = Modifier.height(14.dp))

              // Action Buttons
              WhatsAppContact(appt.customerPhone, Modifier.fillMaxWidth().testTag("whatsapp_customer_${appt.id}"), label = "WhatsApp customer")
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                // Call Client
                OutlinedButton(
                  onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${appt.customerPhone}"))
                    context.startActivity(intent)
                  },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Call")
                }

                if (appt.status == "CONFIRMED") {
                  Button(
                    onClick = { viewModel.updateAppointmentStatus(appt.id, "COMPLETED") },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                    modifier = Modifier.weight(1.5f).testTag("mark_completed_btn_${appt.id}")
                  ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Complete Service")
                  }
                }
              }
            }
          }
        }
      }
    }

    // Tab 1: Real-Time Slot Availability & Blackout Manager
    if (selectedTab == 1) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Real-Time Slot Availability Control",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Tap any time slot to block it for a staff break, or unblock it. Customers immediately see changes in real time.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Date Picker Row
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              upcomingDates.forEach { (iso, label) ->
                val isSelected = selectedDate == iso
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (isSelected) RoseGoldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.clickable { viewModel.ownerSelectedDate.value = iso }
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                  )
                }
              }
            }
          }
        }
      }

      items(ownerSlots, key = { it.time }) { slot ->
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = when {
                slot.isBlocked -> ChampagneGold.copy(alpha = 0.15f)
                !slot.isAvailable -> StatusRed.copy(alpha = 0.1f)
                else -> MaterialTheme.colorScheme.surface
              }
            ),
            border = BorderStroke(
              1.dp,
              when {
                slot.isBlocked -> ChampagneGold
                !slot.isAvailable -> StatusRed.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
              }
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = slot.time,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = when {
                    slot.isBlocked -> "Blocked by You (${slot.reason})"
                    !slot.isAvailable -> "Booked by ${slot.bookedBy ?: "Client"}"
                    else -> "Open for Bookings"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = when {
                    slot.isBlocked -> ChampagneGold
                    !slot.isAvailable -> StatusRed
                    else -> StatusGreen
                  }
                )
              }

              if (slot.isAvailable || slot.isBlocked) {
                Button(
                  onClick = { viewModel.toggleOwnerSlotBlock(slot.time) },
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (slot.isBlocked) StatusGreen else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (slot.isBlocked) Color.White else MaterialTheme.colorScheme.onSurface
                  ),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(if (slot.isBlocked) "Unblock Slot" else "Block for Break")
                }
              } else {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = StatusRed.copy(alpha = 0.15f)
                ) {
                  Text(
                    text = "Booked",
                    color = StatusRed,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }
            }
          }
        }
      }
    }

    // Tab 2: Service Catalog
    if (selectedTab == 2) {
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Offered Services (${ownerServices.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Button(
            onClick = { showAddServiceDialog = true },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("add_service_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Service")
          }
        }
      }

      items(ownerServices, key = { it.id }) { service ->
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = service.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "${service.durationMinutes} mins • ${formatPkr(service.price)} • ${service.category}",
                  style = MaterialTheme.typography.bodySmall,
                  color = RoseGoldPrimary
                )
                if (service.description.isNotBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = service.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                  checked = service.isActive,
                  onCheckedChange = { viewModel.toggleServiceStatus(service) },
                  colors = SwitchDefaults.colors(checkedThumbColor = RoseGoldPrimary)
                )
                IconButton(onClick = { viewModel.deleteService(service) }) {
                  Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }

    // Tab 3: Customer Reviews Reader
    if (selectedTab == 3) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "${parlor.rating}★",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = ChampagneGold
              )
              StarRatingBar(rating = parlor.rating, starSize = 18)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Overall Parlor Rating",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ChampagneGold.copy(alpha = 0.15f)
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(
                  text = "${ownerReviews.size}",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = ChampagneGold
                )
                Text(
                  text = "Total Reviews",
                  style = MaterialTheme.typography.labelSmall,
                  color = ChampagneGold
                )
              }
            }
          }
        }
      }

      if (ownerReviews.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "No reviews received yet. Complete client appointments to earn verified reviews!",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      items(ownerReviews, key = { it.id }) { review ->
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
          ReviewItemCard(review = review)
        }
      }
    }
  }

  // Add Service Dialog
  if (showAddServiceDialog) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("3500") }
    var durationStr by remember { mutableStateOf("45") }
    var category by remember { mutableStateOf(parlor.category) }

    AlertDialog(
      onDismissRequest = { showAddServiceDialog = false },
      title = { Text("Add Service to Storefront", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Service Title (e.g., Balayage, Manicure)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("add_service_title_input")
          )
          OutlinedTextField(
            value = priceStr,
            onValueChange = { priceStr = it },
            label = { Text("Price in PKR (e.g. 3500)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("add_service_price_input")
          )
          OutlinedTextField(
            value = durationStr,
            onValueChange = { durationStr = it },
            label = { Text("Duration (minutes)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("add_service_duration_input")
          )
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description / Benefits") },
            modifier = Modifier.fillMaxWidth().height(80.dp)
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val price = priceStr.toDoubleOrNull() ?: 3500.0
            val duration = durationStr.toIntOrNull() ?: 45
            if (title.isNotBlank()) {
              viewModel.addServiceToStore(title, description, price, duration, category)
              showAddServiceDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
          modifier = Modifier.testTag("save_service_button")
        ) {
          Text("Save Service")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { showAddServiceDialog = false }) {
          Text("Cancel")
        }
      }
    )
  }
}

@Composable
fun MetricTile(
  title: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = RoseGoldPrimary
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = ChampagneGold,
        fontSize = 10.sp
      )
    }
  }
}
