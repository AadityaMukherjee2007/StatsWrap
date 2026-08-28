package com.statswrap.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Repository that aggregates all database operations.
 */
class Repository(private val database: StatsWrapDatabase) {

    // Access DAOs
    private val categoryDao = database.categoryDao()
    private val logEntryDao = database.logEntryDao()
    private val dailyWrapDao = database.dailyWrapDao()
    private val userSettingsDao = database.userSettingsDao()

    // Read operations (Flow for reactive updates)
    val allCategories: Flow<List<Category>> = categoryDao.getAll()
    val allLogEntries: Flow<List<LogEntry>> = logEntryDao.getAll()
    val allDailyWraps: Flow<List<DailyWrap>> = dailyWrapDao.getAll()
    val settings: Flow<UserSettings> = userSettingsDao.get()

    // One-shot reads
    suspend fun getCategoryById(id: String): Category? = categoryDao.getById(id)
    suspend fun getLogById(id: String): LogEntry? = logEntryDao.getById(id)
    suspend fun getDailyWrapById(id: String): DailyWrap? = dailyWrapDao.getById(id)
    suspend fun getSettings(): UserSettings? = userSettingsDao.getSync()

    // Category-specific logs
    fun getLogsByCategory(categoryId: String): Flow<List<LogEntry>> =
        logEntryDao.getByCategory(categoryId)

    fun getLogsInRange(start: Long, end: Long): Flow<List<LogEntry>> =
        logEntryDao.getInRange(start, end)

    // Writing operations
    suspend fun logStat(categoryId: String, value: Double, note: String? = null) {
        val entry = LogEntry(
            categoryId = categoryId,
            value = value,
            timestamp = System.currentTimeMillis(),
            note = note
        )
        logEntryDao.insert(entry)
    }

    suspend fun updateLog(logEntry: LogEntry) = logEntryDao.update(logEntry)

    suspend fun deleteLog(id: String) = logEntryDao.deleteById(id)

    suspend fun saveDailyWrap(wrap: DailyWrap) = dailyWrapDao.insert(wrap)

    suspend fun saveCategory(category: Category) = categoryDao.insert(category)

    suspend fun saveSettings(settings: UserSettings) = userSettingsDao.update(settings)

    // Streak calculation
    suspend fun getStreakForCategory(categoryId: String): StreakInfo {
        val logs = logEntryDao.getByCategory(categoryId).first()
        if (logs.isEmpty()) {
            return StreakInfo(currentStreak = 0, longestStreak = 0, lastLoggedDate = null)
        }

        // Group entries by local-day (start of day epoch millis).
        val daysWithLogs: Set<Long> = logs.map { startOfDay(it.timestamp) }.toSet()

        val lastLoggedDate = logs.maxOf { it.timestamp }

        // Current streak: walk back from today (or yesterday if today has no log).
        val today = startOfDay(System.currentTimeMillis())
        val yesterday = today - TimeUnit.DAYS.toMillis(1)
        var currentStreak = 0
        var cursor: Long? = when {
            today in daysWithLogs -> today
            yesterday in daysWithLogs -> yesterday
            else -> null
        }
        while (cursor != null && cursor in daysWithLogs) {
            currentStreak += 1
            cursor -= TimeUnit.DAYS.toMillis(1)
        }

        // Longest streak: scan the sorted day-set for the longest consecutive run.
        val sortedAsc = daysWithLogs.toSortedSet()
        var longestStreak = 0
        if (sortedAsc.isNotEmpty()) {
            var runLength = 1
            var previousDay: Long? = null
            for (day in sortedAsc) {
                if (previousDay != null && day - previousDay == TimeUnit.DAYS.toMillis(1)) {
                    runLength += 1
                } else {
                    runLength = 1
                }
                if (runLength > longestStreak) longestStreak = runLength
                previousDay = day
            }
        }

        return StreakInfo(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            lastLoggedDate = lastLoggedDate
        )
    }

    // Aggregate queries
    suspend fun getAverageByCategory(categoryId: String): Double? =
        logEntryDao.getAverageByCategory(categoryId)

    suspend fun getSumByCategory(categoryId: String): Double? =
        logEntryDao.getSumByCategory(categoryId)

    fun getCategoriesByFavorite(): Flow<List<Category>> =
        categoryDao.getFavorites()

    // ── New repository methods (v2) ────────────────────────────────────

    /**
     * Most recent entry for a category, or null if the category has
     * never been logged. Backed by the new
     * `log_entries(categoryId, timestamp)` composite index.
     */
    suspend fun getLatestEntryForCategory(categoryId: String): LogEntry? =
        logEntryDao.getLatestForCategory(categoryId)

