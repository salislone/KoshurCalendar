package com.sa.kcalendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sa.kcalendar.data.model.FestivalType

@Entity(tableName = "festivals")
data class FestivalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val gregorianDate: String? = null,
    val hijriDate: String? = null,
    val hijriMonth: Int? = null,
    val hijriDay: Int? = null,
    val description: String,
    val festivalType: FestivalType
)
