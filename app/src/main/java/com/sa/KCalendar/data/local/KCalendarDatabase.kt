package com.sa.kcalendar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sa.kcalendar.data.local.dao.FestivalDao
import com.sa.kcalendar.data.local.dao.ProverbDao
import com.sa.kcalendar.data.local.entity.FestivalEntity
import com.sa.kcalendar.data.local.entity.ProverbEntity

@Database(entities = [FestivalEntity::class, ProverbEntity::class], version = 3, exportSchema = false)
@TypeConverters(Converters::class)
abstract class KCalendarDatabase : RoomDatabase() {
    abstract fun festivalDao(): FestivalDao
    abstract fun proverbDao(): ProverbDao

    companion object {
        const val DATABASE_NAME = "kcalendar_db"
    }
}
