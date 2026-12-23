package io.github.aliomar139.nevermiss.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.aliomar139.nevermiss.data.local.dao.CaptureGapDao
import io.github.aliomar139.nevermiss.data.local.dao.NotificationDao
import io.github.aliomar139.nevermiss.data.local.dao.PolicyDao
import io.github.aliomar139.nevermiss.data.local.entity.AppPolicyEntity
import io.github.aliomar139.nevermiss.data.local.entity.CaptureGapEntity
import io.github.aliomar139.nevermiss.data.local.entity.ChatPolicyEntity
import io.github.aliomar139.nevermiss.data.local.entity.NotificationEntity
import kotlinx.coroutines.sync.Mutex

@Database(
    entities = [
        NotificationEntity::class,
        AppPolicyEntity::class,
        ChatPolicyEntity::class,
        CaptureGapEntity::class
    ],
    version = 2
)
abstract class AppDatabase : RoomDatabase() {
    internal val captureLock = Mutex()

    abstract fun notificationDao(): NotificationDao
    abstract fun policyDao(): PolicyDao
    abstract fun captureGapDao(): CaptureGapDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (event in listOf("BEFORE_UPDATE", "BEFORE_DELETE", "AFTER_UPDATE", "AFTER_INSERT")) {
                    db.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_notifications_fts_$event")
                }
                db.execSQL("DROP TABLE IF EXISTS notifications_fts")
                db.execSQL("DROP INDEX IF EXISTS index_notifications_fingerprint")
                db.execSQL("ALTER TABLE notifications ADD COLUMN captureIdentity TEXT")
                db.execSQL("CREATE UNIQUE INDEX index_notifications_captureIdentity ON notifications (captureIdentity)")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notification_recorder.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