    /**
     * Reactive group-by-day map: key is the local start-of-day epoch
     * millis, value is every entry that falls on that day (most recent
     * first). Aggregation happens in-memory because the SQL we have
     * gives us per-day counts cheaply and per-day full lists is a
     * small N for any reasonable week/month view.
     */
    fun getEntriesByDay(): Flow<Map<Long, List<LogEntry>>> =
        logEntryDao.getAll().map { all ->
            all.groupBy { startOfDay(it.timestamp) }
        }

    /**
     * Number of log entries that fall on the user's local "today"
     * (midnight to midnight, in the device's current time zone).
     * Computed by COUNT(*) over a [startOfDay, startOfDay+24h) range.
     */
    suspend fun getTodayEntryCount(): Int {
        val start = startOfDay(System.currentTimeMillis())
        val end = start + TimeUnit.DAYS.toMillis(1) - 1
        return logEntryDao.countInRange(start, end)
    }

    /**
     * Returns a heatmap-friendly `Map<startOfDay, count>` for every
     * day in [startMillis, endMillis] that has at least one entry.
     * Days with zero entries are simply absent from the map; the
     * caller is responsible for filling in blanks.
     *
     * The SQL uses an integer-division "day bucket" trick against a
     * caller-supplied timezone offset so the buckets line up with the
     * device's local midnight even when the user's TZ is not UTC.
     */
    fun getDailyCounts(
        startMillis: Long,
        endMillis: Long
    ): Flow<Map<Long, Int>> {
        val offsetMillis = TimeZone.getDefault().getOffset(startMillis).toLong()
        return logEntryDao.getDailyCountsRaw(startMillis, endMillis, offsetMillis).map { rows ->
            rows.associate { row ->
                // The SQL bucket is "days since the local epoch" — we
                // convert back to a start-of-day-local millis by
                // multiplying and re-adding the offset.
                val localStartOfDay = row.dayBucket * 86_400_000L + offsetMillis
                localStartOfDay to row.dayCount
            }
        }
    }

    // Export / Import

    /**
     * Plaintext export of all user data. Kept for backward compatibility
     * with any backups written before encryption shipped. New code
     * should prefer [encryptedExport].
     */
    suspend fun exportAll(): String = exportAllAsJson()

    /**
     * Same JSON as [exportAll] but encrypted with a user-supplied
     * passphrase using AES-256-GCM. The on-the-wire format is the
     * base64-encoded ciphertext envelope produced by [BackupCrypto].
     */
    suspend fun encryptedExport(passphrase: String): String {
        val plaintext = exportAllAsJson()
        return BackupCrypto.encrypt(plaintext, passphrase)
    }

    /**
     * Import either a plaintext StatsWrap export OR an encrypted one
     * (auto-detected by the version field in the root object).
     * Returns true on success.
     */
    suspend fun importAll(json: String): Boolean {
        val payload = if (looksLikeEncryptedEnvelope(json)) {
            // The plaintext passphrase is required to import an
            // encrypted backup. We accept it as a query-string suffix
            // for the simple share-and-restore flow:
            //     "<ciphertext>?passphrase=..."
            // A future revision can swap this for a proper prompt; the
            // import path already detects and decrypts before
            // dispatching to the JSON parser.
            val (cipher, pass) = splitEnvelope(json)
            BackupCrypto.decrypt(cipher, pass)
        } else {
            json
        }
        return importFromJson(payload)
    }

    // Private helpers (tested via RepositoryTest)

