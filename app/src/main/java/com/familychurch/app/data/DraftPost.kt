package com.familychurch.app.data

import kotlinx.serialization.Serializable

@Serializable
data class DraftPost(
    val id: String = "",
    val content: String = "",
    val type: String = "DEVOTION",
    val imageUri: String? = null,
    val authorId: String = "",
    val authorName: String = "",
    val authorImage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)