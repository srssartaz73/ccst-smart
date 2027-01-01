package com.srs.darkspace.ccstsmart.data

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CcstUpdateJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val base = CcstAuthManager.getCloudUrl(applicationContext)
                if (base.startsWith("https://")) {
                    val pulled = CcstCloudSync.pullFromFirebase(applicationContext)
                    pulled.onSuccess { snapshot ->
                        val latestNotice = snapshot.notices.firstOrNull()
                        if (latestNotice != null && CcstNotificationHelper.shouldSendReminder(applicationContext, latestNotice.id)) {
                            CcstNotificationHelper.showNotification(
                                applicationContext,
                                latestNotice.id.hashCode(),
                                "CCST Notice: ${latestNotice.title}",
                                latestNotice.body
                            )
                        }
                        val todayIso = CcstRepository.todayIso()
                        val todayHw = snapshot.dailyHomework.firstOrNull { it.dateIso == todayIso }
                        if (todayHw != null && CcstNotificationHelper.shouldSendReminder(applicationContext, todayHw.id)) {
                            CcstNotificationHelper.showNotification(
                                applicationContext,
                                todayHw.id.hashCode(),
                                "Today's Homework (${todayHw.className})",
                                "${todayHw.items.size} subjects updated. Tap to view diary."
                            )
                        }
                    }
                }
            } catch (_: Exception) { }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    companion object {
        private const val JOB_ID = 4401

        fun schedulePeriodic(ctx: Context) {
            try {
                val js = ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                val comp = ComponentName(ctx, CcstUpdateJobService::class.java)
                val intervalMs = 3L * 60L * 60L * 1000L // every 3 hours
                val info = JobInfo.Builder(JOB_ID, comp)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(intervalMs)
                    .setPersisted(false)
                    .build()
                js.schedule(info)
            } catch (_: Exception) { }
        }
    }
}
