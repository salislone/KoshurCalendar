package com.sa.kcalendar.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RemoteConfig(
    val lastUpdated: String = "",
    val adminMessage: AdminMessage? = null,
    val greetings: List<Greeting> = emptyList(),
    val islamicOverrides: List<IslamicOverride> = emptyList(),
    val knownMonthLengths: Map<String, Int> = emptyMap(),
    val festivals: List<Festival> = emptyList(), // Support for remote holidays
    val donateUrl: String = "https://github.com/salone1/jkcalendarapp",
    val feedbackEmail: String = "lonesalis4@gmail.com",
    val adminEmail: String? = null,
    val portfolioUrl: String = "https://github.com/salone1"
)

@JsonClass(generateAdapter = true)
data class AdminMessage(
    val message: String,
    val startDate: String,
    val endDate: String
)

@JsonClass(generateAdapter = true)
data class Greeting(
    val title: String,
    val text: String,
    val date: String
)

@JsonClass(generateAdapter = true)
data class IslamicOverride(
    val gregorianDate: String,
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int
)
