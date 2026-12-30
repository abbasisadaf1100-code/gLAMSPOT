package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "parlors",
  indices = [Index(value = ["ownerPhone"]), Index(value = ["city"]), Index(value = ["category"])]
)
data class ParlorEntity(
  @PrimaryKey val id: String,
  val ownerPhone: String,
  val name: String,
  val tagline: String,
  val address: String,
  val city: String,
  val zipCode: String,
  val phone: String,
  val category: String,
  val rating: Float = 5.0f,
  val reviewCount: Int = 0,
  val openTime: String = "09:00 AM",
  val closeTime: String = "08:00 PM",
  val slotIntervalMinutes: Int = 60,
  val about: String = "",
  val bannerRes: String = "parlor_banner_salon",
  val averagePrice: Double = 50.0,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "services",
  indices = [Index(value = ["parlorId"]), Index(value = ["category"])]
)
data class ServiceEntity(
  @PrimaryKey val id: String,
  val parlorId: String,
  val title: String,
  val description: String,
  val price: Double,
  val durationMinutes: Int,
  val category: String,
  val isActive: Boolean = true
)

@Entity(
  tableName = "appointments",
  indices = [
    Index(value = ["parlorId", "date"]),
    Index(value = ["customerPhone"]),
    Index(value = ["status"])
  ]
)
data class AppointmentEntity(
  @PrimaryKey val id: String,
  val parlorId: String,
  val parlorName: String,
  val customerPhone: String,
  val customerName: String,
  val serviceId: String,
  val serviceName: String,
  val servicePrice: Double,
  val date: String, // YYYY-MM-DD
  val timeSlot: String, // e.g. "10:00 AM"
  val status: String, // CONFIRMED, COMPLETED, CANCELLED
  val customerNotes: String = "",
  val loyaltyPointsEarned: Int = 0,
  val loyaltyDiscountApplied: Double = 0.0,
  val hasReview: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "reviews",
  indices = [Index(value = ["parlorId"]), Index(value = ["appointmentId"])]
)
data class ReviewEntity(
  @PrimaryKey val id: String,
  val parlorId: String,
  val appointmentId: String,
  val serviceName: String,
  val customerName: String,
  val customerPhone: String,
  val rating: Int, // 1 to 5
  val comment: String,
  val dateStr: String,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "blocked_slots",
  indices = [Index(value = ["parlorId", "date"])]
)
data class BlockedSlotEntity(
  @PrimaryKey val id: String,
  val parlorId: String,
  val date: String,
  val timeSlot: String,
  val reason: String
)

@Entity(
  tableName = "loyalty_accounts"
)
data class LoyaltyAccountEntity(
  @PrimaryKey val phone: String,
  val points: Int = 100, // Sign-up welcome bonus
  val lifetimePoints: Int = 100,
  val tier: String = "Silver Member",
  val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "notifications",
  indices = [Index(value = ["recipientPhone"]), Index(value = ["createdAt"])]
)
data class NotificationEntity(
  @PrimaryKey val id: String,
  val recipientPhone: String,
  val title: String,
  val body: String,
  val type: String, // "REMINDER", "STATUS_CHANGE", "NEW_BOOKING", "SYSTEM"
  val appointmentId: String? = null,
  val parlorId: String? = null,
  val isRead: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

