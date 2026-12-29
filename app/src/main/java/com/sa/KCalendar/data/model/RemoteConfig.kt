package com.sa.kcalendar.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RemoteConfig(
    val lastUpdated: String = "",
    val adminMessage: AdminMessage? = null,
    val broadcastNotification: BroadcastNotification? = null,
    val greetings: List<Greeting> = emptyList(),
    val islamicOverrides: List<IslamicOverride> = emptyList(),
    val knownMonthLengths: Map<String, Int> = emptyMap(),
    val festivals: List<Festival> = emptyList(), // Remote holidays support
    val donateUrl: String = "https://github.com/salone1/jkcalendarapp",
    val feedbackEmail: String = "lonesalis4@gmail.com",
    val adminEmail: String? = null,
    val portfolioUrl: String = "https://sanasofts.salone.workers.dev"
)

@JsonClass(generateAdapter = true)
data class BroadcastNotification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val timestamp: String = "",
    val isLive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AdminMessage(
    val message: String = "",
    val startDate: String = "",
    val endDate: String = ""
)

@JsonClass(generateAdapter = true)
data class Greeting(
    val title: String = "",
    val text: String = "",
    val date: String = ""
)

@JsonClass(generateAdapter = true)
data class IslamicOverride(
    val gregorianDate: String = "",
    val hijriYear: Int = 0,
    val hijriMonth: Int = 0,
    val hijriDay: Int = 0
)
