package com.statswrap.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONObject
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
            val obj = JSONObject(json)
            val id = if (obj.has("id") && !obj.isNull("id")) obj.getString("id") else UUID.randomUUID().toString()
            val categoryId = obj.getString("categoryId")
            val value = obj.getDouble("value")
            val timestamp = obj.getLong("timestamp")
            val note = if (obj.has("note") && !obj.isNull("note")) obj.getString("note") else null
            val unit = if (obj.has("unit") && !obj.isNull("unit")) obj.getString("unit") else ""
            return LogEntry(
                id = id,
                categoryId = categoryId,
                value = value,
                timestamp = timestamp,
                note = note,
                unit = unit
            )
        }

        fun toJson(logEntry: LogEntry): String {
            val obj = JSONObject()
            obj.put("id", logEntry.id)
            obj.put("categoryId", logEntry.categoryId)
            obj.put("value", logEntry.value)
            obj.put("timestamp", logEntry.timestamp)
            if (logEntry.note != null) {
                obj.put("note", logEntry.note)
            } else {
                obj.put("note", JSONObject.NULL)
            }
            obj.put("unit", logEntry.unit)
            return obj.toString()
        }
    }
}