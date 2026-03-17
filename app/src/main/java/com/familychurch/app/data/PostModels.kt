package com.familychurch.app.data

import androidx.compose.runtime.Stable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

@Stable
data class FirebasePost(
    @DocumentId
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorImage: String = "",
    val content: String = "",
    val imageUrl: String? = null,
    val type: String = "DEVOTION", // ANNOUNCEMENT, DEVOTION, PRAYER_REQUEST, VERSE, EVENT
    @get:PropertyName("likes") @set:PropertyName("likes")
    var likes: List<String> = emptyList(), // List of user IDs who liked
    @get:PropertyName("savedBy") @set:PropertyName("savedBy")
    var savedBy: List<String> = emptyList(), // List of user IDs who saved this post
    @get:PropertyName("comments") @set:PropertyName("comments")
    var comments: List<FirebaseComment> = emptyList(),
    val timestamp: Timestamp = Timestamp.now(),
    val isActive: Boolean = true
) {
    // No-arg constructor required by Firestore
    constructor() : this(
        id = "",
        authorId = "",
        authorName = "",
        authorImage = "",
        content = "",
        imageUrl = null,
        type = "DEVOTION",
        likes = emptyList(),
        savedBy = emptyList(),
        comments = emptyList(),
        timestamp = Timestamp.now(),
        isActive = true
    )
}

@Stable
data class FirebaseComment(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorImage: String = "",
    val content: String = "",
    val timestamp: Timestamp = Timestamp.now()
) {
    // No-arg constructor required by Firestore
    constructor() : this(
        id = "",
        authorId = "",
        authorName = "",
        authorImage = "",
        content = "",
        timestamp = Timestamp.now()
    )
}

@Stable
data class CreatePostRequest(
    val content: String,
    val imageUrl: String? = null,
    val type: String,
    val authorName: String? = null,
    val authorImage: String? = null
)