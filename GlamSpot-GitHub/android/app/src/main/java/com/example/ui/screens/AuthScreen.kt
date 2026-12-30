package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.BuildConfig
import com.example.data.model.UserRole
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.RoseGoldLight
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.VelvetPlumDark
import com.example.ui.theme.VelvetPlumSurface

@Composable
fun AuthScreen(
  verificationSent: Boolean,
  isLoading: Boolean,
  authError: String?,
  onRequestVerification: (phone: String, name: String, role: UserRole) -> Unit,
  onVerifyCode: (code: String) -> Unit,
  onChangePhone: () -> Unit,
  authNotice: String? = null,
  profileSetupRequired: Boolean = false,
  onEmailAuth: (String, String, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
  onResetPassword: (String) -> Unit = {},
  onResendVerification: () -> Unit = {},
  onCompleteProfile: (String, String, UserRole) -> Unit = { _, _, _ -> },
  onCancelProfile: () -> Unit = {},
  onClearAuthMessages: () -> Unit = {}
) {
  var phoneNumber by remember { mutableStateOf("") }
  var userName by remember { mutableStateOf("") }
  var selectedRole by remember { mutableStateOf(UserRole.CUSTOMER) }
  var otpCode by remember { mutableStateOf("") }
  var useEmail by remember { mutableStateOf(!BuildConfig.DEMO_MODE) }
  var register by remember { mutableStateOf(false) }
  var resettingPassword by remember { mutableStateOf(false) }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var offerSavePassword by remember { mutableStateOf(true) }
  val savedPassword = rememberSavedPasswordPicker { savedEmail, savedValue ->
    email = savedEmail
    password = savedValue
    passwordVisible = false
    offerSavePassword = false
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            VelvetPlumDark,
            MaterialTheme.colorScheme.background
          )
        )
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Spacer(modifier = Modifier.height(30.dp))

      // Logo & Branding
      Box(
        modifier = Modifier
          .size(90.dp)
          .clip(CircleShape)
          .background(RoseGoldPrimary.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
      ) {
        Image(
          painter = painterResource(id = R.drawable.glamspot_logo_1792858898954),
          contentDescription = "GlamSpot Logo",
          modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "GlamSpot",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = RoseGoldPrimary
      )

      Text(
        text = "Beauty Parlors & Real-Time Booking",
        style = MaterialTheme.typography.bodyMedium,
        color = ChampagneGold,
        letterSpacing = 0.5.sp
      )

      Spacer(modifier = Modifier.height(32.dp))

      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(22.dp)) {
          if (useEmail && !profileSetupRequired && !verificationSent) {
            Text(if (resettingPassword) "Reset password" else if (register) "Create your free account" else "Welcome back", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(if (resettingPassword) "Enter your registered email to receive a password reset link." else "Explore salons and book appointments", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email address") },
              enabled = !isLoading, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              modifier = Modifier.fillMaxWidth().testTag("email_input"), shape = RoundedCornerShape(12.dp))
            if (resettingPassword) {
              Spacer(Modifier.height(18.dp))
              Button(onClick = { onResetPassword(email.trim()) }, enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_reset_link"), shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary)) {
                Text(if (isLoading) "Please wait..." else "Send reset link", color = Color.White)
              }
              TextButton(onClick = { resettingPassword = false; register = false; onClearAuthMessages() }, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) {
                Text("Back to sign in")
              }
            } else {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") },
              enabled = !isLoading, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }, modifier = Modifier.testTag("toggle_password_visibility")) {
                  Icon(if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password")
                }
              }, modifier = Modifier.fillMaxWidth().testTag("password_input"), shape = RoundedCornerShape(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = offerSavePassword, onCheckedChange = { offerSavePassword = it }, enabled = !isLoading)
              Text("Offer to save password", style = MaterialTheme.typography.bodySmall)
            }
            if (register) Text("At least 6 characters. Letters and numbers are accepted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            Button(onClick = { onEmailAuth(email, password, register, offerSavePassword); password = ""; passwordVisible = false }, enabled = !isLoading,
              modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary)) {
              Text(if (isLoading) "Please wait..." else if (register) "Create account" else "Sign in", color = Color.White)
            }
            TextButton(onClick = { register = !register; passwordVisible = false; onClearAuthMessages() }, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) {
              Text(if (register) "Already registered? Sign in" else "New here? Create an account")
            }
            if (!register) {
              TextButton(onClick = savedPassword, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) { Text("Use saved password") }
              TextButton(onClick = { password = ""; passwordVisible = false; resettingPassword = true; onClearAuthMessages() }, enabled = !isLoading, modifier = Modifier.fillMaxWidth().testTag("forgot_password")) { Text("Forgot password?") }
              TextButton(onClick = onResendVerification, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) { Text("Resend verification email") }
            }
            if (BuildConfig.DEBUG) {
              TextButton(onClick = { useEmail = false; onChangePhone() }, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) { Text("Developer: test mobile OTP") }
            }
            }
          } else if (!verificationSent) {
            Text(
              text = if (profileSetupRequired) "Complete your profile" else if (BuildConfig.DEMO_MODE) "Demo mobile sign-in" else "Test mobile sign-in",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (profileSetupRequired) "Choose your account type and booking contact." else "Development only — no real SMS.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Role Selector
            Text(
              text = "Select Account Type",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selectedRole == UserRole.CUSTOMER) RoseGoldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .weight(1f)
                  .clickable { selectedRole = UserRole.CUSTOMER }
                  .testTag("role_customer_btn")
              ) {
                Row(
                  modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = if (selectedRole == UserRole.CUSTOMER) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Customer",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedRole == UserRole.CUSTOMER) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              Spacer(modifier = Modifier.width(10.dp))

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selectedRole == UserRole.PARLOR_OWNER) RoseGoldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .weight(1f)
                  .clickable { selectedRole = UserRole.PARLOR_OWNER }
                  .testTag("role_owner_btn")
              ) {
                Row(
                  modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.Business,
                    contentDescription = null,
                    tint = if (selectedRole == UserRole.PARLOR_OWNER) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Parlor Owner",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedRole == UserRole.PARLOR_OWNER) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Name Field
            OutlinedTextField(
              value = userName,
              onValueChange = { userName = it },
              label = { Text(if (selectedRole == UserRole.CUSTOMER) "Full Name" else "Owner / Manager Name") },
              leadingIcon = {
                Icon(imageVector = Icons.Filled.Person, contentDescription = null, tint = RoseGoldPrimary)
              },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("login_name_input"),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoseGoldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
              )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Mobile Phone Field
            OutlinedTextField(
              value = phoneNumber,
              onValueChange = { phoneNumber = it },
              label = { Text(if (profileSetupRequired) "Booking contact number" else "Test phone number") },
              leadingIcon = {
                Icon(imageVector = Icons.Filled.Phone, contentDescription = null, tint = RoseGoldPrimary)
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("login_phone_input"),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoseGoldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
              )
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(if (profileSetupRequired) "Your email is verified. When you book, the salon may receive your name and contact number. This number is not verified by SMS." else "Use a fictional Firebase test number only; no SMS charges.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))

            Button(
              onClick = { if (profileSetupRequired) onCompleteProfile(userName, phoneNumber, selectedRole) else onRequestVerification(phoneNumber, userName, selectedRole) },
              enabled = !isLoading,
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("send_otp_btn")
            ) {
              Text(
                if (isLoading) "Please wait..." else if (profileSetupRequired) "Save profile" else "Get Verification Code",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
              )
            }

            if (profileSetupRequired) {
              TextButton(onClick = onCancelProfile, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
            } else if (!BuildConfig.DEMO_MODE) {
              TextButton(onClick = { useEmail = true; onChangePhone() }, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) { Text("Back to email sign-in") }
            }
          } else {
            // OTP Verification Step
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(imageVector = Icons.Filled.Security, contentDescription = null, tint = ChampagneGold)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Enter Verification Code",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
              )
            }
            Text(
              text = "Enter the configured test code for $phoneNumber (no SMS is sent).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
              value = otpCode,
              onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) otpCode = it },
              label = { Text("Verification Code") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("otp_code_input"),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoseGoldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
              )
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (BuildConfig.DEMO_MODE) {
              Text(
                text = "Demo code: 7842",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold
              )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
              onClick = {
                onVerifyCode(otpCode)
              },
              enabled = !isLoading,
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("verify_otp_btn")
            ) {
              Text("Verify & Continue", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
              onClick = {
                onChangePhone()
                otpCode = ""
              },
              colors = ButtonDefaults.outlinedButtonColors(),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text("Change Phone Number", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }

          if (authNotice != null) {
            Spacer(Modifier.height(10.dp))
            Text(authNotice, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
          }
          if (authError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = authError,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall
            )
          }
        }
      }
    }
  }
}

