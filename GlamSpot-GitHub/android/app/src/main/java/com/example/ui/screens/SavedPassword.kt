package com.example.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

private fun Context.componentActivity(): ComponentActivity? = when (this) {
  is ComponentActivity -> this
  is ContextWrapper -> baseContext.componentActivity()
  else -> null
}

/** Offer saving only after Firebase has accepted the credentials. No app-local password storage. */
fun offerSecurePasswordSave(context: Context, email: String, password: String) {
  val activity = context.componentActivity() ?: return
  activity.lifecycleScope.launch {
    try {
      CredentialManager.create(activity).createCredential(
        context = MutableContextWrapper(activity),
        request = CreatePasswordRequest(id = email, password = password)
      )
    } catch (_: CreateCredentialCancellationException) {
      // The user declined the system password-saving prompt.
    } catch (_: CreateCredentialException) {
      Toast.makeText(activity, "Password manager unavailable. You can still sign in manually.", Toast.LENGTH_SHORT).show()
    }
  }
}

@Composable
fun rememberSavedPasswordPicker(onSelected: (String, String) -> Unit): () -> Unit {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var picking by remember { mutableStateOf(false) }
  return picker@{
    val activity = context.componentActivity() ?: return@picker
    if (picking) return@picker
    picking = true
    scope.launch {
      try {
        val request = GetCredentialRequest.Builder()
          .addCredentialOption(GetPasswordOption())
          .build()
        val result = CredentialManager.create(activity).getCredential(
          context = MutableContextWrapper(activity), request = request
        ).credential as? PasswordCredential
        if (result != null) onSelected(result.id, result.password)
      } catch (_: GetCredentialCancellationException) {
        // The user closed the system picker.
      } catch (_: NoCredentialException) {
        Toast.makeText(activity, "No saved password found. Sign in and choose to save it.", Toast.LENGTH_SHORT).show()
      } catch (_: GetCredentialException) {
        Toast.makeText(activity, "Password manager unavailable. Enter your password manually.", Toast.LENGTH_SHORT).show()
      } finally {
        picking = false
      }
    }
  }
}
