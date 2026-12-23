package io.github.aliomar139.nevermiss

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.PowerManager
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.local.entity.CaptureGapEntity
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import io.github.aliomar139.nevermiss.data.repository.ThemeMode
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.service.NotificationRecorderService
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws the README images from made-up data. Skipped in normal test runs because the pictures show
 * times relative to now. To update them:
 * `README_SCREENSHOTS=1 ./gradlew :app:recordRoborazziDebug --tests "*ReadmeScreenshots"`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class ReadmeScreenshots {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val now = System.currentTimeMillis()

    @Before
    fun onlyOnRequest() = assumeTrue(System.getenv("README_SCREENSHOTS") != null)

    @Test
    fun light() {
        seed(ThemeMode.LIGHT)
        capture("history-light")
        rule.onNodeWithTag("nav_apps").performClick()
        waitForTag("app_item_demo.chat")
        capture("apps-light")
        rule.onNodeWithTag("app_item_demo.chat").performClick()
        rule.onNodeWithText("Study group").performClick()
        waitForTag("chat_messages_list")
        capture("chat-light")
        rule.onNodeWithTag("nav_health").performClick()
        rule.onNodeWithTag("health_screen").performScrollToNode(hasText("Recorder stopped"))
        capture("gaps-light")
    }

    @Test
    fun dark() {
        seed(ThemeMode.DARK)
        capture("history-dark")
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../docs/images/$name.png")
    }

    private fun waitForTag(tag: String) = rule.waitUntil(10_000) {
        rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun seed(theme: ThemeMode) {
        val listener = ComponentName(context, NotificationRecorderService::class.java)
        shadowOf(context.getSystemService(NotificationManager::class.java))
            .setNotificationListenerAccessGranted(listener, true)
        shadowOf(context.getSystemService(PowerManager::class.java))
            .setIgnoringBatteryOptimizations(context.packageName, true)
        Robolectric.buildService(NotificationRecorderService::class.java).create().get().onListenerConnected()
        runBlocking {
            val db = AppDatabase.getInstance(context)
            db.notificationDao().deleteAll()
            db.notificationDao().insertNotifications(
                listOf(
                    message(4, "Nour", "Room 204 is free, I booked it"),
                    message(6, "Karim", "Can someone bring the charger?"),
                    message(9, "Nour", "Yes. I'll bring the slides"),
                    message(12, "Karim", "Are we still meeting at five?"),
                    item(2, "demo.parcel", "Parcels", "Out for delivery", "Your parcel arrives today before 18:00"),
                    item(21, "demo.mail", "Mail", "Library", "Two books are due back on Friday"),
                    item(38, "demo.bank", "Bank", "Card payment", "12.40 at Corner Bakery"),
                    item(55, "demo.files", "Files", "Downloading notes.pdf", "Download started", NotificationType.PROGRESS)
                ).map(NotificationEntity::fromDomain)
            )
            db.captureGapDao().clearGaps()
            db.captureGapDao().insertGap(gap(hoursAgo = 7, minutes = 12))
            db.captureGapDao().insertGap(gap(hoursAgo = 31, minutes = 48))
            PreferencesRepository(context).apply {
                setThemeMode(theme)
                setSetupCompleted(true)
            }
        }
        rule.activityRule.scenario.recreate()
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("history_status_button").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Out for delivery")).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun gap(hoursAgo: Int, minutes: Int): CaptureGapEntity {
        val end = now - hoursAgo * 3_600_000L
        return CaptureGapEntity(
            disconnectedAt = end - minutes * 60_000L, reconnectedAt = end,
            durationMs = minutes * 60_000L, reason = "Recorder stopped"
        )
    }

    private fun message(minutesAgo: Int, sender: String, text: String) =
        item(minutesAgo, "demo.chat", "Chat", "Study group", text, NotificationType.MESSAGING)
            .copy(sender = sender, conversationId = "study", conversationName = "Study group")

    private fun item(
        minutesAgo: Int, packageName: String, app: String, title: String, text: String,
        type: NotificationType = NotificationType.STANDARD
    ) = NotificationItem(
        packageName = packageName, appName = app, notificationKey = "$packageName-$minutesAgo",
        timestamp = now - minutesAgo * 60_000L, title = title, text = text, type = type,
        fingerprint = "$packageName-$minutesAgo"
    )
}
