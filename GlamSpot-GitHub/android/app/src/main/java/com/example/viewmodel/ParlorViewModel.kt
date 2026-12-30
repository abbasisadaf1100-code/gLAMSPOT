package com.example.viewmodel

import android.app.Application
import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.local.AppointmentEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ParlorEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.ServiceEntity
import com.example.data.model.LoyaltyInfo
import com.example.data.model.LoyaltyReward
import com.example.data.model.ParlorFilter
import com.example.data.model.PriceTier
import com.example.data.model.SlotAvailability
import com.example.data.model.UserRole
import com.example.data.repository.ParlorRepository
import com.example.data.repository.DemoSalonCatalog
import com.example.notifications.GlamSpotFirebaseMessagingService
import com.example.notifications.GlamSpotNotificationManager
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class ParlorViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: ParlorRepository

  // --- FCM State ---
  private val _fcmToken = MutableStateFlow<String?>(null)
  val fcmToken: StateFlow<String?> = _fcmToken.asStateFlow()

  private val preferences = application.getSharedPreferences("glamspot_account", 0)
  private var pendingPhone = ""
  private var pendingName = ""
  private var pendingRole = UserRole.CUSTOMER
  private var verificationId: String? = null

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  private val _authNotice = MutableStateFlow<String?>(null)
  val authNotice = _authNotice.asStateFlow()
  private val _profileSetupRequired = MutableStateFlow(false)
  val profileSetupRequired = _profileSetupRequired.asStateFlow()

  private val _authLoading = MutableStateFlow(false)
  val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

  private val _verificationSent = MutableStateFlow(false)
  val verificationSent: StateFlow<Boolean> = _verificationSent.asStateFlow()

  private val _ownerAccessApproved = MutableStateFlow(BuildConfig.DEMO_MODE)
  private val _ownerApplicationMessage = MutableStateFlow<String?>(null)
  val ownerApplicationMessage: StateFlow<String?> = _ownerApplicationMessage.asStateFlow()

  init {
    val db = AppDatabase.getDatabase(application)
    repository = ParlorRepository(db)
    GlamSpotNotificationManager.createNotificationChannels(application)
    fetchFcmRegistrationToken()

    if (BuildConfig.DEMO_MODE) {
      viewModelScope.launch {
        repository.seedInitialDataIfNeeded()
      }
    }
  }

  private fun fetchFcmRegistrationToken() {
    try {
      FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
        if (task.isSuccessful && task.result != null) {
          val token = task.result
          _fcmToken.value = token
          GlamSpotFirebaseMessagingService.updateToken(token)
        }
      }
    } catch (_: Exception) {
      _fcmToken.value = null
    }
  }

  // --- Auth & Profile State ---
  private val _currentUserPhone = MutableStateFlow("")
  val currentUserPhone: StateFlow<String> = _currentUserPhone.asStateFlow()
  private val _currentUserId = MutableStateFlow("")
  val currentUserId = _currentUserId.asStateFlow()

  private val _currentUserName = MutableStateFlow("")
  val currentUserName: StateFlow<String> = _currentUserName.asStateFlow()

  private val _currentUserRole = MutableStateFlow(UserRole.CUSTOMER)
  val currentUserRole: StateFlow<UserRole> = _currentUserRole.asStateFlow()

  private val _isAuthenticated = MutableStateFlow(false)
  val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

  private fun restoreFirebaseSession() {
    val user = try {
      FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
      null
    } ?: return

    if (BuildConfig.DEMO_MODE) return
    _authLoading.value = true
    user.reload().addOnCompleteListener { task ->
      if (!task.isSuccessful) {
        _authLoading.value = false
        _authError.value = "Could not restore your account. Please sign in again."
      } else if (user.phoneNumber == null && !user.isEmailVerified) {
        FirebaseAuth.getInstance().signOut()
        _authLoading.value = false
        _authNotice.value = "Verify your email, then sign in."
      } else {
        completeFirebaseSignIn(user, "", UserRole.CUSTOMER)
      }
    }
  }

  fun authenticateEmail(email: String, password: String, register: Boolean, onCredentialAuthenticated: (String, String) -> Unit = { _, _ -> }) {
    if (_authLoading.value || BuildConfig.DEMO_MODE) return
    _authError.value = null
    _authNotice.value = null
    val address = email.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches() || password.length < 6) {
      _authError.value = "Enter a valid email and password (at least 6 characters)."
      return
    }
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: run {
      _authError.value = "Firebase authentication is unavailable."
      return
    }
    _authLoading.value = true
    val request = if (register) auth.createUserWithEmailAndPassword(address, password)
      else auth.signInWithEmailAndPassword(address, password)
    request.addOnCompleteListener { task ->
      val user = if (task.isSuccessful) task.result?.user else null
      if (user != null) onCredentialAuthenticated(user.email ?: address, password)
      if (user == null) {
        _authLoading.value = false
        _authError.value = if (register) "Could not create the account. Check your email, password, and connection." else "Unable to sign in. Check your email and password."
      } else if (!user.isEmailVerified) {
        if (register) {
          user.sendEmailVerification().addOnCompleteListener { sent ->
            auth.signOut()
            _authLoading.value = false
            _authNotice.value = if (sent.isSuccessful) "Verification email sent. Open its link, then sign in." else "Account created, but verification email could not be sent. Sign in and choose Resend verification."
          }
        } else {
          _authLoading.value = false
          _authNotice.value = "Verify your email before continuing. You can resend the verification email."
        }
      } else {
        completeFirebaseSignIn(user, "", UserRole.CUSTOMER)
      }
    }
  }

  fun resendVerification() {
    if (_authLoading.value) return
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: return
    val user = auth.currentUser
    if (user == null || user.isEmailVerified || user.email == null) {
      _authNotice.value = "Sign in with your unverified email account first."
      return
    }
    _authLoading.value = true
    user.sendEmailVerification().addOnCompleteListener { task ->
      _authLoading.value = false
      auth.signOut()
      _authNotice.value = if (task.isSuccessful) "Verification email sent. Open its link, then sign in." else "Could not resend the email. Wait a moment and try again."
    }
  }

  fun clearAuthMessages() {
    _authError.value = null
    _authNotice.value = null
  }

  fun resetEmailPassword(email: String) {
    if (_authLoading.value) return
    clearAuthMessages()
    val address = email.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
      _authError.value = "Enter your email address first."
      return
    }
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: run {
      _authError.value = "Firebase authentication is unavailable."
      return
    }
    _authLoading.value = true
    auth.sendPasswordResetEmail(address).addOnCompleteListener { task ->
      _authLoading.value = false
      _authNotice.value = if (task.isSuccessful) "If an account exists, password reset instructions have been sent." else "Password reset request could not be completed. Try again later."
    }
  }

  fun completeEmailProfile(name: String, contact: String, role: UserRole) {
    if (_authLoading.value) return
    val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val phone = contact.trim().replace(Regex("[\\s()-]"), "")
    if (user == null || !user.isEmailVerified) {
      _profileSetupRequired.value = false
      _authError.value = "Please verify your email and sign in again."
      return
    }
    if (name.trim().length !in 2..100 || !Regex("^\\+[1-9][0-9]{7,14}$").matches(phone)) {
      _authError.value = "Enter your name and a contact number with country code (e.g. +923001234567)."
      return
    }
    _authLoading.value = true
    _authError.value = null
    completeFirebaseSignIn(user, name.trim(), role, phone)
  }

  fun clearPhoneVerification() {
    verificationId = null
    _verificationSent.value = false
    _authError.value = null
    _authLoading.value = false
  }

  fun requestPhoneVerification(
    activity: Activity,
    phone: String,
    name: String,
    role: UserRole
  ) {
    _authError.value = null
    if (name.isBlank()) {
      _authError.value = "Enter your name to continue."
      return
    }
    val normalizedPhone = phone.trim().replace(Regex("[\\s()-]"), "")
    if (!Regex("^\\+[1-9][0-9]{7,14}$").matches(normalizedPhone)) {
      _authError.value = "Enter a complete phone number with country code, such as +923001234567."
      return
    }

    pendingPhone = normalizedPhone
    pendingName = name.trim()
    pendingRole = role

    if (BuildConfig.DEMO_MODE) {
      _verificationSent.value = true
      return
    }

    if (!BuildConfig.DEBUG) {
      _authError.value = "Mobile OTP is available in development only. Use email sign-in."
      return
    }
    if (!Regex("^\\+165055501[0-9]{2}$").matches(normalizedPhone)) {
      _authError.value = "Use only a configured fictional Firebase test number (+165055501xx). No SMS will be sent to real numbers."
      return
    }

    val auth = try {
      FirebaseAuth.getInstance()
    } catch (_: Exception) {
      _authError.value = "Phone sign-in is not configured yet. Add the real Firebase app configuration and try again."
      return
    }

    _authLoading.value = true
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
      override fun onVerificationCompleted(credential: PhoneAuthCredential) {
        signInWithPhoneCredential(auth, credential)
      }

      override fun onVerificationFailed(exception: FirebaseException) {
        _authLoading.value = false
        _verificationSent.value = false
        _authError.value = exception.localizedMessage ?: "We couldn't send a verification code. Check the number and try again."
      }

      override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
        verificationId = id
        _verificationSent.value = true
        _authLoading.value = false
      }
    }

    try {
      val options = PhoneAuthOptions.newBuilder(auth)
        .setPhoneNumber(normalizedPhone)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
        .build()
      PhoneAuthProvider.verifyPhoneNumber(options)
    } catch (exception: Exception) {
      _authLoading.value = false
      _authError.value = exception.localizedMessage ?: "Phone verification is unavailable."
    }
  }

  fun verifyPhoneCode(code: String) {
    _authError.value = null
    if (BuildConfig.DEMO_MODE) {
      if (code == "7842") {
        loginWithPhone(pendingPhone, pendingName, pendingRole)
      } else {
        _authError.value = "That demo code is incorrect. Try 7842."
      }
      return
    }

    val id = verificationId
    if (id.isNullOrBlank() || !Regex("^[0-9]{6}$").matches(code)) {
      _authError.value = "Enter the verification code sent to your phone."
      return
    }

    _authLoading.value = true
    try {
      val credential = PhoneAuthProvider.getCredential(id, code)
      signInWithPhoneCredential(FirebaseAuth.getInstance(), credential)
    } catch (exception: Exception) {
      _authLoading.value = false
      _authError.value = exception.localizedMessage ?: "The verification code couldn't be checked."
    }
  }

  private fun signInWithPhoneCredential(auth: FirebaseAuth, credential: PhoneAuthCredential) {
    _authLoading.value = true
    auth.signInWithCredential(credential).addOnCompleteListener { task ->
      if (task.isSuccessful) {
        val user = task.result?.user
        if (user == null) {
          _authLoading.value = false
          _authError.value = "Firebase verified your phone but didn't return an account. Please try again."
        } else {
          completeFirebaseSignIn(user, pendingName, pendingRole)
        }
      } else {
        _authLoading.value = false
        _authError.value = task.exception?.localizedMessage ?: "Phone verification failed. Please try again."
      }
    }
  }

  private fun completeFirebaseSignIn(user: FirebaseUser, requestedName: String, requestedRole: UserRole, contactPhone: String? = null) {
    val firestore = try {
      FirebaseFirestore.getInstance()
    } catch (_: Exception) {
      _authLoading.value = false
      _authError.value = "Firebase profile storage is not configured."
      return
    }

    val displayName = requestedName.trim().ifBlank { "GlamSpot customer" }
    val profile = firestore.collection("users").document(user.uid)
    profile.get().addOnCompleteListener { profileTask ->
      if (!profileTask.isSuccessful) {
        _authLoading.value = false
        _authError.value = profileTask.exception?.localizedMessage
          ?: "We couldn't load your account profile. Please try again."
        return@addOnCompleteListener
      }

      val snapshot = profileTask.result
      if (snapshot == null || !snapshot.exists()) {
        if (user.phoneNumber == null && contactPhone == null) {
          _authLoading.value = false
          _profileSetupRequired.value = true
          return@addOnCompleteListener
        }
        val contact = user.phoneNumber ?: contactPhone.orEmpty()
        profile.set(mapOf(
          "displayName" to displayName,
          "phoneNumber" to contact,
          "role" to "CUSTOMER",
          "ownerStatus" to "NONE",
          "createdAt" to System.currentTimeMillis()
        )).addOnCompleteListener { saveTask ->
          if (!saveTask.isSuccessful) {
            _authLoading.value = false
            _authError.value = saveTask.exception?.localizedMessage
              ?: "We couldn't create your account profile. Please try again."
          } else {
            finishFirebaseSignIn(user, displayName, UserRole.CUSTOMER, contact)
            if (requestedRole == UserRole.PARLOR_OWNER) {
              submitOwnerApplication(firestore, user, displayName)
            }
          }
        }
        return@addOnCompleteListener
      }

      val approvedOwner = snapshot.getString("role") == "OWNER"
        && snapshot.getString("ownerStatus") == "APPROVED"
      val accountRole = if (approvedOwner) UserRole.PARLOR_OWNER else UserRole.CUSTOMER
      val contact = user.phoneNumber ?: snapshot.getString("phoneNumber").orEmpty()
      finishFirebaseSignIn(user, snapshot.getString("displayName") ?: displayName, accountRole, contact)
      if (requestedRole == UserRole.PARLOR_OWNER && !approvedOwner) {
        submitOwnerApplication(firestore, user, displayName)
      }
    }
  }

  private fun finishFirebaseSignIn(user: FirebaseUser, name: String, role: UserRole, contact: String) {
    _currentUserPhone.value = contact
    _currentUserId.value = user.uid
    _currentUserName.value = name
    _currentUserRole.value = role
    _ownerAccessApproved.value = role == UserRole.PARLOR_OWNER
    _isAuthenticated.value = true
    _profileSetupRequired.value = false
    _authNotice.value = null
    preferences.edit().putString("name", name).putString("role", role.name).apply()
    clearPhoneVerification()
  }

  private fun submitOwnerApplication(firestore: FirebaseFirestore, user: FirebaseUser, name: String) {
    val application = firestore.collection("ownerApplications").document(user.uid)
    application.get().addOnCompleteListener { checkTask ->
      if (!checkTask.isSuccessful) {
        _ownerApplicationMessage.value = "Your customer account is ready. We couldn't check the salon partner request yet."
        return@addOnCompleteListener
      }
      if (checkTask.result?.exists() == true) {
        _ownerApplicationMessage.value = "Your salon partner request is awaiting review."
        return@addOnCompleteListener
      }
      application.set(mapOf(
        "userId" to user.uid,
        "displayName" to name,
        "phoneNumber" to _currentUserPhone.value,
        "status" to "PENDING",
        "createdAt" to System.currentTimeMillis()
      )).addOnCompleteListener { saveTask ->
        _ownerApplicationMessage.value = if (saveTask.isSuccessful) {
          "Your salon partner request is submitted. Salon tools become available after review."
        } else {
          "Your customer account is ready. We couldn't submit the salon partner request yet."
        }
      }
    }
  }

  fun loginWithPhone(phone: String, name: String, role: UserRole) {
    if (!BuildConfig.DEMO_MODE) return
    _currentUserPhone.value = phone.trim()
    _currentUserId.value = phone.trim()
    _currentUserName.value = if (name.isNotBlank()) name.trim() else "Guest User"
    _currentUserRole.value = role
    _ownerAccessApproved.value = BuildConfig.DEMO_MODE && role == UserRole.PARLOR_OWNER
    _isAuthenticated.value = true
    preferences.edit()
      .putString("name", _currentUserName.value)
      .putString("role", role.name)
      .apply()
    clearPhoneVerification()
  }

  fun switchUserRole(newRole: UserRole) {
    if (newRole == UserRole.PARLOR_OWNER && !_ownerAccessApproved.value) return
    _currentUserRole.value = newRole
  }

  fun logout() {
    runCatching { FirebaseAuth.getInstance().signOut() }
    _isAuthenticated.value = false
    _currentUserPhone.value = ""
    _currentUserId.value = ""
    _profileSetupRequired.value = false
    _authNotice.value = null
    clearPhoneVerification()
    _currentUserName.value = ""
    _currentUserRole.value = UserRole.CUSTOMER
    _ownerAccessApproved.value = false
    _ownerApplicationMessage.value = null
    preferences.edit().clear().apply()
  }

  // --- Search & Filtering System ---
  private val _filter = MutableStateFlow(ParlorFilter())
  val filter: StateFlow<ParlorFilter> = _filter.asStateFlow()

  fun updateSearchQuery(query: String) {
    _filter.value = _filter.value.copy(query = query)
  }

  fun updateLocationQuery(loc: String) {
    _filter.value = _filter.value.copy(locationQuery = loc)
  }

  fun updateCategory(cat: String) {
    _filter.value = _filter.value.copy(serviceCategory = cat)
  }

  fun updateMinRating(min: Float) {
    _filter.value = _filter.value.copy(minRating = min)
  }

  fun updatePriceTier(tier: PriceTier) {
    _filter.value = _filter.value.copy(priceTier = tier)
  }

  fun clearFilters() {
    _filter.value = ParlorFilter()
  }

  val allParlors: StateFlow<List<ParlorEntity>> = repository.allParlors.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    emptyList()
  )

  val filteredParlors: StateFlow<List<ParlorEntity>> = combine(
    repository.allParlors,
    _filter
  ) { parlors, f ->
    parlors.filter { p ->
      val matchesQuery = f.query.isBlank() ||
          p.name.contains(f.query, ignoreCase = true) ||
          p.tagline.contains(f.query, ignoreCase = true) ||
          p.category.contains(f.query, ignoreCase = true) ||
          p.about.contains(f.query, ignoreCase = true)

      val matchesLocation = f.locationQuery.isBlank() ||
          p.city.contains(f.locationQuery, ignoreCase = true) ||
          p.zipCode.contains(f.locationQuery, ignoreCase = true) ||
          p.address.contains(f.locationQuery, ignoreCase = true)

      val matchesCategory = f.serviceCategory == "All" ||
          p.category.contains(f.serviceCategory, ignoreCase = true)

      val matchesRating = p.rating >= f.minRating

      val matchesPrice = when (f.priceTier) {
        PriceTier.ALL -> true
        PriceTier.BUDGET -> p.averagePrice < 2000.0
        PriceTier.MODERATE -> p.averagePrice in 2000.0..5000.0
        PriceTier.LUXURY -> p.averagePrice > 5000.0
      }

      matchesQuery && matchesLocation && matchesCategory && matchesRating && matchesPrice
    }
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    emptyList()
  )

  // --- Loyalty Program ---
  val customerLoyalty: StateFlow<LoyaltyInfo> = _currentUserId.flatMapLatest { phone ->
    repository.getLoyaltyInfo(phone)
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    if (BuildConfig.DEMO_MODE) LoyaltyInfo("+1 (555) 234-5678", 250, 550, "Gold Glam Club", 1000)
    else LoyaltyInfo("", 0, 0, "Silver Star", 400)
  )

  private val rewardPreferences = application.getSharedPreferences("demo_reward_settings", 0)
  var availableRewards by androidx.compose.runtime.mutableStateOf(repository.availableLoyaltyRewards.map { reward ->
    if (BuildConfig.DEMO_MODE) reward.copy(
      pointsRequired = rewardPreferences.getInt("${reward.id}_points", reward.pointsRequired),
      discountAmount = rewardPreferences.getFloat("${reward.id}_discount", reward.discountAmount.toFloat()).toDouble()
    ) else reward
  })
    private set

  fun updateDemoReward(id: String, points: Int, discount: Double) {
    if (!BuildConfig.DEMO_MODE || points <= 0 || discount <= 0 || discount > 100000) return
    availableRewards = availableRewards.map { if (it.id == id) it.copy(pointsRequired = points, discountAmount = discount) else it }
    rewardPreferences.edit().putInt("${id}_points", points).putFloat("${id}_discount", discount.toFloat()).apply()
    selectedRewardToRedeem.value = null
  }

  // --- Selected Parlor & Booking State ---
  private val _selectedParlorId = MutableStateFlow<String?>("parlor_1")
  val selectedParlorId: StateFlow<String?> = _selectedParlorId.asStateFlow()

  fun selectParlor(id: String) {
    _selectedParlorId.value = id
  }

  val selectedParlor: StateFlow<ParlorEntity?> = _selectedParlorId.flatMapLatest { id ->
    if (id == null) flowOf(null) else repository.getParlorById(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val selectedParlorServices: StateFlow<List<ServiceEntity>> = _selectedParlorId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else repository.getServicesForParlor(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val selectedParlorReviews: StateFlow<List<ReviewEntity>> = _selectedParlorId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else repository.getReviewsForParlor(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Real-time Date & Slot Booking
  private val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
  val selectedBookingDate = MutableStateFlow(todayStr)
  val selectedBookingService = MutableStateFlow<ServiceEntity?>(null)
  val selectedBookingSlot = MutableStateFlow<String?>(null)
  val selectedBookingNotes = MutableStateFlow("")
  val selectedRewardToRedeem = MutableStateFlow<LoyaltyReward?>(null)

  val realTimeSlots: StateFlow<List<SlotAvailability>> = combine(
    _selectedParlorId,
    selectedBookingDate
  ) { parlorId, date ->
    parlorId to date
  }.flatMapLatest { (parlorId, date) ->
    if (parlorId == null) flowOf(emptyList())
    else repository.getRealTimeSlots(parlorId, date)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _isBookingInProgress = MutableStateFlow(false)
  val isBookingInProgress: StateFlow<Boolean> = _isBookingInProgress.asStateFlow()

  private val _bookingSuccessMessage = MutableStateFlow<String?>(null)
  val bookingSuccessMessage: StateFlow<String?> = _bookingSuccessMessage.asStateFlow()

  private val _bookingErrorMessage = MutableStateFlow<String?>(null)
  val bookingErrorMessage: StateFlow<String?> = _bookingErrorMessage.asStateFlow()

  fun clearBookingStatus() {
    _bookingSuccessMessage.value = null
    _bookingErrorMessage.value = null
  }

  fun confirmBooking() {
    val parlor = selectedParlor.value ?: return
    if (DemoSalonCatalog.contains(parlor.id)) {
      _bookingErrorMessage.value = "Demo salon only. Contact the demo coordinator on WhatsApp to test an enquiry."
      return
    }
    val service = selectedBookingService.value
    if (service == null) {
      _bookingErrorMessage.value = "Please select a service."
      return
    }
    val slot = selectedBookingSlot.value
    if (slot == null) {
      _bookingErrorMessage.value = "Please choose an available time slot."
      return
    }

    val reward = selectedRewardToRedeem.value
    val pointsRedeem = reward?.pointsRequired ?: 0
    val discount = reward?.discountAmount ?: 0.0

    viewModelScope.launch {
      _isBookingInProgress.value = true
      _bookingErrorMessage.value = null
      val result = repository.bookAppointment(
        parlorId = parlor.id,
        parlorName = parlor.name,
        customerPhone = _currentUserPhone.value,
        customerName = _currentUserName.value,
        serviceId = service.id,
        serviceName = service.title,
        servicePrice = service.price,
        date = selectedBookingDate.value,
        timeSlot = slot,
        customerNotes = selectedBookingNotes.value,
        pointsToRedeem = pointsRedeem,
        discountAmount = discount
      )
      _isBookingInProgress.value = false
      if (result.isSuccess) {
        val appt = result.getOrNull()
        _bookingSuccessMessage.value = if (BuildConfig.DEMO_MODE) "Appointment confirmed for ${service.title} at $slot!" else "Booking request submitted for ${service.title} at $slot. Await salon confirmation."
        // Reset slot selection
        selectedBookingSlot.value = null
        selectedBookingNotes.value = ""
        selectedRewardToRedeem.value = null

        if (appt != null) {
          // 1. Instant Customer Status Notification
          GlamSpotNotificationManager.notifyStatusUpdate(
            context = getApplication(),
            appointment = appt,
            newStatus = appt.status,
            phone = _currentUserId.value
          )
          // 2. Instant Salon Partner Alert
          if (BuildConfig.DEMO_MODE) GlamSpotNotificationManager.notifySalonNewBooking(
            context = getApplication(),
            appointment = appt,
            ownerPhone = parlor.ownerPhone
          )
          // 3. Appointment Reminder Notification
          GlamSpotNotificationManager.notifyAppointmentReminder(
            context = getApplication(),
            appointment = appt,
            phone = _currentUserId.value,
            customMessage = "Reminder: Your appointment for ${appt.serviceName} at ${appt.parlorName} is booked for ${appt.timeSlot} on ${appt.date}."
          )
        }
      } else {
        _bookingErrorMessage.value = result.exceptionOrNull()?.message ?: "Booking failed."
      }
    }
  }

  // --- Customer Appointments ---
  val customerAppointments: StateFlow<List<AppointmentEntity>> = _currentUserPhone.flatMapLatest { phone ->
    repository.getAppointmentsForCustomer(phone)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun cancelAppointment(appointmentId: String) {
    viewModelScope.launch {
      val appt = customerAppointments.value.find { it.id == appointmentId }
      repository.cancelAppointment(appointmentId)
      if (appt != null) {
        val updated = appt.copy(status = "CANCELLED")
        GlamSpotNotificationManager.notifyStatusUpdate(
          context = getApplication(),
          appointment = updated,
          newStatus = "CANCELLED",
          phone = _currentUserId.value
        )
      }
    }
  }

  // --- Real-time Notifications ---
  val userNotifications: StateFlow<List<NotificationEntity>> = _currentUserId.flatMapLatest { phone ->
    repository.getNotificationsForUser(phone)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val unreadNotificationCount: StateFlow<Int> = _currentUserId.flatMapLatest { phone ->
    repository.getUnreadNotificationCount(phone)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  fun markAllNotificationsAsRead() {
    viewModelScope.launch {
      repository.markAllNotificationsAsRead(_currentUserId.value)
    }
  }

  fun markNotificationAsRead(id: String) {
    viewModelScope.launch {
      repository.markNotificationAsRead(id)
    }
  }

  fun sendManualReminder(appointment: AppointmentEntity) {
    GlamSpotNotificationManager.notifyAppointmentReminder(
      context = getApplication(),
      appointment = appointment,
      phone = _currentUserId.value,
      customMessage = "🔔 Real-Time Reminder: Your ${appointment.serviceName} at ${appointment.parlorName} is at ${appointment.timeSlot} on ${appointment.date}. Please arrive 10 minutes early."
    )
  }

  fun sendTestNotification() {
    GlamSpotNotificationManager.notifyGenericAlert(
      context = getApplication(),
      recipientPhone = _currentUserId.value,
      title = "🔔 GlamSpot FCM Alert: Live Test",
      body = "Real-time notification test successful! Connected via Firebase Cloud Messaging token ${_fcmToken.value?.take(15)}...",
      channelId = GlamSpotNotificationManager.CHANNEL_STATUS_UPDATES,
      type = "STATUS_CHANGE"
    )
  }

  // --- Review and Rating System ---
  private val _reviewTargetAppointment = MutableStateFlow<AppointmentEntity?>(null)
  val reviewTargetAppointment: StateFlow<AppointmentEntity?> = _reviewTargetAppointment.asStateFlow()

  fun openReviewDialog(appointment: AppointmentEntity) {
    _reviewTargetAppointment.value = appointment
  }

  fun closeReviewDialog() {
    _reviewTargetAppointment.value = null
  }

  fun submitReview(appointment: AppointmentEntity, rating: Int, comment: String) {
    viewModelScope.launch {
      repository.addReview(
        parlorId = appointment.parlorId,
        appointmentId = appointment.id,
        serviceName = appointment.serviceName,
        customerName = _currentUserName.value,
        customerPhone = _currentUserPhone.value,
        rating = rating,
        comment = comment
      )
      _reviewTargetAppointment.value = null
    }
  }

  // --- Parlor Owner Dashboard & Store Management ---
  val ownerParlors: StateFlow<List<ParlorEntity>> = _currentUserPhone.flatMapLatest { phone ->
    repository.getParlorsByOwner(phone)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _activeOwnerParlorId = MutableStateFlow<String?>("parlor_1")
  val activeOwnerParlorId: StateFlow<String?> = _activeOwnerParlorId.asStateFlow()

  fun setActiveOwnerParlor(id: String) {
    _activeOwnerParlorId.value = id
  }

  val activeOwnerParlor: StateFlow<ParlorEntity?> = _activeOwnerParlorId.flatMapLatest { id ->
    if (id == null) flowOf(null) else repository.getParlorById(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val ownerAppointments: StateFlow<List<AppointmentEntity>> = _activeOwnerParlorId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else repository.getAppointmentsForParlor(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val ownerServices: StateFlow<List<ServiceEntity>> = _activeOwnerParlorId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else repository.getAllServicesForParlor(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val ownerReviews: StateFlow<List<ReviewEntity>> = _activeOwnerParlorId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else repository.getReviewsForParlor(id)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val ownerSelectedDate = MutableStateFlow(todayStr)

  val ownerRealTimeSlots: StateFlow<List<SlotAvailability>> = combine(
    _activeOwnerParlorId,
    ownerSelectedDate
  ) { parlorId, date ->
    parlorId to date
  }.flatMapLatest { (parlorId, date) ->
    if (parlorId == null) flowOf(emptyList())
    else repository.getRealTimeSlots(parlorId, date)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun toggleOwnerSlotBlock(timeSlot: String, reason: String = "Staff Break") {
    val parlorId = _activeOwnerParlorId.value ?: return
    viewModelScope.launch {
      repository.toggleSlotBlock(parlorId, ownerSelectedDate.value, timeSlot, reason)
    }
  }

  fun updateAppointmentStatus(appointmentId: String, newStatus: String) {
    viewModelScope.launch {
      val appt = ownerAppointments.value.find { it.id == appointmentId }
        ?: customerAppointments.value.find { it.id == appointmentId }
      repository.updateAppointmentStatus(appointmentId, newStatus)
      if (appt != null) {
        val updated = appt.copy(status = newStatus)
        GlamSpotNotificationManager.notifyStatusUpdate(
          context = getApplication(),
          appointment = updated,
          newStatus = newStatus,
          phone = appt.customerPhone
        )
      }
    }
  }

  fun createStore(
    name: String,
    tagline: String,
    address: String,
    city: String,
    zipCode: String,
    phone: String,
    category: String,
    about: String,
    openTime: String = "09:00 AM",
    closeTime: String = "08:00 PM"
  ) {
    viewModelScope.launch {
      val created = repository.createParlorStore(
        ownerPhone = _currentUserPhone.value,
        name = name,
        tagline = tagline,
        address = address,
        city = city,
        zipCode = zipCode,
        phone = phone,
        category = category,
        about = about,
        openTime = openTime,
        closeTime = closeTime
      )
      _activeOwnerParlorId.value = created.id
      _currentUserRole.value = UserRole.PARLOR_OWNER
    }
  }

  fun addServiceToStore(
    title: String,
    description: String,
    price: Double,
    durationMinutes: Int,
    category: String
  ) {
    val parlorId = _activeOwnerParlorId.value ?: return
    viewModelScope.launch {
      repository.addService(parlorId, title, description, price, durationMinutes, category)
    }
  }

  fun toggleServiceStatus(service: ServiceEntity) {
    viewModelScope.launch {
      repository.updateService(service.copy(isActive = !service.isActive))
    }
  }

  fun deleteService(service: ServiceEntity) {
    viewModelScope.launch {
      repository.deleteService(service)
    }
  }

  init { restoreFirebaseSession() }
}


