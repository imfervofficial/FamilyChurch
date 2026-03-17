package com.familychurch.app.data

data class DevotionalPlan(
    val id: String = "",
    val title: String = "",
    val details: String = "",
    val imageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String = "",
    val days: List<DevotionalDay> = emptyList(),
    val hashtags: List<String> = emptyList()
)

data class DevotionalDay(
    val dayNumber: Int = 1,
    val title: String = ""
)
