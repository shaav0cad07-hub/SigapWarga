package com.kelompok.sigapwarga.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kelompok.sigapwarga.R
import com.kelompok.sigapwarga.data.local.AppDatabase
import com.kelompok.sigapwarga.data.local.SessionManager
import com.kelompok.sigapwarga.data.repository.SigapWargaRepository

class ReportSyncAndReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getDatabase(applicationContext)
        val reportDao = db.reportDao()
        val repository = SigapWargaRepository(db.userDao(), reportDao)
        val session = SessionManager(applicationContext)

        if (session.isInternetAvailable()) {
            val unsynced = reportDao.getUnsyncedReportsSync()
            var uploadedCount = 0
            for (report in unsynced) {
                if (repository.pushReportToCloud(report)) {
                    uploadedCount++
                }
            }
            if (uploadedCount > 0) {
                showNotification(
                    notificationId = 301,
                    title = "SigapWarga: $uploadedCount Laporan Offline Terkirim!",
                    message = "Laporan tanpa kuota berhasil diunggah ke server real-time."
                )
            }
        }

        val unresolved = reportDao.getUnresolvedReportsSync()
        if (unresolved.isNotEmpty()) {
            showNotification(
                notificationId = 302,
                title = "SigapWarga: ${unresolved.size} Laporan Menunggu",
                message = "Laporan '${unresolved.first().title}' (${unresolved.first().district}) menunggu tindak lanjut."
            )
        }

        return Result.success()
    }

    private fun showNotification(notificationId: Int, title: String, message: String) {
        val channelId = "sigapwarga_channel"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Notifikasi Laporan SigapWarga",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(notificationId, notification)
    }
}
