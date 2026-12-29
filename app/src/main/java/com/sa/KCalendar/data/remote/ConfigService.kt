package com.sa.kcalendar.data.remote

import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.RemoteConfig
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Url

interface ConfigService {
    /**
     * Professional typed requests. 
     * If these fail, Retrofit/Moshi will throw clear exceptions we can catch.
     */
    @GET
    suspend fun getAppConfig(
        @Url url: String,
        @Header("Cache-Control") cacheControl: String = "no-cache, no-store, must-revalidate"
    ): RemoteConfig

    @GET
    suspend fun getExtraFestivals(
        @Url url: String,
        @Header("Cache-Control") cacheControl: String = "no-cache, no-store, must-revalidate"
    ): List<Festival>
    
    /**
     * Fallback raw request for debug or dynamic blocks
     */
    @GET
    suspend fun getRawResponse(@Url url: String): ResponseBody
}
