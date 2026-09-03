package com.hotel.manager.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.hotel.manager.domain.BookingStatus
import com.hotel.manager.domain.RoomStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface RoomDao {

    @Query("SELECT * FROM rooms ORDER BY number")
    fun observeAll(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun findById(id: Long): RoomEntity?

    @Query("SELECT COUNT(*) FROM rooms")
    fun countAll(): Flow<Int>

    @Query("SELECT COUNT(*) FROM rooms")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM rooms WHERE status = :status")
    fun countByStatus(status: RoomStatus): Flow<Int>

    /**
     * Habitaciones libres en el rango indicado: no estan fuera de servicio y no
     * tienen ninguna reserva vigente que se solape con esas fechas.
     */
    @Query(
        """
        SELECT * FROM rooms
        WHERE status != 'MAINTENANCE'
          AND id NOT IN (
              SELECT roomId FROM bookings
              WHERE status IN ('CONFIRMED', 'CHECKED_IN')
                AND id != :excludeBookingId
                AND checkIn < :checkOut
                AND checkOut > :checkIn
          )
        ORDER BY number
        """
    )
    fun observeAvailable(
        checkIn: LocalDate,
        checkOut: LocalDate,
        excludeBookingId: Long
    ): Flow<List<RoomEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(room: RoomEntity): Long

    @Update
    suspend fun update(room: RoomEntity)

    @Delete
    suspend fun delete(room: RoomEntity)

    @Query("UPDATE rooms SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: RoomStatus)
}

@Dao
interface GuestDao {

    @Query("SELECT * FROM guests ORDER BY fullName")
    fun observeAll(): Flow<List<GuestEntity>>

    @Query(
        """
        SELECT * FROM guests
        WHERE fullName LIKE '%' || :query || '%'
           OR documentId LIKE '%' || :query || '%'
           OR phone LIKE '%' || :query || '%'
        ORDER BY fullName
        """
    )
    fun search(query: String): Flow<List<GuestEntity>>

    @Query("SELECT COUNT(*) FROM guests")
    fun countAll(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(guest: GuestEntity): Long

    @Update
    suspend fun update(guest: GuestEntity)

    @Delete
    suspend fun delete(guest: GuestEntity)
}

@Dao
interface BookingDao {

    @Transaction
    @Query("SELECT * FROM bookings ORDER BY checkIn DESC, id DESC")
    fun observeAll(): Flow<List<BookingWithDetails>>

    @Transaction
    @Query("SELECT * FROM bookings WHERE status = :status ORDER BY checkIn")
    fun observeByStatus(status: BookingStatus): Flow<List<BookingWithDetails>>

    @Transaction
    @Query("SELECT * FROM bookings WHERE checkIn = :day AND status = 'CONFIRMED' ORDER BY id")
    fun observeArrivals(day: LocalDate): Flow<List<BookingWithDetails>>

    @Transaction
    @Query("SELECT * FROM bookings WHERE checkOut = :day AND status = 'CHECKED_IN' ORDER BY id")
    fun observeDepartures(day: LocalDate): Flow<List<BookingWithDetails>>

    @Transaction
    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun findById(id: Long): BookingWithDetails?

    @Query(
        """
        SELECT COUNT(*) FROM bookings
        WHERE roomId = :roomId
          AND id != :excludeBookingId
          AND status IN ('CONFIRMED', 'CHECKED_IN')
          AND checkIn < :checkOut
          AND checkOut > :checkIn
        """
    )
    suspend fun countConflicts(
        roomId: Long,
        checkIn: LocalDate,
        checkOut: LocalDate,
        excludeBookingId: Long
    ): Int

    @Query(
        """
        SELECT COALESCE(SUM(totalAmount), 0) FROM bookings
        WHERE status IN ('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT')
          AND checkIn >= :from AND checkIn < :to
        """
    )
    fun revenueBetween(from: LocalDate, to: LocalDate): Flow<Double>

    @Query("SELECT COUNT(*) FROM bookings WHERE status IN ('CONFIRMED', 'CHECKED_IN')")
    fun countActive(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(booking: BookingEntity): Long

    @Update
    suspend fun update(booking: BookingEntity)

    @Delete
    suspend fun delete(booking: BookingEntity)
}
