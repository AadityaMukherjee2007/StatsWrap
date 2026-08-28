package com.statswrap.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONObject
import java.util.UUID

@Entity(
    tableName = "log_entries",
    indices = [
        // Composite index covering the most common access pattern:
        // "all logs for category X, ordered by time desc" (getByCategory,
        // streak calculation, range queries scoped to one category).
        Index(value = ["categoryId", "timestamp"]),
        // Standalone timestamp index for range queries that span all
        // categories (Insights trends, daily-counts heatmap, period cards).
        Index(value = ["timestamp"])
    ]
)
data class LogEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val categoryId: String,
    val value: Double,
    val timestamp: Long, // epoch millis
    val note: String? = null,
    val unit: String = "", // Optional unit display
    val source: String = "manual" // v2 column: manual / quick-tile / future integrations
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
            val source = if (obj.has("source") && !obj.isNull("source")) obj.getString("source") else "manual"
            return LogEntry(
                id = id,
                categoryId = categoryId,
                value = value,
                timestamp = timestamp,
                note = note,
                unit = unit,
                source = source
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
            obj.put("source", logEntry.source)
            return obj.toString()
        }
    }
}