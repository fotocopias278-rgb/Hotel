package com.hotel.manager.data.repository

import com.hotel.manager.data.local.BookingDao
import com.hotel.manager.data.local.BookingEntity
import com.hotel.manager.data.local.BookingWithDetails
import com.hotel.manager.data.local.GuestDao
import com.hotel.manager.data.local.GuestEntity
import com.hotel.manager.data.local.RoomDao
import com.hotel.manager.data.local.RoomEntity
import com.hotel.manager.domain.BookingRules
import com.hotel.manager.domain.BookingStatus
import com.hotel.manager.domain.RoomStatus
import com.hotel.manager.domain.RoomType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Resultado de una operacion que puede fallar por una regla de negocio. */
sealed interface OperationResult {
    data class Success(val id: Long = 0) : OperationResult
    data class Failure(val errors: List<String>) : OperationResult {
        constructor(error: String) : this(listOf(error))
    }
}

/**
 * Punto unico de acceso a los datos del hotel. Las pantallas hablan siempre con
 * el repositorio y nunca directamente con los DAO.
 */
class HotelRepository(
    private val roomDao: RoomDao,
    private val guestDao: GuestDao,
    private val bookingDao: BookingDao
) {

    // --- Habitaciones -------------------------------------------------------

    fun observeRooms(): Flow<List<RoomEntity>> = roomDao.observeAll()

    fun observeAvailableRooms(
        checkIn: LocalDate,
        checkOut: LocalDate,
        excludeBookingId: Long = -1L
    ): Flow<List<RoomEntity>> = roomDao.observeAvailable(checkIn, checkOut, excludeBookingId)

    suspend fun saveRoom(room: RoomEntity): OperationResult {
        if (room.number.isBlank()) return OperationResult.Failure("El numero de habitacion es obligatorio.")
        if (room.pricePerNight <= 0) return OperationResult.Failure("El precio por noche debe ser mayor que cero.")
        if (room.capacity < 1) return OperationResult.Failure("La capacidad debe ser de al menos una persona.")
        return runCatching {
            if (room.id == 0L) {
                OperationResult.Success(roomDao.insert(room))
            } else {
                roomDao.update(room)
                OperationResult.Success(room.id)
            }
        }.getOrElse {
            OperationResult.Failure("Ya existe una habitacion con el numero ${room.number}.")
        }
    }

    suspend fun deleteRoom(room: RoomEntity): OperationResult = runCatching {
        roomDao.delete(room)
        OperationResult.Success(room.id)
    }.getOrElse {
        OperationResult.Failure("No se puede borrar una habitacion con reservas asociadas.")
    }

    suspend fun setRoomStatus(roomId: Long, status: RoomStatus) = roomDao.updateStatus(roomId, status)

    // --- Huespedes ----------------------------------------------------------

    fun observeGuests(): Flow<List<GuestEntity>> = guestDao.observeAll()

    fun searchGuests(query: String): Flow<List<GuestEntity>> = guestDao.search(query)

    suspend fun saveGuest(guest: GuestEntity): OperationResult {
        if (guest.fullName.isBlank()) return OperationResult.Failure("El nombre del huesped es obligatorio.")
        if (guest.documentId.isBlank()) return OperationResult.Failure("El documento de identidad es obligatorio.")
        return runCatching {
            if (guest.id == 0L) {
                OperationResult.Success(guestDao.insert(guest))
            } else {
                guestDao.update(guest)
                OperationResult.Success(guest.id)
            }
        }.getOrElse {
            OperationResult.Failure("Ya hay un huesped registrado con el documento ${guest.documentId}.")
        }
    }

    suspend fun deleteGuest(guest: GuestEntity) = guestDao.delete(guest)

    // --- Reservas -----------------------------------------------------------

    fun observeBookings(): Flow<List<BookingWithDetails>> = bookingDao.observeAll()

    fun observeArrivals(day: LocalDate): Flow<List<BookingWithDetails>> = bookingDao.observeArrivals(day)

    fun observeDepartures(day: LocalDate): Flow<List<BookingWithDetails>> = bookingDao.observeDepartures(day)

    /**
     * Crea o actualiza una reserva aplicando las reglas de negocio: fechas
     * coherentes, capacidad de la habitacion y ausencia de solapes.
     */
    suspend fun saveBooking(booking: BookingEntity): OperationResult {
        val room = roomDao.findById(booking.roomId)
            ?: return OperationResult.Failure("La habitacion seleccionada ya no existe.")

        val errors = BookingRules.validate(
            guestId = booking.guestId,
            roomId = booking.roomId,
            checkIn = booking.checkIn,
            checkOut = booking.checkOut,
            guests = booking.guests,
            roomCapacity = room.capacity
        )
        if (errors.isNotEmpty()) return OperationResult.Failure(errors)

        val excludeId = if (booking.id == 0L) -1L else booking.id
        val conflicts = bookingDao.countConflicts(
            roomId = booking.roomId,
            checkIn = booking.checkIn,
            checkOut = booking.checkOut,
            excludeBookingId = excludeId
        )
        if (conflicts > 0) {
            return OperationResult.Failure("La habitacion ${room.number} ya esta reservada en esas fechas.")
        }

        val priced = booking.copy(
            totalAmount = BookingRules.total(room.pricePerNight, booking.checkIn, booking.checkOut)
        )
        return if (priced.id == 0L) {
            OperationResult.Success(bookingDao.insert(priced))
        } else {
            bookingDao.update(priced)
            OperationResult.Success(priced.id)
        }
    }

    /** Registra la entrada del huesped y marca la habitacion como ocupada. */
    suspend fun checkIn(bookingId: Long): OperationResult {
        val details = bookingDao.findById(bookingId)
            ?: return OperationResult.Failure("La reserva ya no existe.")
        if (details.booking.status != BookingStatus.CONFIRMED) {
            return OperationResult.Failure("Solo se puede hacer check-in de una reserva confirmada.")
        }
        bookingDao.update(details.booking.copy(status = BookingStatus.CHECKED_IN))
        roomDao.updateStatus(details.room.id, RoomStatus.OCCUPIED)
        return OperationResult.Success(bookingId)
    }

    /** Registra la salida y deja la habitacion pendiente de limpieza. */
    suspend fun checkOut(bookingId: Long): OperationResult {
        val details = bookingDao.findById(bookingId)
            ?: return OperationResult.Failure("La reserva ya no existe.")
        if (details.booking.status != BookingStatus.CHECKED_IN) {
            return OperationResult.Failure("Solo se puede hacer check-out de una estancia en curso.")
        }
        bookingDao.update(details.booking.copy(status = BookingStatus.CHECKED_OUT))
        roomDao.updateStatus(details.room.id, RoomStatus.CLEANING)
        return OperationResult.Success(bookingId)
    }

    /** Cancela la reserva y libera la habitacion si estaba ocupada por ella. */
    suspend fun cancelBooking(bookingId: Long): OperationResult {
        val details = bookingDao.findById(bookingId)
            ?: return OperationResult.Failure("La reserva ya no existe.")
        if (details.booking.status == BookingStatus.CHECKED_OUT) {
            return OperationResult.Failure("Una estancia ya finalizada no se puede cancelar.")
        }
        bookingDao.update(details.booking.copy(status = BookingStatus.CANCELLED))
        if (details.booking.status == BookingStatus.CHECKED_IN) {
            roomDao.updateStatus(details.room.id, RoomStatus.CLEANING)
        }
        return OperationResult.Success(bookingId)
    }

    suspend fun deleteBooking(booking: BookingEntity) = bookingDao.delete(booking)

    // --- Indicadores --------------------------------------------------------

    fun observeTotalRooms(): Flow<Int> = roomDao.countAll()

    fun observeRoomsByStatus(status: RoomStatus): Flow<Int> = roomDao.countByStatus(status)

    fun observeTotalGuests(): Flow<Int> = guestDao.countAll()

    fun observeActiveBookings(): Flow<Int> = bookingDao.countActive()

    fun observeMonthRevenue(reference: LocalDate): Flow<Double> {
        val from = reference.withDayOfMonth(1)
        return bookingDao.revenueBetween(from, from.plusMonths(1))
    }

    // --- Datos de ejemplo ---------------------------------------------------

    /** Rellena la base la primera vez para que la app no arranque vacia. */
    suspend fun seedIfEmpty() {
        if (roomDao.count() > 0) return
        val rooms = listOf(
            RoomEntity(number = "101", type = RoomType.SINGLE, capacity = 1, pricePerNight = 55.0),
            RoomEntity(number = "102", type = RoomType.DOUBLE, capacity = 2, pricePerNight = 78.5),
            RoomEntity(number = "103", type = RoomType.DOUBLE, capacity = 2, pricePerNight = 78.5),
            RoomEntity(number = "201", type = RoomType.TWIN, capacity = 2, pricePerNight = 82.0),
            RoomEntity(number = "202", type = RoomType.TRIPLE, capacity = 3, pricePerNight = 99.0),
            RoomEntity(number = "301", type = RoomType.SUITE, capacity = 4, pricePerNight = 165.0)
        )
        val roomIds = rooms.map { roomDao.insert(it) }

        val guests = listOf(
            GuestEntity(fullName = "Ana Torres", documentId = "12345678A", phone = "600111222", email = "ana@example.com"),
            GuestEntity(fullName = "Luis Ferrer", documentId = "87654321B", phone = "600333444", email = "luis@example.com")
        )
        val guestIds = guests.map { guestDao.insert(it) }

        val today = LocalDate.now()
        saveBooking(
            BookingEntity(
                guestId = guestIds[0],
                roomId = roomIds[1],
                checkIn = today,
                checkOut = today.plusDays(3),
                guests = 2
            )
        )
        saveBooking(
            BookingEntity(
                guestId = guestIds[1],
                roomId = roomIds[4],
                checkIn = today.plusDays(2),
                checkOut = today.plusDays(6),
                guests = 3
            )
        )
    }
}
