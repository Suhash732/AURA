package com.aura.ai.notifications

data class NotificationPayload(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val priority: String,
    val channel: String
)
