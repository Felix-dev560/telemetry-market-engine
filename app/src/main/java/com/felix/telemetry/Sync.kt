package com.felix.telemetry

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONArray
import java.util.concurrent.TimeUnit

object Sync {
    private const val WORK_NAME = "sync-sessions"

    /** Retries sending finished sessions every 15 minutes whenever the phone is online. */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Sends finished sessions not yet on the server. Returns false if it should be tried again. */
    fun run(context: Context): Boolean {
        val auth = AuthStore(context)
        val sessions = SessionStore(context)
        if (!auth.isLoggedIn()) return true

        val pending = sessions.unsynced()
        if (pending.isEmpty()) return true
        val rows = JSONArray()
        pending.forEach { rows.put(sessions.toJson(it)) }

        val result = auth.call("/api/sessions", rows) ?: return false
        return when (result.code) {
            200 -> {
                sessions.markSynced(pending.map { it.id }.toSet())
                true
            }
            // Collection is switched off, so keep the sessions on the phone until it is switched on.
            403 -> true
            else -> false
        }
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result =
        if (Sync.run(applicationContext)) Result.success() else Result.retry()
}
