package com.sa.kcalendar.data.local.dao

import androidx.room.*
import com.sa.kcalendar.data.local.entity.FestivalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FestivalDao {
    @Query("SELECT * FROM festivals ORDER BY gregorianDate ASC")
    fun getAllFestivals(): Flow<List<FestivalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFestivals(festivals: List<FestivalEntity>)

    @Query("SELECT * FROM festivals WHERE gregorianDate = :date")
    suspend fun getFestivalsByDate(date: String): List<FestivalEntity>

    @Query("DELETE FROM festivals")
    suspend fun deleteAllFestivals()
}
