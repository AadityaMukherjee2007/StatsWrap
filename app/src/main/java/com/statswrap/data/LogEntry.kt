package com.statswrap.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "log_entries",
    indices = [
        androidx.room.Index(value = ["categoryId"]),
        androidx.room.Index(value = ["timestamp"])
    ]
)
data class LogEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val categoryId: String,
    val value: Double,
    val timestamp: Long, // epoch millis
    val note: String? = null,
    val unit: String = "" // Optional unit display
) {
    companion object {
        fun fromJson(json: String): LogEntry {
            // TODO: Implement JSON parsing
            return LogEntry(categoryId = "", value = 0.0, timestamp = 0L)
        }

        fun toJson(logEntry: LogEntry): String {
            // TODO: Implement JSON serialization
            return "{}"
        }
    }
}