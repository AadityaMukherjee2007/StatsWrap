package com.statswrap.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Unit tests for the Repository's pure-data logic. We use hand-rolled
 * in-memory DAOs (see [FakeStatsWrapDatabase]) instead of driving Room,
 * because these tests target Repository's business rules — streak
 * calculation, JSON shape, import round-trip — none of which require
 * SQLite. Anything that needs the SQL layer is covered by Room's own
 * tests.
 */
class RepositoryTest {

    // ── getStreakForCategory ─────────────────────────────────────────

    @Test
    fun streak_emptyForCategory_returnsZeros() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val s = repo.getStreakForCategory("fitness")
        assertEquals(0, s.currentStreak)
        assertEquals(0, s.longestStreak)
        assertNull(s.lastLoggedDate)
    }

    @Test
    fun streak_singleLogToday_countsAsOne() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val now = System.currentTimeMillis()
        db.fakeLogEntryDao.insert(entry("fitness", 5.0, now))
        val s = repo.getStreakForCategory("fitness")
        assertEquals(1, s.currentStreak)
        assertEquals(1, s.longestStreak)
        assertEquals(now, s.lastLoggedDate)
    }

    @Test
    fun streak_consecutiveDays_currentStreakMatchesRun() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val today = startOfDay(System.currentTimeMillis())
        // Last 5 days (today and 4 prior) — all consecutive.
        for (i in 0L until 5L) {
            val ts = today - TimeUnit.DAYS.toMillis(i)
            db.fakeLogEntryDao.insert(entry("fitness", (i + 1).toDouble(), ts))
        }
        val s = repo.getStreakForCategory("fitness")
        assertEquals(5, s.currentStreak)
        assertEquals(5, s.longestStreak)
    }

    @Test
    fun streak_gapBreaksRun() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val today = startOfDay(System.currentTimeMillis())
        // 3-day run, then a gap, then 2-day run. Longest should be 3.
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today))
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today - TimeUnit.DAYS.toMillis(1)))
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today - TimeUnit.DAYS.toMillis(2)))
        // gap day
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today - TimeUnit.DAYS.toMillis(4)))
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today - TimeUnit.DAYS.toMillis(5)))
        val s = repo.getStreakForCategory("fitness")
        assertEquals(3, s.currentStreak)
        assertEquals(3, s.longestStreak)
    }

    @Test
    fun streak_onlyYesterday_currentStreakStillCounts() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val today = startOfDay(System.currentTimeMillis())
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today - TimeUnit.DAYS.toMillis(1)))
        val s = repo.getStreakForCategory("fitness")
        // No log today — current streak back-walks from yesterday.
        assertEquals(1, s.currentStreak)
        assertEquals(1, s.longestStreak)
    }

    @Test
    fun streak_multipleLogsSameDay_collapseToOne() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val today = startOfDay(System.currentTimeMillis())
        // 4 logs all on today — still a 1-day streak.
        for (i in 0 until 4) {
            db.fakeLogEntryDao.insert(entry("fitness", (i + 1).toDouble(), today + i * 1000L))
        }
        val s = repo.getStreakForCategory("fitness")
        assertEquals(1, s.currentStreak)
        assertEquals(1, s.longestStreak)
    }

    @Test
    fun streak_isolatedToCategory_othersDoNotCount() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        val today = startOfDay(System.currentTimeMillis())
        // fitness: 2 consecutive days. money: 5 consecutive days.
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today))
        db.fakeLogEntryDao.insert(entry("fitness", 1.0, today - TimeUnit.DAYS.toMillis(1)))
        for (i in 0L until 5L) {
            db.fakeLogEntryDao.insert(entry("money", 1.0, today - TimeUnit.DAYS.toMillis(i)))
        }
        val sFitness = repo.getStreakForCategory("fitness")
        val sMoney = repo.getStreakForCategory("money")
        assertEquals(2, sFitness.currentStreak)
        assertEquals(5, sMoney.currentStreak)
    }

    // ── exportAll / importAll ────────────────────────────────────────

    @Test
    fun exportAll_returnsValidJsonWithExpectedKeys() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        // Seed a few rows.
        db.fakeCategoryDao.insert(Category.fitness)
        db.fakeCategoryDao.insert(Category.money)
        db.fakeLogEntryDao.insert(entry("fitness", 10.0, System.currentTimeMillis(), "bench"))
        db.fakeDailyWrapDao.insert(
            DailyWrap(
                id = UUID.randomUUID().toString(),
                categoryId = "fitness",
                periodStart = 0L,
                periodEnd = 1L,
                value = 42.0,
                tagline = "good week"
            )
        )

        val json = repo.exportAll()
        val root = JSONObject(json)
        assertEquals(2, root.getInt("version"))
        assertTrue(root.has("categories"))
        assertTrue(root.has("logEntries"))
        assertTrue(root.has("dailyWraps"))
        assertTrue(root.has("settings"))
        assertEquals(2, root.getJSONArray("categories").length())
        assertEquals(1, root.getJSONArray("logEntries").length())
        assertEquals(1, root.getJSONArray("dailyWraps").length())
    }

    @Test
    fun importAll_restoresEveryEntity() = runBlocking {
        val sourceDb = FakeStatsWrapDatabase()
        val sourceRepo = Repository(sourceDb)
        sourceDb.fakeCategoryDao.insert(Category.fitness)
        sourceDb.fakeCategoryDao.insert(Category.money)
        val ts = System.currentTimeMillis()
        sourceDb.fakeLogEntryDao.insert(entry("fitness", 7.5, ts, "ran 5k"))
        sourceDb.fakeLogEntryDao.insert(entry("money", 12.0, ts - 1))
        sourceDb.fakeDailyWrapDao.insert(
            DailyWrap(
                id = "wrap-1",
                categoryId = "fitness",
                periodStart = 0L,
                periodEnd = 1000L,
                value = 3.5,
                tagline = "kept it up"
            )
        )
        sourceDb.fakeUserSettingsDao.upsert(
            reminderTime = "08:30",
            theme = "dark",
            notificationsEnabled = false,
            cloudSyncEnabled = true,
            firstLaunch = false,
            lastReminderSent = 99L
        )

        val exported = sourceRepo.exportAll()
        assertTrue(exported.isNotBlank())

        // Reset target DB to confirm import is doing the work.
        val targetDb = FakeStatsWrapDatabase()
        val targetRepo = Repository(targetDb)
        assertTrue(targetDb.fakeCategoryDao.items.isEmpty())
        assertTrue(targetDb.fakeLogEntryDao.items.isEmpty())
        assertTrue(targetDb.fakeDailyWrapDao.items.isEmpty())

        val ok = targetRepo.importAll(exported)
        assertTrue(ok)

        assertEquals(2, targetDb.fakeCategoryDao.items.size)
        assertEquals(2, targetDb.fakeLogEntryDao.items.size)
        assertEquals(1, targetDb.fakeDailyWrapDao.items.size)
        // The wrap with id "wrap-1" should be present.
        assertNotNull(targetDb.fakeDailyWrapDao.items.find { it.id == "wrap-1" })
        // Settings imported.
        val settings = targetDb.fakeUserSettingsDao.getSync()
        assertNotNull(settings)
        assertEquals("08:30", settings!!.reminderTime)
        assertEquals("dark", settings.theme)
        assertFalse(settings.notificationsEnabled)
        assertTrue(settings.cloudSyncEnabled)
        assertEquals(99L, settings.lastReminderSent)
    }

    @Test
    fun importAll_isAdditive() = runBlocking {
        val db = FakeStatsWrapDatabase()
        val repo = Repository(db)
        // Pre-populate
        db.fakeCategoryDao.insert(Category.fitness)
        // Build a JSON with a different category and import — both should exist.
        val json = JSONObject().apply {
            put("version", 2)
            put("categories", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "money")
                    put("name", "Money")
                    put("icon", "attach_money")
                    put("color", 1L)
                    put("unit", "$")
                    put("isFavorite", false)
                    put("sortOrder", 1)
                })
            })
            put("logEntries", org.json.JSONArray())
            put("dailyWraps", org.json.JSONArray())
        }.toString()
        repo.importAll(json)
        // Both categories should now be present.
        val ids = db.fakeCategoryDao.items.map { it.id }
        assertTrue("fitness" in ids)
        assertTrue("money" in ids)
    }

    // ── BackupCrypto round-trip ──────────────────────────────────────

    @Test
    fun backupCrypto_encryptDecrypt_roundTrips() {
        val plaintext = """{"hello":"world","n":42}"""
        val pass = "correct horse battery staple"
        val envelope = BackupCrypto.encrypt(plaintext, pass)
        assertTrue(envelope.startsWith("SWENCv1"))
        val decoded = BackupCrypto.decrypt(envelope, pass)
        assertEquals(plaintext, decoded)
    }

    @Test(expected = javax.crypto.AEADBadTagException::class)
    fun backupCrypto_wrongPassphrase_throws() {
        val envelope = BackupCrypto.encrypt("secret payload", "right")
        BackupCrypto.decrypt(envelope, "wrong")
    }

    @Test
    fun backupCrypto_samePlaintextDifferentCiphertexts() {
        val a = BackupCrypto.encrypt("payload", "same")
        val b = BackupCrypto.encrypt("payload", "same")
        // Each call uses a fresh random salt+iv, so ciphertexts differ.
        assertFalse(a == b)
        // But both decrypt to the same plaintext.
        assertEquals("payload", BackupCrypto.decrypt(a, "same"))
        assertEquals("payload", BackupCrypto.decrypt(b, "same"))
    }

    @Test
    fun backupCrypto_tamperedEnvelope_throws() {
        val envelope = BackupCrypto.encrypt("secret", "pass")
        // Flip one base64 character near the end to break the GCM tag.
        val tampered = envelope.dropLast(4) + "AAAA"
        try {
            BackupCrypto.decrypt(tampered, "pass")
            assertFalse("expected AEADBadTagException for tampered ciphertext", true)
        } catch (e: javax.crypto.AEADBadTagException) {
            // expected
        } catch (e: Exception) {
            // acceptable — some JCE providers throw a different AEAD exception
            // type for tag mismatch. Only fail if it accidentally succeeds.
        }
    }

    // ── helpers ──────────────────────────────────────────────────────

    private fun entry(
        categoryId: String,
        value: Double,
        timestamp: Long,
        note: String? = null
    ): LogEntry = LogEntry(
        id = UUID.randomUUID().toString(),
        categoryId = categoryId,
        value = value,
        timestamp = timestamp,
        note = note
    )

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
