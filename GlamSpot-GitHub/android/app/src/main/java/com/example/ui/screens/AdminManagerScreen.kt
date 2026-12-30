package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.formatPkr
import com.example.viewmodel.ParlorViewModel

@Composable
fun AdminManagerScreen(viewModel: ParlorViewModel, context: android.content.Context, onBack: () -> Unit) {
  val salons by viewModel.allParlors.collectAsState()
  var editing by remember { mutableStateOf<String?>(null) }
  var points by rememberSaveable { mutableStateOf("") }
  var discount by rememberSaveable { mutableStateOf("") }
  LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    item {
      Row {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text("Admin Manager", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      }
      Text("Local demo workspace", color = MaterialTheme.colorScheme.primary)
      Text("Review the salon directory and adjust demo rewards on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    item { Text("Salon directory (${salons.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
    items(salons, key = { it.id }) { salon ->
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
          Text(salon.name, style = MaterialTheme.typography.titleMedium)
          Text("${salon.category} · ${salon.city}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
    item { Text("Reward settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
    items(viewModel.availableRewards, key = { it.id }) { reward ->
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(reward.title, style = MaterialTheme.typography.titleMedium)
          Text("${reward.pointsRequired} points for ${formatPkr(reward.discountAmount)} off")
          OutlinedButton(onClick = {
            points = reward.pointsRequired.toString()
            discount = reward.discountAmount.toLong().toString()
            editing = reward.id
          }) { Text("Edit reward") }
        }
      }
    }
  }
  if (editing != null) {
    val p = points.toIntOrNull()
    val d = discount.toDoubleOrNull()
    val valid = p != null && p > 0 && d != null && d > 0 && d <= 100000
    AlertDialog(onDismissRequest = { editing = null }, title = { Text("Edit demo reward") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = points, onValueChange = { points = it }, label = { Text("Points required") }, singleLine = true)
          OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount in PKR") }, singleLine = true)
        }
      },
      confirmButton = { Button(enabled = valid, onClick = {
        viewModel.updateDemoReward(editing!!, p!!, d!!)
        editing = null
      }) { Text("Save") } },
      dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } })
  }
}
