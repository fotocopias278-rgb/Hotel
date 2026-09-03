package com.hotel.manager.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.hotel.manager.domain.BookingStatus
import com.hotel.manager.domain.RoomStatus
import com.hotel.manager.domain.RoomType
import java.time.LocalDate

@Entity(
    tableName = "rooms",
    indices = [Index(value = ["number"], unique = true)]
)
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val type: RoomType,
    val capacity: Int,
    val pricePerNight: Double,
    val status: RoomStatus = RoomStatus.AVAILABLE,
    val notes: String = ""
)

@Entity(
    tableName = "guests",
    indices = [Index(value = ["documentId"], unique = true)]
)
data class GuestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val documentId: String,
    val phone: String = "",
    val email: String = "",
    val notes: String = ""
)

@Entity(
    tableName = "bookings",
    foreignKeys = [
        ForeignKey(
            entity = GuestEntity::class,
            parentColumns = ["id"],
            childColumns = ["guestId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("guestId"), Index("roomId"), Index("checkIn"), Index("checkOut")]
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val guestId: Long,
    val roomId: Long,
    val checkIn: LocalDate,
    val checkOut: LocalDate,
    val guests: Int = 1,
    val totalAmount: Double = 0.0,
    val status: BookingStatus = BookingStatus.CONFIRMED,
    val notes: String = "",
    val createdAt: LocalDate = LocalDate.now()
)

/** Reserva junto con el huesped y la habitacion a los que pertenece. */
data class BookingWithDetails(
    @Embedded val booking: BookingEntity,
    @Relation(parentColumn = "guestId", entityColumn = "id")
    val guest: GuestEntity,
    @Relation(parentColumn = "roomId", entityColumn = "id")
    val room: RoomEntity
)
