package com.example.data.repository

import android.content.Context
import com.example.data.local.ParlorEntity
import com.example.data.local.ServiceEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class TestBookingStatus { REQUESTED, CONFIRMED, REJECTED, COMPLETED, CANCELLED }
enum class TestSalonStatus { PENDING, APPROVED, REJECTED }

data class TestSalon(val id: String, val name: String, val city: String, val service: String, val price: Int, val status: TestSalonStatus)
data class TestBooking(val id: String, val salonId: String, val salonName: String, val service: String, val price: Double, val date: String, val slot: String, val status: TestBookingStatus, val rating: Int = 0)

/** Strictly local practice workflow; never changes a Firebase role or appointment. */
data class DemoLabState(val salons: List<TestSalon> = emptyList(), val bookings: List<TestBooking> = emptyList()) {
  fun visibleSalons(): List<ParlorEntity> = DemoSalonCatalog.parlors + salons.filter { it.status == TestSalonStatus.APPROVED }.map {
    ParlorEntity(id = it.id, ownerPhone = "", name = "${it.name} (Test)", tagline = "Practice salon", address = "Sample area", city = it.city, zipCode = "", phone = DemoSalonCatalog.contact, category = "Demo service", rating = 0f, averagePrice = it.price.toDouble())
  }
  fun services(salonId: String): List<ServiceEntity> = DemoSalonCatalog.parlor(salonId)?.let { DemoSalonCatalog.services(salonId) }
    ?: salons.find { it.id == salonId && it.status == TestSalonStatus.APPROVED }?.let {
      listOf(ServiceEntity("${it.id}_service", it.id, it.service, "Practice service", it.price.toDouble(), 60, "Demo service"))
    }.orEmpty()

  fun registerSalon(name: String, city: String, service: String, price: Int): DemoLabState {
    require(name.trim().length in 2..60 && city.trim().length in 2..40 && service.trim().length in 2..60 && price in 1..100000)
    require(salons.size < 20) { "Practice salon limit reached." }
    val salon = TestSalon("test_${UUID.randomUUID()}", name.trim(), city.trim(), service.trim(), price, TestSalonStatus.PENDING)
    return copy(salons = salons + salon)
  }
  fun decideSalon(id: String, approve: Boolean): DemoLabState {
    val target = salons.firstOrNull { it.id == id } ?: error("Salon not found")
    require(target.status == TestSalonStatus.PENDING)
    return copy(salons = salons.map { if (it.id == id) it.copy(status = if (approve) TestSalonStatus.APPROVED else TestSalonStatus.REJECTED) else it })
  }
  fun requestBooking(salonId: String, serviceId: String, date: String, slot: String): DemoLabState {
    val salon = visibleSalons().find { it.id == salonId } ?: error("Salon is not approved")
    val service = services(salonId).find { it.id == serviceId } ?: error("Choose an available service")
    require(date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")) && slot in slots)
    require(bookings.size < 100) { "Practice booking limit reached." }
    require(bookings.none { it.salonId == salonId && it.date == date && it.slot == slot && it.status in setOf(TestBookingStatus.REQUESTED, TestBookingStatus.CONFIRMED, TestBookingStatus.COMPLETED) }) { "That sample slot is already reserved. Choose another." }
    return copy(bookings = bookings + TestBooking(UUID.randomUUID().toString(), salonId, salon.name, service.title, service.price, date, slot, TestBookingStatus.REQUESTED))
  }
  fun transition(id: String, next: TestBookingStatus, owner: Boolean): DemoLabState {
    val b = bookings.find { it.id == id } ?: error("Booking not found")
    val allowed = if (owner) when (b.status) {
      TestBookingStatus.REQUESTED -> setOf(TestBookingStatus.CONFIRMED, TestBookingStatus.REJECTED)
      TestBookingStatus.CONFIRMED -> setOf(TestBookingStatus.COMPLETED)
      else -> emptySet()
    } else if (b.status in setOf(TestBookingStatus.REQUESTED, TestBookingStatus.CONFIRMED)) setOf(TestBookingStatus.CANCELLED) else emptySet()
    require(next in allowed) { "This practice booking cannot change to that status." }
    return copy(bookings = bookings.map { if (it.id == id) it.copy(status = next) else it })
  }
  fun review(id: String, rating: Int): DemoLabState {
    val b = bookings.find { it.id == id } ?: error("Booking not found")
    require(b.status == TestBookingStatus.COMPLETED && b.rating == 0 && rating in 1..5)
    return copy(bookings = bookings.map { if (it.id == id) it.copy(rating = rating) else it })
  }
  companion object { val slots = listOf("10:00 AM", "11:00 AM", "12:00 PM", "02:00 PM", "03:00 PM", "04:00 PM", "05:00 PM") }
}

/** Separate private preference key per authenticated account. Stores synthetic test fields only. */
class DemoLabStorage(context: Context, accountId: String) {
  private val prefs = context.getSharedPreferences("glamspot_practice_only", Context.MODE_PRIVATE)
  private val key = "lab_$accountId"
  fun read(): DemoLabState = runCatching {
    val root = JSONObject(prefs.getString(key, "{}") ?: "{}")
    val s = root.optJSONArray("salons") ?: JSONArray()
    val b = root.optJSONArray("bookings") ?: JSONArray()
    DemoLabState(
      (0 until s.length()).map { val o = s.getJSONObject(it); TestSalon(o.getString("id"), o.getString("name"), o.getString("city"), o.getString("service"), o.getInt("price"), TestSalonStatus.valueOf(o.getString("status"))) },
      (0 until b.length()).map { val o = b.getJSONObject(it); TestBooking(o.getString("id"), o.getString("salonId"), o.getString("salonName"), o.getString("service"), o.getDouble("price"), o.getString("date"), o.getString("slot"), TestBookingStatus.valueOf(o.getString("status")), o.optInt("rating")) }
    )
  }.getOrDefault(DemoLabState())

  fun write(state: DemoLabState) {
    val s = JSONArray(); state.salons.forEach { s.put(JSONObject().put("id",it.id).put("name",it.name).put("city",it.city).put("service",it.service).put("price",it.price).put("status",it.status.name)) }
    val b = JSONArray(); state.bookings.forEach { b.put(JSONObject().put("id",it.id).put("salonId",it.salonId).put("salonName",it.salonName).put("service",it.service).put("price",it.price).put("date",it.date).put("slot",it.slot).put("status",it.status.name).put("rating",it.rating)) }
    prefs.edit().putString(key, JSONObject().put("salons",s).put("bookings",b).toString()).apply()
  }
}
