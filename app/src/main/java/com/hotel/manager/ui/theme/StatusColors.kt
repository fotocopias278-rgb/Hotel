package com.hotel.manager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.hotel.manager.domain.BookingStatus
import com.hotel.manager.domain.RoomStatus

/** Colores (fondo, texto) para la etiqueta de estado de una habitacion. */
@Composable
fun statusColors(status: RoomStatus): Pair<Color, Color> = when (status) {
    RoomStatus.AVAILABLE -> Color(0xFFD7F2DE) to Color(0xFF11512A)
    RoomStatus.OCCUPIED -> Color(0xFFDCE7F8) to Color(0xFF17395F)
    RoomStatus.CLEANING -> Color(0xFFFDF0CE) to Color(0xFF5A4306)
    RoomStatus.MAINTENANCE -> Color(0xFFF8DCDC) to Color(0xFF6B1D1D)
}

/** Colores (fondo, texto) para la etiqueta de estado de una reserva. */
@Composable
fun bookingStatusColors(status: BookingStatus): Pair<Color, Color> = when (status) {
    BookingStatus.CONFIRMED -> Color(0xFFDCE7F8) to Color(0xFF17395F)
    BookingStatus.CHECKED_IN -> Color(0xFFD7F2DE) to Color(0xFF11512A)
    BookingStatus.CHECKED_OUT -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    BookingStatus.CANCELLED -> Color(0xFFF8DCDC) to Color(0xFF6B1D1D)
}
