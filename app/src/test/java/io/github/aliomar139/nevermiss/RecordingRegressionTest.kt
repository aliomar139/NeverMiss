package io.github.aliomar139.nevermiss

import android.app.Notification
import android.app.Person
import android.content.Context
import android.os.Process
import android.service.notification.StatusBarNotification
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import io.github.aliomar139.nevermiss.data.repository.NotificationRepository
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import io.github.aliomar139.nevermiss.domain.engine.NotificationProcessor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class RecordingRegressionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun event(notification: Notification, postedAt: Long, id: Int = 1) = StatusBarNotification(
        "com.audit.chat", "com.audit.chat", id, "regression", Process.myUid(),
        Process.myPid(), 0, notification, Process.myUserHandle(), postedAt
    )

    @Test
    fun skipsGroupSummariesAndEmptyShellsButKeepsRealContent() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val processor = NotificationProcessor(context, db.notificationDao(), db.policyDao(), PreferencesRepository(context))
            val now = System.currentTimeMillis()
            val empty = Notification.Builder(context, "regression").setSubText("Work account").build()
            val child = Notification.Builder(context, "regression").setGroup("inbox")
                .setContentText("New message").setStyle(Notification.BigTextStyle().bigText("   ")).build()
            val summary = Notification.Builder(context, "regression").setGroup("inbox").setGroupSummary(true)
                .setStyle(Notification.InboxStyle().addLine("New message")).build()
            val titleOnly = Notification.Builder(context, "regression").setContentTitle("Backup complete").build()

            assertNull(processor.parseStatusBarNotification(event(empty, now)))
            assertNull(processor.parseStatusBarNotification(event(summary, now, id = 2)))
            assertEquals("New message", processor.parseStatusBarNotification(event(child, now))?.text)
            assertEquals("Backup complete", processor.parseStatusBarNotification(event(titleOnly, now))?.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun repeatedCallbacksAndRapidRepostsOnlyRecordOneAlert() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val processor = NotificationProcessor(context, db.notificationDao(), db.policyDao(), PreferencesRepository(context))
            val now = System.currentTimeMillis()
            fun alert(whenAt: Long, postedAt: Long, text: String = "Hello", id: Int = 1) = event(
                Notification.Builder(context, "regression").setWhen(whenAt)
                    .setContentTitle("Alice").setContentText(text).build(), postedAt, id
            )
            suspend fun record(event: StatusBarNotification) =
                processor.processNotification(requireNotNull(processor.parseStatusBarNotification(event)))

            runBlocking {
                val first = alert(now, now)
                assertEquals(1, record(first).size)
                assertTrue(record(first).isEmpty())
                assertTrue(record(alert(now + 100, now + 100)).isEmpty())
                assertTrue(record(alert(now, now + 5_000)).isEmpty())
                assertEquals(1, record(alert(now + 100, now + 100, "New content")).size)
                assertEquals(1, record(alert(now + 100, now + 100, id = 2)).size)
                processor.onNotificationRemoved(first)
                assertEquals(1, record(alert(now + 200, now + 200)).size)
                assertEquals(1, record(alert(now + 5_000, now + 5_000)).size)
                assertEquals(5, db.notificationDao().getArchive().size)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun restartDoesNotSaveVisibleInboxLinesTwice() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            fun newProcess() =
                NotificationProcessor(context, db.notificationDao(), db.policyDao(), PreferencesRepository(context))
            val now = System.currentTimeMillis()
            fun NotificationProcessor.inbox(postedAt: Long, vararg lines: String) = requireNotNull(
                parseStatusBarNotification(
                    event(Notification.Builder(context, "regression").setContentTitle("${lines.size} new messages").build(), postedAt)
                )
            ).copy(inboxLines = lines.toList())
            suspend fun NotificationProcessor.record(postedAt: Long, vararg lines: String, showing: Boolean = false) =
                processNotification(inbox(postedAt, *lines), alreadyShowing = showing).map { it.text }

            runBlocking {
                val before = newProcess()
                assertEquals(listOf("One"), before.record(now, "One"))
                assertEquals(listOf("Two"), before.record(now + 1_000, "One", "Two"))

                val after = newProcess()
                assertEquals(listOf("Three"), after.record(now + 9_000, "One", "Two", "Three", showing = true))
                assertEquals(listOf("One"), after.record(now + 10_000, "Two", "Three", "One"))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun restartSavesANewDownloadButNotTheOneAlreadySaved() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            fun newProcess() =
                NotificationProcessor(context, db.notificationDao(), db.policyDao(), PreferencesRepository(context))
            val now = System.currentTimeMillis()
            suspend fun NotificationProcessor.download(file: String, percent: Int, showing: Boolean = false) =
                processNotification(
                    requireNotNull(parseStatusBarNotification(event(
                        Notification.Builder(context, "regression").setWhen(now).setContentTitle(file)
                            .setContentText("Downloading").setProgress(100, percent, false).build(), now
                    ))), alreadyShowing = showing
                ).map { it.title }

            runBlocking {
                assertEquals(listOf("a.zip"), newProcess().download("a.zip", 10))
                assertTrue(newProcess().download("a.zip", 60, showing = true).isEmpty())
                assertEquals(listOf("b.zip"), newProcess().download("b.zip", 5, showing = true))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun alertWithAnOldDateIsStillSaved() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val processor = NotificationProcessor(context, db.notificationDao(), db.policyDao(), PreferencesRepository(context))
            val now = System.currentTimeMillis()
            val tenDaysAgo = now - 10 * 24 * 3_600_000L
            val email = Notification.Builder(context, "regression").setWhen(tenDaysAgo)
                .setContentTitle("Late email").setContentText("Synced today").build()

            runBlocking {
                val saved = processor.processNotification(requireNotNull(processor.parseStatusBarNotification(event(email, now))))
                assertEquals(listOf("Synced today"), saved.map { it.text })
                assertEquals(tenDaysAgo, saved.single().timestamp)
                assertEquals(now + 168 * 3_600_000L, saved.single().expiresAt)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun structuredMessagesKeepIndividualSendersAndTimes() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val processor = NotificationProcessor(context, db.notificationDao(), db.policyDao(), PreferencesRepository(context))
            val now = System.currentTimeMillis()
            val alice = Person.Builder().setName("Alice").setKey("a").build()
            val bob = Person.Builder().setName("Bob").setKey("b").build()
            val me = Person.Builder().setName("Me").build()
            val style = Notification.MessagingStyle(me).setConversationTitle("Group")
                .addMessage("OK", now - 50, alice)
                .addMessage("OK", now - 40, bob)
                .addMessage("OK", now - 30, alice)
            val notification = Notification.Builder(context, "regression")
                .setShortcutId("group-id").setStyle(style).build()
            val event = StatusBarNotification(
                "com.audit.chat", "com.audit.chat", 1, "regression", Process.myUid(),
                Process.myPid(), 0, notification, Process.myUserHandle(), now
            )
            val parsed = requireNotNull(processor.parseStatusBarNotification(event))
            runBlocking {
                val recorded = processor.processNotification(parsed, now - 60)
                assertEquals(listOf("Alice", "Bob", "Alice"), recorded.map { it.sender })
                assertEquals(listOf("Group: Alice", "Group: Bob", "Group: Alice"), recorded.map { it.title })
                assertEquals(listOf(now - 50, now - 40, now - 30), recorded.map { it.timestamp })
                assertEquals(listOf("group-id"), recorded.map { it.conversationId }.distinct())
                assertTrue(processor.processNotification(parsed.copy(postedAt = now + 1), now - 60).isEmpty())
                assertEquals(3, NotificationRepository(db).searchNotifications("OK").first().size)
                assertTrue(NotificationRepository(db).searchNotifications("%").first().isEmpty())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationPreservesRowsAndDeduplicatesNewCaptures() {
        val name = "recording-regression.db"
        context.deleteDatabase(name)
        val schema = JSONObject(File("schemas/io.github.aliomar139.nevermiss.data.local.AppDatabase/1.json").readText())
            .getJSONObject("database")
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { database ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val name = entity.getString("tableName")
                database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", name))
                val indices = entity.optJSONArray("indices")
                if (indices != null) {
                    for (j in 0 until indices.length()) {
                        database.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", name))
                    }
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) database.execSQL(setup.getString(i))
            val insert = """
                INSERT INTO notifications (packageName, appName, notificationKey, timestamp, title, text,
                type, fingerprint, retentionType, isOngoing) VALUES
                ('old', 'Old', 'key', 1, 'Title', 'History', 'STANDARD', 'legacy', 'PERMANENT', 0)
            """.trimIndent()
            repeat(2) { database.execSQL(insert) }
            database.version = 1
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_1_2).build()
        try {
            runBlocking {
                val dao = db.notificationDao()
                val legacy = dao.getArchive()
                assertEquals(listOf("History", "History"), legacy.map { it.text })
                val fresh: NotificationEntity = legacy.first().copy(id = 0, captureIdentity = "new")
                val ids = dao.insertNotifications(listOf(fresh, fresh))
                assertTrue(ids.first() > 0)
                assertEquals(-1L, ids.last())
                dao.insertNotifications(listOf(fresh.copy(captureIdentity = "expired", expiresAt = 1)))
                assertEquals(3, dao.getArchive().size)
                assertEquals(1, dao.deleteExpired(System.currentTimeMillis()))
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
