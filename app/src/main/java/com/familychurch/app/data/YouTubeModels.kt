package com.familychurch.app.data

data class YouTubeVideo(
    val id: String,
    val title: String,
    val thumbnail: String,
    val publishedAt: String
)

data class YouTubeResponse(
    val items: List<YouTubeItem>
)

data class YouTubeItem(
    val id: VideoId,
    val snippet: Snippet
)

data class VideoId(
    val videoId: String
)

data class Snippet(
    val title: String,
    val publishedAt: String,
    val thumbnails: Thumbnails
)

data class Thumbnails(
    val medium: Thumbnail
)

data class Thumbnail(
    val url: String
)