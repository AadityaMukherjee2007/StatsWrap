package com.statswrap.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONObject

/**
 * Represents a generated "wrap" card for a category over a time period.
 */
@Entity(
    tableName = "daily_wraps",
    indices = [
        // Composite index on the period range columns. The most common
        // access pattern is "give me every wrap whose period overlaps
        // [start, end]" — used by Insights trends and the cards gallery
        // when the user filters by week/month. Room can use this index
        // for the BETWEEN predicate on periodStart.
        Index(value = ["periodStart", "periodEnd"]),
        Index(value = ["categoryId", "periodStart"])
    ]
)
data class DailyWrap(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val categoryId: String,
    val periodStart: Long, // epoch millis start of period
    val periodEnd: Long, // epoch millis end of period
    val value: Double, // the main stat value (sum or avg)
    val cardImageUri: String? = null, // URI to the generated bitmap
    val tagline: String = "" // motivational tagline to show on card
) {
    companion object {
        fun fromJson(json: String): DailyWrap {
            val obj = JSONObject(json)
            val id = if (obj.has("id") && !obj.isNull("id")) obj.getString("id") else java.util.UUID.randomUUID().toString()
            val categoryId = obj.getString("categoryId")
            val periodStart = obj.getLong("periodStart")
            val periodEnd = obj.getLong("periodEnd")
            val value = obj.getDouble("value")
            val cardImageUri = if (obj.has("cardImageUri") && !obj.isNull("cardImageUri")) obj.getString("cardImageUri") else null
            val tagline = if (obj.has("tagline") && !obj.isNull("tagline")) obj.getString("tagline") else ""
            return DailyWrap(
                id = id,
                categoryId = categoryId,
                periodStart = periodStart,
                periodEnd = periodEnd,
                value = value,
                cardImageUri = cardImageUri,
                tagline = tagline
            )
        }

        fun toJson(wrap: DailyWrap): String {
            val obj = JSONObject()
            obj.put("id", wrap.id)
            obj.put("categoryId", wrap.categoryId)
            obj.put("periodStart", wrap.periodStart)
            obj.put("periodEnd", wrap.periodEnd)
            obj.put("value", wrap.value)
            if (wrap.cardImageUri != null) {
                obj.put("cardImageUri", wrap.cardImageUri)
            } else {
                obj.put("cardImageUri", JSONObject.NULL)
            }
            obj.put("tagline", wrap.tagline)
            return obj.toString()
        }
    }
}