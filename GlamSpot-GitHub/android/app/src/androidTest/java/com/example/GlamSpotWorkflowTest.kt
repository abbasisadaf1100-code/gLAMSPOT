package com.example

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import com.example.data.local.NotificationEntity
import com.example.data.repository.ParlorRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlamSpotWorkflowTest {
  private lateinit var database: AppDatabase
  private lateinit var repository: ParlorRepository
  private val customerPhone = "+920000000002"
  private val date = "2030-06-15"

  @Before fun setUp() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    repository = ParlorRepository(database)
  }

  @After fun tearDown() { database.close() }

  private suspend fun createSalon() = repository.createParlorStore(
    ownerPhone = "+920000000001", name = "Demo Rose Salon", tagline = "Test salon",
    address = "12 Demo Street", city = "Karachi", zipCode = "75500",
    phone = "+920000000001", category = "Salon", about = "Fictional test salon"
  )

  @Test fun salonAndServiceLifecycle() = runBlocking {
    val salon = createSalon()
    assertEquals(salon.id, repository.getParlorById(salon.id).first()?.id)
    assertEquals(2, repository.getServicesForParlor(salon.id).first().size)
    repository.addService(salon.id, "Demo Manicure", "Test service", 1200.0, 30, "Nails")
    val service = repository.getServicesForParlor(salon.id).first().single { it.title == "Demo Manicure" }
    repository.updateService(service.copy(isActive = false))
    assertFalse(repository.getServicesForParlor(salon.id).first().any { it.id == service.id })
    assertTrue(repository.getAllServicesForParlor(salon.id).first().any { it.id == service.id })
    repository.deleteService(service)
    assertFalse(repository.getAllServicesForParlor(salon.id).first().any { it.id == service.id })
  }

  @Test fun bookingBlockedSlotsAndCancellation() = runBlocking {
    val salon = createSalon()
    val service = repository.getServicesForParlor(salon.id).first().first()
    suspend fun book(time: String) = repository.bookAppointment(
      salon.id, salon.name, customerPhone, "Demo Customer", service.id, service.title,
      service.price, date, time, "Fictional booking"
    )
    val booking = book("10:00 AM").getOrThrow()
    assertTrue(book("10:00 AM").isFailure)
    assertFalse(repository.getRealTimeSlots(salon.id, date).first().single { it.time == "10:00 AM" }.isAvailable)
    repository.toggleSlotBlock(salon.id, date, "11:00 AM", "Demo break")
    assertTrue(repository.getRealTimeSlots(salon.id, date).first().single { it.time == "11:00 AM" }.isBlocked)
    assertTrue(book("11:00 AM").isFailure)
    repository.cancelAppointment(booking.id)
    assertTrue(repository.getRealTimeSlots(salon.id, date).first().single { it.time == "10:00 AM" }.isAvailable)
    repository.toggleSlotBlock(salon.id, date, "11:00 AM")
    assertTrue(repository.getRealTimeSlots(salon.id, date).first().single { it.time == "11:00 AM" }.isAvailable)
  }

  @Test fun reviewLoyaltyAndNotifications() = runBlocking {
    val salon = createSalon()
    val service = repository.getServicesForParlor(salon.id).first().first()
    val booking = repository.bookAppointment(
      salon.id, salon.name, customerPhone, "Demo Customer", service.id, service.title,
      service.price, date, "12:00 PM", ""
    ).getOrThrow()
    repository.updateAppointmentStatus(booking.id, "COMPLETED")
    val before = repository.getLoyaltyInfo(customerPhone).first().points
    repository.addReview(salon.id, booking.id, service.title, "Demo Customer", customerPhone, 4, "Demo review").getOrThrow()
    assertEquals(1, repository.getReviewsForParlor(salon.id).first().size)
    assertEquals(1, repository.getParlorById(salon.id).first()?.reviewCount)
    assertEquals(before + 50, repository.getLoyaltyInfo(customerPhone).first().points)
    repository.insertNotification(NotificationEntity("demo_notice", customerPhone, "Demo update", "Booking completed", "STATUS_CHANGE", booking.id, salon.id))
    assertEquals(1, repository.getUnreadNotificationCount(customerPhone).first())
    repository.markAllNotificationsAsRead(customerPhone)
    assertEquals(0, repository.getUnreadNotificationCount(customerPhone).first())
  }
}
