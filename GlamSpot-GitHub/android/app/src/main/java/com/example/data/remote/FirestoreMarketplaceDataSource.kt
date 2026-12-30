package com.example.data.remote

import com.example.data.local.AppointmentEntity
import com.example.data.local.BlockedSlotEntity
import com.example.data.local.ParlorEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.ServiceEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.google.android.gms.tasks.Task

class FirestoreMarketplaceDataSource(
  private val firestore: FirebaseFirestore,
  private val auth: FirebaseAuth
) {
  private val parlors = firestore.collection("parlors")
  private val services = firestore.collection("services")
  private val appointments = firestore.collection("appointments")
  private val reviews = firestore.collection("reviews")
  private val slotLocks = firestore.collection("slotLocks")
  private val blockedSlots = firestore.collection("blockedSlots")

  private fun uid(): String = auth.currentUser?.uid
    ?: throw IllegalStateException("Sign in before using GlamSpot.")

  fun observeParlors(): Flow<List<ParlorEntity>> = parlors
    .whereEqualTo("status", "APPROVED")
    .asMappedFlow { it.toParlor() }
    .catch { emit(emptyList()) }

  fun observeParlor(id: String): Flow<ParlorEntity?> = callbackFlow {
    val registration = parlors.document(id).addSnapshotListener { snapshot, error ->
      if (error != null) close(error) else trySend(snapshot?.takeIf { it.exists() }?.toParlor())
    }
    awaitClose { registration.remove() }
  }.catch { emit(null) }

  fun observeOwnerParlors(): Flow<List<ParlorEntity>> = parlors
    .whereEqualTo("ownerUid", uid())
    .asMappedFlow { it.toParlor() }
    .catch { emit(emptyList()) }

  fun observeServices(parlorId: String, activeOnly: Boolean): Flow<List<ServiceEntity>> {
    var query: Query = services.whereEqualTo("parlorId", parlorId)
    if (activeOnly) query = query.whereEqualTo("isActive", true)
    return query.asMappedFlow { it.toService() }.catch { emit(emptyList()) }
  }

  fun observeCustomerAppointments(): Flow<List<AppointmentEntity>> = appointments
    .whereEqualTo("customerUid", uid())
    .asMappedFlow { it.toAppointment() }
    .catch { emit(emptyList()) }

  fun observeParlorAppointments(parlorId: String): Flow<List<AppointmentEntity>> = appointments
    .whereEqualTo("parlorId", parlorId)
    .whereEqualTo("ownerUid", uid())
    .asMappedFlow { it.toAppointment() }
    .catch { emit(emptyList()) }

  fun observeReviews(parlorId: String): Flow<List<ReviewEntity>> = reviews
    .whereEqualTo("parlorId", parlorId)
    .asMappedFlow { it.toReview() }
    .catch { emit(emptyList()) }

  fun observeAppointmentsForDate(parlorId: String, date: String): Flow<List<AppointmentEntity>> = appointments
    .whereEqualTo("parlorId", parlorId)
    .whereEqualTo("date", date)
    .asMappedFlow { it.toAppointment() }
    .catch { emit(emptyList()) }

  fun observeSlotLocks(parlorId: String, date: String): Flow<List<AppointmentEntity>> = slotLocks
    .whereEqualTo("parlorId", parlorId)
    .whereEqualTo("date", date)
    .asMappedFlow { snapshot ->
      AppointmentEntity(
        id = snapshot.getString("appointmentId").orEmpty(),
        parlorId = parlorId,
        parlorName = "",
        customerPhone = "",
        customerName = "",
        serviceId = "",
        serviceName = "",
        servicePrice = 0.0,
        date = date,
        timeSlot = snapshot.getString("timeSlot").orEmpty(),
        status = "REQUESTED"
      )
    }
    .catch { emit(emptyList()) }

  fun observeBlockedSlots(parlorId: String, date: String): Flow<List<BlockedSlotEntity>> = blockedSlots
    .whereEqualTo("parlorId", parlorId)
    .whereEqualTo("date", date)
    .asMappedFlow { snapshot ->
      BlockedSlotEntity(
        id = snapshot.id,
        parlorId = snapshot.getString("parlorId").orEmpty(),
        date = snapshot.getString("date").orEmpty(),
        timeSlot = snapshot.getString("timeSlot").orEmpty(),
        reason = snapshot.getString("reason").orEmpty()
      )
    }
    .catch { emit(emptyList()) }

  suspend fun createParlor(parlor: ParlorEntity, servicesToAdd: List<ServiceEntity>) {
    val ownerUid = uid()
    firestore.runTransaction { transaction ->
      transaction.set(parlors.document(parlor.id), parlor.toMap() + mapOf(
        "ownerUid" to ownerUid,
        "status" to "PENDING"
      ))
      servicesToAdd.forEach { service ->
        transaction.set(services.document(service.id), service.toMap() + ("ownerUid" to ownerUid))
      }
    }.awaitResult()
  }

  suspend fun addService(service: ServiceEntity) {
    firestore.runTransaction { transaction ->
      transaction.set(services.document(service.id), service.toMap() + ("ownerUid" to uid()))
    }.awaitResult()
  }

  suspend fun updateService(service: ServiceEntity) {
    firestore.runTransaction { transaction ->
      transaction.set(services.document(service.id), service.toMap() + ("ownerUid" to uid()))
    }.awaitResult()
  }

  suspend fun deleteService(service: ServiceEntity) {
    firestore.runTransaction { transaction -> transaction.delete(services.document(service.id)) }.awaitResult()
  }

  suspend fun createAppointment(
    appointment: AppointmentEntity,
    pointsToRedeem: Int,
    discountAmount: Double
  ): AppointmentEntity {
    require(pointsToRedeem == 0 && discountAmount == 0.0) {
      "GlamClub reward redemption will be available after the secure rewards service is connected."
    }
    val customerUid = uid()
    val parlorSnapshot = parlors.document(appointment.parlorId).get().awaitResult()
    check(parlorSnapshot.exists() && parlorSnapshot.getString("status") == "APPROVED") {
      "This salon is not available for booking."
    }
    val ownerUid = parlorSnapshot.getString("ownerUid")
      ?: throw IllegalStateException("This salon is not ready for bookings.")
    val lockId = slotDocumentId(appointment.parlorId, appointment.date, appointment.timeSlot)
    val lockRef = slotLocks.document(lockId)
    val blockRef = blockedSlots.document(lockId)
    val appointmentRef = appointments.document(appointment.id)
    val cloudAppointment = appointment.copy(status = "REQUESTED")

    firestore.runTransaction { transaction ->
      val lock = transaction.get(lockRef)
      val block = transaction.get(blockRef)
      val service = transaction.get(services.document(appointment.serviceId))
      if (lock.exists()) throw IllegalStateException("That time was just booked. Choose another slot.")
      if (block.exists()) throw IllegalStateException("That time is unavailable. Choose another slot.")
      check(service.exists() && service.getBoolean("isActive") == true) {
        "This service is no longer available. Refresh the salon and try again."
      }
      check(service.getDouble("price") == appointment.servicePrice) {
        "The service price changed. Refresh the salon before booking."
      }

      transaction.set(appointmentRef, cloudAppointment.toMap() + mapOf(
        "customerUid" to customerUid,
        "ownerUid" to ownerUid,
        "status" to "REQUESTED",
        "createdAt" to System.currentTimeMillis(),
        "pointsToRedeem" to 0,
        "discountAmount" to 0.0
      ))
      transaction.set(lockRef, mapOf(
        "appointmentId" to appointment.id,
        "customerUid" to customerUid,
        "parlorId" to appointment.parlorId,
        "ownerUid" to ownerUid,
        "date" to appointment.date,
        "timeSlot" to appointment.timeSlot
      ))
      cloudAppointment
    }.awaitResult()
    return cloudAppointment
  }

  suspend fun updateAppointmentStatus(appointmentId: String, newStatus: String) {
    val ref = appointments.document(appointmentId)
    firestore.runTransaction { transaction ->
      val snapshot = transaction.get(ref)
      if (!snapshot.exists()) throw IllegalStateException("Booking not found.")
      transaction.update(ref, "status", newStatus)
      if (newStatus == "CANCELLED") {
        val parlorId = snapshot.getString("parlorId").orEmpty()
        val date = snapshot.getString("date").orEmpty()
        val timeSlot = snapshot.getString("timeSlot").orEmpty()
        transaction.delete(slotLocks.document(slotDocumentId(parlorId, date, timeSlot)))
      }
      Unit
    }.awaitResult()
  }

  suspend fun toggleBlockedSlot(parlorId: String, date: String, timeSlot: String, reason: String) {
    val ref = blockedSlots.document(slotDocumentId(parlorId, date, timeSlot))
    firestore.runTransaction { transaction ->
      val existing = transaction.get(ref)
      if (existing.exists()) {
        transaction.delete(ref)
      } else {
        val parlor = transaction.get(parlors.document(parlorId))
        check(parlor.getString("ownerUid") == uid()) { "You do not manage this salon." }
        transaction.set(ref, mapOf(
          "parlorId" to parlorId,
          "ownerUid" to uid(),
          "date" to date,
          "timeSlot" to timeSlot,
          "reason" to reason
        ))
      }
      Unit
    }.awaitResult()
  }

  suspend fun addReview(
    parlorId: String,
    appointmentId: String,
    serviceName: String,
    customerName: String,
    customerPhone: String,
    rating: Int,
    comment: String
  ) {
    require(rating in 1..5) { "Choose a rating from 1 to 5." }
    val customerUid = uid()
    val review = ReviewEntity(
      id = "rev_$appointmentId",
      parlorId = parlorId,
      appointmentId = appointmentId,
      serviceName = serviceName,
      customerName = customerName,
      customerPhone = customerPhone,
      rating = rating,
      comment = comment.trim(),
      dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
    )
    val reviewRef = reviews.document(review.id)
    val appointmentRef = appointments.document(appointmentId)

    firestore.runTransaction { transaction ->
      val appointment = transaction.get(appointmentRef)
      check(appointment.getString("customerUid") == customerUid) { "This booking belongs to another customer." }
      check(appointment.getString("status") == "COMPLETED") { "You can review a booking after it is complete." }
      check(appointment.getBoolean("hasReview") != true) { "This booking already has a review." }

      transaction.set(reviewRef, review.toMap() + ("customerUid" to customerUid))
      transaction.update(appointmentRef, "hasReview", true)
      Unit
    }.awaitResult()
  }

  private fun slotDocumentId(parlorId: String, date: String, timeSlot: String): String =
    "${parlorId}_${date}_${timeSlot.replace(Regex("[^A-Za-z0-9]+"), "_")}"

  private fun <T> Query.asMappedFlow(mapper: (DocumentSnapshot) -> T?): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
      if (error != null) {
        close(error)
      } else {
        trySend(snapshot?.documents.orEmpty().mapNotNull { mapper(it) })
      }
    }
    awaitClose { registration.remove() }
  }

  private fun DocumentSnapshot.toParlor(): ParlorEntity = ParlorEntity(
    id = id,
    ownerPhone = getString("ownerPhone").orEmpty(),
    name = getString("name").orEmpty(),
    tagline = getString("tagline").orEmpty(),
    address = getString("address").orEmpty(),
    city = getString("city").orEmpty(),
    zipCode = getString("zipCode").orEmpty(),
    phone = getString("phone").orEmpty(),
    category = getString("category").orEmpty(),
    rating = (getDouble("rating") ?: 5.0).toFloat(),
    reviewCount = getLong("reviewCount")?.toInt() ?: 0,
    openTime = getString("openTime") ?: "09:00 AM",
    closeTime = getString("closeTime") ?: "08:00 PM",
    slotIntervalMinutes = getLong("slotIntervalMinutes")?.toInt() ?: 60,
    about = getString("about").orEmpty(),
    bannerRes = "parlor_banner_salon",
    averagePrice = getDouble("averagePrice") ?: 0.0,
    createdAt = getLong("createdAt") ?: System.currentTimeMillis()
  )

  private fun DocumentSnapshot.toService(): ServiceEntity = ServiceEntity(
    id = id,
    parlorId = getString("parlorId").orEmpty(),
    title = getString("title").orEmpty(),
    description = getString("description").orEmpty(),
    price = getDouble("price") ?: 0.0,
    durationMinutes = getLong("durationMinutes")?.toInt() ?: 30,
    category = getString("category").orEmpty(),
    isActive = getBoolean("isActive") ?: true
  )

  private fun DocumentSnapshot.toAppointment(): AppointmentEntity = AppointmentEntity(
    id = id,
    parlorId = getString("parlorId").orEmpty(),
    parlorName = getString("parlorName").orEmpty(),
    customerPhone = getString("customerPhone").orEmpty(),
    customerName = getString("customerName").orEmpty(),
    serviceId = getString("serviceId").orEmpty(),
    serviceName = getString("serviceName").orEmpty(),
    servicePrice = getDouble("servicePrice") ?: 0.0,
    date = getString("date").orEmpty(),
    timeSlot = getString("timeSlot").orEmpty(),
    status = getString("status") ?: "REQUESTED",
    customerNotes = getString("customerNotes").orEmpty(),
    loyaltyPointsEarned = getLong("loyaltyPointsEarned")?.toInt() ?: 0,
    loyaltyDiscountApplied = getDouble("loyaltyDiscountApplied") ?: 0.0,
    hasReview = getBoolean("hasReview") ?: false,
    createdAt = getLong("createdAt") ?: 0L
  )

  private fun DocumentSnapshot.toReview(): ReviewEntity = ReviewEntity(
    id = id,
    parlorId = getString("parlorId").orEmpty(),
    appointmentId = getString("appointmentId").orEmpty(),
    serviceName = getString("serviceName").orEmpty(),
    customerName = getString("customerName").orEmpty(),
    customerPhone = "",
    rating = getLong("rating")?.toInt() ?: 0,
    comment = getString("comment").orEmpty(),
    dateStr = getString("dateStr").orEmpty(),
    createdAt = getLong("createdAt") ?: 0L
  )

  private fun ParlorEntity.toMap(): Map<String, Any> = mapOf(
    "ownerPhone" to ownerPhone,
    "name" to name,
    "tagline" to tagline,
    "address" to address,
    "city" to city,
    "zipCode" to zipCode,
    "phone" to phone,
    "category" to category,
    "rating" to rating.toDouble(),
    "reviewCount" to reviewCount,
    "openTime" to openTime,
    "closeTime" to closeTime,
    "slotIntervalMinutes" to slotIntervalMinutes,
    "about" to about,
    "averagePrice" to averagePrice,
    "createdAt" to createdAt
  )

  private fun ServiceEntity.toMap(): Map<String, Any> = mapOf(
    "parlorId" to parlorId,
    "title" to title,
    "description" to description,
    "price" to price,
    "durationMinutes" to durationMinutes,
    "category" to category,
    "isActive" to isActive
  )

  private fun AppointmentEntity.toMap(): Map<String, Any> = mapOf(
    "parlorId" to parlorId,
    "parlorName" to parlorName,
    "customerPhone" to customerPhone,
    "customerName" to customerName,
    "serviceId" to serviceId,
    "serviceName" to serviceName,
    "servicePrice" to servicePrice,
    "date" to date,
    "timeSlot" to timeSlot,
    "customerNotes" to customerNotes,
    "loyaltyPointsEarned" to loyaltyPointsEarned,
    "loyaltyDiscountApplied" to loyaltyDiscountApplied,
    "hasReview" to hasReview,
    "createdAt" to System.currentTimeMillis()
  )

  private fun ReviewEntity.toMap(): Map<String, Any> = mapOf(
    "parlorId" to parlorId,
    "appointmentId" to appointmentId,
    "serviceName" to serviceName,
    "customerName" to customerName,
    "rating" to rating,
    "comment" to comment,
    "dateStr" to dateStr,
    "createdAt" to System.currentTimeMillis()
  )

  private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
      if (!continuation.isActive) return@addOnCompleteListener
      if (task.isSuccessful) {
        continuation.resume(task.result)
      } else {
        continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase request failed."))
      }
    }
  }
}
