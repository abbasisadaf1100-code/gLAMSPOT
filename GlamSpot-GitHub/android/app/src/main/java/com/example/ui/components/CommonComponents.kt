package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppointmentEntity
import com.example.data.local.ParlorEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.ServiceEntity
import com.example.data.model.LoyaltyInfo
import com.example.data.model.SlotAvailability
import com.example.data.model.formatPkr
import com.example.data.repository.DemoSalonCatalog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.RoseGoldLight
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@Composable
fun StarRatingBar(
  rating: Float,
  maxStars: Int = 5,
  isInteractive: Boolean = false,
  onRatingChanged: ((Int) -> Unit)? = null,
  starSize: Int = 18,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically
  ) {
    for (i in 1..maxStars) {
      val isFilled = i <= rating
      val starModifier = if (isInteractive) {
        Modifier
          .size(starSize.dp)
          .clickable { onRatingChanged?.invoke(i) }
          .testTag("star_rate_$i")
      } else {
        Modifier.size(starSize.dp)
      }

      Icon(
        imageVector = if (isFilled) Icons.Filled.Star else Icons.Outlined.StarBorder,
        contentDescription = "Star $i",
        tint = if (isFilled) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        modifier = starModifier
      )
    }
  }
}

@Composable
fun StatusBadge(status: String, modifier: Modifier = Modifier) {
  val (bgColor, textColor, label) = when (status.uppercase()) {
    "CONFIRMED" -> Triple(StatusGreen.copy(alpha = 0.15f), StatusGreen, "Confirmed")
    "COMPLETED" -> Triple(StatusBlue.copy(alpha = 0.15f), StatusBlue, "Completed")
    "CANCELLED" -> Triple(StatusRed.copy(alpha = 0.15f), StatusRed, "Cancelled")
    else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, status)
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    modifier = modifier
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(textColor)
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = textColor,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}

@Composable
fun RealTimeSlotChip(
  slot: SlotAvailability,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isClickable = slot.isAvailable
  val borderColor by animateColorAsState(
    targetValue = when {
      isSelected -> RoseGoldPrimary
      !slot.isAvailable -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
      else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    },
    label = "slotBorderColor"
  )

  val containerColor by animateColorAsState(
    targetValue = when {
      isSelected -> RoseGoldPrimary.copy(alpha = 0.2f)
      !slot.isAvailable -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
      else -> MaterialTheme.colorScheme.surface
    },
    label = "slotContainerColor"
  )

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .then(
        if (isClickable) Modifier.clickable(onClick = onClick)
        else Modifier
      )
      .testTag("slot_${slot.time.replace(" ", "_")}")
  ) {
    Column(
      modifier = Modifier
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = slot.time,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = if (slot.isAvailable) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
      )
      Spacer(modifier = Modifier.height(3.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(
              when {
                slot.isBlocked -> ChampagneGold
                !slot.isAvailable -> StatusRed
                else -> StatusGreen
              }
            )
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = when {
            slot.isBlocked -> "Break"
            !slot.isAvailable -> "Booked"
            else -> "Available"
          },
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          color = when {
            slot.isBlocked -> ChampagneGold
            !slot.isAvailable -> StatusRed
            else -> StatusGreen
          }
        )
      }
    }
  }
}

@Composable
fun ParlorCard(
  parlor: ParlorEntity,
  onParlorClick: () -> Unit,
  onBookClick: () -> Unit,
  modifier: Modifier = Modifier,
  isFavorite: Boolean = false,
  onFavoriteClick: (() -> Unit)? = null
) {
  val isDemo = DemoSalonCatalog.contains(parlor.id)
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onParlorClick)
      .testTag("parlor_card_${parlor.id}")
  ) {
    Column {
      // Banner Image with Category Tag and Rating
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(150.dp)
      ) {
        val imageRes = when {
          parlor.bannerRes.contains("bridal") || parlor.category.contains("Bridal") ->
            R.drawable.pakistani_bridal_salon_1792862536602
          parlor.bannerRes.contains("spa") || parlor.category.contains("Spa") ->
            R.drawable.pakistani_spa_facial_1792862552998
          parlor.bannerRes.contains("mehndi") || parlor.bannerRes.contains("nail") || parlor.category.contains("Nail") ->
            R.drawable.pakistani_mehndi_nails_1792862552031
          else ->
            R.drawable.pakistani_luxury_salon_1792862536514
        }
        Image(
          painter = painterResource(id = imageRes),
          contentDescription = parlor.name,
          modifier = Modifier.fillMaxWidth(),
          contentScale = ContentScale.Crop
        )

        // Gradient overlay for contrast
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
              )
            )
        )

        // Category Tag
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = RoseGoldPrimary,
          modifier = Modifier
            .padding(12.dp)
            .align(Alignment.TopStart)
        ) {
          Text(
            text = parlor.category,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }

        if (onFavoriteClick != null) {
          Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.60f), modifier = Modifier.padding(8.dp).align(Alignment.TopEnd)) {
            IconButton(onClick = onFavoriteClick) {
              Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFavorite) "Remove saved salon" else "Save salon", tint = if (isFavorite) Color(0xFFFFA9BF) else Color.White)
            }
          }
        }

        // Title and Rating at bottom of banner
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(12.dp)
        ) {
          Text(
            text = parlor.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (isDemo) {
            Text("Demo listing", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          } else Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = "Rating",
              tint = ChampagneGold,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "${parlor.rating}",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "(${parlor.reviewCount} reviews)",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.8f)
            )
          }
        }
      }

      // Parlor Details Body
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = parlor.tagline,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.LocationOn,
              contentDescription = "Location",
              tint = RoseGoldPrimary,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${parlor.city}, ${parlor.zipCode}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Schedule,
              contentDescription = "Hours",
              tint = ChampagneGold,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${parlor.openTime} - ${parlor.closeTime}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Avg Service",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = formatPkr(parlor.averagePrice),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = RoseGoldPrimary
            )
          }

          Button(
            onClick = onBookClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = RoseGoldPrimary,
              contentColor = Color.White
            ),
            modifier = Modifier.testTag("book_btn_${parlor.id}")
          ) {
            Text(if (isDemo) "View Demo" else "Book Appointment", style = MaterialTheme.typography.labelMedium)
          }
        }
        if (isDemo) {
          Spacer(Modifier.height(8.dp))
          Text("Demo contact: ${parlor.phone}", style = MaterialTheme.typography.bodySmall)
          WhatsAppContact(parlor.phone, Modifier.fillMaxWidth().testTag("whatsapp_demo_${parlor.id}"), message = "Hello, I am testing GlamSpot and would like to enquire about ${parlor.name}.")
        }
      }
    }
  }
}

