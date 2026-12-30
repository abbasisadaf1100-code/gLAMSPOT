package com.example

import com.example.data.repository.*
import org.junit.Assert.*
import org.junit.Test

class DemoBookingLabTest {
  private val salon = DemoSalonCatalog.parlors.first()
  private val service = DemoSalonCatalog.services(salon.id).first()
  private fun requested() = DemoLabState().requestBooking(salon.id, service.id, "2027-01-01", DemoLabState.slots.first())

  @Test fun completeCustomerAndSalonCycle() {
    val request = requested()
    val id = request.bookings.single().id
    assertEquals(TestBookingStatus.REQUESTED, request.bookings.single().status)
    val accepted = request.transition(id, TestBookingStatus.CONFIRMED, true)
    val completed = accepted.transition(id, TestBookingStatus.COMPLETED, true)
    val reviewed = completed.review(id, 5)
    assertEquals(5, reviewed.bookings.single().rating)
    assertTrue(runCatching { reviewed.review(id, 3) }.isFailure)
    assertTrue(runCatching { request.transition(id, TestBookingStatus.COMPLETED, true) }.isFailure)
    assertTrue(runCatching { request.transition(id, TestBookingStatus.CONFIRMED, false) }.isFailure)
  }

  @Test fun rejectAndCancelReleaseSlot() {
    val request = requested()
    val id = request.bookings.single().id
    assertTrue(runCatching { request.requestBooking(salon.id, service.id, "2027-01-01", DemoLabState.slots.first()) }.isFailure)
    val rejected = request.transition(id, TestBookingStatus.REJECTED, true)
    assertEquals(2, rejected.requestBooking(salon.id, service.id, "2027-01-01", DemoLabState.slots.first()).bookings.size)
    val cancelled = request.transition(id, TestBookingStatus.CANCELLED, false)
    assertEquals(2, cancelled.requestBooking(salon.id, service.id, "2027-01-01", DemoLabState.slots.first()).bookings.size)
  }

  @Test fun newSalonAvailableOnlyAfterSimulatedApproval() {
    val pending = DemoLabState().registerSalon("Test salon", "Hyderabad", "Haircut", 500)
    val id = pending.salons.single().id
    assertFalse(pending.visibleSalons().any { it.id == id })
    assertTrue(pending.services(id).isEmpty())
    val approved = pending.decideSalon(id, true)
    assertTrue(approved.visibleSalons().any { it.id == id })
    val requested = approved.requestBooking(id, approved.services(id).single().id, "2027-01-01", DemoLabState.slots.first())
    assertEquals(500.0, requested.bookings.single().price, 0.0)
  }
}
