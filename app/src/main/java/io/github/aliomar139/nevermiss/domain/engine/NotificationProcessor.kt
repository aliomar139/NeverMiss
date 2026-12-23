package io.github.aliomar139.nevermiss.domain.engine

import android.app.Notification
import android.content.Context
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import io.github.aliomar139.nevermiss.data.local.dao.NotificationDao
import io.github.aliomar139.nevermiss.data.local.dao.PolicyDao
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import io.github.aliomar139.nevermiss.domain.model.INSTAGRAM_PACKAGE
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.domain.model.instagramPreviewSender
import kotlinx.coroutines.flow.first

class NotificationProcessor(
    private val context: Context,
    private val notificationDao: NotificationDao,
    private val policyDao: PolicyDao,
    private val preferencesRepository: PreferencesRepository,
    private val deduplicationEngine: DeduplicationEngine = DeduplicationEngine(),
    private val progressTracker: ProgressTracker = ProgressTracker()
) {
    data class Message(val text: String, val timestamp: Long, val sender: String?, val senderId: String?)

    data class ParsedNotification(
        val packageName: String,
        val appName: String,
        val notificationKey: String,
        val timestamp: Long,
        val title: String,
        val text: String,
        val sender: String? = null,
        val conversationId: String? = null,
        val conversationName: String? = null,
        val isOngoing: Boolean = false,
        val progress: Int = 0,
        val progressMax: Int = 0,
        val isIndeterminate: Boolean = false,
        val messages: List<Message> = emptyList(),
        val inboxLines: List<String> = emptyList(),
        val postedAt: Long = timestamp,
        val userId: String = ""
    )

    fun parseStatusBarNotification(sbn: StatusBarNotification): ParsedNotification? {
        val notification = sbn.notification ?: return null
        // On supported Android versions the group summary represents its individual alerts.
        if (sbn.packageName == context.packageName || notification.visibility == Notification.VISIBILITY_SECRET ||
            notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        ) {
            return null
        }

        val extras = notification.extras
        val appName = getAppName(sbn.packageName)
        val messaging = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        val conversationTitle = extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
        fun content(key: String) = extras?.getCharSequence(key)?.toString()?.takeIf { it.isNotBlank() }
        val sender = content(Notification.EXTRA_TITLE)
        val title = sender ?: content(Notification.EXTRA_TITLE_BIG)
        val text = content(Notification.EXTRA_BIG_TEXT) ?: content(Notification.EXTRA_TEXT)
        val messages = messaging?.messages.orEmpty().mapNotNull { message ->
            val body = message.text?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val person = message.person ?: messaging?.user
            Message(body, message.timestamp, person?.name?.toString(), person?.key ?: person?.uri)
        }
        val inboxLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }.orEmpty()
        val meaningfulTitle = title != null && !title.trim().equals(appName.trim(), ignoreCase = true)
        if (!meaningfulTitle && text == null && messages.isEmpty() && inboxLines.isEmpty()) return null

        val shortcutId = notification.shortcutId
        val instagram = sbn.packageName == INSTAGRAM_PACKAGE
        val conversationId = shortcutId ?: conversationTitle ?: when {
            messaging != null || isMessagingPackage(sbn.packageName) -> sender
            instagram && notification.category == Notification.CATEGORY_MESSAGE &&
                instagramPreviewSender(text.orEmpty()) == null -> sender
            else -> null
        }

        return ParsedNotification(
            packageName = sbn.packageName,
            appName = appName,
            notificationKey = sbn.key,
            timestamp = notification.`when`.takeIf { it > 0 } ?: sbn.postTime,
            title = title ?: appName,
            text = text ?: content(Notification.EXTRA_INFO_TEXT) ?: content(Notification.EXTRA_SUB_TEXT).orEmpty(),
            sender = sender.takeIf { conversationId != null },
            conversationId = conversationId,
            conversationName = conversationTitle ?: sender.takeIf { conversationId != null },
            isOngoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
            progress = extras?.getInt(Notification.EXTRA_PROGRESS) ?: 0,
            progressMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX) ?: 0,
            isIndeterminate = extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE) ?: false,
            messages = messages,
            inboxLines = inboxLines,
            postedAt = sbn.postTime,
            userId = sbn.user.toString()
        )
    }

    /** @param alreadyShowing true when the notification was on screen before the recorder connected. */
    suspend fun processNotification(
        parsed: ParsedNotification,
        recordAfter: Long = 0,
        alreadyShowing: Boolean = false
    ): List<NotificationItem> {
        if (parsed.postedAt < recordAfter) return emptyList()
        val (policy, retentionHours) = resolvePolicy(parsed.packageName, parsed.conversationId)
        if (policy == RecordingPolicy.IGNORE) return emptyList()

        val (isProgress, shouldRecordProgress) = progressTracker.evaluateProgress(
            parsed.packageName, parsed.notificationKey, parsed.title, parsed.text,
            parsed.progress, parsed.progressMax, parsed.isIndeterminate, parsed.isOngoing
        )
        if (isProgress && !shouldRecordProgress) return emptyList()
        if (isProgress && alreadyShowing && notificationDao.hasRecorded(
                parsed.notificationKey, NotificationType.PROGRESS.name, parsed.title, parsed.postedAt - REPLAY_WINDOW_MS
            )
        ) {
            return emptyList()
        }

        val type = when {
            isProgress -> NotificationType.PROGRESS
            parsed.conversationId != null || parsed.messages.isNotEmpty() || isMessagingPackage(parsed.packageName) ||
                (parsed.packageName == INSTAGRAM_PACKAGE && instagramPreviewSender(parsed.text) != null) -> NotificationType.MESSAGING
            isSystemPackage(parsed.packageName) -> NotificationType.SYSTEM
            else -> NotificationType.STANDARD
        }

        val hasMessageDetails = parsed.messages.isNotEmpty()
        val isPlain = !hasMessageDetails && parsed.inboxLines.isEmpty()
        if (isPlain && (deduplicationEngine.isRecentReplay(parsed.notificationKey, parsed.title, parsed.text, parsed.postedAt) ||
                notificationDao.hasMatchingAlert(parsed.notificationKey, parsed.timestamp, parsed.title, parsed.text))) {
            return emptyList()
        }
        val candidates = when {
            hasMessageDetails -> parsed.messages
            parsed.inboxLines.isNotEmpty() -> newInboxLines(parsed, alreadyShowing)
                .map { Message(it, parsed.timestamp, parsed.sender, null) }
            else -> listOf(Message(parsed.text, parsed.timestamp, parsed.sender, null))
        }
        val now = System.currentTimeMillis()
        val seenInSnapshot = mutableMapOf<String, Int>()
        val items = candidates.mapNotNull { message ->
            val timestamp = message.timestamp.takeIf { it in 1..(now + 60_000) } ?: parsed.postedAt
            val eventTime = if (hasMessageDetails) timestamp else parsed.postedAt
            if (eventTime < recordAfter) return@mapNotNull null
            val expiresAt = if (policy == RecordingPolicy.TEMPORARY) {
                // An alert can carry an old date, such as a late-synced email, so count from when it was posted.
                minOf(eventTime, now) + retentionHours * 3_600_000
            } else {
                null
            }
            if (expiresAt != null && expiresAt <= now) return@mapNotNull null
            val text = message.text
            if (parsed.title.isBlank() && text.isBlank()) return@mapNotNull null

            val identity = deduplicationEngine.computeFingerprint(
                parsed.packageName, parsed.userId,
                if (hasMessageDetails) parsed.conversationId ?: parsed.notificationKey else parsed.notificationKey,
                if (hasMessageDetails) message.senderId ?: message.sender else parsed.title,
                eventTime.toString(), text
            )
            val occurrence = seenInSnapshot.merge(identity, 1, Int::plus) ?: 1
            val fingerprint = if (occurrence == 1) identity
                else deduplicationEngine.computeFingerprint(identity, occurrence.toString())
            NotificationItem(
                packageName = parsed.packageName,
                appName = parsed.appName,
                notificationKey = parsed.notificationKey,
                timestamp = timestamp,
                title = if (hasMessageDetails) messageTitle(parsed, message) else parsed.title,
                text = text,
                sender = if (parsed.packageName == INSTAGRAM_PACKAGE && !hasMessageDetails) {
                    instagramPreviewSender(text) ?: message.sender
                } else {
                    message.sender
                },
                conversationId = parsed.conversationId,
                conversationName = parsed.conversationName,
                type = type,
                fingerprint = fingerprint,
                retentionType = policy,
                expiresAt = expiresAt,
                isOngoing = parsed.isOngoing
            )
        }
        if (items.isEmpty()) return emptyList()
        val ids = notificationDao.insertNotifications(items.map(NotificationEntity::fromDomain))
        if (isPlain) deduplicationEngine.rememberAlert(parsed.notificationKey, parsed.title, parsed.text, parsed.postedAt)
        return items.zip(ids).mapNotNull { (item, id) -> if (id == -1L) null else item.copy(id = id) }
    }

    /** Android's title names only the latest sender, so give each message in a group its own. */
    private fun messageTitle(parsed: ParsedNotification, message: Message): String {
        val chat = parsed.conversationName
        val sender = message.sender
        return if (chat == null || sender == null || sender == chat) parsed.title else "$chat: $sender"
    }

    private suspend fun newInboxLines(parsed: ParsedNotification, alreadyShowing: Boolean): List<String> {
        val key = parsed.notificationKey
        if (!alreadyShowing) return deduplicationEngine.extractNovelMessages(key, parsed.inboxLines)
        // Titles such as "3 new messages" change with every update, so match on the lines alone.
        val saved = notificationDao.getLastRecordedTexts(key, parsed.inboxLines.size)
        return deduplicationEngine.extractUnsavedMessages(key, parsed.inboxLines, saved)
    }

    fun onNotificationRemoved(sbn: StatusBarNotification) {
        progressTracker.onNotificationRemoved(sbn.packageName, sbn.key)
        deduplicationEngine.forgetSnapshot(sbn.key)
    }

    private suspend fun resolvePolicy(packageName: String, conversationId: String?): Pair<RecordingPolicy, Long> {
        val appPolicy = policyDao.getAppPolicy(packageName)
        if (appPolicy?.policy == RecordingPolicy.IGNORE.name) return RecordingPolicy.IGNORE to 0L
        val chatPolicy = conversationId?.let { policyDao.getChatPolicy(packageName, it) }
        if (chatPolicy != null) return RecordingPolicy.fromString(chatPolicy.policy) to chatPolicy.retentionDurationHours
        if (appPolicy != null) return RecordingPolicy.fromString(appPolicy.policy) to appPolicy.retentionDurationHours
        return preferencesRepository.defaultPolicyFlow.first() to preferencesRepository.defaultRetentionHoursFlow.first()
    }

    private fun isSystemPackage(name: String): Boolean = name == "android" || name == "com.google.android.gms" ||
        (name.startsWith("com.android.") && name != "com.android.chrome" && name != "com.android.vending")

    private fun isMessagingPackage(name: String): Boolean =
        name.contains("messaging") || name.contains("whatsapp") || name.contains("telegram") || name.contains("signal")

    private fun getAppName(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }

    private companion object {
        const val REPLAY_WINDOW_MS = 24 * 60 * 60 * 1000L
    }
}
