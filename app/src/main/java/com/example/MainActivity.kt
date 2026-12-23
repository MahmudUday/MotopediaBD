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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeMode
import androidx.lifecycle.ViewModelProvider
import com.example.ui.components.MotopediaSplashScreen
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
  var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
  var downloadingUpdate by remember { mutableStateOf(false) }
  var updateProgress by remember { mutableStateOf(0) }
  var updateError by remember { mutableStateOf<String?>(null) }
  val updateScope = androidx.compose.runtime.rememberCoroutineScope()

  // Check the latest stable GitHub release on every fresh app launch.
  LaunchedEffect(Unit) {
    delay(2200)
    try {
      availableUpdate = AppUpdateManager.checkForUpdate()
    } catch (_: Exception) {
      // Keep startup quiet when the network is unavailable; Settings retains manual checking.
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    MotopediaApp(viewModel = viewModel)
    AnimatedVisibility(
      visible = showSplash,
      exit = fadeOut(animationSpec = tween(durationMillis = 240)),
    ) {
      MotopediaSplashScreen(language = settings.language, themeMode = settings.themeMode, onFinished = { showSplash = false })
    }
  }

  availableUpdate?.let { info ->
    Dialog(
      onDismissRequest = { if (!downloadingUpdate) availableUpdate = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      val dark = darkTheme
      val panel = if (dark) Color(0xFF111317) else Color(0xFFFFFFFF)
      val panelAlt = if (dark) Color(0xFF1B1F25) else Color(0xFFF1F2F5)
      val border = if (dark) Color(0xFF383E48) else Color(0xFFE0E2E7)
      Surface(
        modifier = androidx.compose.ui.Modifier
          .fillMaxWidth()
          .padding(horizontal = 22.dp),
        shape = RoundedCornerShape(30.dp),
        color = panel,
        border = BorderStroke(1.dp, border),
        shadowElevation = 22.dp,
      ) {
        Column(
          modifier = androidx.compose.ui.Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = androidx.compose.ui.Modifier
              .fillMaxWidth()
              .height(142.dp)
              .clip(RoundedCornerShape(22.dp))
              .background(
                Brush.linearGradient(
                  listOf(
                    if (dark) Color(0xFF351719) else Color(0xFFFFE8E7),
                    if (dark) Color(0xFF171A20) else Color(0xFFF4F4F6),
                    if (dark) Color(0xFF242A33) else Color(0xFFE9ECF1),
                  )
                )
              ),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
              androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = if (dark) Color(0xFFFF5A57) else Color(0xFFB71C1C),
                modifier = androidx.compose.ui.Modifier.size(48.dp),
              )
              Text(
                text = "MOTOPEDIA BD",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp),
                color = if (dark) Color.White else Color(0xFF17191D),
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = if (dark) Color(0xFF4A1719) else Color(0xFFFFDAD8),
              ) {
                Text(
                  text = if (settings.language == com.example.data.local.AppLanguage.BN) "নতুন সংস্করণ" else "NEW VERSION",
                  modifier = androidx.compose.ui.Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                  color = if (dark) Color(0xFFFFDAD8) else Color(0xFF8F1118),
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
              text = if (settings.language == com.example.data.local.AppLanguage.BN) "নতুন আপডেট এসেছে" else "A fresh ride is ready",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = if (dark) Color.White else Color(0xFF17191D),
            )
            Text(
              text = if (settings.language == com.example.data.local.AppLanguage.BN)
                "Motopedia BD-এর নতুন সংস্করণ ডাউনলোড করে আরও ভালো অভিজ্ঞতা নাও।"
              else "Update Motopedia BD to enjoy the latest improvements and a smoother experience.",
              style = MaterialTheme.typography.bodyMedium,
              color = if (dark) Color(0xFFB7BEC8) else Color(0xFF59616C),
            )
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = panelAlt,
            border = BorderStroke(1.dp, border),
          ) {
            Row(
              modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (settings.language == com.example.data.local.AppLanguage.BN) "নতুন ভার্সন" else "LATEST VERSION", style = MaterialTheme.typography.labelSmall, color = if (dark) Color(0xFF9DA4AE) else Color(0xFF68717D))
                Text("v${info.version}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (dark) Color.White else Color(0xFF17191D))
              }
              Surface(shape = RoundedCornerShape(50), color = if (dark) Color(0xFF173B2C) else Color(0xFFE2F4EA)) {
                Text(
                  if (settings.language == com.example.data.local.AppLanguage.BN) "আপডেট প্রস্তুত" else "UPDATE READY",
                  modifier = androidx.compose.ui.Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (dark) Color(0xFF80D8A8) else Color(0xFF176B43),
                )
              }
            }
          }

          if (downloadingUpdate) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
              androidx.compose.material3.LinearProgressIndicator(
                progress = { updateProgress / 100f },
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = panelAlt,
              )
              Text(
                if (settings.language == com.example.data.local.AppLanguage.BN) "ডাউনলোড হচ্ছে… $updateProgress%" else "Downloading update… $updateProgress%",
                style = MaterialTheme.typography.labelMedium,
                color = if (dark) Color(0xFFB7BEC8) else Color(0xFF59616C),
              )
            }
          }
          updateError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }

          Button(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth().height(54.dp),
            enabled = !downloadingUpdate,
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (dark) Color(0xFFE53935) else Color(0xFFB71C1C),
              contentColor = Color.White,
              disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            ),
            onClick = {
              updateScope.launch {
                downloadingUpdate = true
                updateError = null
                try {
                  val id = AppUpdateManager.enqueueDownload(context, info)
                  var finished = false
                  while (!finished) {
                    val status = AppUpdateManager.getDownloadProgress(context, id)
                    if (status == null) {
                      updateError = if (settings.language == com.example.data.local.AppLanguage.BN) "ডাউনলোড পাওয়া যায়নি। আবার চেষ্টা করো।" else "Download could not be found. Please retry."
                      finished = true
                    } else {
                      updateProgress = status.percent
                      when (status.status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                          val uri = status.apkUri
                          if (uri == null) {
                            updateError = "Downloaded APK could not be opened."
                          } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                            updateError = if (settings.language == com.example.data.local.AppLanguage.BN) "Install unknown apps অনুমতি চালু করে আবার Install চাপো।" else "Allow this app to install unknown apps, then retry."
                            runCatching {
                              context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)))
                            }
                          } else {
                            runCatching { context.startActivity(AppUpdateManager.createInstallIntent(context, uri)) }
                              .onFailure { updateError = it.message ?: "Android installer could not be opened." }
                          }
                          finished = true
                        }
                        DownloadManager.STATUS_FAILED -> {
                          updateError = "Download failed (code ${status.reason}). Please retry."
                          finished = true
                        }
                        else -> delay(650)
                      }
                    }
                  }
                } catch (error: Exception) {
                  updateError = error.message ?: "Could not download the update."
                } finally {
                  downloadingUpdate = false
                }
              }
            },
          ) {
            if (downloadingUpdate) {
              CircularProgressIndicator(modifier = androidx.compose.ui.Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
              Spacer(androidx.compose.ui.Modifier.size(9.dp))
              Text(if (settings.language == com.example.data.local.AppLanguage.BN) "ডাউনলোড হচ্ছে" else "Downloading…")
            } else {
              Text(if (settings.language == com.example.data.local.AppLanguage.BN) "আপডেট ইনস্টল করো" else "Update now", style = MaterialTheme.typography.titleMedium)
            }
          }
          androidx.compose.material3.TextButton(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
            enabled = !downloadingUpdate,
            onClick = { availableUpdate = null },
          ) {
            Text(if (settings.language == com.example.data.local.AppLanguage.BN) "পরে করব" else "Maybe later", color = if (dark) Color(0xFFB7BEC8) else Color(0xFF59616C))
          }
        }
      }
    }
  }
}
