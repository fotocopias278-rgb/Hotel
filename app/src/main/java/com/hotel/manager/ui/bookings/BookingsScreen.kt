package com.hotel.manager.ui.bookings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotel.manager.data.local.BookingWithDetails
import com.hotel.manager.domain.BookingStatus
import com.hotel.manager.ui.common.EmptyState
import com.hotel.manager.ui.common.StatusChip
import com.hotel.manager.ui.common.formatLong
import com.hotel.manager.ui.common.formatMoney
import com.hotel.manager.ui.common.hotelViewModel
import com.hotel.manager.ui.theme.bookingStatusColors

@Composable
fun BookingsScreen(modifier: Modifier = Modifier) {
    val viewModel: BookingsViewModel = hotelViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val guests by viewModel.guests.collectAsStateWithLifecycle()
    val rooms by viewModel.availableRooms.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::startNewBooking) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva reserva")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.filter == null,
                    onClick = { viewModel.setFilter(null) },
                    label = { Text("Todas") }
                )
                BookingStatus.entries.forEach { status ->
                    FilterChip(
                        selected = state.filter == status,
                        onClick = { viewModel.setFilter(status) },
                        label = { Text(status.label) }
                    )
                }
            }

            if (state.bookings.isEmpty()) {
                EmptyState("No hay reservas que mostrar. Crea la primera con el boton +.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.bookings, key = { it.booking.id }) { details ->
                        BookingCard(
                            details = details,
                            onEdit = { viewModel.startEditing(details) },
                            onCheckIn = { viewModel.checkIn(details) },
                            onCheckOut = { viewModel.checkOut(details) },
                            onCancel = { viewModel.cancel(details) },
                            onDelete = { viewModel.delete(details) }
                        )
                    }
                }
            }
        }
    }

    form?.let { formState ->
        BookingFormDialog(
            state = formState,
            guests = guests,
            rooms = rooms,
            onChange = viewModel::updateForm,
            onDismiss = viewModel::dismissForm,
            onSubmit = viewModel::submitForm
        )
    }
}

@Composable
private fun BookingCard(
    details: BookingWithDetails,
    onEdit: () -> Unit,
    onCheckIn: () -> Unit,
    onCheckOut: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val booking = details.booking
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = details.guest.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Habitacion ${details.room.number} - ${details.room.type.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val colors = bookingStatusColors(booking.status)
                StatusChip(booking.status.label, colors.first, colors.second)
            }

            Text(
                text = "${booking.checkIn.formatLong()} a ${booking.checkOut.formatLong()}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${booking.guests} huesped(es) - total ${booking.totalAmount.formatMoney()}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (booking.notes.isNotBlank()) {
                Text(
                    text = booking.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when (booking.status) {
                    BookingStatus.CONFIRMED -> {
                        TextButton(onClick = onCheckIn) { Text("Check-in") }
                        TextButton(onClick = onEdit) { Text("Editar") }
                        TextButton(onClick = onCancel) { Text("Cancelar") }
                    }
                    BookingStatus.CHECKED_IN -> {
                        TextButton(onClick = onCheckOut) { Text("Check-out") }
                        TextButton(onClick = onCancel) { Text("Cancelar") }
                    }
                    BookingStatus.CHECKED_OUT, BookingStatus.CANCELLED -> {
                        TextButton(onClick = onDelete) { Text("Eliminar") }
                    }
                }
            }
        }
    }
}
