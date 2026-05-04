package com.sa.kcalendar.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Url

interface ConfigService {
    @GET
    suspend fun getConfig(
        @Url url: String,
        @Header("Cache-Control") cacheControl: String = "no-cache, no-store, must-revalidate",
        @Header("Pragma") pragma: String = "no-cache",
        @Header("Expires") expires: String = "0"
    ): ResponseBody

    companion object {
        const val DEFAULT_CONFIG_URL = "https://raw.githubusercontent.com/salone1/JKCalendarApp/main/config.json"
    }
}
