package com.hotel.manager.ui.guests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotel.manager.data.local.GuestEntity
import com.hotel.manager.data.repository.HotelRepository
import com.hotel.manager.data.repository.OperationResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GuestsViewModel(private val repository: HotelRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val guests: StateFlow<List<GuestEntity>> = _query
        .flatMapLatest { text ->
            if (text.isBlank()) repository.observeGuests() else repository.searchGuests(text.trim())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setQuery(value: String) {
        _query.value = value
    }

    fun save(guest: GuestEntity, onSaved: () -> Unit) {
        viewModelScope.launch {
            when (val result = repository.saveGuest(guest)) {
                is OperationResult.Success -> {
                    _message.value = "Huesped ${guest.fullName} guardado."
                    onSaved()
                }
                is OperationResult.Failure -> _message.value = result.errors.joinToString(" ")
            }
        }
    }

    fun delete(guest: GuestEntity) {
        viewModelScope.launch {
            repository.deleteGuest(guest)
            _message.value = "Huesped ${guest.fullName} eliminado."
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
