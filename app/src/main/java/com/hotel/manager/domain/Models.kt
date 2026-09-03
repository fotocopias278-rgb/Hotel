package com.hotel.manager.domain

/** Tipos de habitacion que ofrece el hotel. */
enum class RoomType(val label: String, val defaultCapacity: Int) {
    SINGLE("Individual", 1),
    DOUBLE("Doble", 2),
    TWIN("Twin", 2),
    TRIPLE("Triple", 3),
    SUITE("Suite", 4)
}

/** Estado operativo de una habitacion. */
enum class RoomStatus(val label: String) {
    AVAILABLE("Disponible"),
    OCCUPIED("Ocupada"),
    CLEANING("Limpieza"),
    MAINTENANCE("Mantenimiento")
}

/** Ciclo de vida de una reserva. */
enum class BookingStatus(val label: String) {
    CONFIRMED("Confirmada"),
    CHECKED_IN("Check-in"),
    CHECKED_OUT("Check-out"),
    CANCELLED("Cancelada");

    /** Una reserva bloquea la habitacion solo mientras esta vigente. */
    val blocksRoom: Boolean
        get() = this == CONFIRMED || this == CHECKED_IN
}
