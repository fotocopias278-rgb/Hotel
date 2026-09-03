package com.hotel.manager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [RoomEntity::class, GuestEntity::class, BookingEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class HotelDatabase : RoomDatabase() {

    abstract fun roomDao(): RoomDao
    abstract fun guestDao(): GuestDao
    abstract fun bookingDao(): BookingDao

    companion object {
        @Volatile
        private var instance: HotelDatabase? = null

        fun get(context: Context): HotelDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HotelDatabase::class.java,
                    "hotel.db"
                )
                    .build()
                    .also { instance = it }
            }
    }
}
