package io.github.aliomar139.nevermiss

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import io.github.aliomar139.nevermiss.data.repository.ThemeMode
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.domain.model.INSTAGRAM_PACKAGE
import io.github.aliomar139.nevermiss.domain.model.recordedChat
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class HistoryScreenTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun history_in_light_theme() {
        seedHistory(ThemeMode.LIGHT)
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/history-light.png")

        composeTestRule.onNodeWithTag("toggle_filters").performClick()
        composeTestRule.onNodeWithTag("filter_messaging").assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_filters").performClick()
        composeTestRule.onNodeWithTag("history_status_button").performClick()
        composeTestRule.onNodeWithTag("health_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_apps").performClick()
        composeTestRule.onNodeWithTag("apps_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
    }

    @Test
    fun history_in_dark_theme() {
        seedHistory(ThemeMode.DARK)
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/history-dark.png")
    }

    @Test
    fun instagram_senders_have_separate_chats_and_independent_marks() {
        seedHistory(ThemeMode.DARK)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alice = record(10, "Instagram", "My account", "Alice: On my way", NotificationType.MESSAGING).copy(
            packageName = INSTAGRAM_PACKAGE, conversationId = "group-1", conversationName = "Friends", sender = "My account"
        )
        val bob = record(11, "Instagram", "Friends", "See you soon", NotificationType.MESSAGING).copy(
            packageName = INSTAGRAM_PACKAGE, conversationId = "group-1", conversationName = "Friends", sender = "Bob",
            timestamp = alice.timestamp + 1
        )
        val aliceKey = requireNotNull(alice.recordedChat()).key
        val bobKey = requireNotNull(bob.recordedChat()).key
        assertTrue(aliceKey != bobKey)
        assertEquals(aliceKey, alice.copy(sender = "Alice").recordedChat()?.key)
        val withoutThreadId = alice.copy(conversationId = null)
        assertTrue(withoutThreadId.recordedChat()?.key != withoutThreadId.copy(conversationName = "Work").recordedChat()?.key)
        runBlocking {
            AppDatabase.getInstance(context).notificationDao().insertNotifications(
                listOf(alice, bob).map(NotificationEntity::fromDomain)
            )
        }
        composeTestRule.onNodeWithTag("nav_apps").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithTag("app_item_$INSTAGRAM_PACKAGE").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("app_item_$INSTAGRAM_PACKAGE").performClick()
        composeTestRule.onNodeWithTag("tab_app_chats").performClick()
        val aliceRow = composeTestRule.onNodeWithTag("chat_item_$aliceKey")
        val bobRow = composeTestRule.onNodeWithTag("chat_item_$bobKey")
        aliceRow.assertIsDisplayed()
        bobRow.assertIsDisplayed()
        assertTrue(bobRow.fetchSemanticsNode().boundsInRoot.top < aliceRow.fetchSemanticsNode().boundsInRoot.top)

        composeTestRule.onNodeWithContentDescription("Chat options for Alice").performClick()
        composeTestRule.onNodeWithText("Pin chat").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithContentDescription("Pinned").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithContentDescription("Pinned").assertIsDisplayed()
        assertTrue(aliceRow.fetchSemanticsNode().boundsInRoot.top < bobRow.fetchSemanticsNode().boundsInRoot.top)
        composeTestRule.onNodeWithContentDescription("Chat options for Bob").performClick()
        composeTestRule.onNodeWithText("Mark as important").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithContentDescription("Important").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Important only").performClick()
        bobRow.assertIsDisplayed()
        aliceRow.assertDoesNotExist()
        bobRow.performClick()
        composeTestRule.onNodeWithTag("chat_messages_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("See you soon").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alice: On my way").assertDoesNotExist()

        val saved = runBlocking { PreferencesRepository(context).chatMarksFlow.first() }
        assertEquals(setOf(aliceKey), saved.pinned)
        assertEquals(setOf(bobKey), saved.important)
    }

    private fun seedHistory(theme: ThemeMode) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            val db = AppDatabase.getInstance(context).notificationDao()
            db.deleteAll()
            db.insertNotifications(
                listOf(
                    record(1, "Gmail", "Project update", "The draft is ready for review.", NotificationType.STANDARD),
                    record(2, "Calendar", "Design sync", "Today at 2:00 PM.", NotificationType.SYSTEM),
                    record(3, "Messages", "Mom", "Are you free for dinner tonight?", NotificationType.MESSAGING)
                ).map(NotificationEntity::fromDomain)
            )
            val preferences = PreferencesRepository(context)
            preferences.setThemeMode(theme)
            preferences.setSetupCompleted(true)
        }
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithTag("notification_card_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    private fun record(
        id: Long,
        app: String,
        title: String,
        body: String,
        type: NotificationType
    ) = NotificationItem(
        id = id,
        packageName = "example.${app.lowercase()}",
        appName = app,
        notificationKey = "preview-$id",
        timestamp = 1718000000000L - id * 60_000L,
        title = title,
        text = body,
        type = type,
        fingerprint = "preview-$id",
        retentionType = RecordingPolicy.PERMANENT
    )
}
