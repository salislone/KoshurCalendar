package com.sa.kcalendar.data.local

import androidx.room.TypeConverter
import com.sa.kcalendar.data.model.FestivalType

class Converters {
    @TypeConverter
    fun fromFestivalType(value: FestivalType): String {
        return value.name
    }

    @TypeConverter
    fun toFestivalType(value: String): FestivalType {
        return try {
            FestivalType.valueOf(value)
        } catch (e: Exception) {
            FestivalType.LOCAL // Default for unknown/old types like "PUBLIC"
        }
    }
}
