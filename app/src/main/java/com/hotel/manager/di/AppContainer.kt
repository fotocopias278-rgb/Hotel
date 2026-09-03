package com.hotel.manager.di

import android.content.Context
import com.hotel.manager.data.local.HotelDatabase
import com.hotel.manager.data.repository.HotelRepository

/** Contenedor de dependencias manual: sencillo y suficiente para esta app. */
class AppContainer(context: Context) {

    private val database = HotelDatabase.get(context)

    val repository: HotelRepository by lazy {
        HotelRepository(
            roomDao = database.roomDao(),
            guestDao = database.guestDao(),
            bookingDao = database.bookingDao()
        )
    }
}