@Composable
fun LoyaltyBanner(
  loyalty: LoyaltyInfo,
  onViewRewards: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant
    ),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("loyalty_banner")
  ) {
    Box(
      modifier = Modifier
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              RoseGoldPrimary.copy(alpha = 0.25f),
              ChampagneGold.copy(alpha = 0.15f)
            )
          )
        )
        .padding(16.dp)
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = CircleShape,
              color = ChampagneGold.copy(alpha = 0.2f),
              modifier = Modifier.size(36.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.CardGiftcard,
                  contentDescription = "Loyalty",
                  tint = ChampagneGold,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "GlamClub Loyalty Rewards",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = loyalty.tier,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = ChampagneGold,
            modifier = Modifier.clickable(onClick = onViewRewards)
          ) {
            Text(
              text = "Redeem",
              style = MaterialTheme.typography.labelSmall,
              color = Color.Black,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom
        ) {
          Column {
            Text(
              text = "Available Points",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "${loyalty.points} pts",
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = RoseGoldPrimary
            )
          }

          Column(horizontalAlignment = Alignment.End) {
            val progress = (loyalty.lifetimePoints % loyalty.nextTierPoints).toFloat() / loyalty.nextTierPoints
            Text(
              text = "${loyalty.lifetimePoints} / ${loyalty.nextTierPoints} to Next Tier",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { progress.coerceIn(0f, 1f) },
              modifier = Modifier
                .width(130.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
              color = ChampagneGold,
              trackColor = MaterialTheme.colorScheme.surface
            )
          }
        }
      }
    }
  }
}

@Composable
fun ReviewPromptDialog(
  appointment: AppointmentEntity,
  onDismiss: () -> Unit,
  onSubmit: (rating: Int, comment: String) -> Unit
) {
  var selectedRating by remember { mutableIntStateOf(5) }
  var writtenReview by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(
          text = "Rate Your Service",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "${appointment.serviceName} at ${appointment.parlorName}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "How was your overall experience?",
          style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(12.dp))

        StarRatingBar(
          rating = selectedRating.toFloat(),
          isInteractive = true,
          onRatingChanged = { selectedRating = it },
          starSize = 32
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = ChampagneGold.copy(alpha = 0.15f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Filled.CardGiftcard,
              contentDescription = null,
              tint = ChampagneGold,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Earn +50 Bonus Loyalty Points for your review!",
              style = MaterialTheme.typography.labelSmall,
              color = ChampagneGold,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = writtenReview,
          onValueChange = { writtenReview = it },
          placeholder = { Text("Write about your experience, stylist, results...") },
          modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .testTag("review_input_text"),
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RoseGoldPrimary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
          )
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSubmit(
            selectedRating,
            writtenReview.ifBlank { "Wonderful service and professional care!" }
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = RoseGoldPrimary),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag("submit_review_btn")
      ) {
        Text("Submit Review", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(10.dp)
      ) {
        Text("Skip")
      }
    }
  )
}

@Composable
fun ReviewItemCard(
  review: ReviewEntity,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = review.customerName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Service: ${review.serviceName}",
            style = MaterialTheme.typography.labelSmall,
            color = RoseGoldPrimary
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          StarRatingBar(rating = review.rating.toFloat(), starSize = 14)
          Text(
            text = review.dateStr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = review.comment,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}
