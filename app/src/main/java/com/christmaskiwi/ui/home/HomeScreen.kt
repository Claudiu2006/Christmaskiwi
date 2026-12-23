package com.christmaskiwi.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.ui.HomeViewModel
import com.christmaskiwi.ui.components.MemoryPhoto
import com.christmaskiwi.ui.theme.LavenderTint
import com.christmaskiwi.ui.theme.PurpleAccent
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

// Set this to the date you became a couple. It is currently set from your reply.
private val START_DATE: LocalDate = LocalDate.of(2026, 7, 9)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenMemories: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenTrivia: () -> Unit,
    onOpenMatch: () -> Unit
) {
    val featuredPhoto by viewModel.featuredPhoto.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Snowfall(modifier = Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                top = 18.dp,
                end = 20.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { GreetingHeader() }
            item { DaysTogetherCard() }
            item {
                FeaturedMemoryCard(
                    photo = featuredPhoto,
                    onClick = {
                        val photoId = featuredPhoto?.id
                        if (photoId == null) onOpenMemories() else onOpenPhoto(photoId)
                    }
                )
            }
            item {
                QuickActions(
                    onTrivia = onOpenTrivia,
                    onMatch = onOpenMatch,
                    onAddPhoto = onOpenMemories
                )
            }
        }
    }
}

@Composable
private fun GreetingHeader() {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            text = "Craciun Fericit Iubire!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "KIWI",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Surface(color = LavenderTint, shape = CircleShape) {
                Text(
                    text = "te iubesc mult de tot",
                    color = PurpleAccent,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        Text(
            text = "Mica aplicatie pentru amintirile noastre.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}

@Composable
private fun DaysTogetherCard() {
    val today = LocalDate.now()
    val safeToday = if (today.isBefore(START_DATE)) START_DATE else today
    val totalDays = ChronoUnit.DAYS.between(START_DATE, safeToday)
    val timeTogether = Period.between(START_DATE, safeToday)
    val breakdown = buildList {
        if (timeTogether.years > 0) add("${timeTogether.years} ${unit(timeTogether.years, "an", "ani")}")
        if (timeTogether.months > 0) add("${timeTogether.months} ${unit(timeTogether.months, "luna", "luni")}")
        if (timeTogether.days > 0 || isEmpty()) add("${timeTogether.days} ${unit(timeTogether.days, "zi", "zile")}")
    }.joinToString(" · ")

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Zile impreuna", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = totalDays.toString(),
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(breakdown, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
            }
            Surface(color = Color.White.copy(alpha = 0.13f), shape = CircleShape, modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("♥", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}

@Composable
private fun FeaturedMemoryCard(photo: PhotoEntity?, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Poza zilei", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("<3", color = PurpleAccent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                if (photo != null) {
                    MemoryPhoto(
                        sourceUri = photo.sourceUri,
                        contentDescription = photo.caption.ifBlank { "Poza cu amintirea noastra" },
                        modifier = Modifier.fillMaxWidth().height(205.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(205.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Aici apar amintirile noastre, daca bagi si tu poze :)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = photo?.caption?.ifBlank { "Un moment minunat" } ?: "Un moment minunat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val supportingText = photo?.story?.takeIf { it.isNotBlank() }
                        ?: "Nu stiu ce e acolo dar probabil e incredibil"
                    Text(
                        supportingText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        "Mai multe amintirii  →",
                        color = PurpleAccent,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActions(onTrivia: () -> Unit, onMatch: () -> Unit, onAddPhoto: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("JOCULETE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            QuickActionCard("✦", "Quiz pentru tine", "Putine intrebari puse de mine :)", Modifier.weight(1f), onTrivia)
            QuickActionCard("♡", "Gaseste perechea", "Pozele noastre fac matching", Modifier.weight(1f), onMatch)
        }
        OutlinedButton(onClick = onAddPhoto, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Text("＋   Adauga o poza")
        }
    }
}

@Composable
private fun QuickActionCard(
    symbol: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(symbol, color = PurpleAccent, style = MaterialTheme.typography.titleLarge)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

private fun unit(count: Int, singular: String, plural: String): String = if (count == 1) singular else plural

@Composable
private fun Snowfall(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "gentle snowfall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow position"
    )
    val snowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    Canvas(modifier = modifier) {
        repeat(22) { index ->
            val x = size.width * ((index * 47 % 101) / 101f)
            val startY = size.height * ((index * 29 % 97) / 97f)
            val y = (startY + progress * size.height * (0.25f + (index % 4) * 0.06f)) % size.height
            val radius = 1.2.dp.toPx() + (index % 3) * 0.45.dp.toPx()
            drawCircle(color = snowColor, radius = radius, center = androidx.compose.ui.geometry.Offset(x, y))
        }
    }
}
