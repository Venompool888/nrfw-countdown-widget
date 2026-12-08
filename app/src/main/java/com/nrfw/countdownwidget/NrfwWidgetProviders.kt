package com.nrfw.countdownwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

abstract class BaseNrfwWidgetProvider(private val size: WidgetSize) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val cfg = WidgetPrefs.load(context)
        for (id in appWidgetIds) {
            pushUpdate(context, appWidgetManager, id, cfg, size)
        }
        WidgetUpdateScheduler.ensureScheduled(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.ensureScheduled(context)
    }

    override fun onDisabled(context: Context) {
        if (!WidgetUpdateScheduler.hasAnyActiveWidgets(context)) {
            WidgetUpdateScheduler.cancelAll(context)
        }
    }

    companion object {
        fun pushUpdate(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            cfg: WidgetConfig,
            size: WidgetSize
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_canvas)
            val bmp = WidgetArtworkRenderer.render(context, cfg, size)
            views.setImageViewBitmap(R.id.widget_image, bmp)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_image, pi)
            manager.updateAppWidget(widgetId, views)
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val cfg = WidgetPrefs.load(context)
            val pairs = listOf(
                NrfwWidget4x2Provider::class.java to WidgetSize.SIZE_4X2,
                NrfwWidget4x3Provider::class.java to WidgetSize.SIZE_4X3,
                NrfwWidget4x1Provider::class.java to WidgetSize.SIZE_4X1,
                NrfwWidget2x2Provider::class.java to WidgetSize.SIZE_2X2
            )
            for ((cls, sz) in pairs) {
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                for (id in ids) {
                    pushUpdate(context, manager, id, cfg, sz)
                }
            }
        }
    }
}

class NrfwWidget4x2Provider : BaseNrfwWidgetProvider(WidgetSize.SIZE_4X2)
class NrfwWidget4x3Provider : BaseNrfwWidgetProvider(WidgetSize.SIZE_4X3)
class NrfwWidget4x1Provider : BaseNrfwWidgetProvider(WidgetSize.SIZE_4X1)
class NrfwWidget2x2Provider : BaseNrfwWidgetProvider(WidgetSize.SIZE_2X2)

class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (WidgetUpdateScheduler.hasAnyActiveWidgets(context)) {
            BaseNrfwWidgetProvider.updateAllWidgets(context)
            WidgetUpdateScheduler.scheduleNextMinuteAlarm(context)
        }
    }
}

class WidgetRefreshWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (WidgetUpdateScheduler.hasAnyActiveWidgets(applicationContext)) {
            BaseNrfwWidgetProvider.updateAllWidgets(applicationContext)
            WidgetUpdateScheduler.scheduleNextMinuteAlarm(applicationContext)
        }
        return Result.success()
    }
}

class RemoteScheduleSyncWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val result = withContext(Dispatchers.IO) {
            val syncResult = RemoteScheduleSync.syncNow(applicationContext, force = false)
            if (AppUpdateChecker.shouldAutoCheck(applicationContext)) {
                AppUpdateChecker.checkForUpdate(applicationContext, force = false)
            }
            syncResult
        }
        if (result is ScheduleSyncResult.Updated && WidgetUpdateScheduler.hasAnyActiveWidgets(applicationContext)) {
            BaseNrfwWidgetProvider.updateAllWidgets(applicationContext)
        }
        return Result.success()
    }
}

object WidgetUpdateScheduler {
    private const val ACTION_MINUTE_TICK = "com.nrfw.countdownwidget.ACTION_MINUTE_TICK"
    private const val WORK_NAME = "nrfw_widget_periodic_refresh"
    private const val WORK_NAME_SCHEDULE_SYNC = "nrfw_remote_schedule_sync"

    fun hasAnyActiveWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val classes = listOf(
            NrfwWidget4x2Provider::class.java,
            NrfwWidget4x3Provider::class.java,
            NrfwWidget4x1Provider::class.java,
            NrfwWidget2x2Provider::class.java
        )
        return classes.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    }

    fun ensureScheduled(context: Context) {
        ensureScheduleSyncScheduled(context)
        if (!hasAnyActiveWidgets(context)) return
        scheduleNextMinuteAlarm(context)
        val workReq = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workReq
        )
    }

    fun ensureScheduleSyncScheduled(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val syncReq = PeriodicWorkRequestBuilder<RemoteScheduleSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME_SCHEDULE_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            syncReq
        )
    }

    fun scheduleNextMinuteAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val nextMinute = ((now / 60_000L) + 1L) * 60_000L + 300L
        am.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingTickIntent(context))
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        am?.cancel(pendingTickIntent(context))
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(WORK_NAME)
        wm.cancelUniqueWork(WORK_NAME_SCHEDULE_SYNC)
    }

    private fun pendingTickIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetTickReceiver::class.java).apply {
            action = ACTION_MINUTE_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
