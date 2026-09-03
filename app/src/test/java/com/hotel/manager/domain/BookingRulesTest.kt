package com.hotel.manager.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BookingRulesTest {

    private fun date(day: Int) = LocalDate.of(2026, 3, day)

    @Test
    fun `nights cuenta las noches entre entrada y salida`() {
        assertEquals(3L, BookingRules.nights(date(10), date(13)))
    }

    @Test
    fun `nights nunca es negativo`() {
        assertEquals(0L, BookingRules.nights(date(13), date(10)))
    }

    @Test
    fun `total multiplica precio por noches y redondea a dos decimales`() {
        assertEquals(275.55, BookingRules.total(91.85, date(10), date(13)), 0.001)
    }

    @Test
    fun `estancias que comparten noches se solapan`() {
        assertTrue(BookingRules.overlaps(date(10), date(15), date(14), date(18)))
    }

    @Test
    fun `una salida y una entrada el mismo dia no se solapan`() {
        assertFalse(BookingRules.overlaps(date(10), date(14), date(14), date(18)))
    }

    @Test
    fun `una estancia contenida en otra se solapa`() {
        assertTrue(BookingRules.overlaps(date(10), date(20), date(12), date(14)))
    }

    @Test
    fun `validate acepta una reserva correcta`() {
        val errors = BookingRules.validate(
            guestId = 1L,
            roomId = 2L,
            checkIn = date(10),
            checkOut = date(12),
            guests = 2,
            roomCapacity = 2
        )
        assertTrue(errors.toString(), errors.isEmpty())
    }

    @Test
    fun `validate rechaza salida anterior o igual a la entrada`() {
        val errors = BookingRules.validate(1L, 2L, date(12), date(12), 1, 2)
        assertEquals(1, errors.size)
        assertTrue(errors.first().contains("posterior"))
    }

    @Test
    fun `validate rechaza mas huespedes que la capacidad`() {
        val errors = BookingRules.validate(1L, 2L, date(10), date(12), 5, 2)
        assertEquals(1, errors.size)
        assertTrue(errors.first().contains("maximo"))
    }

    @Test
    fun `validate acumula todos los errores`() {
        val errors = BookingRules.validate(null, null, null, null, 0, 0)
        assertEquals(4, errors.size)
    }

    @Test
    fun `blocksRoom solo para reservas vigentes`() {
        assertTrue(BookingStatus.CONFIRMED.blocksRoom)
        assertTrue(BookingStatus.CHECKED_IN.blocksRoom)
        assertFalse(BookingStatus.CHECKED_OUT.blocksRoom)
        assertFalse(BookingStatus.CANCELLED.blocksRoom)
    }
}
