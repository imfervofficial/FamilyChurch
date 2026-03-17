package com.familychurch.app.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class YouTubeRepository {
    private val api = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/youtube/v3/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(YouTubeApiService::class.java)

    suspend fun getChannelVideos(channelId: String, apiKey: String): List<YouTubeVideo> {
        return try {
            val response = api.getChannelVideos(channelId = channelId, apiKey = apiKey)
            response.items.map { item ->
                YouTubeVideo(
                    id = item.id.videoId,
                    title = item.snippet.title,
                    thumbnail = item.snippet.thumbnails.medium.url,
                    publishedAt = item.snippet.publishedAt
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}