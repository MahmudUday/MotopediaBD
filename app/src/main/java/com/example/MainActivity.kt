package com.example

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeMode
import androidx.lifecycle.ViewModelProvider
import com.example.ui.components.MotopediaSplashScreen
import com.example.ui.navigation.MotopediaApp
import com.example.ui.viewmodel.MotopediaViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    createUpdateNotificationChannel()
    handleUpdateInstallIntent(intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    val app = application as MotopediaApplication
    val viewModel =
      ViewModelProvider(this, MotopediaViewModel.factory(app.repository))[MotopediaViewModel::class.java]

    setContent { MotopediaLaunch(viewModel = viewModel) }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleUpdateInstallIntent(intent)
  }

  private fun createUpdateNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        UPDATE_CHANNEL_ID,
        "App updates",
        NotificationManager.IMPORTANCE_HIGH,
      )
      getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
  }

  private fun handleUpdateInstallIntent(source: Intent?) {
    val downloadId = source?.getLongExtra(EXTRA_INSTALL_UPDATE_ID, -1L) ?: -1L
    if (downloadId <= 0L) return
    val downloadManager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
    val apkUri: Uri = downloadManager.getUriForDownloadedFile(downloadId) ?: run {
      Toast.makeText(this, "Update download is not ready yet.", Toast.LENGTH_LONG).show()
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
      startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + packageName)))
      Toast.makeText(this, "Allow app installs, then tap the update notification again.", Toast.LENGTH_LONG).show()
      return
    }
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(apkUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { startActivity(installIntent) }
      .onFailure { Toast.makeText(this, "Could not open Android installer: " + it.message, Toast.LENGTH_LONG).show() }
  }

  companion object {
    const val EXTRA_INSTALL_UPDATE_ID = "com.example.extra.INSTALL_UPDATE_ID"
    const val UPDATE_CHANNEL_ID = "motopedia_app_updates"
    const val UPDATE_NOTIFICATION_ID = 8016
  }
}

@Composable
private fun MotopediaLaunch(viewModel: MotopediaViewModel) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val darkTheme = when (settings.themeMode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
  }
  SideEffect {
    val activity = context as? ComponentActivity
    activity?.window?.let { window ->
      WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = !darkTheme
        isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }
  var showSplash by remember { mutableStateOf(true) }

  Box(modifier = Modifier.fillMaxSize()) {
    MotopediaApp(viewModel = viewModel)
    AnimatedVisibility(
      visible = showSplash,
      exit = fadeOut(animationSpec = tween(durationMillis = 240)),
    ) {
      MotopediaSplashScreen(language = settings.language, themeMode = settings.themeMode, onFinished = { showSplash = false })
    }
  }
}
