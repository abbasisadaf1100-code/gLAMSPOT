package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.local.AppointmentEntity
import com.example.data.local.BlockedSlotEntity
import com.example.data.local.LoyaltyAccountEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ParlorDao
import com.example.data.local.ParlorEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.ServiceEntity
import com.example.data.model.LoyaltyInfo
import com.example.data.model.LoyaltyReward
import com.example.data.model.SlotAvailability
import com.example.data.remote.FirestoreMarketplaceDataSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ParlorRepository(private val database: AppDatabase) {
  private val dao: ParlorDao = database.parlorDao()
  private val cloud: FirestoreMarketplaceDataSource? = if (BuildConfig.DEMO_MODE) {
    null
  } else {
    runCatching {
      FirestoreMarketplaceDataSource(FirebaseFirestore.getInstance(), FirebaseAuth.getInstance())
    }.getOrNull()
  }

  val allParlors: Flow<List<ParlorEntity>> = if (BuildConfig.DEMO_MODE) dao.getAllParlors()
    else (cloud?.observeParlors() ?: flowOf(emptyList())).onStart { emit(emptyList()) }.map { real ->
      real.filterNot { DemoSalonCatalog.contains(it.id) } + DemoSalonCatalog.parlors
    }

  fun getParlorById(id: String): Flow<ParlorEntity?> = if (DemoSalonCatalog.contains(id)) flowOf(DemoSalonCatalog.parlor(id))
    else cloud?.observeParlor(id) ?: dao.getParlorById(id)

  fun getParlorsByOwner(phone: String): Flow<List<ParlorEntity>> =
    cloud?.observeOwnerParlors() ?: dao.getParlorsByOwnerPhone(phone)

  fun getServicesForParlor(parlorId: String): Flow<List<ServiceEntity>> =
    if (DemoSalonCatalog.contains(parlorId)) flowOf(DemoSalonCatalog.services(parlorId))
    else cloud?.observeServices(parlorId, activeOnly = true) ?: dao.getServicesForParlor(parlorId)

  fun getAllServicesForParlor(parlorId: String): Flow<List<ServiceEntity>> =
    cloud?.observeServices(parlorId, activeOnly = false) ?: dao.getAllServicesForParlor(parlorId)

  fun getAppointmentsForCustomer(phone: String): Flow<List<AppointmentEntity>> =
    cloud?.observeCustomerAppointments() ?: dao.getAppointmentsForCustomer(phone)

  fun getAppointmentsForParlor(parlorId: String): Flow<List<AppointmentEntity>> =
    cloud?.observeParlorAppointments(parlorId) ?: dao.getAppointmentsForParlor(parlorId)

  fun getReviewsForParlor(parlorId: String): Flow<List<ReviewEntity>> =
    if (DemoSalonCatalog.contains(parlorId)) flowOf(emptyList())
    else cloud?.observeReviews(parlorId) ?: dao.getReviewsForParlor(parlorId)

  fun getNotificationsForUser(phone: String): Flow<List<NotificationEntity>> =
    dao.getNotificationsForUser(phone)

  fun getUnreadNotificationCount(phone: String): Flow<Int> =
    dao.getUnreadNotificationCount(phone)

  suspend fun insertNotification(notification: NotificationEntity) =
    withContext(Dispatchers.IO) { dao.insertNotification(notification) }

  suspend fun markAllNotificationsAsRead(phone: String) =
    withContext(Dispatchers.IO) { dao.markAllNotificationsAsRead(phone) }

  suspend fun markNotificationAsRead(id: String) =
    withContext(Dispatchers.IO) { dao.markNotificationAsRead(id) }

  fun getLoyaltyInfo(phone: String): Flow<LoyaltyInfo> {
    return dao.getLoyaltyAccount(phone).map { account ->
      val defaultPoints = if (BuildConfig.DEMO_MODE) 100 else 0
      val currentPoints = account?.points ?: defaultPoints
      val lifetime = account?.lifetimePoints ?: defaultPoints
      val tier = when {
        lifetime >= 1000 -> "Platinum VIP"
        lifetime >= 400 -> "Gold Glam Club"
        else -> "Silver Star"
      }
      val nextTier = when {
        lifetime >= 1000 -> 1000
        lifetime >= 400 -> 1000
        else -> 400
      }
      LoyaltyInfo(
        phone = phone,
        points = currentPoints,
        lifetimePoints = lifetime,
        tier = tier,
        nextTierPoints = nextTier
      )
    }
  }

  // Pre-configured loyalty rewards catalog in PKR
  val availableLoyaltyRewards = listOf(
    LoyaltyReward("rew_1", "PKR 500 Off Any Service", 100, 500.0, "Redeem 100 points for an instant PKR 500 discount"),
    LoyaltyReward("rew_2", "PKR 1,500 Off Hair or Spa", 250, 1500.0, "Redeem 250 points for a premier PKR 1,500 discount"),
    LoyaltyReward("rew_3", "PKR 3,000 Luxury Pampering", 450, 3000.0, "Redeem 450 points for a PKR 3,000 VIP discount"),
    LoyaltyReward("rew_4", "PKR 5,000 Ultimate Makeover", 700, 5000.0, "Redeem 700 points for a PKR 5,000 major discount")
  )

  fun getRealTimeSlots(parlorId: String, date: String): Flow<List<SlotAvailability>> {
    if (DemoSalonCatalog.contains(parlorId)) return flowOf(emptyList())
    if (cloud != null) {
      return combine(
        cloud.observeSlotLocks(parlorId, date),
        cloud.observeBlockedSlots(parlorId, date)
      ) { appointments, blocked ->
        mapSlots(appointments, blocked)
      }
    }

    val activeAppointmentsFlow = dao.getActiveAppointmentsForDate(parlorId, date)
    val blockedSlotsFlow = dao.getBlockedSlots(parlorId, date)

    return combine(activeAppointmentsFlow, blockedSlotsFlow) { appointments, blocked ->
      mapSlots(appointments, blocked)
    }
  }

  private fun mapSlots(
    appointments: List<AppointmentEntity>,
    blocked: List<BlockedSlotEntity>
  ): List<SlotAvailability> {
    val standardDaySlots = listOf(
      "09:00 AM", "10:00 AM", "11:00 AM", "12:00 PM",
      "01:00 PM", "02:00 PM", "03:00 PM", "04:00 PM",
      "05:00 PM", "06:00 PM", "07:00 PM"
    )
    val bookedMap = appointments.associateBy { it.timeSlot }
    val blockedMap = blocked.associateBy { it.timeSlot }
    return standardDaySlots.map { slot ->
      val appointment = bookedMap[slot]
      val block = blockedMap[slot]
      when {
        block != null -> SlotAvailability(
          time = slot,
          isAvailable = false,
          isBlocked = true,
          reason = block.reason.ifBlank { "Owner Break / Maintenance" }
        )
        appointment != null -> SlotAvailability(
          time = slot,
          isAvailable = false,
          bookedBy = appointment.customerName,
          isBlocked = false
        )
        else -> SlotAvailability(time = slot, isAvailable = true)
      }
    }
  }

  suspend fun bookAppointment(
    parlorId: String,
    parlorName: String,
    customerPhone: String,
    customerName: String,
    serviceId: String,
    serviceName: String,
    servicePrice: Double,
    date: String,
    timeSlot: String,
    customerNotes: String,
    pointsToRedeem: Int = 0,
    discountAmount: Double = 0.0
  ): Result<AppointmentEntity> = withContext(Dispatchers.IO) {
    if (cloud != null) {
      return@withContext try {
        Result.success(cloud.createAppointment(
          appointment = AppointmentEntity(
            id = "appt_${UUID.randomUUID().toString().take(8)}",
            parlorId = parlorId,
            parlorName = parlorName,
            customerPhone = customerPhone,
            customerName = customerName,
            serviceId = serviceId,
            serviceName = serviceName,
            servicePrice = servicePrice,
            date = date,
            timeSlot = timeSlot,
            status = "REQUESTED",
            customerNotes = customerNotes
          ),
          pointsToRedeem = pointsToRedeem,
          discountAmount = discountAmount
        ))
      } catch (exception: Exception) {
        Result.failure(exception)
      }
    }

    val activeAppts = dao.getActiveAppointmentsForDateOnce(parlorId, date)
    if (activeAppts.any { it.timeSlot == timeSlot }) {
      return@withContext Result.failure(IllegalStateException("Slot $timeSlot is already booked. Please choose another time."))
    }
    val blocked = dao.getBlockedSlotsOnce(parlorId, date)
    if (blocked.any { it.timeSlot == timeSlot }) {
      return@withContext Result.failure(IllegalStateException("Slot $timeSlot is temporarily unavailable."))
    }

    // Points earned on net payable (1 point per PKR 10 spent)
    val netPrice = (servicePrice - discountAmount).coerceAtLeast(0.0)
    val pointsEarned = (netPrice / 10).toInt().coerceAtLeast(20)

    val appointment = AppointmentEntity(
      id = "appt_${UUID.randomUUID().toString().take(8)}",
      parlorId = parlorId,
      parlorName = parlorName,
      customerPhone = customerPhone,
      customerName = customerName,
      serviceId = serviceId,
      serviceName = serviceName,
      servicePrice = servicePrice,
      date = date,
      timeSlot = timeSlot,
      status = "CONFIRMED",
      customerNotes = customerNotes,
      loyaltyPointsEarned = pointsEarned,
      loyaltyDiscountApplied = discountAmount
    )

    dao.insertAppointment(appointment)

    // Update customer loyalty account
    val currentAccount = dao.getLoyaltyAccountOnce(customerPhone)
    val currentPoints = (currentAccount?.points ?: 100) - pointsToRedeem + pointsEarned
    val currentLifetime = (currentAccount?.lifetimePoints ?: 100) + pointsEarned
    val tier = when {
      currentLifetime >= 1000 -> "Platinum VIP"
      currentLifetime >= 400 -> "Gold Glam Club"
      else -> "Silver Star"
    }

    dao.insertOrUpdateLoyalty(
      LoyaltyAccountEntity(
        phone = customerPhone,
        points = currentPoints.coerceAtLeast(0),
        lifetimePoints = currentLifetime,
        tier = tier,
        updatedAt = System.currentTimeMillis()
      )
    )

    Result.success(appointment)
  }

  suspend fun updateAppointmentStatus(appointmentId: String, newStatus: String) =
    withContext(Dispatchers.IO) {
      if (cloud != null) {
        cloud.updateAppointmentStatus(appointmentId, newStatus)
        return@withContext
      }
      val appt = dao.getAppointmentById(appointmentId) ?: return@withContext
      val updated = appt.copy(status = newStatus)
      dao.updateAppointment(updated)
    }

  suspend fun cancelAppointment(appointmentId: String) = withContext(Dispatchers.IO) {
    updateAppointmentStatus(appointmentId, "CANCELLED")
  }

  suspend fun toggleSlotBlock(
    parlorId: String,
    date: String,
    timeSlot: String,
    reason: String = "Staff Break / Maintenance"
  ) = withContext(Dispatchers.IO) {
    if (cloud != null) {
      cloud.toggleBlockedSlot(parlorId, date, timeSlot, reason)
      return@withContext
    }
    val existing = dao.getBlockedSlotsOnce(parlorId, date)
    if (existing.any { it.timeSlot == timeSlot }) {
      dao.deleteBlockedSlot(parlorId, date, timeSlot)
    } else {
      dao.insertBlockedSlot(
        BlockedSlotEntity(
          id = "block_${UUID.randomUUID().toString().take(8)}",
          parlorId = parlorId,
          date = date,
          timeSlot = timeSlot,
          reason = reason
        )
      )
    }
  }

  suspend fun addReview(
    parlorId: String,
    appointmentId: String,
    serviceName: String,
    customerName: String,
    customerPhone: String,
    rating: Int,
    comment: String
  ): Result<Unit> = withContext(Dispatchers.IO) {
    if (cloud != null) {
      return@withContext try {
        cloud.addReview(parlorId, appointmentId, serviceName, customerName, customerPhone, rating, comment)
        Result.success(Unit)
      } catch (exception: Exception) {
        Result.failure(exception)
      }
    }

    val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
    val review = ReviewEntity(
      id = "rev_${UUID.randomUUID().toString().take(8)}",
      parlorId = parlorId,
      appointmentId = appointmentId,
      serviceName = serviceName,
      customerName = customerName,
      customerPhone = customerPhone,
      rating = rating,
      comment = comment,
      dateStr = dateStr
    )
    dao.insertReview(review)

    // Mark appointment as reviewed
    val appt = dao.getAppointmentById(appointmentId)
    if (appt != null) {
      dao.updateAppointment(appt.copy(hasReview = true))
    }

    // Recalculate average rating & count for parlor
    val avg = dao.getAverageRatingForParlor(parlorId) ?: rating.toFloat()
    val count = dao.getReviewCountForParlor(parlorId)
    val parlor = dao.getParlorByIdOnce(parlorId)
    if (parlor != null) {
      dao.updateParlor(
        parlor.copy(
          rating = Math.round(avg * 10f) / 10f,
          reviewCount = count
        )
      )
    }

    // Award bonus loyalty points for submitting a review
    val account = dao.getLoyaltyAccountOnce(customerPhone)
    if (account != null) {
      dao.insertOrUpdateLoyalty(
        account.copy(
          points = account.points + 50,
          lifetimePoints = account.lifetimePoints + 50
        )
      )
    }

    Result.success(Unit)
  }

  suspend fun createParlorStore(
    ownerPhone: String,
    name: String,
    tagline: String,
    address: String,
    city: String,
    zipCode: String,
    phone: String,
    category: String,
    about: String,
    openTime: String = "10:30 AM",
    closeTime: String = "08:30 PM"
  ): ParlorEntity = withContext(Dispatchers.IO) {
    val parlorId = "parlor_${UUID.randomUUID().toString().take(8)}"
    val parlor = ParlorEntity(
      id = parlorId,
      ownerPhone = ownerPhone,
      name = name,
      tagline = tagline,
      address = address,
      city = city,
      zipCode = zipCode,
      phone = phone,
      category = category,
      rating = 5.0f,
      reviewCount = 0,
      openTime = openTime,
      closeTime = closeTime,
      about = about,
      bannerRes = "parlor_banner_salon",
      averagePrice = 4500.0
    )
    // Add 2 default initial services for convenience
    val defaultServices = listOf(
      ServiceEntity(
        id = "srv_${UUID.randomUUID().toString().take(8)}",
        parlorId = parlorId,
        title = "Signature Haircut & Blowdry",
        description = "Expert layered styling, conditioning wash, and salon blowdry finish",
        price = 3500.0,
        durationMinutes = 45,
        category = "Hair Styling"
      ),
      ServiceEntity(
        id = "srv_${UUID.randomUUID().toString().take(8)}",
        parlorId = parlorId,
        title = "Deep Glow Herbal Facial",
        description = "Herbal cleansing, gentle steam, blackhead extraction and radiant glow mask",
        price = 4500.0,
        durationMinutes = 50,
        category = "Facials & Skincare"
      )
    )
    if (cloud != null) {
      cloud.createParlor(parlor, defaultServices)
    } else {
      dao.insertParlor(parlor)
      dao.insertServices(defaultServices)
    }
    parlor
  }

  suspend fun addService(
    parlorId: String,
    title: String,
    description: String,
    price: Double,
    durationMinutes: Int,
    category: String
  ) = withContext(Dispatchers.IO) {
    val service = ServiceEntity(
      id = "srv_${UUID.randomUUID().toString().take(8)}",
      parlorId = parlorId,
      title = title,
      description = description,
      price = price,
      durationMinutes = durationMinutes,
      category = category
    )
    if (cloud != null) cloud.addService(service) else dao.insertService(service)
  }

  suspend fun updateService(service: ServiceEntity) = withContext(Dispatchers.IO) {
    if (cloud != null) cloud.updateService(service) else dao.updateService(service)
  }

  suspend fun deleteService(service: ServiceEntity) = withContext(Dispatchers.IO) {
    if (cloud != null) cloud.deleteService(service) else dao.deleteService(service)
  }

  suspend fun seedInitialDataIfNeeded() = withContext(Dispatchers.IO) {
    val firstParlor = dao.getParlorByIdOnce("parlor_1")
    if (firstParlor != null && firstParlor.name == "Nabila Salon Karachi" && firstParlor.bannerRes == "pakistani_salon") {
      return@withContext
    }

    val parlors = listOf(
      ParlorEntity(
        id = "parlor_1",
        ownerPhone = "+923001000001",
        name = "Nabila Salon Karachi",
        tagline = "Couture Hair Styling, Balayage & High-End Makeovers",
        address = "Plot 6-C, Bukhari Commercial Lane 4, Phase 6, DHA",
        city = "Karachi",
        zipCode = "75500",
        phone = "+92 (21) 3584-6001",
        category = "Hair Styling",
        rating = 4.9f,
        reviewCount = 312,
        openTime = "10:30 AM",
        closeTime = "08:30 PM",
        slotIntervalMinutes = 60,
        about = "Karachi's most iconic fashion beauty house. Renowned for precision hair cutting, bespoke balayage highlights, Zero Makeup palette, and celebrity bridal artistry.",
        bannerRes = "pakistani_salon",
        averagePrice = 9500.0
      ),
      ParlorEntity(
        id = "parlor_2",
        ownerPhone = "+923001000002",
        name = "Toni&Guy Karachi",
        tagline = "International Precision Cuts, Keratin & Hair Color",
        address = "Main Bukhari Commercial Area, Phase 6, DHA",
        city = "Karachi",
        zipCode = "75500",
        phone = "+92 (21) 3529-5000",
        category = "Hair Styling",
        rating = 4.8f,
        reviewCount = 248,
        openTime = "11:00 AM",
        closeTime = "08:00 PM",
        slotIntervalMinutes = 60,
        about = "Internationally certified hair stylists and estheticians offering world-class cuts, Keratin smoothing, L'Oreal Majirel coloring, and customized scalp therapy.",
        bannerRes = "pakistani_salon",
        averagePrice = 8500.0
      ),
      ParlorEntity(
        id = "parlor_3",
        ownerPhone = "+923001000003",
        name = "Peng’s Salon & Spa",
        tagline = "Guinot Hydradermie Facials, Relaxing Spa & Bridal Glow",
        address = "14-C, Khayaban-e-Seher, Phase 6, DHA",
        city = "Karachi",
        zipCode = "75500",
        phone = "+92 (21) 3585-7000",
        category = "Facials & Skincare",
        rating = 4.9f,
        reviewCount = 186,
        openTime = "10:00 AM",
        closeTime = "07:30 PM",
        slotIntervalMinutes = 60,
        about = "Pioneers of clinical esthetics and Guinot Paris facials in Karachi. A serene luxury sanctuary for anti-aging treatments, deep pore hydrafacials, and body massage.",
        bannerRes = "pakistani_spa",
        averagePrice = 7500.0
      ),
      ParlorEntity(
        id = "parlor_4",
        ownerPhone = "+923001000004",
        name = "Sabs The Salon",
        tagline = "Signature Barat, Mehndi Makeup & Luxury Mani-Pedi",
        address = "Tauheed Commercial Area, Street 26, Phase 5, DHA",
        city = "Karachi",
        zipCode = "75500",
        phone = "+92 (21) 3587-2000",
        category = "Bridal & Makeup",
        rating = 4.9f,
        reviewCount = 420,
        openTime = "10:30 AM",
        closeTime = "08:30 PM",
        slotIntervalMinutes = 60,
        about = "Led by veteran stylist Saba Ansari, Sabs is Pakistan's premier bridal makeup institution. Exquisite party glam, airbrush bridal looks, and luxurious nail care.",
        bannerRes = "pakistani_bridal",
        averagePrice = 8000.0
      ),
      ParlorEntity(
        id = "parlor_5",
        ownerPhone = "+923001000005",
        name = "Kashee's Beauty Parlor",
        tagline = "Royal Traditional Bridal Makeovers & Kashee's Mehndi",
        address = "Plot 178-A, Block 2, PECHS, Near Tariq Road",
        city = "Karachi",
        zipCode = "75400",
        phone = "+92 (21) 3455-8000",
        category = "Bridal & Makeup",
        rating = 4.8f,
        reviewCount = 590,
        openTime = "10:00 AM",
        closeTime = "09:00 PM",
        slotIntervalMinutes = 60,
        about = "World-famous bridal lounge specializing in opulent Kashee's Mehndi designs, traditional heavy bridal jewelry setting, dupatta drape, and HD bridal makeup.",
        bannerRes = "pakistani_bridal",
        averagePrice = 14000.0
      ),
      ParlorEntity(
        id = "parlor_6",
        ownerPhone = "+923001000006",
        name = "Mona J Spa & Salon",
        tagline = "Aroma Pedicures, Russian Acrylic Nails & Reflexology",
        address = "Block 4, Clifton, Near Bilawal House",
        city = "Karachi",
        zipCode = "75600",
        phone = "+92 (21) 3583-4000",
        category = "Nail Care",
        rating = 4.8f,
        reviewCount = 145,
        openTime = "10:30 AM",
        closeTime = "08:00 PM",
        slotIntervalMinutes = 45,
        about = "Clifton's premier boutique for trendy nail art, Russian dry manicures, calming full-body hot stone spa rituals, and organic hair restoration.",
        bannerRes = "pakistani_mehndi",
        averagePrice = 5000.0
      )
    )
    dao.insertParlors(parlors)

    val services = listOf(
      // Nabila Salon Karachi
      ServiceEntity("s1_1", "parlor_1", "Signature Balayage & Gloss", "Hand-painted dimensional highlights, toner gloss, and conditioning blowdry", 18500.0, 90, "Hair Styling"),
      ServiceEntity("s1_2", "parlor_1", "Senior Stylist Haircut & Styling", "Precision hair sculpting tailored to face structure with blowout", 6500.0, 45, "Hair Styling"),
      ServiceEntity("s1_3", "parlor_1", "Keratin Smoothing Protein Infusion", "Brazilian protein therapy eliminating frizz with mirror-shine finish", 16000.0, 90, "Hair Care"),
      ServiceEntity("s1_4", "parlor_1", "Signature Nabila Party Makeup", "Zero-makeup radiant base, soft contour, smoky eyes and lashes", 12500.0, 60, "Bridal & Makeup"),

      // Toni&Guy Karachi
      ServiceEntity("s2_1", "parlor_2", "Precision Layered Cut & Blowdry", "Toni&Guy signature dry-cut method with volume blowdry styling", 4500.0, 45, "Hair Styling"),
      ServiceEntity("s2_2", "parlor_2", "Full Head Global Hair Color", "L'Oreal Majirel rich ammonia-free multidimensional hair color", 12000.0, 75, "Hair Styling"),
      ServiceEntity("s2_3", "parlor_2", "Hydrafacial MD Skin Glow Treatment", "Deep vacuum pore extraction, AHA exfoliation, and antioxidant serum infusion", 8500.0, 60, "Facials & Skincare"),
      ServiceEntity("s2_4", "parlor_2", "Kerastase Fusio-Dose Hair Ritual", "Instant hair fiber transformation tailored for dry or damaged hair", 5500.0, 45, "Hair Care"),

      // Peng's Salon & Spa
      ServiceEntity("s3_1", "parlor_3", "Guinot Hydradermie Youth Facial", "Patented galvanic current ionization, cellular renewal, and collagen lift", 9500.0, 60, "Facials & Skincare"),
      ServiceEntity("s3_2", "parlor_3", "Diamond Microdermabrasion Glow", "Medical diamond tip resurfacing followed by calming botanical mask", 7000.0, 50, "Facials & Skincare"),
      ServiceEntity("s3_3", "parlor_3", "Whitening Body Polish & Herbal Wax", "Full body whitening glow polish with organic soothing wax", 5000.0, 60, "Massage & Spa"),
      ServiceEntity("s3_4", "parlor_3", "Whitening Manicure & Pedicure Spa", "Rose petal soak, salt scrub, cuticle therapy and brightening mask", 4000.0, 60, "Nail Care"),

      // Sabs The Salon
      ServiceEntity("s4_1", "parlor_4", "Barat / Wedding Signature Bridal", "HD waterproof airbrush bridal makeup, jewelry styling & dupatta setting", 55000.0, 120, "Bridal & Makeup"),
      ServiceEntity("s4_2", "parlor_4", "Mehndi / Sangeet Glam Look", "Vibrant festive eye makeup, glowing skin, curls and fresh floral pinning", 14000.0, 75, "Bridal & Makeup"),
      ServiceEntity("s4_3", "parlor_4", "Party Makeup with Mink Lashes", "Flawless camera-ready foundation, glam contour, and custom lip art", 9500.0, 60, "Bridal & Makeup"),
      ServiceEntity("s4_4", "parlor_4", "OPI Gel Color Manicure & Art", "Gel polish cured under UV LED with 2 custom accent nail designs", 3500.0, 45, "Nail Care"),

      // Kashee's Beauty Parlor
      ServiceEntity("s5_1", "parlor_5", "Kashee's Royal Barat Bridal", "Kashee's signature bridal transformation, complete jewelry setup & hair styling", 48000.0, 120, "Bridal & Makeup"),
      ServiceEntity("s5_2", "parlor_5", "Traditional Kashee's Bridal Mehndi", "Intricate full hands and feet Arabic & Rajasthani bridal henna", 15000.0, 90, "Bridal & Makeup"),
      ServiceEntity("s5_3", "parlor_5", "Valima Champagne Soft Glam", "Radiant glass skin base, pastel eyes, and structured modern bridal updo", 35000.0, 90, "Bridal & Makeup"),
      ServiceEntity("s5_4", "parlor_5", "Kashee's 24K Gold Facial", "Luxury gold foil treatment for instant bride-to-be radiant glow", 8000.0, 60, "Facials & Skincare"),

      // Mona J Spa & Salon
      ServiceEntity("s6_1", "parlor_6", "Russian Dry Manicure & Nail Art", "Clean e-file cuticle detailing, rubber base coat, and chrome art finish", 3800.0, 60, "Nail Care"),
      ServiceEntity("s6_2", "parlor_6", "Aromatherapy Organic Pedicure Spa", "Herbal foot soak, volcanic pumice scrub, and 20 min massage", 3200.0, 45, "Nail Care"),
      ServiceEntity("s6_3", "parlor_6", "Full Body Hot Stone Tension Massage", "Heated basalt volcanic stones and sweet almond oil relaxation ritual", 7500.0, 75, "Massage & Spa"),
      ServiceEntity("s6_4", "parlor_6", "Neck, Back & Shoulder Stress Relief", "Targeted acupressure session for desk workers and cervical tension", 3000.0, 30, "Massage & Spa")
    )
    dao.insertServices(services)

    // Pre-seed realistic Karachi reviews
    val reviews = listOf(
      ReviewEntity(
        id = "r_1",
        parlorId = "parlor_1",
        appointmentId = "seed_1",
        serviceName = "Signature Balayage & Gloss",
        customerName = "Ayesha Khan",
        customerPhone = "+923009876543",
        rating = 5,
        comment = "Nabila's DHA branch never disappoints! My balayage blend looks so natural and luminous under Karachi sun.",
        dateStr = "Oct 20, 2026"
      ),
      ReviewEntity(
        id = "r_2",
        parlorId = "parlor_2",
        appointmentId = "seed_2",
        serviceName = "Hydrafacial MD Skin Glow Treatment",
        customerName = "Fatima Siddiqui",
        customerPhone = "+923219876544",
        rating = 5,
        comment = "Instant radiant glass skin! Removed all Karachi dust and humidity congestion. Highly recommend Toni&Guy.",
        dateStr = "Oct 18, 2026"
      ),
      ReviewEntity(
        id = "r_3",
        parlorId = "parlor_4",
        appointmentId = "seed_3",
        serviceName = "Party Makeup with Mink Lashes",
        customerName = "Zainab Ali",
        customerPhone = "+923339876545",
        rating = 5,
        comment = "Sabs did my sister's wedding party makeup. The base did not crease for 8 hours even in humid weather!",
        dateStr = "Oct 19, 2026"
      ),
      ReviewEntity(
        id = "r_4",
        parlorId = "parlor_5",
        appointmentId = "seed_4",
        serviceName = "Kashee's Royal Barat Bridal",
        customerName = "Mahnoor Tariq",
        customerPhone = "+923019876546",
        rating = 5,
        comment = "Felt like a queen on my Barat! The dupatta drape and jewelry adjustment was flawless.",
        dateStr = "Oct 15, 2026"
      ),
      ReviewEntity(
        id = "r_5",
        parlorId = "parlor_3",
        appointmentId = "seed_5",
        serviceName = "Guinot Hydradermie Youth Facial",
        customerName = "Hina Farooq",
        customerPhone = "+923029876547",
        rating = 5,
        comment = "Peng's Guinot facial is unmatched in DHA Phase 6. So peaceful and my skin feels baby soft.",
        dateStr = "Oct 21, 2026"
      ),
      ReviewEntity(
        id = "r_6",
        parlorId = "parlor_6",
        appointmentId = "seed_6",
        serviceName = "Russian Dry Manicure & Nail Art",
        customerName = "Sadaf Jamil",
        customerPhone = "+923049876548",
        rating = 5,
        comment = "Mona J has the best nail technicians in Clifton. The chrome French tips look gorgeous!",
        dateStr = "Oct 17, 2026"
      )
    )
    reviews.forEach { dao.insertReview(it) }

    // Seed default loyalty account for demo user
    dao.insertOrUpdateLoyalty(
      LoyaltyAccountEntity(
        phone = "+92 (300) 123-4567",
        points = 350,
        lifetimePoints = 750,
        tier = "Gold Glam Club"
      )
    )

    // Seed welcome notifications for customer and salon
    dao.insertNotification(
      NotificationEntity(
        id = "notif_welcome",
        recipientPhone = "+92 (300) 123-4567",
        title = "🎉 Welcome to GlamSpot Karachi!",
        body = "You have received 100 GlamClub welcome bonus points to redeem on your first appointment at top salons.",
        type = "SYSTEM",
        createdAt = System.currentTimeMillis() - 86400000L
      )
    )
    dao.insertNotification(
      NotificationEntity(
        id = "notif_fcm_active",
        recipientPhone = "+92 (300) 123-4567",
        title = "🔔 Real-Time Notifications Active",
        body = "Firebase Cloud Messaging is ready. You will receive real-time appointment reminders and status updates automatically.",
        type = "REMINDER",
        createdAt = System.currentTimeMillis() - 3600000L
      )
    )
  }
}

