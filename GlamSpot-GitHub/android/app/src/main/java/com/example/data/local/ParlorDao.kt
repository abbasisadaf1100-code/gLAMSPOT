package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ParlorDao {

  // --- Parlors ---
  @Query("SELECT * FROM parlors ORDER BY rating DESC, reviewCount DESC")
  fun getAllParlors(): Flow<List<ParlorEntity>>

  @Query("SELECT * FROM parlors WHERE id = :parlorId LIMIT 1")
  fun getParlorById(parlorId: String): Flow<ParlorEntity?>

  @Query("SELECT * FROM parlors WHERE id = :parlorId LIMIT 1")
  suspend fun getParlorByIdOnce(parlorId: String): ParlorEntity?

  @Query("SELECT * FROM parlors WHERE ownerPhone = :phone")
  fun getParlorsByOwnerPhone(phone: String): Flow<List<ParlorEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertParlor(parlor: ParlorEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertParlors(parlors: List<ParlorEntity>)

  @Update
  suspend fun updateParlor(parlor: ParlorEntity)

  // --- Services ---
  @Query("SELECT * FROM services WHERE parlorId = :parlorId AND isActive = 1")
  fun getServicesForParlor(parlorId: String): Flow<List<ServiceEntity>>

  @Query("SELECT * FROM services WHERE parlorId = :parlorId")
  fun getAllServicesForParlor(parlorId: String): Flow<List<ServiceEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertService(service: ServiceEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServices(services: List<ServiceEntity>)

  @Update
  suspend fun updateService(service: ServiceEntity)

  @Delete
  suspend fun deleteService(service: ServiceEntity)

  // --- Appointments ---
  @Query("SELECT * FROM appointments WHERE customerPhone = :phone ORDER BY createdAt DESC")
  fun getAppointmentsForCustomer(phone: String): Flow<List<AppointmentEntity>>

  @Query("SELECT * FROM appointments WHERE parlorId = :parlorId ORDER BY date ASC, timeSlot ASC")
  fun getAppointmentsForParlor(parlorId: String): Flow<List<AppointmentEntity>>

  @Query("SELECT * FROM appointments WHERE parlorId = :parlorId AND date = :date AND status != 'CANCELLED'")
  fun getActiveAppointmentsForDate(parlorId: String, date: String): Flow<List<AppointmentEntity>>

  @Query("SELECT * FROM appointments WHERE parlorId = :parlorId AND date = :date AND status != 'CANCELLED'")
  suspend fun getActiveAppointmentsForDateOnce(parlorId: String, date: String): List<AppointmentEntity>

  @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
  suspend fun getAppointmentById(id: String): AppointmentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAppointment(appointment: AppointmentEntity)

  @Update
  suspend fun updateAppointment(appointment: AppointmentEntity)

  // --- Blocked Slots ---
  @Query("SELECT * FROM blocked_slots WHERE parlorId = :parlorId AND date = :date")
  fun getBlockedSlots(parlorId: String, date: String): Flow<List<BlockedSlotEntity>>

  @Query("SELECT * FROM blocked_slots WHERE parlorId = :parlorId AND date = :date")
  suspend fun getBlockedSlotsOnce(parlorId: String, date: String): List<BlockedSlotEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBlockedSlot(slot: BlockedSlotEntity)

  @Query("DELETE FROM blocked_slots WHERE parlorId = :parlorId AND date = :date AND timeSlot = :timeSlot")
  suspend fun deleteBlockedSlot(parlorId: String, date: String, timeSlot: String)

  // --- Reviews ---
  @Query("SELECT * FROM reviews WHERE parlorId = :parlorId ORDER BY createdAt DESC")
  fun getReviewsForParlor(parlorId: String): Flow<List<ReviewEntity>>

  @Query("SELECT AVG(rating) FROM reviews WHERE parlorId = :parlorId")
  suspend fun getAverageRatingForParlor(parlorId: String): Float?

  @Query("SELECT COUNT(*) FROM reviews WHERE parlorId = :parlorId")
  suspend fun getReviewCountForParlor(parlorId: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReview(review: ReviewEntity)

  // --- Loyalty ---
  @Query("SELECT * FROM loyalty_accounts WHERE phone = :phone LIMIT 1")
  fun getLoyaltyAccount(phone: String): Flow<LoyaltyAccountEntity?>

  @Query("SELECT * FROM loyalty_accounts WHERE phone = :phone LIMIT 1")
  suspend fun getLoyaltyAccountOnce(phone: String): LoyaltyAccountEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrUpdateLoyalty(account: LoyaltyAccountEntity)

  @Query("SELECT COUNT(*) FROM parlors")
  suspend fun getParlorCount(): Int

  // --- Notifications ---
  @Query("SELECT * FROM notifications WHERE recipientPhone = :phone ORDER BY createdAt DESC")
  fun getNotificationsForUser(phone: String): Flow<List<NotificationEntity>>

  @Query("SELECT COUNT(*) FROM notifications WHERE recipientPhone = :phone AND isRead = 0")
  fun getUnreadNotificationCount(phone: String): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: NotificationEntity)

  @Query("UPDATE notifications SET isRead = 1 WHERE recipientPhone = :phone")
  suspend fun markAllNotificationsAsRead(phone: String)

  @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
  suspend fun markNotificationAsRead(notificationId: String)
}

