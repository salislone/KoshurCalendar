package com.sa.kcalendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "proverbs")
data class ProverbEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val kashmiriText: String,
    val transliteration: String,
    val meaning: String
)
