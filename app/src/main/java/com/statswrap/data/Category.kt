package com.statswrap.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Category of a stat that users can log. Predefined in [Companion] with
 * colors and units; users can also create their own.
 */
@Entity(
    tableName = "categories",
    indices = [
        // Composite index covering the favorites query
        // (WHERE isFavorite = 1 ORDER BY sortOrder ASC). Putting isFavorite
        // first lets Room seek directly to the favorite cluster; sortOrder
        // then avoids an in-memory sort.
        Index(value = ["isFavorite", "sortOrder"]),
        // Also keep sortOrder indexable for the all-categories query
        // (ORDER BY sortOrder ASC) so both list and favorites are O(log n).
        Index(value = ["sortOrder"])
    ]
)
data class Category(
    @PrimaryKey val id: String = "",
    val name: String,
    val icon: String, // Material icon name (mapped at UI layer)
    val color: Long, // ARGB color as long
    val unit: String,
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0
) {
    companion object {
        val fitness = Category(
            id = "fitness",
            name = "Fitness",
            icon = "favorite",
            color = 0xFF4CAF50,
            unit = "reps / min",
            sortOrder = 0
        )
        val money = Category(
            id = "money",
            name = "Money",
            icon = "attach_money",
            color = 0xFFFF9800,
            unit = "$",
            sortOrder = 1
        )
        val sleep = Category(
            id = "sleep",
            name = "Sleep",
            icon = "bedtime",
            color = 0xFF9C27B0,
            unit = "hours",
            sortOrder = 2
        )
        val screenTime = Category(
            id = "screen",
            name = "Screen Time",
            icon = "screen_portrait",
            color = 0xFF2196F3,
            unit = "minutes",
            sortOrder = 3
        )
        val mood = Category(
            id = "mood",
            name = "Mood",
            icon = "sentiment_satisfied",
            color = 0xFFFFEB3B,
            unit = "1-10 scale",
            sortOrder = 4
        )
        val reading = Category(
            id = "reading",
            name = "Reading",
            icon = "book",
            color = 0xFF8BC34A,
            unit = "pages / min",
            sortOrder = 5
        )
        val water = Category(
            id = "water",
            name = "Water",
            icon = "local_drink",
            color = 0xFF03A9F4,
            unit = "glasses",
            sortOrder = 6
        )
        val steps = Category(
            id = "steps",
            name = "Steps",
            icon = "directions_walk",
            color = 0xFF00BCD4,
            unit = "steps",
            sortOrder = 7
        )

        val defaults: List<Category> = listOf(
            fitness, money, sleep, screenTime, mood, reading, water, steps
        )

        fun fromId(id: String): Category = defaults.find { it.id == id } ?: fitness
    }
}