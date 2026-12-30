package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Do not guess international country codes or launch chats for invalid numbers. */
fun whatsappDigits(phone: String): String? {
  val clean = phone.trim().replace(Regex("[\\s()-]"), "")
  return clean.takeIf { it.matches(Regex("^\\+[1-9][0-9]{7,14}$")) }?.drop(1)
}

@Composable
fun WhatsAppContact(phone: String, modifier: Modifier = Modifier, label: String = "WhatsApp", message: String = "") {
  val context = LocalContext.current
  val digits = whatsappDigits(phone)
  Button(
    enabled = digits != null,
    onClick = {
      if (digits != null) {
        val url = Uri.parse("https://wa.me/$digits").buildUpon().apply {
          if (message.isNotBlank()) appendQueryParameter("text", message)
        }.build()
        try {
          context.startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (_: android.content.ActivityNotFoundException) {
          Toast.makeText(context, "No app available to open WhatsApp.", Toast.LENGTH_SHORT).show()
        }
      }
    },
    modifier = modifier,
    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087B48), contentColor = Color.White)
  ) { Text(label) }
}
