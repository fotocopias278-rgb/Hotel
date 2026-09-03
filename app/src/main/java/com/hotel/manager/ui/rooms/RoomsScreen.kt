package com.hotel.manager.ui.rooms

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotel.manager.data.local.RoomEntity
import com.hotel.manager.domain.RoomStatus
import com.hotel.manager.domain.RoomType
import com.hotel.manager.ui.common.Dropdown
import com.hotel.manager.ui.common.EmptyState
import com.hotel.manager.ui.common.StatusChip
import com.hotel.manager.ui.common.formatMoney
import com.hotel.manager.ui.common.hotelViewModel
import com.hotel.manager.ui.theme.statusColors

@Composable
fun RoomsScreen(modifier: Modifier = Modifier) {
    val viewModel: RoomsViewModel = hotelViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<RoomEntity?>(null) }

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
            FloatingActionButton(onClick = { editing = RoomEntity(number = "", type = RoomType.DOUBLE, capacity = 2, pricePerNight = 0.0) }) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva habitacion")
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
                RoomStatus.entries.forEach { status ->
                    FilterChip(
                        selected = state.filter == status,
                        onClick = { viewModel.setFilter(status) },
                        label = { Text(status.label) }
                    )
                }
            }

            if (state.rooms.isEmpty()) {
                EmptyState("No hay habitaciones que mostrar. Crea la primera con el boton +.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.rooms, key = { it.id }) { room ->
                        RoomCard(
                            room = room,
                            onEdit = { editing = room },
                            onDelete = { viewModel.delete(room) },
                            onStatusChange = { viewModel.changeStatus(room, it) }
                        )
                    }
                }
            }
        }
    }

    editing?.let { room ->
        RoomFormDialog(
            room = room,
            onDismiss = { editing = null },
            onSave = { updated -> viewModel.save(updated) { editing = null } }
        )
    }
}

@Composable
private fun RoomCard(
    room: RoomEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (RoomStatus) -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Habitacion ${room.number}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${room.type.label} - hasta ${room.capacity} huesped(es)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                    }
                }
            }

            Text(
                text = "${room.pricePerNight.formatMoney()} / noche",
                style = MaterialTheme.typography.bodyMedium
            )

            val colors = statusColors(room.status)
            StatusChip(room.status.label, colors.first, colors.second)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomStatus.entries.filter { it != room.status }.forEach { status ->
                    TextButton(onClick = { onStatusChange(status) }) {
                        Text("Marcar ${status.label.lowercase()}")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomFormDialog(
    room: RoomEntity,
    onDismiss: () -> Unit,
    onSave: (RoomEntity) -> Unit
) {
    var number by remember { mutableStateOf(room.number) }
    var type by remember { mutableStateOf(room.type) }
    var capacity by remember { mutableStateOf(room.capacity.toString()) }
    var price by remember { mutableStateOf(if (room.pricePerNight == 0.0) "" else room.pricePerNight.toString()) }
    var notes by remember { mutableStateOf(room.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (room.id == 0L) "Nueva habitacion" else "Editar habitacion ${room.number}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Numero") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Dropdown(
                    label = "Tipo",
                    options = RoomType.entries,
                    selected = type,
                    optionLabel = { it.label },
                    onSelected = {
                        type = it
                        capacity = it.defaultCapacity.toString()
                    }
                )
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it.filter(Char::isDigit) },
                    label = { Text("Capacidad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { input -> price = input.filter { it.isDigit() || it == '.' } },
                    label = { Text("Precio por noche") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    room.copy(
                        number = number.trim(),
                        type = type,
                        capacity = capacity.toIntOrNull() ?: 0,
                        pricePerNight = price.toDoubleOrNull() ?: 0.0,
                        notes = notes.trim()
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
