package io.github.aliomar139.nevermiss.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ExpiredHistoryJob : JobService() {
    private var cleanup: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        cleanup = CoroutineScope(Dispatchers.Main.immediate).launch(Dispatchers.IO) {
            val retry = try {
                val now = System.currentTimeMillis()
                if (NotificationRecorderService.isServiceConnected.value) {
                    PreferencesRepository(applicationContext).markAlive(now)
                }
                AppDatabase.getInstance(applicationContext).notificationDao().deleteExpired(now)
                File(cacheDir, "exports").listFiles()?.forEach { file ->
                    if (file.lastModified() < now - 86_400_000L) file.delete()
                }
                false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w(TAG, "Scheduled cleanup failed", failure)
                true
            }
            withContext(Dispatchers.Main) { jobFinished(params, retry) }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        cleanup?.cancel()
        return true
    }

    override fun onDestroy() {
        cleanup?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ExpiredHistoryJob"
        private const val JOB_ID = 1

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, ExpiredHistoryJob::class.java))
                .setPeriodic(15 * 60_000L)
                .setPersisted(true)
                .build()
            if (scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS) {
                Log.w(TAG, "Android could not schedule expiry cleanup")
            }
        }
    }
}
