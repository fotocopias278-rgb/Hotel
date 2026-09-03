package com.hotel.manager.ui.rooms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotel.manager.data.local.RoomEntity
import com.hotel.manager.data.repository.HotelRepository
import com.hotel.manager.data.repository.OperationResult
import com.hotel.manager.domain.RoomStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoomsUiState(
    val rooms: List<RoomEntity> = emptyList(),
    val filter: RoomStatus? = null
)

class RoomsViewModel(private val repository: HotelRepository) : ViewModel() {

    private val filter = MutableStateFlow<RoomStatus?>(null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<RoomsUiState> = combine(
        repository.observeRooms(),
        filter
    ) { rooms, status ->
        RoomsUiState(
            rooms = rooms.filter { status == null || it.status == status },
            filter = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoomsUiState()
    )

    fun setFilter(status: RoomStatus?) {
        filter.value = status
    }

    fun save(room: RoomEntity, onSaved: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.saveRoom(room)) {
                is OperationResult.Success -> {
                    _message.value = if (room.id == 0L) {
                        "Habitacion ${room.number} creada."
                    } else {
                        "Habitacion ${room.number} actualizada."
                    }
                    onSaved()
                }
                is OperationResult.Failure -> _message.value = result.errors.joinToString(" ")
            }
        }
    }

    fun delete(room: RoomEntity) {
        viewModelScope.launch {
            _message.value = when (val result = repository.deleteRoom(room)) {
                is OperationResult.Success -> "Habitacion ${room.number} eliminada."
                is OperationResult.Failure -> result.errors.joinToString(" ")
            }
        }
    }

    fun changeStatus(room: RoomEntity, status: RoomStatus) {
        viewModelScope.launch {
            repository.setRoomStatus(room.id, status)
            _message.value = "Habitacion ${room.number}: ${status.label}."
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
