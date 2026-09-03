package com.hotel.manager.ui.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotel.manager.data.local.BookingEntity
import com.hotel.manager.data.local.BookingWithDetails
import com.hotel.manager.data.local.GuestEntity
import com.hotel.manager.data.local.RoomEntity
import com.hotel.manager.data.repository.HotelRepository
import com.hotel.manager.data.repository.OperationResult
import com.hotel.manager.domain.BookingRules
import com.hotel.manager.domain.BookingStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Estado del formulario de alta o edicion de una reserva. */
data class BookingFormState(
    val bookingId: Long = 0,
    val guestId: Long? = null,
    val roomId: Long? = null,
    val checkIn: LocalDate = LocalDate.now(),
    val checkOut: LocalDate = LocalDate.now().plusDays(1),
    val guests: Int = 1,
    val notes: String = ""
) {
    val isEditing: Boolean get() = bookingId != 0L
    val nights: Long get() = BookingRules.nights(checkIn, checkOut)
}

data class BookingsUiState(
    val bookings: List<BookingWithDetails> = emptyList(),
    val filter: BookingStatus? = null
)

class BookingsViewModel(private val repository: HotelRepository) : ViewModel() {

    private val filter = MutableStateFlow<BookingStatus?>(null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _form = MutableStateFlow<BookingFormState?>(null)
    val form: StateFlow<BookingFormState?> = _form.asStateFlow()

    val uiState: StateFlow<BookingsUiState> = combine(
        repository.observeBookings(),
        filter
    ) { bookings, status ->
        BookingsUiState(
            bookings = bookings.filter { status == null || it.booking.status == status },
            filter = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BookingsUiState()
    )

    val guests: StateFlow<List<GuestEntity>> = repository.observeGuests().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Habitaciones libres para las fechas elegidas en el formulario. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val availableRooms: StateFlow<List<RoomEntity>> = _form
        .flatMapLatest { state ->
            if (state == null) {
                repository.observeRooms()
            } else {
                repository.observeAvailableRooms(
                    checkIn = state.checkIn,
                    checkOut = state.checkOut,
                    excludeBookingId = if (state.isEditing) state.bookingId else -1L
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setFilter(status: BookingStatus?) {
        filter.value = status
    }

    fun startNewBooking() {
        _form.value = BookingFormState()
    }

    fun startEditing(details: BookingWithDetails) {
        _form.value = BookingFormState(
            bookingId = details.booking.id,
            guestId = details.guest.id,
            roomId = details.room.id,
            checkIn = details.booking.checkIn,
            checkOut = details.booking.checkOut,
            guests = details.booking.guests,
            notes = details.booking.notes
        )
    }

    fun updateForm(transform: (BookingFormState) -> BookingFormState) {
        _form.value = _form.value?.let(transform)
    }

    fun dismissForm() {
        _form.value = null
    }

    fun submitForm() {
        val state = _form.value ?: return
        val guestId = state.guestId
        val roomId = state.roomId
        if (guestId == null || roomId == null) {
            _message.value = "Selecciona huesped y habitacion."
            return
        }
        viewModelScope.launch {
            val entity = BookingEntity(
                id = state.bookingId,
                guestId = guestId,
                roomId = roomId,
                checkIn = state.checkIn,
                checkOut = state.checkOut,
                guests = state.guests,
                status = BookingStatus.CONFIRMED,
                notes = state.notes
            )
            when (val result = repository.saveBooking(entity)) {
                is OperationResult.Success -> {
                    _message.value = if (state.isEditing) "Reserva actualizada." else "Reserva creada."
                    _form.value = null
                }
                is OperationResult.Failure -> _message.value = result.errors.joinToString(" ")
            }
        }
    }

    fun checkIn(details: BookingWithDetails) = runAction(details) { repository.checkIn(it) }

    fun checkOut(details: BookingWithDetails) = runAction(details) { repository.checkOut(it) }

    fun cancel(details: BookingWithDetails) = runAction(details) { repository.cancelBooking(it) }

    fun delete(details: BookingWithDetails) {
        viewModelScope.launch {
            repository.deleteBooking(details.booking)
            _message.value = "Reserva eliminada."
        }
    }

    private fun runAction(
        details: BookingWithDetails,
        action: suspend (Long) -> OperationResult
    ) {
        viewModelScope.launch {
            when (val result = action(details.booking.id)) {
                is OperationResult.Success ->
                    _message.value = "Reserva de ${details.guest.fullName} actualizada."
                is OperationResult.Failure -> _message.value = result.errors.joinToString(" ")
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
