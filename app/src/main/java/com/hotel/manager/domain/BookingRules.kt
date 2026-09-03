package com.hotel.manager.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Reglas de negocio de una reserva. Es codigo Kotlin puro (sin dependencias de
 * Android) para poder cubrirlo con tests unitarios normales.
 */
object BookingRules {

    /** Numero de noches entre dos fechas. El dia de salida no se cobra. */
    fun nights(checkIn: LocalDate, checkOut: LocalDate): Long =
        ChronoUnit.DAYS.between(checkIn, checkOut).coerceAtLeast(0)

    /** Importe total de la estancia. */
    fun total(pricePerNight: Double, checkIn: LocalDate, checkOut: LocalDate): Double {
        val amount = pricePerNight * nights(checkIn, checkOut)
        return Math.round(amount * 100.0) / 100.0
    }

    /**
     * Dos estancias se solapan cuando comparten al menos una noche. Una llegada
     * el mismo dia en que otro huesped se marcha no es un solape.
     */
    fun overlaps(
        firstCheckIn: LocalDate,
        firstCheckOut: LocalDate,
        secondCheckIn: LocalDate,
        secondCheckOut: LocalDate
    ): Boolean = firstCheckIn < secondCheckOut && secondCheckIn < firstCheckOut

    /**
     * Valida los datos de una reserva y devuelve la lista de errores encontrados.
     * Una lista vacia significa que la reserva es valida.
     */
    fun validate(
        guestId: Long?,
        roomId: Long?,
        checkIn: LocalDate?,
        checkOut: LocalDate?,
        guests: Int,
        roomCapacity: Int
    ): List<String> {
        val errors = mutableListOf<String>()
        if (guestId == null) errors += "Selecciona un huesped."
        if (roomId == null) errors += "Selecciona una habitacion."
        if (checkIn == null || checkOut == null) {
            errors += "Indica las fechas de entrada y salida."
        } else if (!checkOut.isAfter(checkIn)) {
            errors += "La fecha de salida debe ser posterior a la de entrada."
        }
        if (guests < 1) errors += "Debe haber al menos un huesped."
        if (roomId != null && guests > roomCapacity) {
            errors += "La habitacion admite como maximo $roomCapacity huesped(es)."
        }
        return errors
    }
}
