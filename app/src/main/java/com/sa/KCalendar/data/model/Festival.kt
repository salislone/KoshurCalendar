package com.sa.kcalendar.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Festival(
    val id: Int = 0,
    val name: String = "",
    val gregorianDate: String? = null, // Supports YYYY-MM-DD (absolute) or MM-DD (repeating)
    val hijriDate: String? = null,     // Supports YYYY-MM-DD Hijri
    val hijriMonth: Int? = null,
    val hijriDay: Int? = null,
    val description: String = "",
    val festivalType: FestivalType = FestivalType.LOCAL
)

enum class FestivalType {
    ANNEXURE_A, // Scope 1: UT Wide Public Holidays
    ANNEXURE_B, // Scope 2: Provincial Public Holidays
    ANNEXURE_C, // Scope 3: District Specific Holidays
    ANNEXURE_D, // Scope 4: Restricted Holidays
    LOCAL       // Other local festivals
}
