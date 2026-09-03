package com.hotel.manager.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotel.manager.data.local.BookingWithDetails
import com.hotel.manager.ui.common.EmptyState
import com.hotel.manager.ui.common.SectionTitle
import com.hotel.manager.ui.common.formatLong
import com.hotel.manager.ui.common.formatMoney
import com.hotel.manager.ui.common.hotelViewModel

@Composable
fun DashboardScreen(modifier: Modifier = Modifier) {
    val viewModel: DashboardViewModel = hotelViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Hoy, ${state.today.formatLong()}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ocupacion", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${state.occupancyPercent}%",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { state.occupancyPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${state.occupiedRooms} de ${state.totalRooms} habitaciones ocupadas",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Disponibles", state.availableRooms.toString(), Modifier.weight(1f))
                MetricCard("Limpieza", state.cleaningRooms.toString(), Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Reservas activas", state.activeBookings.toString(), Modifier.weight(1f))
                MetricCard("Huespedes", state.totalGuests.toString(), Modifier.weight(1f))
            }
        }

        item {
            MetricCard(
                title = "Ingresos del mes",
                value = state.monthRevenue.formatMoney(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item { SectionTitle("Llegadas de hoy (${state.arrivals.size})") }
        if (state.arrivals.isEmpty()) {
            item { EmptyState("No hay llegadas previstas para hoy.") }
        } else {
            items(state.arrivals, key = { it.booking.id }) { MovementRow(it) }
        }

        item { SectionTitle("Salidas de hoy (${state.departures.size})") }
        if (state.departures.isEmpty()) {
            item { EmptyState("No hay salidas previstas para hoy.") }
        } else {
            items(state.departures, key = { it.booking.id }) { MovementRow(it) }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MovementRow(details: BookingWithDetails) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(details.guest.fullName, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Habitacion ${details.room.number} - ${details.booking.guests} huesped(es)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
