package com.familychurch.app.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface YouTubeChannelApi {
    @GET("channels")
    suspend fun getChannelByHandle(
        @Query("part") part: String = "id",
        @Query("forHandle") handle: String,
        @Query("key") apiKey: String
    ): ChannelApiResponse
}

data class ChannelApiResponse(
    val items: List<ChannelApiItem>
)

data class ChannelApiItem(
    val id: String
)

class ChannelHelper {
    private val api = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/youtube/v3/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(YouTubeChannelApi::class.java)

    suspend fun getChannelId(handle: String, apiKey: String): String? {
        return try {
            val response = api.getChannelByHandle(handle = handle, apiKey = apiKey)
            response.items.firstOrNull()?.id
        } catch (e: Exception) {
            null
        }
    }
}