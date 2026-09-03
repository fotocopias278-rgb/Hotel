package com.hotel.manager.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.People
import androidx.compose.ui.graphics.vector.ImageVector

/** Secciones principales de la aplicacion. */
enum class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Panel", Icons.Filled.Dashboard),
    ROOMS("rooms", "Habitaciones", Icons.Filled.Hotel),
    BOOKINGS("bookings", "Reservas", Icons.Filled.CalendarMonth),
    GUESTS("guests", "Huespedes", Icons.Filled.People)
}
