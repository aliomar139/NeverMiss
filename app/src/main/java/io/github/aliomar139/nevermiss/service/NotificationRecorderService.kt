package io.github.aliomar139.nevermiss.service

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.repository.NotificationRepository
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import io.github.aliomar139.nevermiss.domain.engine.NotificationProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

class NotificationRecorderService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // shortcut: buffer callbacks for a single phone, revisit if storage cannot keep up with sustained bursts.
    private val events = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private lateinit var database: AppDatabase
    private lateinit var processor: NotificationProcessor
    private lateinit var repository: NotificationRepository
    private lateinit var preferences: PreferencesRepository
    private var lastAliveWrite = 0L

    companion object {
        private const val TAG = "NotifRecorderService"
        private const val MIN_GAP_MS = 5_000L
        private const val ALIVE_WRITE_INTERVAL_MS = 60_000L
        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        /** True once the previous session has been read and this one is on disk. */
        @Volatile
        var isSessionMarked = false
            private set

        fun isNotificationAccessGranted(context: Context): Boolean {
            val component = ComponentName(context, NotificationRecorderService::class.java)
            if (Build.VERSION.SDK_INT >= 27) {
                return context.getSystemService(NotificationManager::class.java)
                    ?.isNotificationListenerAccessGranted(component) == true
            }
            return Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == component }
        }
    }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(applicationContext)
        preferences = PreferencesRepository(applicationContext)
        repository = NotificationRepository(database)
        processor = NotificationProcessor(applicationContext, database.notificationDao(), database.policyDao(), preferences)
        ExpiredHistoryJob.schedule(this)
        serviceScope.launch {
            for (event in events) {
                try {
                    event()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Log.e(TAG, "Recorder event failed", failure)
                }
            }
        }
    }

    override fun onListenerConnected() {
        _isServiceConnected.value = true
        val connectedAt = System.currentTimeMillis()
        val active = runCatching { activeNotifications.orEmpty() }.getOrDefault(emptyArray())
        events.trySend {
            preferences.startCaptureIfNeeded(connectedAt)
            repository.cleanExpired()
            val stoppedAt = preferences.lastSession().stoppedAt(connectedAt, processExits())
            if (stoppedAt != null && connectedAt - stoppedAt >= MIN_GAP_MS) {
                repository.recordGap(stoppedAt, connectedAt)
            }
            preferences.markListening(connectedAt)
            isSessionMarked = true
            lastAliveWrite = connectedAt
            for (notification in active.sortedBy { it.postTime }) capture(notification, alreadyShowing = true)
        }
        Log.d(TAG, "Notification listener connected")
    }

    override fun onListenerDisconnected() {
        _isServiceConnected.value = false
        isSessionMarked = false
        val disconnectedAt = System.currentTimeMillis()
        events.trySend { preferences.markDisconnected(disconnectedAt) }
        if (isNotificationAccessGranted(this)) {
            requestRebind(ComponentName(this, NotificationRecorderService::class.java))
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) events.trySend { capture(sbn) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null) events.trySend { processor.onNotificationRemoved(sbn) }
    }

    /** Android 11+ keeps the times of recent process deaths, including kills that skip onDestroy. */
    private fun processExits(): List<Long> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        return runCatching {
            getSystemService(ActivityManager::class.java)
                ?.getHistoricalProcessExitReasons(null, 0, 0)?.map { it.timestamp }
        }.getOrNull().orEmpty()
    }

    private suspend fun noteAlive() {
        val now = System.currentTimeMillis()
        if (now - lastAliveWrite < ALIVE_WRITE_INTERVAL_MS) return
        lastAliveWrite = now
        preferences.markAlive(now)
    }

    private suspend fun capture(sbn: StatusBarNotification, alreadyShowing: Boolean = false) {
        database.captureLock.withLock {
            val recordAfter = preferences.recordAfterFlow.first() ?: return
            val parsed = processor.parseStatusBarNotification(sbn) ?: return
            processor.processNotification(parsed, recordAfter, alreadyShowing)
        }
        noteAlive()
    }

    override fun onDestroy() {
        // The framework reports the disconnect from its own onDestroy. Closing the queue instead of
        // cancelling it lets that time, and anything still waiting, reach the disk.
        super.onDestroy()
        events.close()
    }
}
