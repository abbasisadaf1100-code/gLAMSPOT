package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RoseGoldPrimary
import com.example.viewmodel.ParlorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenStoreScreen(
  viewModel: ParlorViewModel,
  onStoreCreated: () -> Unit,
  onNavigateBack: () -> Unit
) {
  var storeName by remember { mutableStateOf("") }
  var tagline by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("Bukhari Commercial, Phase 6, DHA") }
  var city by remember { mutableStateOf("Karachi") }
  var zipCode by remember { mutableStateOf("75500") }
  var phone by remember { mutableStateOf("+92 (300) 123-4567") }
  var category by remember { mutableStateOf("Hair Styling") }
  var about by remember { mutableStateOf("") }
  var openTime by remember { mutableStateOf("10:30 AM") }
  var closeTime by remember { mutableStateOf("08:30 PM") }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val categories = listOf("Hair Styling", "Facials & Skincare", "Nail Care", "Massage & Spa", "Bridal & Makeup")

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("open_store_screen"),
    contentPadding = PaddingValues(bottom = 90.dp)
  ) {
    item {
      TopAppBar(
        title = { Text("Open Your Salon Store", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp)
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Text(
            text = "Storefront Profile",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = RoseGoldPrimary
          )

          OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            label = { Text("Beauty Parlor / Salon Name") },
            placeholder = { Text("e.g., Bella Vista Hair & Spa") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("store_name_input")
          )

          OutlinedTextField(
            value = tagline,
            onValueChange = { tagline = it },
            label = { Text("Catchy Tagline") },
            placeholder = { Text("e.g., Modern cuts, radiant color, luxury care") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("store_tagline_input")
          )

          Text(
            text = "Primary Specialization",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            categories.forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoseGoldPrimary,
                  selectedLabelColor = Color.White
                )
              )
            }
          }

          OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Street Address") },
            placeholder = { Text("e.g., 742 Evergreen Terrace") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("store_address_input")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedTextField(
              value = city,
              onValueChange = { city = it },
              label = { Text("City") },
              singleLine = true,
              modifier = Modifier.weight(1.5f).testTag("store_city_input")
            )
            OutlinedTextField(
              value = zipCode,
              onValueChange = { zipCode = it },
              label = { Text("Zip Code") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("store_zip_input")
            )
          }

          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Business Phone") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("store_phone_input")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedTextField(
              value = openTime,
              onValueChange = { openTime = it },
              label = { Text("Opening Time") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = closeTime,
              onValueChange = { closeTime = it },
              label = { Text("Closing Time") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }

          OutlinedTextField(
            value = about,
            onValueChange = { about = it },
            label = { Text("About Your Salon") },
            placeholder = { Text("Tell customers about your experience, ambiance, team...") },
            modifier = Modifier.fillMaxWidth().height(100.dp)
          )

          if (errorMessage != null) {
            Text(
              text = errorMessage ?: "",
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Button(
            onClick = {
              if (storeName.isBlank() || address.isBlank()) {
                errorMessage = "Please enter parlor name and street address"
              } else {
                errorMessage = null
                viewModel.createStore(
                  name = storeName.trim(),
                  tagline = if (tagline.isNotBlank()) tagline.trim() else "Bespoke beauty services",
                  address = address.trim(),
                  city = city.trim(),
                  zipCode = zipCode.trim(),
                  phone = phone.trim(),
                  category = category,
                  about = if (about.isNotBlank()) about.trim() else "Welcome to our premier beauty salon.",
                  openTime = openTime.trim(),
                  closeTime = closeTime.trim()
                )
                onStoreCreated()
              }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("launch_store_button")
          ) {
            Text("Launch Storefront & Offer Services", style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }
  }
}
