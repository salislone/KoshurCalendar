package com.sa.kcalendar.data.model

data class KashmiriDate(
    val day: Int,
    val monthName: String,
    val year: Int,
    val tithi: String? = null,
    val paksha: String? = null // Zoon Pachh (Shukla) or Gatta Pachh (Krishna)
)
