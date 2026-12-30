package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.local.AppointmentEntity
import com.example.ui.screens.AppointmentCard
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MetricTile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlamSpotUiTest {
  @get:Rule val compose = createComposeRule()

  @Test fun forgotPasswordRequiresOnlyEmail() {
    if (BuildConfig.DEMO_MODE) return
    var submittedEmail: String? = null
    var signIns = 0
    compose.setContent {
      MaterialTheme {
        AuthScreen(verificationSent = false, isLoading = false, authError = null,
          onRequestVerification = { _, _, _ -> }, onVerifyCode = {}, onChangePhone = {},
          onEmailAuth = { _, _, _, _ -> signIns++ }, onResetPassword = { submittedEmail = it })
      }
    }
    compose.onNodeWithTag("email_input").performScrollTo().performTextInput("test@example.com")
    compose.onNodeWithTag("forgot_password").performScrollTo().performClick()
    compose.onNodeWithTag("password_input").assertDoesNotExist()
    compose.onNodeWithTag("send_reset_link").performScrollTo().performClick()
    compose.runOnIdle { assertEquals("test@example.com", submittedEmail); assertEquals(0, signIns) }
    compose.onNodeWithText("Back to sign in").performScrollTo().performClick()
    compose.onNodeWithTag("password_input").performScrollTo().assertIsDisplayed()
  }

  @Test fun passwordVisibilityCanBeToggled() {
    if (BuildConfig.DEMO_MODE) return
    compose.setContent {
      MaterialTheme {
        AuthScreen(verificationSent = false, isLoading = false, authError = null,
          onRequestVerification = { _, _, _ -> }, onVerifyCode = {}, onChangePhone = {})
      }
    }
    compose.onNodeWithContentDescription("Show password").performScrollTo().performClick()
    compose.onNodeWithContentDescription("Hide password").assertIsDisplayed()
    compose.onNodeWithContentDescription("Hide password").performClick()
    compose.onNodeWithContentDescription("Show password").assertIsDisplayed()
  }

  @Test fun appointmentActionsFollowStatus() {
    var appointment by mutableStateOf(AppointmentEntity(
      id = "demo_booking", parlorId = "demo_salon", parlorName = "Demo Rose Salon",
      customerPhone = "+920000000002", customerName = "Demo Customer", serviceId = "demo_service",
      serviceName = "Demo Facial", servicePrice = 1500.0, date = "2030-06-15",
      timeSlot = "10:00 AM", status = "CONFIRMED"
    ))
    var reminds = 0
    var cancels = 0
    var reviews = 0
    compose.setContent {
      MaterialTheme {
        AppointmentCard(appointment, onCancel = { cancels++ }, onRemind = { reminds++ }, onReviewClick = { reviews++ })
      }
    }
    compose.onNodeWithText("Demo Rose Salon").assertIsDisplayed()
    compose.onNodeWithText("Demo Facial").assertIsDisplayed()
    compose.onNodeWithText("Remind").performClick()
    compose.onNodeWithText("Cancel").performClick()
    compose.runOnIdle { assertEquals(1, reminds); assertEquals(1, cancels); appointment = appointment.copy(status = "COMPLETED") }
    compose.onNodeWithText("Rate & Review (+50 pts)").performClick()
    compose.runOnIdle { assertEquals(1, reviews); appointment = appointment.copy(hasReview = true) }
    compose.onNodeWithText("Reviewed").assertIsDisplayed()
  }

  @Test fun ownerMetricDisplaysValues() {
    compose.setContent { MaterialTheme { MetricTile("Bookings", "3", "Today") } }
    compose.onNodeWithText("Bookings").assertIsDisplayed()
    compose.onNodeWithText("3").assertIsDisplayed()
    compose.onNodeWithText("Today").assertIsDisplayed()
  }
}
