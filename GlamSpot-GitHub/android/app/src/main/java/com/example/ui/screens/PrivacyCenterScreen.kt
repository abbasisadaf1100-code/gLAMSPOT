package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyCenterScreen(onBack: () -> Unit, onClearSaved: () -> Unit) {
  val context = LocalContext.current
  var urdu by rememberSaveable { mutableStateOf(false) }
  var confirmClear by remember { mutableStateOf(false) }
  val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
  LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    item {
      Row {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(if (urdu) "رازداری" else "Privacy center", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      }
      TextButton(onClick = { urdu = !urdu }) { Text(if (urdu) "English" else "اردو") }
    }
    item {
      PrivacySection(
        if (urdu) "آپ کی معلومات" else "Your information",
        if (urdu) "فون نمبر لاگ ان کے لیے استعمال ہوتا ہے۔ بکنگ کے وقت آپ کا نام، نمبر اور منتخب سروس سیلون کو دی جا سکتی ہے۔" else
          "Your phone number is used for sign-in. A booking can share your name, phone number, selected service and time with the salon."
      )
    }
    item {
      PrivacySection(
        if (urdu) "بکنگ کے نوٹس" else "Booking notes",
        if (urdu) "نوٹس اختیاری ہیں۔ صرف وہ معلومات لکھیں جو آپ سیلون کو بتانا چاہتے ہیں۔" else
          "Notes are optional and are shared with the salon. Avoid adding information you do not want the salon to see."
      )
    }
    item {
      PrivacySection(
        if (urdu) "اطلاعات" else "Discreet notifications",
        if (urdu) "اطلاعات اختیاری ہیں۔ فون کی ترتیبات میں انہیں بند کر سکتے ہیں۔" else
          "Phone notifications use a general message. You can choose whether to allow them in Android settings."
      )
      Button(onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
      }) { Text(if (urdu) "اطلاعات کی اجازت" else "Request notification permission") }
      TextButton(onClick = {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
          Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName))
        context.startActivity(intent)
      }) { Text(if (urdu) "فون کی ترتیبات" else "Open notification settings") }
    }
    item {
      PrivacySection(
        if (urdu) "محفوظ سیلون" else "Saved salons",
        if (urdu) "اس فون پر محفوظ سیلون کی فہرست صاف کر سکتے ہیں۔" else
          "Your saved salon list is stored on this device. You can clear it here."
      )
      OutlinedButton(onClick = { confirmClear = true }) { Text(if (urdu) "فہرست صاف کریں" else "Clear saved salons") }
    }
    item {
      Text(if (urdu) "یہ ڈیمو حقیقی بکنگ کے لیے نہیں ہے۔" else "The demo uses local data. Live account deletion and support must be provided before public launch.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
  if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false },
    title = { Text(if (urdu) "فہرست صاف کریں؟" else "Clear saved salons?") },
    confirmButton = { TextButton(onClick = { onClearSaved(); confirmClear = false }) { Text(if (urdu) "صاف کریں" else "Clear") } },
    dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(if (urdu) "منسوخ" else "Cancel") } })
}

@Composable
private fun PrivacySection(title: String, body: String) {
  Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
