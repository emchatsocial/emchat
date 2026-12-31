package social.emchat.android

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.serialization.encodeToString
import social.emchat.Api
import social.emchat.Pulse
import social.emchat.R
import social.emchat.T
import social.emchat.Words
import social.emchat.json
import java.util.concurrent.TimeUnit

/**
 * Looks for news every 15 minutes while the app is closed, directly at the EMChat server and without any
 * other company in between. The notification only says that something is new, never from whom or what.
 */
class News(context: Context, work: WorkerParameters) : CoroutineWorker(context, work) {
    override suspend fun doWork(): Result {
        val phone = applicationContext as Phone
        if (phone.app.active) return Result.success()
        val token = phone.device.load("token")?.decodeToString() ?: return Result.success()
        val api = Api(phone.device.server, { Words.language }) { clear(applicationContext) } // signed out from another device
        api.token = token
        val now = try { api.get<Pulse>("/pulse", "background" to 1) } catch (_: Exception) { return Result.success() }
        val before = phone.device.load(SEEN)?.let { runCatching { json.decodeFromString<Pulse>(it.decodeToString()) }.getOrNull() } ?: Pulse()
        if (phone.app.active) return Result.success()
        tell(CHATS, 1, T("Messages"), T("You have new messages"), now.messages + now.requests, before.messages + before.requests)
        tell(ALERTS, 2, T("Notifications"), T("You have new notifications"), now.notifications, before.notifications)
        seen(phone.device, now)
        return Result.success()
    }

    private fun tell(channel: String, id: Int, name: String, text: String, now: Int, before: Int) {
        val c = applicationContext
        val manager = c.getSystemService(NotificationManager::class.java)
        if (now == 0) return manager.cancel(id)
        if (now <= before) return
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        manager.createNotificationChannel(NotificationChannel(channel, name, if (channel == CHATS) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(c, MainActivity::class.java).putExtra(OPEN, channel).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        manager.notify(
            id,
            Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.news)
                .setContentTitle("EMChat")
                .setContentText(text)
                .setNumber(now)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .build(),
        )
    }

    companion object {
        const val OPEN = "open"
        const val CHATS = "chats"
        const val ALERTS = "alerts"
        private const val SEEN = "seen"
        private const val WORK = "news"

        fun start(context: Context) {
            val every = PeriodicWorkRequestBuilder<News>(15, TimeUnit.MINUTES)
                .setInitialDelay(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, every)
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
            clear(context)
        }

        fun clear(context: Context) = context.getSystemService(NotificationManager::class.java).cancelAll()

        /** Remembers what the member already knows about, so only something newer is announced. */
        fun seen(device: AndroidDevice, pulse: Pulse) = device.save(SEEN, json.encodeToString(pulse).toByteArray())
    }
}
