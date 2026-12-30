package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.formatPkr
import com.example.data.repository.*
import com.example.ui.components.WhatsAppContact
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoBookingLabScreen(accountId: String, initialSalonId: String?, onBack: () -> Unit) {
  val context = LocalContext.current
  val storage = remember(accountId) { DemoLabStorage(context, accountId) }
  var state by remember(accountId) { mutableStateOf(storage.read()) }
  var mode by remember { mutableIntStateOf(0) }
  var message by remember { mutableStateOf("") }
  val dates = remember {
    val calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    List(7) { format.format(calendar.time).also { calendar.add(Calendar.DAY_OF_YEAR, 1) } }
  }
  val salons = state.visibleSalons()
  var salonId by remember(initialSalonId) { mutableStateOf(initialSalonId ?: salons.first().id) }
  var serviceId by remember { mutableStateOf("") }
  var date by remember { mutableStateOf(dates.first()) }
  var slot by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var city by remember { mutableStateOf("Hyderabad") }
  var serviceName by remember { mutableStateOf("Hair styling") }
  var price by remember { mutableStateOf("1500") }
  fun update(action: () -> DemoLabState, success: String) {
    try { val next = action(); storage.write(next); state = next; message = success }
    catch (error: Exception) { message = error.message ?: "Check the sample details and try again." }
  }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    TextButton(onClick = onBack) { Text("Back to GlamSpot") }
    Text("Demo booking test", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text("Practice both sides of a booking on this phone. All appointments and partner approvals here are simulations, not real reservations, and are saved only in this signed-in account's local test history.", style = MaterialTheme.typography.bodyMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      listOf("Customer", "Salon test desk", "New salon test").forEachIndexed { i, label ->
        FilterChip(selected = mode == i, onClick = { mode = i; message = "" }, label = { Text(label) })
      }
    }
    if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

    if (mode == 0) {
      Text("1. Choose a demo salon", fontWeight = FontWeight.Bold)
      salons.forEach { salon ->
        FilterChip(selected = salon.id == salonId, onClick = { salonId = salon.id; serviceId = ""; slot = "" }, label = { Text("${salon.name} · ${salon.city}") })
      }
      Text("2. Service", fontWeight = FontWeight.Bold)
      state.services(salonId).forEach { service ->
        FilterChip(selected = serviceId == service.id, onClick = { serviceId = service.id }, label = { Text("${service.title} · ${formatPkr(service.price)}") })
      }
      Text("3. Date & time", fontWeight = FontWeight.Bold)
      Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        dates.forEach { d -> FilterChip(selected = date == d, onClick = { date = d; slot = "" }, label = { Text(d) }) }
      }
      Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        DemoLabState.slots.forEach { time ->
          val reserved = state.bookings.any { it.salonId == salonId && it.date == date && it.slot == time && it.status in setOf(TestBookingStatus.REQUESTED, TestBookingStatus.CONFIRMED, TestBookingStatus.COMPLETED) }
          FilterChip(selected = slot == time && !reserved, enabled = !reserved, onClick = { slot = time }, label = { Text(if (reserved) "$time (booked)" else time) })
        }
      }
      Button(onClick = {
        update({ state.requestBooking(salonId, serviceId, date, slot) }, "Demo request created. Open Salon test desk to accept or reject it.")
        slot = ""
      }, enabled = serviceId.isNotBlank() && slot.isNotBlank(), modifier = Modifier.fillMaxWidth().testTag("demo_request_booking")) { Text("Submit demo booking") }
      Text("My demo bookings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      if (state.bookings.isEmpty()) Text("No practice bookings yet.")
      state.bookings.asReversed().forEach { booking ->
        Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BookingSummary(booking)
            if (booking.status in listOf(TestBookingStatus.REQUESTED, TestBookingStatus.CONFIRMED)) {
              OutlinedButton(onClick = { update({ state.transition(booking.id, TestBookingStatus.CANCELLED, false) }, "Demo booking cancelled.") }) { Text("Cancel demo booking") }
            }
            if (booking.status == TestBookingStatus.COMPLETED && booking.rating == 0) {
              Text("Rate your demo experience")
              Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (1..5).forEach { rating -> TextButton(onClick = { update({ state.review(booking.id, rating) }, "Demo review saved.") }) { Text("$rating") } }
              }
            } else if (booking.rating > 0) Text("Demo rating: ${booking.rating}/5")
            WhatsAppContact(DemoSalonCatalog.contact, Modifier.fillMaxWidth(), label = "WhatsApp demo coordinator", message = "Hello, I am testing GlamSpot's demo booking flow.")
          }
        }
      }
    } else if (mode == 1) {
      Text("Simulated salon owner inbox", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Text("This is a test role only. No real customer phone or personal information is shown.")
      if (state.bookings.isEmpty()) Text("Create a booking on the Customer tab first.")
      state.bookings.asReversed().forEach { booking ->
        Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BookingSummary(booking)
            if (booking.status == TestBookingStatus.REQUESTED) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { update({ state.transition(booking.id, TestBookingStatus.CONFIRMED, true) }, "Demo booking accepted.") }, modifier = Modifier.testTag("demo_accept_booking")) { Text("Accept") }
                OutlinedButton(onClick = { update({ state.transition(booking.id, TestBookingStatus.REJECTED, true) }, "Demo booking rejected.") }) { Text("Reject") }
              }
            }
            if (booking.status == TestBookingStatus.CONFIRMED) Button(onClick = { update({ state.transition(booking.id, TestBookingStatus.COMPLETED, true) }, "Demo service completed. Customer can now rate it.") }, modifier = Modifier.testTag("demo_complete_booking")) { Text("Complete service") }
            if (booking.rating > 0) Text("Demo review: ${booking.rating}/5")
          }
        }
      }
    } else {
      Text("Practice salon registration", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Text("Enter fictional details only. Approval below simulates administrator review and does not grant any real salon access.")
      OutlinedTextField(name, { name = it.take(60) }, label = { Text("Fictional salon name") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(city, { city = it.take(40) }, label = { Text("Sample city") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(serviceName, { serviceName = it.take(60) }, label = { Text("Sample service") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(price, { price = it.filter(Char::isDigit).take(6) }, label = { Text("Sample price (PKR)") }, modifier = Modifier.fillMaxWidth())
      Button(onClick = { update({ state.registerSalon(name, city, serviceName, price.toIntOrNull() ?: 0) }, "Test salon submitted for simulated approval."); name = "" }, enabled = name.trim().length >= 2 && city.trim().length >= 2 && serviceName.trim().length >= 2 && (price.toIntOrNull() ?: 0) in 1..100000, modifier = Modifier.fillMaxWidth().testTag("demo_register_salon")) { Text("Submit test salon") }
      state.salons.asReversed().forEach { salon ->
        Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${salon.name} (Test)", fontWeight = FontWeight.Bold)
            Text("${salon.city} • ${salon.status.name}")
            if (salon.status == TestSalonStatus.PENDING) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = { update({ state.decideSalon(salon.id, true) }, "Test salon approved. It is now in the Customer demo list.") }) { Text("Simulate approval") }
              OutlinedButton(onClick = { update({ state.decideSalon(salon.id, false) }, "Test salon rejected.") }) { Text("Reject") }
            }
            if (salon.status == TestSalonStatus.APPROVED) TextButton(onClick = { salonId = salon.id; serviceId = ""; slot = ""; mode = 0 }) { Text("Test customer booking") }
          }
        }
      }
    }
    Spacer(Modifier.height(24.dp))
  }
}

@Composable private fun BookingSummary(booking: TestBooking) {
  Text(booking.salonName, fontWeight = FontWeight.Bold)
  Text("${booking.service} · ${formatPkr(booking.price)}")
  Text("${booking.date} • ${booking.slot}")
  Text("DEMO · ${booking.status.name}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
}
