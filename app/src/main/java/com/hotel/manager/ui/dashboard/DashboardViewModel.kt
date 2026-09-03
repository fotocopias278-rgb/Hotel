package com.hotel.manager.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotel.manager.data.local.BookingWithDetails
import com.hotel.manager.data.repository.HotelRepository
import com.hotel.manager.domain.RoomStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class DashboardUiState(
    val today: LocalDate = LocalDate.now(),
    val totalRooms: Int = 0,
    val occupiedRooms: Int = 0,
    val availableRooms: Int = 0,
    val cleaningRooms: Int = 0,
    val activeBookings: Int = 0,
    val totalGuests: Int = 0,
    val monthRevenue: Double = 0.0,
    val arrivals: List<BookingWithDetails> = emptyList(),
    val departures: List<BookingWithDetails> = emptyList()
) {
    /** Porcentaje de ocupacion redondeado, entre 0 y 100. */
    val occupancyPercent: Int
        get() = if (totalRooms == 0) 0 else (occupiedRooms * 100) / totalRooms
}

class DashboardViewModel(repository: HotelRepository) : ViewModel() {

    private val today = LocalDate.now()

    private val counters = combine(
        repository.observeTotalRooms(),
        repository.observeRoomsByStatus(RoomStatus.OCCUPIED),
        repository.observeRoomsByStatus(RoomStatus.AVAILABLE),
        repository.observeRoomsByStatus(RoomStatus.CLEANING),
        repository.observeActiveBookings()
    ) { total, occupied, available, cleaning, active ->
        DashboardUiState(
            today = today,
            totalRooms = total,
            occupiedRooms = occupied,
            availableRooms = available,
            cleaningRooms = cleaning,
            activeBookings = active
        )
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        counters,
        repository.observeTotalGuests(),
        repository.observeMonthRevenue(today),
        repository.observeArrivals(today),
        repository.observeDepartures(today)
    ) { base, guests, revenue, arrivals, departures ->
        base.copy(
            totalGuests = guests,
            monthRevenue = revenue,
            arrivals = arrivals,
            departures = departures
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(today = today)
    )
}
