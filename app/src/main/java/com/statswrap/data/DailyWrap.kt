package com.statswrap.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a generated "wrap" card for a category over a time period.
 */
@Entity(tableName = "daily_wraps")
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
            // TODO: Implement
            return DailyWrap(categoryId = "", periodStart = 0L, periodEnd = 0L, value = 0.0)
        }

        fun toJson(wrap: DailyWrap): String {
            // TODO: Implement
            return "{}"
        }
    }
}