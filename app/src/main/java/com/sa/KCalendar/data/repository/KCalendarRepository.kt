package com.sa.kcalendar.data.repository

import com.sa.kcalendar.data.local.dao.FestivalDao
import com.sa.kcalendar.data.local.dao.ProverbDao
import com.sa.kcalendar.data.local.entity.FestivalEntity
import com.sa.kcalendar.data.local.entity.ProverbEntity
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.Proverb
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KCalendarRepository(
    private val festivalDao: FestivalDao,
    private val proverbDao: ProverbDao
) {

    fun getAllFestivals(): Flow<List<Festival>> = festivalDao.getAllFestivals().map { entities ->
        entities.map { it.toDomainModel() }
    }

    fun getRandomProverb(): Flow<Proverb?> = proverbDao.getRandomProverb().map { entity ->
        entity?.toDomainModel()
    }

    suspend fun insertFestivals(festivals: List<Festival>) {
        festivalDao.insertFestivals(festivals.map { it.toEntity() })
    }

    suspend fun insertProverbs(proverbs: List<Proverb>) {
        proverbDao.insertProverbs(proverbs.map { it.toEntity() })
    }

    private fun FestivalEntity.toDomainModel() = Festival(
        id = id,
        name = name,
        gregorianDate = gregorianDate,
        hijriDate = hijriDate,
        hijriMonth = hijriMonth,
        hijriDay = hijriDay,
        description = description,
        festivalType = festivalType
    )

    private fun Festival.toEntity() = FestivalEntity(
        id = id,
        name = name,
        gregorianDate = gregorianDate,
        hijriDate = hijriDate,
        hijriMonth = hijriMonth,
        hijriDay = hijriDay,
        description = description,
        festivalType = festivalType
    )

    private fun ProverbEntity.toDomainModel() = Proverb(
        id = id,
        kashmiriText = kashmiriText,
        transliteration = transliteration,
        meaning = meaning
    )

    private fun Proverb.toEntity() = ProverbEntity(
        id = id,
        kashmiriText = kashmiriText,
        transliteration = transliteration,
        meaning = meaning
    )
}
