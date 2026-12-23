package io.github.aliomar139.nevermiss.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

private const val ACTIVE = "(expiresAt IS NULL OR expiresAt > CAST(strftime('%s', 'now') AS INTEGER) * 1000)"
private const val DESCENDING = "timestamp DESC, id DESC"

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE " + ACTIVE + " ORDER BY " + DESCENDING)
    fun observeArchive(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE " + ACTIVE + " ORDER BY " + DESCENDING)
    suspend fun getArchive(): List<NotificationEntity>

    @Query(
        """
        SELECT * FROM notifications WHERE """ + ACTIVE + """
        AND (:type IS NULL OR type = :type)
        AND (:packageName IS NULL OR packageName = :packageName)
        AND timestamp >= :from AND timestamp < :until
        AND (:pattern IS NULL OR
            title LIKE :pattern ESCAPE '!' OR text LIKE :pattern ESCAPE '!' OR
             appName LIKE :pattern ESCAPE '!' OR sender LIKE :pattern ESCAPE '!' OR
             conversationName LIKE :pattern ESCAPE '!')
        ORDER BY
            CASE WHEN :newestFirst THEN timestamp END DESC,
            CASE WHEN NOT :newestFirst THEN timestamp END ASC,
            CASE WHEN :newestFirst THEN id END DESC,
            CASE WHEN NOT :newestFirst THEN id END ASC
        LIMIT :limit
        """
    )
    fun observeTimeline(
        pattern: String?, type: String?, packageName: String?, from: Long, until: Long, newestFirst: Boolean, limit: Int
    ): Flow<List<NotificationEntity>>

    @Query("SELECT DISTINCT packageName FROM notifications WHERE " + ACTIVE + " ORDER BY packageName ASC")
    fun getRecordedPackages(): Flow<List<String>>

    @Query("SELECT * FROM notifications WHERE " + ACTIVE + " ORDER BY " + DESCENDING + " LIMIT 1")
    fun observeLatestNotification(): Flow<NotificationEntity?>

    @Query("SELECT COUNT(*) FROM notifications WHERE " + ACTIVE)
    fun observeNotificationCount(): Flow<Int>

    @Query("""
        SELECT EXISTS(SELECT 1 FROM notifications
        WHERE notificationKey = :key AND timestamp = :timestamp AND title = :title AND text = :text)
    """)
    suspend fun hasMatchingAlert(key: String, timestamp: Long, title: String, text: String): Boolean

    @Query("SELECT text FROM notifications WHERE notificationKey = :key ORDER BY id DESC LIMIT :limit")
    suspend fun getLastRecordedTexts(key: String, limit: Int): List<String>

    @Query("""
        SELECT EXISTS(SELECT 1 FROM notifications
        WHERE notificationKey = :key AND type = :type AND title = :title AND timestamp >= :since)
    """)
    suspend fun hasRecorded(key: String, type: String, title: String, since: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>): List<Long>

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM notifications WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("DELETE FROM notifications WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String): Int

    @Query("DELETE FROM notifications WHERE packageName = :packageName AND conversationId = :conversationId")
    suspend fun deleteByConversation(packageName: String, conversationId: String): Int

    @Query("DELETE FROM notifications")
    suspend fun deleteAll(): Int

    @Query("DELETE FROM notifications WHERE expiresAt IS NOT NULL AND expiresAt <= :currentTime")
    suspend fun deleteExpired(currentTime: Long): Int
}
