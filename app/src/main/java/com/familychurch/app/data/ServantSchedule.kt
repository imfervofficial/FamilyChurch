package com.familychurch.app.data

import com.google.firebase.Timestamp

data class ServantSchedule(
    var id: String = "",
    var date: Timestamp = Timestamp.now(),
    var time: String = "",
    var eventType: String = "",
    var assignments: List<ServantAssignment> = emptyList(),
    var createdBy: String = "",
    var createdAt: Timestamp = Timestamp.now(),
    var status: String = "ongoing" // "ongoing", "done"
) {
    constructor() : this("", Timestamp.now(), "", "", emptyList(), "", Timestamp.now(), "ongoing")
}

data class ServantAssignment(
    var userId: String = "",
    var userName: String = "",
    var role: String = "",
    var instrument: String? = null,
    var status: String = "pending", // "pending", "confirmed", "declined"
    var declineReason: String? = null
) {
    constructor() : this("", "", "", null, "pending", null)
}

enum class EventType(val displayName: String) {
    PRAYER_MEETING("Prayer Meeting"),
    OVERFLOW("Overflow"),
    SUNDAY_SERVICE("Sunday Service"),
    OVERNIGHT_PRAYER("Overnight Prayer Meeting");
    
    companion object {
        fun fromString(value: String?): EventType? {
            return values().find { it.name == value || it.displayName == value }
        }
    }
}

enum class ServantRole(val displayName: String) {
    SONG_LEADER("Song Leader"),
    BACKUP_SINGER("Backup Singer"),
    NONE("None");
    
    companion object {
        fun fromString(value: String?): ServantRole? {
            return values().find { it.name == value || it.displayName == value }
        }
    }
}

enum class Instrument(val displayName: String) {
    KEYBOARDIST("Keyboardist"),
    BASSIST("Bassist"),
    ACOUSTIC_GUITAR("Acoustic Guitar"),
    ELECTRIC_GUITAR("Electric Guitar"),
    DRUMMER("Drummer");
    
    companion object {
        fun fromString(value: String?): Instrument? {
            return values().find { it.name == value || it.displayName == value }
        }
    }
}
