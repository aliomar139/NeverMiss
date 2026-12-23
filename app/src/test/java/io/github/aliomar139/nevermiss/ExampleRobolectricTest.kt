package io.github.aliomar139.nevermiss

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.aliomar139.nevermiss.domain.engine.DeduplicationEngine
import io.github.aliomar139.nevermiss.domain.engine.ProgressTracker
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NeverMiss", appName)
    }

    @Test
    fun `cumulative summaries can repeat a line`() {
        val engine = DeduplicationEngine()
        val key = "com.whatsapp:group_123"
        assertEquals(listOf("Hello"), engine.extractNovelMessages(key, listOf("Hello")))
        assertEquals(listOf("Bye"), engine.extractNovelMessages(key, listOf("Hello", "Bye")))
        assertEquals(listOf("Hello"), engine.extractNovelMessages(key, listOf("Bye", "Hello")))
        assertEquals(emptyList<String>(), engine.extractNovelMessages(key, listOf("Bye", "Hello")))
        engine.forgetSnapshot(key)
        assertEquals(listOf("Hello"), engine.extractNovelMessages(key, listOf("Hello")))
    }

    @Test
    fun `fingerprint distinguishes close repeats and preserves field boundaries`() {
        val engine = DeduplicationEngine()
        val first = engine.computeFingerprint("chat|one", "Alice", "OK", "3001")
        assertEquals(first, engine.computeFingerprint("chat|one", "Alice", "OK", "3001"))
        assertFalse(first == engine.computeFingerprint("chat|one", "Alice", "OK", "3002"))
        assertFalse(engine.computeFingerprint("a|b", "c") == engine.computeFingerprint("a", "b|c"))
    }

    @Test
    fun `inbox snapshots can list newest messages first`() {
        val engine = DeduplicationEngine()
        val key = "inbox"
        assertEquals(listOf("First"), engine.extractNovelMessages(key, listOf("First")))
        assertEquals(listOf("Second"), engine.extractNovelMessages(key, listOf("Second", "First")))
        assertEquals(listOf("Third"), engine.extractNovelMessages(key, listOf("Third", "Second")))
    }

    @Test
    fun `progress tracker records only the first event and ignores 0 to 100 percent updates`() {
        val tracker = ProgressTracker()
        val pkg = "com.android.chrome"
        val key = "chrome_download_1"

        // 0%
        val (isProgress0, shouldRecord0) = tracker.evaluateProgress(
            packageName = pkg,
            notificationKey = key,
            title = "Downloading file.zip",
            text = "0% completed",
            progress = 0,
            progressMax = 100,
            isIndeterminate = false,
            isOngoing = true
        )
        assertTrue(isProgress0)
        assertTrue(shouldRecord0) // First event recorded!

        // 1%, 5%, 50%, 99%, 100% updates
        val percentages = listOf(1, 5, 25, 50, 75, 99, 100)
        for (p in percentages) {
            val (isProg, shouldRec) = tracker.evaluateProgress(
                packageName = pkg,
                notificationKey = key,
                title = "Downloading file.zip",
                text = "$p% completed",
                progress = p,
                progressMax = 100,
                isIndeterminate = false,
                isOngoing = true
            )
            assertTrue(isProg)
            assertFalse(shouldRec) // Must NOT record duplicate progress updates!
        }

        // Notification is removed (download completed/closed)
        tracker.onNotificationRemoved(pkg, key)
        assertFalse(tracker.isOperationActive(pkg, key))

        // A new download starts with the same app -> new first event!
        val (isProgressNew, shouldRecordNew) = tracker.evaluateProgress(
            packageName = pkg,
            notificationKey = key,
            title = "Downloading next_file.pdf",
            text = "0% completed",
            progress = 0,
            progressMax = 100,
            isIndeterminate = false,
            isOngoing = true
        )
        assertTrue(isProgressNew)
        assertTrue(shouldRecordNew)
    }

    @Test
    fun `unicode and RTL emoji message fingerprinting`() {
        val engine = DeduplicationEngine()
        val fpArabic = engine.computeFingerprint("com.telegram.messenger", "أحمد", "السلام عليكم 🌸🚀", "2000000")
        assertTrue(fpArabic.isNotBlank())
        assertEquals(64, fpArabic.length) // 256-bit hex hash
    }

    @Test
    fun `default recording policy is temporary`() {
        assertEquals(RecordingPolicy.TEMPORARY, RecordingPolicy.fromString(null))
        assertEquals(RecordingPolicy.TEMPORARY, RecordingPolicy.fromString("invalid_value"))
        val notif = NotificationItem(
            packageName = "com.test",
            appName = "Test App",
            notificationKey = "key1",
            timestamp = 100L,
            title = "Title",
            text = "Text",
            fingerprint = "fp"
        )
        assertEquals(RecordingPolicy.TEMPORARY, notif.retentionType)
    }
}
