package com.example

import com.example.data.repository.DemoSalonCatalog
import com.example.ui.components.whatsappDigits
import org.junit.Assert.*
import org.junit.Test

class DemoSalonCatalogTest {
  @Test fun demoListingsAreDistinctAndHaveNoFabricatedReviews() {
    val salons = DemoSalonCatalog.parlors
    assertEquals(6, salons.size)
    assertEquals(salons.size, salons.map { it.id }.distinct().size)
    salons.forEach { salon ->
      assertTrue(DemoSalonCatalog.contains(salon.id))
      assertTrue(salon.name.endsWith("(Demo)"))
      assertEquals(0, salon.reviewCount)
      assertEquals(DemoSalonCatalog.contact, salon.phone)
      assertEquals(3, DemoSalonCatalog.services(salon.id).size)
      assertTrue(DemoSalonCatalog.services(salon.id).all { it.parlorId == salon.id })
    }
  }

  @Test fun whatsappUsesConfirmedInternationalNumber() {
    assertEquals("12025550100", whatsappDigits("+1 202 555 0100"))
    assertNull(whatsappDigits("02025550100"))
    assertNull(whatsappDigits(""))
    assertNull(whatsappDigits("+1x2025550100"))
  }
}
