package com.example.data.repository

import com.example.data.local.ParlorEntity
import com.example.data.local.ServiceEntity
import com.example.BuildConfig

/** Fictional listings, separate from real bookings and Firestore. */
object DemoSalonCatalog {
  val contact: String = BuildConfig.DEMO_CONTACT
  fun contains(id: String) = id.startsWith("glamspot_sample_")

  private fun salon(id: String, name: String, city: String, area: String, category: String, banner: String, price: Double) =
    ParlorEntity(
      id = "glamspot_sample_$id", ownerPhone = "", name = "$name (Demo)",
      tagline = "Sample $category services • For app testing only", address = area,
      city = city, zipCode = "", phone = contact, category = category,
      rating = 0f, reviewCount = 0, about = "Fictional salon profile for GlamSpot testing. The photos and prices are illustrative, and the contact number belongs to the demo coordinator. No actual salon or appointment is represented.",
      bannerRes = banner, averagePrice = price
    )

  val parlors = listOf(
    salon("rose", "Rose & Pearl Studio", "Hyderabad", "Latifabad (sample area)", "Hair Styling", "pakistani_salon", 2200.0),
    salon("glow", "Glow Petal Beauty", "Hyderabad", "Qasimabad (sample area)", "Facials & Skincare", "pakistani_spa", 1800.0),
    salon("bridal", "Ivory Bloom Bridal", "Hyderabad", "Auto Bhan (sample area)", "Bridal & Makeup", "pakistani_bridal", 6500.0),
    salon("nail", "Pink Lotus Nails", "Hyderabad", "City Centre (sample area)", "Nail Care", "pakistani_mehndi", 1200.0),
    salon("velvet", "Velvet Leaf Studio", "Karachi", "Clifton (sample area)", "Hair Styling", "pakistani_salon", 3000.0),
    salon("spa", "Misty Garden Spa", "Karachi", "DHA (sample area)", "Massage & Spa", "pakistani_spa", 3500.0)
  )

  fun parlor(id: String) = parlors.find { it.id == id }

  fun services(id: String): List<ServiceEntity> {
    val salon = parlor(id) ?: return emptyList()
    val names = when (salon.category) {
      "Hair Styling" -> listOf("Haircut & blow dry", "Hair styling", "Hair color consultation")
      "Facials & Skincare" -> listOf("Classic facial", "Hydrating facial", "Skin care consultation")
      "Bridal & Makeup" -> listOf("Party makeup", "Bridal consultation", "Mehndi makeup")
      "Nail Care" -> listOf("Manicure", "Pedicure", "Nail art")
      else -> listOf("Relaxation massage", "Foot spa", "Aromatherapy")
    }
    return names.mapIndexed { index, title ->
      ServiceEntity("${id}_service_$index", id, title, "Illustrative demo service", salon.averagePrice * (0.75 + index * 0.25), 30 + index * 15, salon.category)
    }
  }
}
