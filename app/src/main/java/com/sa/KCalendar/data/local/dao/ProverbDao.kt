package com.sa.kcalendar.data.local.dao

import androidx.room.*
import com.sa.kcalendar.data.local.entity.ProverbEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProverbDao {
    @Query("SELECT * FROM proverbs")
    fun getAllProverbs(): Flow<List<ProverbEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProverbs(proverbs: List<ProverbEntity>)

    @Query("SELECT * FROM proverbs ORDER BY RANDOM() LIMIT 1")
    fun getRandomProverb(): Flow<ProverbEntity?>

    @Query("DELETE FROM proverbs")
    suspend fun deleteAllProverbs()
}