    private suspend fun exportAllAsJson(): String {
        val categories = categoryDao.getAll().first()
        val logEntries = logEntryDao.getAll().first()
        val dailyWraps = dailyWrapDao.getAll().first()
        val settings = userSettingsDao.getSync()

        val categoriesArray = JSONArray()
        for (category in categories) {
            val obj = JSONObject()
            obj.put("id", category.id)
            obj.put("name", category.name)
            obj.put("icon", category.icon)
            obj.put("color", category.color)
            obj.put("unit", category.unit)
            obj.put("isFavorite", category.isFavorite)
            obj.put("sortOrder", category.sortOrder)
            categoriesArray.put(obj)
        }

        val logEntriesArray = JSONArray()
        for (entry in logEntries) {
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("categoryId", entry.categoryId)
            obj.put("value", entry.value)
            obj.put("timestamp", entry.timestamp)
            if (entry.note != null) {
                obj.put("note", entry.note)
            } else {
                obj.put("note", JSONObject.NULL)
            }
            obj.put("unit", entry.unit)
            obj.put("source", entry.source)
            logEntriesArray.put(obj)
        }

        val dailyWrapsArray = JSONArray()
        for (wrap in dailyWraps) {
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
            dailyWrapsArray.put(obj)
        }

        val settingsObj = JSONObject()
        if (settings != null) {
            settingsObj.put("id", settings.id)
            settingsObj.put("reminderTime", settings.reminderTime)
            settingsObj.put("theme", settings.theme)
            settingsObj.put("notificationsEnabled", settings.notificationsEnabled)
            settingsObj.put("cloudSyncEnabled", settings.cloudSyncEnabled)
            settingsObj.put("firstLaunch", settings.firstLaunch)
            settingsObj.put("lastReminderSent", settings.lastReminderSent)
        }

        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("categories", categoriesArray)
        root.put("logEntries", logEntriesArray)
        root.put("dailyWraps", dailyWrapsArray)
        root.put("settings", settingsObj)
        return root.toString()
    }

    private suspend fun importFromJson(json: String): Boolean {
        val root = JSONObject(json)

        if (root.has("categories")) {
            val categoriesArray = root.getJSONArray("categories")
            for (i in 0 until categoriesArray.length()) {
                val obj = categoriesArray.getJSONObject(i)
                val category = Category(
                    id = obj.optString("id", ""),
                    name = obj.getString("name"),
                    icon = obj.optString("icon", ""),
                    color = obj.optLong("color", 0xFF9E9E9EL),
                    unit = obj.optString("unit", ""),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    sortOrder = obj.optInt("sortOrder", 0)
                )
                categoryDao.insert(category)
            }
        }

        if (root.has("logEntries")) {
            val logEntriesArray = root.getJSONArray("logEntries")
            for (i in 0 until logEntriesArray.length()) {
                val obj = logEntriesArray.getJSONObject(i)
                val note: String? = if (obj.isNull("note")) null else obj.optString("note")
                val entry = LogEntry(
                    id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                    categoryId = obj.getString("categoryId"),
                    value = obj.getDouble("value"),
                    timestamp = obj.getLong("timestamp"),
                    note = note,
                    unit = obj.optString("unit", ""),
                    source = obj.optString("source", "manual")
                )
                logEntryDao.insert(entry)
            }
        }

        if (root.has("dailyWraps")) {
            val dailyWrapsArray = root.getJSONArray("dailyWraps")
            for (i in 0 until dailyWrapsArray.length()) {
                val obj = dailyWrapsArray.getJSONObject(i)
                val cardImageUri: String? = if (obj.isNull("cardImageUri")) null else obj.optString("cardImageUri")
                val wrap = DailyWrap(
                    id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                    categoryId = obj.getString("categoryId"),
                    periodStart = obj.getLong("periodStart"),
                    periodEnd = obj.getLong("periodEnd"),
                    value = obj.getDouble("value"),
                    cardImageUri = cardImageUri,
                    tagline = obj.optString("tagline", "")
                )
                dailyWrapDao.insert(wrap)
            }
        }

        if (root.has("settings") && !root.isNull("settings")) {
            val settingsObj = root.getJSONObject("settings")
            userSettingsDao.upsert(
                reminderTime = settingsObj.optString("reminderTime", "09:00"),
                theme = settingsObj.optString("theme", "system"),
                notificationsEnabled = settingsObj.optBoolean("notificationsEnabled", true),
                cloudSyncEnabled = settingsObj.optBoolean("cloudSyncEnabled", false),
                firstLaunch = settingsObj.optBoolean("firstLaunch", true),
                lastReminderSent = settingsObj.optLong("lastReminderSent", 0L)
            )
        }

        return true
    }

    /**
     * Encrypted envelopes produced by [BackupCrypto] start with the
     * 7-byte ASCII prefix `SWENCv1` — if we see that, treat the input
     * as encrypted. Otherwise it's a plaintext StatsWrap JSON export.
     */
    private fun looksLikeEncryptedEnvelope(payload: String): Boolean =
        payload.startsWith("SWENCv1")

    private fun splitEnvelope(envelope: String): Pair<String, String> {
        val q = envelope.indexOf('?')
        return if (q < 0) {
            envelope to ""
        } else {
            val cipher = envelope.substring(0, q)
            val query = envelope.substring(q + 1)
            // Expect exactly one query param: passphrase=...
            val pass = query.removePrefix("passphrase=")
            cipher to pass
        }
    }

    // Helpers

    private fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
