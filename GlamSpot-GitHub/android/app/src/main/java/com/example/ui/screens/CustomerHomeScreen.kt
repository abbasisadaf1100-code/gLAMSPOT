package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import com.example.location.detectCity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PriceTier
import com.example.data.model.UserRole
import com.example.ui.components.LoyaltyBanner
import com.example.ui.components.ParlorCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.RoseGoldLight
import com.example.ui.theme.RoseGoldPrimary
import com.example.viewmodel.ParlorViewModel
import com.example.data.repository.DemoSalonCatalog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
  viewModel: ParlorViewModel,
  onNavigateToParlor: (String) -> Unit,
  onNavigateToLoyalty: () -> Unit,
  onNavigateToAppointments: () -> Unit,
  onSwitchToOwnerMode: () -> Unit,
  ownerApplicationMessage: String? = null,
  onOpenNotifications: () -> Unit = {},
  favoriteIds: Set<String> = emptySet(),
  onToggleFavorite: (String) -> Unit = {},
  onOpenDemo: () -> Unit = {}
) {
  val parlors by viewModel.filteredParlors.collectAsState()
  val filter by viewModel.filter.collectAsState()
  val loyalty by viewModel.customerLoyalty.collectAsState()
  val userName by viewModel.currentUserName.collectAsState()
  val unreadNotifications by viewModel.unreadNotificationCount.collectAsState()

  var showAdvancedFilters by remember { mutableStateOf(false) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var locationLoading by remember { mutableStateOf(false) }
  var locationMessage by remember { mutableStateOf<String?>(null) }
  val locate = {
    if (!locationLoading) {
      locationLoading = true
      locationMessage = null
      scope.launch {
        try {
          val city = detectCity(context)
          viewModel.updateLocationQuery(city)
          showAdvancedFilters = true
          locationMessage = "Showing salons in $city"
        } catch (cancelled: CancellationException) {
          throw cancelled
        } catch (error: Exception) {
          locationMessage = "Location unavailable. Enter your city or area below."
          showAdvancedFilters = true
        } finally {
          locationLoading = false
        }
      }
    }
    Unit
  }
  val permissions = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { granted ->
    if (granted.values.any { it }) locate()
    else {
      locationMessage = "Location permission denied. Enter your city or area below."
      showAdvancedFilters = true
    }
  }

  val categories = listOf("All", "Hair", "Facials", "Nail", "Spa", "Bridal")

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("customer_home_list"),
    contentPadding = PaddingValues(bottom = 90.dp)
  ) {
    item {
      Button(onClick = onOpenDemo, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("open_demo_booking")) {
        Text("Practice booking & salon registration")
      }
    }
    if (!ownerApplicationMessage.isNullOrBlank()) {
      item {
        Surface(
          color = RoseGoldPrimary.copy(alpha = 0.10f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
          Text(
            text = ownerApplicationMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    }
    // Top Bar Header
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Hello, $userName ✨",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Find & book beauty parlors near you",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onOpenNotifications,
              modifier = Modifier.testTag("home_notifications_btn")
            ) {
              androidx.compose.material3.BadgedBox(
                badge = {
                  if (unreadNotifications > 0) {
                    androidx.compose.material3.Badge(containerColor = RoseGoldPrimary) {
                      Text("$unreadNotifications", color = Color.White)
                    }
                  }
                }
              ) {
                Icon(
                  imageVector = androidx.compose.material.icons.Icons.Filled.Notifications,
                  contentDescription = "Notifications",
                  tint = RoseGoldPrimary,
                  modifier = Modifier.size(24.dp)
                )
              }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Switch to Parlor Owner Mode Pill
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, RoseGoldPrimary.copy(alpha = 0.5f)),
              modifier = Modifier
                .clickable(onClick = onSwitchToOwnerMode)
                .testTag("switch_to_owner_mode_btn")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Filled.Business,
                  contentDescription = null,
                  tint = RoseGoldPrimary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "Parlor Mode",
                  style = MaterialTheme.typography.labelSmall,
                  color = RoseGoldPrimary,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search Bar (Parlor / Service)
        OutlinedTextField(
          value = filter.query,
          onValueChange = { viewModel.updateSearchQuery(it) },
          placeholder = { Text("Search Karachi salons, hydrafacial, balayage, bridal...") },
          leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = "Search", tint = RoseGoldPrimary)
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (filter.query.isNotBlank()) {
                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                  Icon(Icons.Filled.Clear, contentDescription = "Clear")
                }
              }
              IconButton(onClick = { showAdvancedFilters = !showAdvancedFilters }) {
                Icon(
                  Icons.Filled.FilterList,
                  contentDescription = "Filters",
                  tint = if (showAdvancedFilters || filter.locationQuery.isNotBlank() || filter.minRating > 0f) RoseGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("home_search_bar"),
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RoseGoldPrimary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
          )
        )

        Button(
          onClick = {
            val allowed = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
              .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
            if (allowed) locate()
            else permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
          },
          enabled = !locationLoading,
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
          Icon(Icons.Filled.LocationOn, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(if (locationLoading) "Finding your city..." else "Use my location")
        }
        locationMessage?.let {
          Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        }

        // Collapsible Advanced Filter Section (Location, Rating, Price)
        AnimatedVisibility(visible = showAdvancedFilters) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp)
          ) {
            // Location Filter Input (City or Zip Code)
            OutlinedTextField(
              value = filter.locationQuery,
              onValueChange = { viewModel.updateLocationQuery(it) },
              placeholder = { Text("Filter by area (e.g. DHA Phase 6, Clifton, PECHS, 75500)") },
              leadingIcon = {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = RoseGoldPrimary)
              },
              trailingIcon = {
                if (filter.locationQuery.isNotBlank()) {
                  IconButton(onClick = { viewModel.updateLocationQuery("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear location")
                  }
                }
              },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("filter_location_input"),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoseGoldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
              )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Rating Filter Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Rating:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(60.dp)
              )
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                listOf(0f to "All", 4.0f to "4.0+ ★", 4.5f to "4.5+ ★", 4.8f to "4.8+ ★").forEach { (r, label) ->
                  FilterChip(
                    selected = filter.minRating == r,
                    onClick = { viewModel.updateMinRating(r) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = RoseGoldPrimary,
                      selectedLabelColor = Color.White
                    )
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Price Range Tier Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Price:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(60.dp)
              )
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                PriceTier.values().forEach { tier ->
                  FilterChip(
                    selected = filter.priceTier == tier,
                    onClick = { viewModel.updatePriceTier(tier) },
                    label = { Text(tier.label) },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = RoseGoldPrimary,
                      selectedLabelColor = Color.White
                    )
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End
            ) {
              Text(
                text = "Reset Filters",
                style = MaterialTheme.typography.labelMedium,
                color = RoseGoldPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .clickable { viewModel.clearFilters() }
                  .padding(vertical = 4.dp, horizontal = 8.dp)
              )
            }
          }
        }
      }
    }

    item {
      Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF572A53), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF572A53), Color(0xFF9B4D71)))).padding(22.dp)) {
          Text("GLAMSPOT / DISCOVER", color = Color(0xFFFFD8E5), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(8.dp))
          Text("Your next salon visit", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(4.dp))
          Text("Explore services, compare prices and save your favorites.", color = Color(0xFFFFE8F0), style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    // Category Selector Bar
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        categories.forEach { cat ->
          val isSelected = (cat == "All" && filter.serviceCategory == "All") ||
              filter.serviceCategory.contains(cat, ignoreCase = true)
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isSelected) RoseGoldPrimary else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
              .clickable { viewModel.updateCategory(if (cat == "All") "All" else cat) }
              .testTag("category_chip_$cat")
          ) {
            Text(
              text = cat,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
          }
        }
      }
    }

    // GlamClub Loyalty Points Banner
    item {
      Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        LoyaltyBanner(
          loyalty = loyalty,
          onViewRewards = onNavigateToLoyalty
        )
      }
    }

    // Parlor Discovery Results Header
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Featured Salons (${parlors.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = if (parlors.any { DemoSalonCatalog.contains(it.id) }) "Includes demo salons" else "Real-time Availability",
          style = MaterialTheme.typography.labelSmall,
          color = ChampagneGold
        )
      }
    }

    // Empty state if no search results
    if (parlors.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "No Salons Found",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Try adjusting your location, services query, or rating filters.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = { viewModel.clearFilters() },
              colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary)
            ) {
              Text("Reset All Filters")
            }
          }
        }
      }
    }

    // Parlor Cards List
    items(parlors, key = { it.id }) { parlor ->
      Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        ParlorCard(
          parlor = parlor,
          onParlorClick = {
            viewModel.selectParlor(parlor.id)
            onNavigateToParlor(parlor.id)
          },
          onBookClick = {
            viewModel.selectParlor(parlor.id)
            onNavigateToParlor(parlor.id)
          },
          isFavorite = parlor.id in favoriteIds,
          onFavoriteClick = { onToggleFavorite(parlor.id) }
        )
      }
    }
  }
}

