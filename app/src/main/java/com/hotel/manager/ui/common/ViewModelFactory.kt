package com.hotel.manager.ui.common

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hotel.manager.HotelApp
import com.hotel.manager.data.repository.HotelRepository
import com.hotel.manager.ui.bookings.BookingsViewModel
import com.hotel.manager.ui.dashboard.DashboardViewModel
import com.hotel.manager.ui.guests.GuestsViewModel
import com.hotel.manager.ui.rooms.RoomsViewModel

/** Factory manual que inyecta el repositorio en cada ViewModel. */
class HotelViewModelFactory(private val repository: HotelRepository) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
        when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(repository)
            modelClass.isAssignableFrom(RoomsViewModel::class.java) -> RoomsViewModel(repository)
            modelClass.isAssignableFrom(GuestsViewModel::class.java) -> GuestsViewModel(repository)
            modelClass.isAssignableFrom(BookingsViewModel::class.java) -> BookingsViewModel(repository)
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        } as T
}

tailrec fun Context.findApplication(): Application = when (this) {
    is Application -> this
    is ContextWrapper -> baseContext.findApplication()
    else -> error("No se pudo obtener la Application desde el Context.")
}

@Composable
fun rememberHotelFactory(): HotelViewModelFactory {
    val context = LocalContext.current
    return remember(context) {
        val app = context.findApplication() as HotelApp
        HotelViewModelFactory(app.container.repository)
    }
}

/** Crea el ViewModel indicado con las dependencias de la aplicacion. */
@Composable
inline fun <reified VM : ViewModel> hotelViewModel(): VM = viewModel(factory = rememberHotelFactory())
