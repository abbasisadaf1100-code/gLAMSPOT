package com.example

import android.os.Bundle
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.UserRole
import com.example.ui.components.NotificationDialog
import com.example.ui.screens.SavedSalonsScreen
import com.example.ui.screens.PrivacyCenterScreen
import com.example.ui.screens.AdminManagerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.offerSecurePasswordSave
import com.example.ui.screens.CustomerAppointmentsScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.LoyaltyScreen
import com.example.ui.screens.OpenStoreScreen
import com.example.ui.screens.ParlorDetailScreen
import com.example.ui.screens.ParlorOwnerDashboard
import com.example.ui.screens.DemoBookingLabScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RoseGoldLight
import com.example.ui.theme.RoseGoldPrimary
import com.example.viewmodel.ParlorViewModel

enum class AppScreen {
  AUTH,
  CUSTOMER_HOME,
  DEMO_BOOKING,
  PARLOR_DETAIL,
  CUSTOMER_APPOINTMENTS,
  LOYALTY,
  CUSTOMER_PROFILE,
  SAVED_SALONS,
  ADMIN_MANAGER,
  PRIVACY_CENTER,
  OWNER_DASHBOARD,
  OPEN_STORE
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        GlamSpotApp()
      }
    }
  }
}

@Composable
fun GlamSpotApp(viewModel: ParlorViewModel = viewModel()) {
  val context = LocalContext.current
  val isAuthenticated by viewModel.isAuthenticated.collectAsState()
  val userRole by viewModel.currentUserRole.collectAsState()
  val userPhone by viewModel.currentUserPhone.collectAsState()
  val userId by viewModel.currentUserId.collectAsState()
  val userName by viewModel.currentUserName.collectAsState()
  val verificationSent by viewModel.verificationSent.collectAsState()
  val authLoading by viewModel.authLoading.collectAsState()
  val authError by viewModel.authError.collectAsState()
  val authNotice by viewModel.authNotice.collectAsState()
  val profileSetupRequired by viewModel.profileSetupRequired.collectAsState()
  val ownerApplicationMessage by viewModel.ownerApplicationMessage.collectAsState()

  var currentScreen by remember { mutableStateOf(AppScreen.CUSTOMER_HOME) }
  var demoSalonId by remember(userId) { mutableStateOf<String?>(null) }
  var showNotificationsDialog by remember { mutableStateOf(false) }
  val savedPreferences = remember(context) { context.getSharedPreferences("saved_salons", 0) }
  var favoriteIds by remember(userId) { mutableStateOf(savedPreferences.getStringSet("ids_$userId", emptySet())?.toSet() ?: emptySet()) }
  val toggleFavorite: (String) -> Unit = { id ->
    val updated = if (id in favoriteIds) favoriteIds - id else favoriteIds + id
    favoriteIds = updated
    savedPreferences.edit().putStringSet("ids_$userId", updated).apply()
  }

  LaunchedEffect(isAuthenticated, userRole) {
    if (isAuthenticated) {
      currentScreen = if (userRole == UserRole.PARLOR_OWNER) {
        AppScreen.OWNER_DASHBOARD
      } else {
        AppScreen.CUSTOMER_HOME
      }
    }
  }

  LaunchedEffect(Unit) {
    val target = (context as? ComponentActivity)?.intent?.getStringExtra("TARGET_SCREEN")
    if (target == "CUSTOMER_APPOINTMENTS") {
      currentScreen = AppScreen.CUSTOMER_APPOINTMENTS
    } else if (target == "OWNER_DASHBOARD") {
      viewModel.switchUserRole(UserRole.PARLOR_OWNER)
      currentScreen = AppScreen.OWNER_DASHBOARD
    }
  }

  if (showNotificationsDialog) {
    NotificationDialog(
      viewModel = viewModel,
      onDismiss = { showNotificationsDialog = false }
    )
  }

  // Sync role changes to initial home
  val effectiveScreen = if (!isAuthenticated) {
    AppScreen.AUTH
  } else {
    currentScreen
  }

  // Handle Android Back Gesture
  BackHandler(enabled = effectiveScreen != AppScreen.CUSTOMER_HOME && effectiveScreen != AppScreen.AUTH) {
    when (effectiveScreen) {
      AppScreen.PARLOR_DETAIL -> currentScreen = AppScreen.CUSTOMER_HOME
      AppScreen.LOYALTY -> currentScreen = AppScreen.CUSTOMER_HOME
      AppScreen.CUSTOMER_APPOINTMENTS -> currentScreen = AppScreen.CUSTOMER_HOME
      AppScreen.SAVED_SALONS, AppScreen.ADMIN_MANAGER, AppScreen.PRIVACY_CENTER -> currentScreen = AppScreen.CUSTOMER_HOME
      AppScreen.CUSTOMER_PROFILE -> currentScreen = AppScreen.CUSTOMER_HOME
      AppScreen.OPEN_STORE -> currentScreen = AppScreen.OWNER_DASHBOARD
      AppScreen.OWNER_DASHBOARD -> {
        viewModel.switchUserRole(UserRole.CUSTOMER)
        currentScreen = AppScreen.CUSTOMER_HOME
      }
      else -> currentScreen = AppScreen.CUSTOMER_HOME
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    bottomBar = {
      if (isAuthenticated && (effectiveScreen == AppScreen.CUSTOMER_HOME ||
            effectiveScreen == AppScreen.CUSTOMER_APPOINTMENTS ||
            effectiveScreen == AppScreen.SAVED_SALONS ||
            effectiveScreen == AppScreen.LOYALTY ||
            effectiveScreen == AppScreen.CUSTOMER_PROFILE)
      ) {
        NavigationBar(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.navigationBarsPadding()
        ) {
          NavigationBarItem(
            selected = effectiveScreen == AppScreen.CUSTOMER_HOME,
            onClick = { currentScreen = AppScreen.CUSTOMER_HOME },
            icon = { Icon(Icons.Filled.Explore, contentDescription = "Explore") },
            label = { Text("Explore") },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = RoseGoldPrimary,
              selectedTextColor = RoseGoldPrimary,
              indicatorColor = RoseGoldPrimary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_explore")
          )
          NavigationBarItem(
            selected = effectiveScreen == AppScreen.CUSTOMER_APPOINTMENTS,
            onClick = { currentScreen = AppScreen.CUSTOMER_APPOINTMENTS },
            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Appointments") },
            label = { Text("Bookings") },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = RoseGoldPrimary,
              selectedTextColor = RoseGoldPrimary,
              indicatorColor = RoseGoldPrimary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_appointments")
          )
          NavigationBarItem(
            selected = effectiveScreen == AppScreen.SAVED_SALONS,
            onClick = { currentScreen = AppScreen.SAVED_SALONS },
            icon = { Icon(Icons.Filled.Favorite, contentDescription = "Saved salons") },
            label = { Text("Saved") }
          )
          NavigationBarItem(
            selected = effectiveScreen == AppScreen.LOYALTY,
            onClick = { currentScreen = AppScreen.LOYALTY },
            icon = { Icon(Icons.Filled.CardGiftcard, contentDescription = "Rewards") },
            label = { Text("Rewards") },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = RoseGoldPrimary,
              selectedTextColor = RoseGoldPrimary,
              indicatorColor = RoseGoldPrimary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_rewards")
          )
          NavigationBarItem(
            selected = effectiveScreen == AppScreen.CUSTOMER_PROFILE,
            onClick = { currentScreen = AppScreen.CUSTOMER_PROFILE },
            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
            label = { Text("Account") },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = RoseGoldPrimary,
              selectedTextColor = RoseGoldPrimary,
              indicatorColor = RoseGoldPrimary.copy(alpha = 0.15f)
            ),
            modifier = Modifier.testTag("nav_profile")
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      when (effectiveScreen) {
        AppScreen.AUTH -> {
          AuthScreen(
            verificationSent = verificationSent,
            isLoading = authLoading,
            authError = authError,
            onRequestVerification = { phone, name, role ->
              (context as? Activity)?.let { activity ->
                viewModel.requestPhoneVerification(activity, phone, name, role)
              }
            },
            onVerifyCode = viewModel::verifyPhoneCode,
            onChangePhone = viewModel::clearPhoneVerification,
            authNotice = authNotice,
            profileSetupRequired = profileSetupRequired,
            onEmailAuth = { email, password, register, offerSave ->
              viewModel.authenticateEmail(email, password, register) { acceptedEmail, acceptedPassword ->
                if (offerSave) offerSecurePasswordSave(context, acceptedEmail, acceptedPassword)
              }
            },
            onResetPassword = viewModel::resetEmailPassword,
            onResendVerification = viewModel::resendVerification,
            onCompleteProfile = viewModel::completeEmailProfile,
            onCancelProfile = viewModel::logout,
            onClearAuthMessages = viewModel::clearAuthMessages
          )
        }

        AppScreen.CUSTOMER_HOME -> {
          CustomerHomeScreen(
            viewModel = viewModel,
            ownerApplicationMessage = ownerApplicationMessage,
            favoriteIds = favoriteIds,
            onToggleFavorite = toggleFavorite,
            onNavigateToParlor = {
              currentScreen = AppScreen.PARLOR_DETAIL
            },
            onNavigateToLoyalty = {
              currentScreen = AppScreen.LOYALTY
            },
            onNavigateToAppointments = {
              currentScreen = AppScreen.CUSTOMER_APPOINTMENTS
            },
            onSwitchToOwnerMode = {
              if (userRole == UserRole.PARLOR_OWNER) currentScreen = AppScreen.OWNER_DASHBOARD
            },
            onOpenNotifications = {
              showNotificationsDialog = true
            },
            onOpenDemo = { demoSalonId = null; currentScreen = AppScreen.DEMO_BOOKING }
          )
        }

        AppScreen.DEMO_BOOKING -> {
          DemoBookingLabScreen(accountId = userId, initialSalonId = demoSalonId, onBack = { currentScreen = AppScreen.CUSTOMER_HOME })
        }

        AppScreen.SAVED_SALONS -> {
          SavedSalonsScreen(viewModel, favoriteIds, toggleFavorite, { currentScreen = AppScreen.CUSTOMER_HOME }) { id ->
            viewModel.selectParlor(id)
            currentScreen = AppScreen.PARLOR_DETAIL
          }
        }
        AppScreen.PRIVACY_CENTER -> {
          PrivacyCenterScreen(onBack = { currentScreen = AppScreen.CUSTOMER_PROFILE }, onClearSaved = {
            favoriteIds = emptySet()
            savedPreferences.edit().remove("ids_$userId").apply()
          })
        }
        AppScreen.ADMIN_MANAGER -> {
          AdminManagerScreen(viewModel, context, { currentScreen = AppScreen.CUSTOMER_HOME })
        }

        AppScreen.PARLOR_DETAIL -> {
          ParlorDetailScreen(
            viewModel = viewModel,
            onNavigateBack = { currentScreen = AppScreen.CUSTOMER_HOME },
            onNavigateToAppointments = { currentScreen = AppScreen.CUSTOMER_APPOINTMENTS },
            onDemoBooking = { id -> demoSalonId = id; currentScreen = AppScreen.DEMO_BOOKING }
          )
        }

        AppScreen.CUSTOMER_APPOINTMENTS -> {
          CustomerAppointmentsScreen(
            viewModel = viewModel,
            onExploreParlors = { currentScreen = AppScreen.CUSTOMER_HOME },
            onOpenNotifications = {
              showNotificationsDialog = true
            },
            onOpenDemo = { demoSalonId = null; currentScreen = AppScreen.DEMO_BOOKING }
          )
        }

        AppScreen.LOYALTY -> {
          LoyaltyScreen(
            viewModel = viewModel,
            onNavigateBack = { currentScreen = AppScreen.CUSTOMER_HOME },
            onBookServices = { currentScreen = AppScreen.CUSTOMER_HOME }
          )
        }

        AppScreen.CUSTOMER_PROFILE -> {
          CustomerProfileScreen(
            userName = userName,
            userPhone = userPhone,
            onSwitchToOwnerMode = {
              if (userRole == UserRole.PARLOR_OWNER) currentScreen = AppScreen.OWNER_DASHBOARD
            },
            onOpenNewStore = {
              currentScreen = AppScreen.OPEN_STORE
            },
            onOpenPrivacy = { currentScreen = AppScreen.PRIVACY_CENTER },
            onOpenAdminDemo = { currentScreen = AppScreen.ADMIN_MANAGER },
            onLogout = {
              viewModel.logout()
              currentScreen = AppScreen.AUTH
            }
          )
        }

        AppScreen.OWNER_DASHBOARD -> {
          ParlorOwnerDashboard(
            viewModel = viewModel,
            onOpenNewStoreClick = { currentScreen = AppScreen.OPEN_STORE },
            onSwitchToCustomerMode = {
              viewModel.switchUserRole(UserRole.CUSTOMER)
              currentScreen = AppScreen.CUSTOMER_HOME
            },
            onOpenNotifications = {
              showNotificationsDialog = true
            }
          )
        }

        AppScreen.OPEN_STORE -> {
          OpenStoreScreen(
            viewModel = viewModel,
            onStoreCreated = {
              currentScreen = AppScreen.OWNER_DASHBOARD
            },
            onNavigateBack = {
              currentScreen = AppScreen.OWNER_DASHBOARD
            }
          )
        }
      }
    }
  }
}

@Composable
fun CustomerProfileScreen(
  userName: String,
  userPhone: String,
  onSwitchToOwnerMode: () -> Unit,
  onOpenNewStore: () -> Unit,
  onOpenAdminDemo: () -> Unit,
  onOpenPrivacy: () -> Unit,
  onLogout: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Text(
      text = "My Profile & Mode",
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold
    )

    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = CircleShape,
          color = RoseGoldPrimary.copy(alpha = 0.2f),
          modifier = Modifier.size(56.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Person,
              contentDescription = null,
              tint = RoseGoldPrimary,
              modifier = Modifier.size(30.dp)
            )
          }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
          Text(
            text = userName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = userPhone,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(4.dp))
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = ChampagneGold.copy(alpha = 0.2f)
          ) {
            Text(
              text = "Verified Mobile Account",
              style = MaterialTheme.typography.labelSmall,
              color = ChampagneGold,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
          }
        }
      }
    }

    // Role Switch Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      border = BorderStroke(1.dp, RoseGoldPrimary.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Storefront, contentDescription = null, tint = RoseGoldPrimary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Parlor Partner Hub",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Are you a salon or beauty parlor owner? Switch to partner mode to manage real-time slot availability, accept bookings, and add services.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onSwitchToOwnerMode,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Owner Hub")
          }
          OutlinedButton(
            onClick = onOpenNewStore,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            Text("Open New Store")
          }
        }
      }
    }

    OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.fillMaxWidth()) { Text("Privacy center / رازداری") }
    if (com.example.BuildConfig.DEMO_MODE) {
      OutlinedButton(onClick = onOpenAdminDemo, modifier = Modifier.fillMaxWidth()) { Text("Admin Manager demo") }
    }

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedButton(
      onClick = onLogout,
      shape = RoundedCornerShape(12.dp),
      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("logout_btn")
    ) {
      Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("Sign Out Phone Session")
    }
  }
}
