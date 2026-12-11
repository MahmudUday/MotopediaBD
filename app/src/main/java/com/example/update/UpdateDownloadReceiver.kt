package com.example.update

import android.app.DownloadManager
import android.app.PendingIntent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

class UpdateDownloadReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
    val completedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
    val prefs = context.getSharedPreferences("motopedia_app_updates", Context.MODE_PRIVATE)
    if (completedId <= 0L || completedId != prefs.getLong("latest_download_id", -2L)) return

    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val cursor = manager.query(DownloadManager.Query().setFilterById(completedId))
    val downloadResult = cursor.use { result ->
      if (!result.moveToFirst()) return
      Triple(
        result.getInt(result.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
        result.getInt(result.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)),
        manager.getUriForDownloadedFile(completedId),
      )
    }
    val success = downloadResult.first == DownloadManager.STATUS_SUCCESSFUL && downloadResult.third != null
    val launchIntent = Intent(context, MainActivity::class.java).apply {
      if (success) putExtra(MainActivity.EXTRA_INSTALL_UPDATE_ID, completedId)
      addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
    val pendingIntent = PendingIntent.getActivity(context, completedId.toInt(), launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    if (Build.VERSION.SDK_INT >= 33 &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return

    val title = if (success) "MotopediaBD update ready" else "MotopediaBD download failed"
    val message = if (success) "Tap to install version ${prefs.getString("latest_download_version", "")}."
      else "Download failed (code ${downloadResult.second}). Check your connection and try again."
    val notification = NotificationCompat.Builder(context, MainActivity.UPDATE_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(message)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .build()
    NotificationManagerCompat.from(context).notify(MainActivity.UPDATE_NOTIFICATION_ID, notification)
  }
}
