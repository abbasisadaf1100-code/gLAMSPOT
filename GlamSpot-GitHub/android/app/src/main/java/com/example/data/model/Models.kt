package com.example.data.model

enum class UserRole {
  CUSTOMER,
  PARLOR_OWNER
}

enum class AppointmentStatus {
  CONFIRMED,
  COMPLETED,
  CANCELLED
}

enum class PriceTier(val label: String, val maxAveragePrice: Double) {
  ALL("All Prices", 999999.0),
  BUDGET("Budget (< PKR 2,000)", 2000.0),
  MODERATE("Moderate (PKR 2k - 5k)", 5000.0),
  LUXURY("Luxury (PKR 5,000+)", 999999.0)
}

data class SlotAvailability(
  val time: String,
  val isAvailable: Boolean,
  val bookedBy: String? = null,
  val isBlocked: Boolean = false,
  val reason: String? = null
)

data class LoyaltyReward(
  val id: String,
  val title: String,
  val pointsRequired: Int,
  val discountAmount: Double,
  val description: String
)

data class LoyaltyInfo(
  val phone: String,
  val points: Int,
  val lifetimePoints: Int,
  val tier: String,
  val nextTierPoints: Int
)

data class ParlorFilter(
  val query: String = "",
  val locationQuery: String = "",
  val serviceCategory: String = "All",
  val minRating: Float = 0f,
  val priceTier: PriceTier = PriceTier.ALL,
  val onlyAvailableToday: Boolean = false
)

fun formatPkr(amount: Double): String {
  return "PKR " + java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(amount.toLong())
}

