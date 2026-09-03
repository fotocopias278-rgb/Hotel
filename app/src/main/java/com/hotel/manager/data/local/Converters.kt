package com.hotel.manager.data.local

import androidx.room.TypeConverter
import com.hotel.manager.domain.BookingStatus
import com.hotel.manager.domain.RoomStatus
import com.hotel.manager.domain.RoomType
import java.time.LocalDate

/** Conversores para los tipos que Room no sabe guardar directamente. */
class Converters {

    @TypeConverter
    fun localDateToEpochDay(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun roomTypeToName(value: RoomType?): String? = value?.name

    @TypeConverter
    fun nameToRoomType(value: String?): RoomType? = value?.let(RoomType::valueOf)

    @TypeConverter
    fun roomStatusToName(value: RoomStatus?): String? = value?.name

    @TypeConverter
    fun nameToRoomStatus(value: String?): RoomStatus? = value?.let(RoomStatus::valueOf)

    @TypeConverter
    fun bookingStatusToName(value: BookingStatus?): String? = value?.name

    @TypeConverter
    fun nameToBookingStatus(value: String?): BookingStatus? = value?.let(BookingStatus::valueOf)
}
