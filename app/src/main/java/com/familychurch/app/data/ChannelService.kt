package com.example.worshiply.data

import retrofit2.http.GET
import retrofit2.http.Query

// Add this to YouTubeApiService
interface YouTubeChannelService {
    @GET("channels")
    suspend fun getChannelByHandle(
        @Query("part") part: String = "id",
        @Query("forHandle") handle: String,
        @Query("key") apiKey: String
    ): ChannelResponse
}

data class ChannelResponse(
    val items: List<ChannelItem>
)

data class ChannelItem(
    val id: String
)