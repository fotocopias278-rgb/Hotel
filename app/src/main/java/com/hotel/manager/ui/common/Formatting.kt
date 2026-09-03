package com.hotel.manager.ui.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("es", "ES"))
private val shortDayFormatter = DateTimeFormatter.ofPattern("dd/MM", Locale("es", "ES"))

fun LocalDate.formatLong(): String = format(dayFormatter)

fun LocalDate.formatShort(): String = format(shortDayFormatter)

fun Double.formatMoney(): String = String.format(Locale("es", "ES"), "%,.2f EUR", this)
