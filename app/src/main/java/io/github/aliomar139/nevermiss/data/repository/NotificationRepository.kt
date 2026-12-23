package io.github.aliomar139.nevermiss.data.repository

import androidx.room.withTransaction
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.local.entity.AppPolicyEntity
import io.github.aliomar139.nevermiss.data.local.entity.CaptureGapEntity
import io.github.aliomar139.nevermiss.data.local.entity.ChatPolicyEntity
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import io.github.aliomar139.nevermiss.domain.model.AppPolicy
import io.github.aliomar139.nevermiss.domain.model.CaptureGap
import io.github.aliomar139.nevermiss.domain.model.ChatPolicy
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationRepository(private val database: AppDatabase) {

    private val notificationDao = database.notificationDao()
    private val policyDao = database.policyDao()
    private val captureGapDao = database.captureGapDao()

    val allNotifications: Flow<List<NotificationItem>> = notificationDao.observeArchive()
        .map { list -> list.map { it.toDomain() } }

    val recordedPackages: Flow<List<String>> = notificationDao.getRecordedPackages()

    val notificationCount: Flow<Int> = notificationDao.observeNotificationCount()

    val latestNotification: Flow<NotificationItem?> = notificationDao.observeLatestNotification()
        .map { it?.toDomain() }

    val allAppPolicies: Flow<List<AppPolicy>> = policyDao.getAllAppPolicies()
        .map { list -> list.map { it.toDomain() } }

    val allChatPolicies: Flow<List<ChatPolicy>> = policyDao.getAllChatPolicies()
        .map { list -> list.map { it.toDomain() } }

    val allGaps: Flow<List<CaptureGap>> = captureGapDao.getAllGaps()
        .map { list -> list.map { it.toDomain() } }

    val gapCount: Flow<Int> = captureGapDao.observeGapCount()

    fun searchNotifications(
        query: String,
        type: NotificationType? = null,
        packageName: String? = null,
        from: Long = Long.MIN_VALUE,
        until: Long = Long.MAX_VALUE,
        newestFirst: Boolean = true,
        limit: Int = 200
    ): Flow<List<NotificationItem>> {
        val pattern = query.trim().takeIf { it.isNotEmpty() }?.let {
            "%" + it.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%"
        }
        return notificationDao.observeTimeline(pattern, type?.name, packageName, from, until, newestFirst, limit)
            .map { rows -> rows.map { it.toDomain() } }
    }

    suspend fun getArchive(): List<NotificationItem> = notificationDao.getArchive().map { it.toDomain() }

    suspend fun deleteById(id: Long): Int {
        return notificationDao.deleteById(id)
    }

    suspend fun deleteByIds(ids: List<Long>): Int {
        return database.withTransaction {
            ids.chunked(900).sumOf { notificationDao.deleteByIds(it) }
        }
    }

    suspend fun deleteByPackage(packageName: String): Int {
        return notificationDao.deleteByPackage(packageName)
    }

    suspend fun deleteByConversation(packageName: String, conversationId: String): Int {
        return notificationDao.deleteByConversation(packageName, conversationId)
    }

    suspend fun deleteAll(): Int {
        return notificationDao.deleteAll()
    }

    suspend fun cleanExpired(): Int {
        return notificationDao.deleteExpired(System.currentTimeMillis())
    }

    suspend fun setAppPolicy(packageName: String, appName: String, policy: RecordingPolicy, retentionHours: Long) {
        policyDao.insertOrUpdateAppPolicy(
            AppPolicyEntity(
                packageName = packageName,
                appName = appName,
                policy = policy.name,
                retentionDurationHours = retentionHours
            )
        )
    }

    suspend fun deleteAppPolicy(packageName: String) {
        policyDao.deleteAppPolicy(packageName)
    }

    suspend fun setChatPolicy(
        packageName: String,
        conversationId: String,
        conversationName: String,
        policy: RecordingPolicy,
        retentionHours: Long
    ) {
        val id = "${packageName}_$conversationId"
        policyDao.insertOrUpdateChatPolicy(
            ChatPolicyEntity(
                id = id,
                packageName = packageName,
                conversationId = conversationId,
                conversationName = conversationName,
                policy = policy.name,
                retentionDurationHours = retentionHours
            )
        )
    }

    suspend fun deleteChatPolicy(id: String) {
        policyDao.deleteChatPolicy(id)
    }

    suspend fun recordGap(disconnectedAt: Long, reconnectedAt: Long, reason: String = "Service Disconnected") {
        val duration = (reconnectedAt - disconnectedAt).coerceAtLeast(0)
        captureGapDao.insertGap(
            CaptureGapEntity(
                disconnectedAt = disconnectedAt,
                reconnectedAt = reconnectedAt,
                durationMs = duration,
                reason = reason
            )
        )
    }

    suspend fun clearGaps() {
        captureGapDao.clearGaps()
    }

    // Export formats
    fun exportAsText(items: List<NotificationItem>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val builder = StringBuilder()
        builder.append("=== NeverMiss export (${items.size} records) ===\n\n")
        items.forEach { item ->
            val dateStr = dateFormat.format(Date(item.timestamp))
            builder.append("[$dateStr] ${item.appName} (${item.packageName})\n")
            if (!item.conversationName.isNullOrBlank()) {
                builder.append("Conversation: ${item.conversationName}\n")
            }
            if (!item.sender.isNullOrBlank()) {
                builder.append("Sender: ${item.sender}\n")
            }
            builder.append("Title: ${item.title}\n")
            builder.append("Text: ${item.text}\n")
            builder.append("Type: ${item.type.name} | Policy: ${item.retentionType.name}\n")
            builder.append("--------------------------------------------------\n")
        }
        return builder.toString()
    }

    fun exportAsCsv(items: List<NotificationItem>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val builder = StringBuilder()
        builder.append("ID,Timestamp,Date,App Name,Package,Conversation,Sender,Title,Text,Type,Policy\n")
        items.forEach { item ->
            val dateStr = dateFormat.format(Date(item.timestamp))
            builder.append(item.id).append(",")
            builder.append(item.timestamp).append(",")
            builder.append(escapeCsv(dateStr)).append(",")
            builder.append(escapeCsv(item.appName)).append(",")
            builder.append(escapeCsv(item.packageName)).append(",")
            builder.append(escapeCsv(item.conversationName ?: "")).append(",")
            builder.append(escapeCsv(item.sender ?: "")).append(",")
            builder.append(escapeCsv(item.title)).append(",")
            builder.append(escapeCsv(item.text)).append(",")
            builder.append(escapeCsv(item.type.name)).append(",")
            builder.append(escapeCsv(item.retentionType.name)).append("\n")
        }
        return builder.toString()
    }

    fun exportAsJson(items: List<NotificationItem>): String {
        val jsonArray = JSONArray()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("timestamp", item.timestamp)
            obj.put("formattedDate", dateFormat.format(Date(item.timestamp)))
            obj.put("appName", item.appName)
            obj.put("packageName", item.packageName)
            obj.put("title", item.title)
            obj.put("text", item.text)
            obj.put("sender", item.sender ?: JSONObject.NULL)
            obj.put("conversationId", item.conversationId ?: JSONObject.NULL)
            obj.put("conversationName", item.conversationName ?: JSONObject.NULL)
            obj.put("type", item.type.name)
            obj.put("policy", item.retentionType.name)
            obj.put("fingerprint", item.fingerprint)
            jsonArray.put(obj)
        }
        return jsonArray.toString(2)
    }

    private fun escapeCsv(value: String): String {
        val formula = value.trimStart().firstOrNull() in setOf('=', '+', '-', '@')
        val cell = if (formula) "'$value" else value
        val replaced = cell.replace("\"", "\"\"")
        return "\"$replaced\""
    }
}
