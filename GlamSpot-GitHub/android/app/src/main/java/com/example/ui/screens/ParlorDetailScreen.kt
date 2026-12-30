package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ServiceEntity
import com.example.data.model.LoyaltyReward
import com.example.data.model.formatPkr
import com.example.data.repository.DemoSalonCatalog
import com.example.ui.components.RealTimeSlotChip
import com.example.ui.components.ReviewItemCard
import com.example.ui.components.StarRatingBar
import com.example.ui.components.WhatsAppContact
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.RoseGoldLight
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.StatusGreen
import com.example.viewmodel.ParlorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParlorDetailScreen(
  viewModel: ParlorViewModel,
  onNavigateBack: () -> Unit,
  onNavigateToAppointments: () -> Unit,
  onDemoBooking: (String) -> Unit = {}
) {
  val context = LocalContext.current
  val parlor by viewModel.selectedParlor.collectAsState()
  val services by viewModel.selectedParlorServices.collectAsState()
  val reviews by viewModel.selectedParlorReviews.collectAsState()
  val loyalty by viewModel.customerLoyalty.collectAsState()
  val availableRewards = viewModel.availableRewards

  val selectedDate by viewModel.selectedBookingDate.collectAsState()
  val selectedService by viewModel.selectedBookingService.collectAsState()
  val selectedSlot by viewModel.selectedBookingSlot.collectAsState()
  val bookingNotes by viewModel.selectedBookingNotes.collectAsState()
  val rewardToRedeem by viewModel.selectedRewardToRedeem.collectAsState()
  val realTimeSlots by viewModel.realTimeSlots.collectAsState()
  val isBookingInProgress by viewModel.isBookingInProgress.collectAsState()
  val bookingSuccessMessage by viewModel.bookingSuccessMessage.collectAsState()
  val bookingErrorMessage by viewModel.bookingErrorMessage.collectAsState()

  var selectedTabIndex by remember { mutableIntStateOf(0) }

  // Generate next 10 days for date picker
  val upcomingDates = remember {
    val list = mutableListOf<Pair<String, String>>()
    val cal = Calendar.getInstance()
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val labelFormat = SimpleDateFormat("EEE, MMM dd", Locale.getDefault())
    for (i in 0 until 10) {
      val iso = isoFormat.format(cal.time)
      val label = if (i == 0) "Today" else if (i == 1) "Tomorrow" else labelFormat.format(cal.time)
      list.add(iso to label)
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    list
  }

  if (parlor == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = RoseGoldPrimary)
    }
    return
  }

  val currentParlor = parlor!!
  val isDemo = DemoSalonCatalog.contains(currentParlor.id)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("parlor_detail_screen"),
    contentPadding = PaddingValues(bottom = 90.dp)
  ) {
    // Top Hero Banner with Back Button & Title
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(230.dp)
      ) {
        val imageRes = when {
          currentParlor.bannerRes.contains("bridal") || currentParlor.category.contains("Bridal") ->
            R.drawable.pakistani_bridal_salon_1792862536602
          currentParlor.bannerRes.contains("spa") || currentParlor.category.contains("Spa") ->
            R.drawable.pakistani_spa_facial_1792862552998
          currentParlor.bannerRes.contains("mehndi") || currentParlor.bannerRes.contains("nail") || currentParlor.category.contains("Nail") ->
            R.drawable.pakistani_mehndi_nails_1792862552031
          else ->
            R.drawable.pakistani_luxury_salon_1792862536514
        }
        Image(
          painter = painterResource(id = imageRes),
          contentDescription = currentParlor.name,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.5f),
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.85f)
                )
              )
            )
        )

        // Back Button
        IconButton(
          onClick = onNavigateBack,
          modifier = Modifier
            .padding(16.dp)
            .align(Alignment.TopStart)
            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            .testTag("back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
          )
        }

        // Parlor Header details
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = RoseGoldPrimary
          ) {
            Text(
              text = currentParlor.category,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = currentParlor.name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )

          Spacer(modifier = Modifier.height(4.dp))

          if (isDemo) {
            Text("Demo listing • Not a real salon", color = Color.White, style = MaterialTheme.typography.labelMedium)
          } else Row(verticalAlignment = Alignment.CenterVertically) {
            StarRatingBar(rating = currentParlor.rating, starSize = 16)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${currentParlor.rating} (${currentParlor.reviewCount} customer reviews)",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }

    // Quick Contact & Operating Hours Strip
    item {
      Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.LocationOn,
                  contentDescription = null,
                  tint = RoseGoldPrimary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "${currentParlor.address}, ${currentParlor.city} ${currentParlor.zipCode}",
                  style = MaterialTheme.typography.bodySmall
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.Schedule,
                  contentDescription = null,
                  tint = ChampagneGold,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Open: ${currentParlor.openTime} - ${currentParlor.closeTime}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            // Quick Call Button
            Button(
              onClick = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${currentParlor.phone}"))
                context.startActivity(intent)
              },
              enabled = currentParlor.phone.isNotBlank(),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              modifier = Modifier.testTag("call_parlor_btn")
            ) {
              Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = "Call",
                tint = RoseGoldPrimary,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Call", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
            }
          }
          Spacer(Modifier.height(10.dp))
          Text(if (isDemo) "Demo coordinator: ${currentParlor.phone}" else "Contact: ${currentParlor.phone}", style = MaterialTheme.typography.bodyMedium)
          WhatsAppContact(currentParlor.phone, Modifier.fillMaxWidth().testTag("whatsapp_parlor_btn"),
            label = if (isDemo) "WhatsApp demo coordinator" else "WhatsApp salon",
            message = if (isDemo) "Hello, I am testing GlamSpot and would like to enquire about ${currentParlor.name}." else "")
        }
      }
    }

    if (isDemo) {
      item {
        Column(Modifier.padding(16.dp)) {
          Text("Sample services & prices", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text("For testing only. Practice the full booking cycle without a real reservation or payment.", style = MaterialTheme.typography.bodyMedium)
          Spacer(Modifier.height(8.dp))
          Button(onClick = { onDemoBooking(currentParlor.id) }, modifier = Modifier.fillMaxWidth().testTag("book_demo_parlor")) { Text("Book demo appointment") }
        }
      }
      items(services, key = { it.id }) { service ->
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
          Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
              Text(service.title, fontWeight = FontWeight.Bold)
              Text("Sample • ${service.durationMinutes} min", style = MaterialTheme.typography.bodySmall)
            }
            Text(formatPkr(service.price), color = RoseGoldPrimary, fontWeight = FontWeight.Bold)
          }
        }
      }
      item { Text(currentParlor.about, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium) }
    } else {
    // Tabs: Services & Booking, Reviews & Ratings, Store Bio
    item {
      TabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.surface,
        indicator = { tabPositions ->
          TabRowDefaults.SecondaryIndicator(
            Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
            color = RoseGoldPrimary
          )
        }
      ) {
        Tab(
          selected = selectedTabIndex == 0,
          onClick = { selectedTabIndex = 0 },
          text = {
            Text(
              "Services & Book",
              color = if (selectedTabIndex == 0) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal
            )
          }
        )
        Tab(
          selected = selectedTabIndex == 1,
          onClick = { selectedTabIndex = 1 },
          text = {
            Text(
              "Reviews (${currentParlor.reviewCount})",
              color = if (selectedTabIndex == 1) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal
            )
          }
        )
        Tab(
          selected = selectedTabIndex == 2,
          onClick = { selectedTabIndex = 2 },
          text = {
            Text(
              "About Store",
              color = if (selectedTabIndex == 2) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Normal
            )
          }
        )
      }
    }

    // Tab 0: Services & Interactive Real-Time Booking
    if (selectedTabIndex == 0) {
      // Booking Success Message Banner
      if (bookingSuccessMessage != null) {
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = StatusGreen.copy(alpha = 0.15f)),
            border = BorderStroke(1.dp, StatusGreen),
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusGreen)
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Booking Confirmed!",
                  style = MaterialTheme.typography.titleMedium,
                  color = StatusGreen,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = bookingSuccessMessage ?: "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
              IconButton(onClick = { viewModel.clearBookingStatus() }) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = StatusGreen)
              }
            }
          }
        }
      }

      // Booking Error Message Banner
      if (bookingErrorMessage != null) {
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = bookingErrorMessage ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
              )
              IconButton(onClick = { viewModel.clearBookingStatus() }) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
              }
            }
          }
        }
      }

      // Real-time Slot Picker Panel (Date + Real-time Available Slots)
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          border = BorderStroke(1.dp, RoseGoldPrimary.copy(alpha = 0.4f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.DateRange,
                  contentDescription = null,
                  tint = RoseGoldPrimary,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "1. Choose Date & Real-Time Slot",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Date Strip (Upcoming 10 Days)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              upcomingDates.forEach { (iso, label) ->
                val isSelected = selectedDate == iso
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) RoseGoldPrimary else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    1.dp,
                    if (isSelected) RoseGoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                  ),
                  modifier = Modifier
                    .clickable {
                      viewModel.selectedBookingDate.value = iso
                      viewModel.selectedBookingSlot.value = null
                    }
                    .testTag("date_chip_$iso")
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Real-Time Availability Slot Matrix
            Text(
              text = "Live Availability Matrix (${realTimeSlots.count { it.isAvailable }} open slots)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = ChampagneGold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              realTimeSlots.forEach { slot ->
                RealTimeSlotChip(
                  slot = slot,
                  isSelected = selectedSlot == slot.time,
                  onClick = {
                    if (slot.isAvailable) {
                      viewModel.selectedBookingSlot.value = slot.time
                    }
                  }
                )
              }
            }

            if (selectedSlot != null) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Selected Slot: $selectedSlot on $selectedDate",
                style = MaterialTheme.typography.labelSmall,
                color = RoseGoldPrimary,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      // Step 2: Service Selection Header
      item {
        Text(
          text = "2. Select Service Offered",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
      }

      // Services List
      items(services, key = { it.id }) { service ->
        val isServiceSelected = selectedService?.id == service.id
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isServiceSelected) RoseGoldPrimary.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surface
          ),
          border = BorderStroke(
            if (isServiceSelected) 2.dp else 1.dp,
            if (isServiceSelected) RoseGoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable {
              viewModel.selectedBookingService.value = service
            }
            .testTag("service_card_${service.id}")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = service.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                if (isServiceSelected) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = RoseGoldPrimary,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = service.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                  Text(
                    text = "${service.durationMinutes} mins",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
            }

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = formatPkr(service.price),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = RoseGoldPrimary
              )
              Spacer(modifier = Modifier.height(6.dp))
              Button(
                onClick = {
                  viewModel.selectedBookingService.value = service
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isServiceSelected) RoseGoldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                  contentColor = if (isServiceSelected) Color.White else MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
              ) {
                Text(if (isServiceSelected) "Selected" else "Choose")
              }
            }
          }
        }
      }

      // Step 3: Loyalty Points Redemption & Booking Action
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.CardGiftcard,
                  contentDescription = null,
                  tint = ChampagneGold,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Redeem GlamClub Points",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
              }
              Text(
                text = "${loyalty.points} pts available",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Loyalty Rewards Redemption Options
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              // None Option
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (rewardToRedeem == null) ChampagneGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (rewardToRedeem == null) ChampagneGold else Color.Transparent),
                modifier = Modifier.clickable { viewModel.selectedRewardToRedeem.value = null }
              ) {
                Text(
                  text = "No Discount",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }

              availableRewards.forEach { rew ->
                val canAfford = loyalty.points >= rew.pointsRequired
                val isSelected = rewardToRedeem?.id == rew.id
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = when {
                    isSelected -> ChampagneGold
                    !canAfford -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                  },
                  border = BorderStroke(1.dp, if (isSelected) ChampagneGold else Color.Transparent),
                  modifier = Modifier.then(
                    if (canAfford) Modifier.clickable { viewModel.selectedRewardToRedeem.value = rew }
                    else Modifier
                  )
                ) {
                  Text(
                    text = "${rew.title} (${rew.pointsRequired} pts)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.Black else if (canAfford) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Your name, phone and booking details are shared with the salon. Notes are optional.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            // Notes input
            OutlinedTextField(
              value = bookingNotes,
              onValueChange = { viewModel.selectedBookingNotes.value = it },
              placeholder = { Text("Special requests, stylist preference, skin allergies...") },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_notes_input"),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoseGoldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
              )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Price Summary & Confirm Booking Button
            val originalPrice = selectedService?.price ?: 0.0
            val discount = rewardToRedeem?.discountAmount ?: 0.0
            val finalPrice = (originalPrice - discount).coerceAtLeast(0.0)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                if (discount > 0.0) {
                  Text(
                    text = "Total: ${formatPkr(originalPrice)} - ${formatPkr(discount)} off",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                  )
                }
                Text(
                  text = "Payable: ${formatPkr(finalPrice)}",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = RoseGoldPrimary
                )
              }

              Button(
                onClick = { viewModel.confirmBooking() },
                enabled = selectedService != null && selectedSlot != null && !isBookingInProgress,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = RoseGoldPrimary,
                  contentColor = Color.White
                ),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("confirm_booking_button")
              ) {
                if (isBookingInProgress) {
                  CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                  )
                } else {
                  Text("Confirm Booking", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }

    // Tab 1: Reviews & Rating System
    if (selectedTabIndex == 1) {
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
              .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "${currentParlor.rating}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = ChampagneGold
              )
              StarRatingBar(rating = currentParlor.rating, starSize = 18)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Based on ${reviews.size} verified customer reviews",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = RoseGoldPrimary.copy(alpha = 0.15f)
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(
                  text = "100%",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = RoseGoldPrimary
                )
                Text(
                  text = "Verified Appointments",
                  style = MaterialTheme.typography.labelSmall,
                  color = RoseGoldPrimary
                )
              }
            }
          }
        }
      }

      if (reviews.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "No reviews yet. Be the first to leave a review after your appointment!",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      items(reviews, key = { it.id }) { review ->
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
          ReviewItemCard(review = review)
        }
      }
    }

    // Tab 2: About Storefront
    if (selectedTabIndex == 2) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "About Our Salon",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = currentParlor.about,
              style = MaterialTheme.typography.bodyMedium,
              lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(18.dp))
            Text(
              text = "Store Features",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            listOf(
              "✓ Real-time slot booking with zero wait times",
              "✓ Certified master stylists & licensed estheticians",
              "✓ Complimentary luxury espresso & herbal teas",
              "✓ Private consultation rooms available",
              "✓ GlamClub loyalty points earned on every service"
            ).forEach { feature ->
              Text(
                text = feature,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 3.dp)
              )
            }
          }
        }
      }
    }
    }
  }
}
