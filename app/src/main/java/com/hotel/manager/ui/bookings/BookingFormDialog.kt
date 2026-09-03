package com.hotel.manager.ui.bookings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hotel.manager.data.local.GuestEntity
import com.hotel.manager.data.local.RoomEntity
import com.hotel.manager.ui.common.DateField
import com.hotel.manager.ui.common.Dropdown
import com.hotel.manager.ui.common.formatMoney

@Composable
fun BookingFormDialog(
    state: BookingFormState,
    guests: List<GuestEntity>,
    rooms: List<RoomEntity>,
    onChange: ((BookingFormState) -> BookingFormState) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    val selectedGuest = guests.firstOrNull { it.id == state.guestId }
    val selectedRoom = rooms.firstOrNull { it.id == state.roomId }
    val estimate = selectedRoom?.let { it.pricePerNight * state.nights } ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (state.isEditing) "Editar reserva" else "Nueva reserva") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Dropdown(
                    label = "Huesped",
                    options = guests,
                    selected = selectedGuest,
                    optionLabel = { "${it.fullName} (${it.documentId})" },
                    onSelected = { guest -> onChange { it.copy(guestId = guest.id) } },
                    emptyText = "Registra primero un huesped"
                )

                DateField(
                    label = "Entrada",
                    value = state.checkIn,
                    onValueChange = { date ->
                        onChange { current ->
                            val checkOut = if (current.checkOut <= date) date.plusDays(1) else current.checkOut
                            current.copy(checkIn = date, checkOut = checkOut)
                        }
                    }
                )

                DateField(
                    label = "Salida",
                    value = state.checkOut,
                    onValueChange = { date ->
                        onChange { current ->
                            if (date <= current.checkIn) current else current.copy(checkOut = date)
                        }
                    }
                )

                Dropdown(
                    label = "Habitacion libre en esas fechas",
                    options = rooms,
                    selected = selectedRoom,
                    optionLabel = { "${it.number} - ${it.type.label} (${it.pricePerNight.formatMoney()}/noche)" },
                    onSelected = { room ->
                        onChange { it.copy(roomId = room.id, guests = minOf(it.guests, room.capacity)) }
                    },
                    emptyText = "No hay habitaciones libres en esas fechas"
                )

                OutlinedTextField(
                    value = state.guests.toString(),
                    onValueChange = { input ->
                        val value = input.filter(Char::isDigit).toIntOrNull() ?: 0
                        onChange { it.copy(guests = value) }
                    },
                    label = { Text("Numero de huespedes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.notes,
                    onValueChange = { text -> onChange { it.copy(notes = text) } },
                    label = { Text("Notas") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "${state.nights} noche(s) - total estimado ${estimate.formatMoney()}",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        },
        confirmButton = { TextButton(onClick = onSubmit) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
