package com.familychurch.app.data

import com.google.firebase.Timestamp

data class ServantRequest(
    var id: String = "",
    var userId: String = "",
    var userName: String = "",
    var userEmail: String = "",
    var message: String = "",
    var status: String = "pending", // "pending", "approved", "rejected"
    var createdAt: Timestamp = Timestamp.now(),
    var reviewedBy: String? = null,
    var reviewedAt: Timestamp? = null
) {
    constructor() : this("", "", "", "", "", "pending", Timestamp.now(), null, null)
}
