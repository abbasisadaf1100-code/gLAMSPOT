package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ParlorCard
import com.example.viewmodel.ParlorViewModel

@Composable
fun SavedSalonsScreen(viewModel: ParlorViewModel, favoriteIds: Set<String>, onToggleFavorite: (String) -> Unit, onExplore: () -> Unit, onOpen: (String) -> Unit) {
  val parlors by viewModel.allParlors.collectAsState()
  val saved = parlors.filter { it.id in favoriteIds }
  LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    item {
      Column {
        Text("Saved salons", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Keep your shortlist close for your next visit.", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    if (saved.isEmpty()) {
      item {
        Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your shortlist is empty", style = MaterialTheme.typography.titleLarge)
            Text("Tap the heart on any salon in Explore to save it here.")
            Button(onClick = onExplore) { Text("Explore salons") }
          }
        }
      }
    }
    items(saved, key = { it.id }) { salon ->
      ParlorCard(parlor = salon, onParlorClick = { onOpen(salon.id) }, onBookClick = { onOpen(salon.id) },
        isFavorite = true, onFavoriteClick = { onToggleFavorite(salon.id) })
    }
  }
}
