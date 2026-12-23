package com.example.ui.screens

import android.Manifest
import android.app.DownloadManager
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import coil.imageLoader
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.UserSettings
import com.example.data.remote.SupabaseClientFactory
import com.example.data.repository.SyncResult
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.SyncUiState
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreHubScreen(
  settings: UserSettings,
  favoritesCount: Int,
  unreadNotifications: Int,
  syncUiState: SyncUiState,
  strings: AppStrings,
  onOpenFavorites: () -> Unit,
  onOpenBudgetFinder: () -> Unit,
  onOpenShowrooms: () -> Unit,
  onOpenGuides: () -> Unit,
  onOpenEncyclopedia: () -> Unit,
  onOpenNotifications: () -> Unit,
  showImageUploadEntry: Boolean,
  onOpenImageUpload: () -> Unit,
  onToggleLanguage: () -> Unit,
  onToggleNotifications: (Boolean) -> Unit,
  onChangeTheme: (AppThemeMode) -> Unit,
  onSyncNow: () -> Unit,
) {
  val context = LocalContext.current
  val isBn = settings.language == AppLanguage.BN
  var permissionDeniedNote by remember { mutableStateOf(false) }
  var showChangelog by remember { mutableStateOf(false) }
  var cacheMessage by remember { mutableStateOf("") }
  var checkingUpdate by remember { mutableStateOf(false) }
  var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
  var downloadPercent by remember { mutableStateOf(0) }
  var downloadedApkUri by remember { mutableStateOf<Uri?>(null) }
  var downloadingUpdate by remember { mutableStateOf(false) }
  var updateMessage by remember { mutableStateOf(if (isBn) "নতুন ভার্সন খুঁজতে Check for updates চাপো।" else "Check for updates to find the latest signed release.") }
  val scope = rememberCoroutineScope()

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        permissionDeniedNote = false
        onToggleNotifications(true)
      } else {
        permissionDeniedNote = true
        onToggleNotifications(false)
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(strings.navMore, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
    }

    item {
      MoreMenuCard(
        icon = Icons.Filled.Favorite,
        title = strings.favorites,
        subtitle = if (isBn) "${favoritesCount}টি সেভ করা বাইক" else "$favoritesCount saved bikes (no account required)",
        onClick = onOpenFavorites,
        modifier = Modifier.testTag("more_favorites"),
      )
    }
    item {
      AnimatedVisibility(visible = showImageUploadEntry) {
        MoreMenuCard(
          icon = Icons.Filled.AddPhotoAlternate,
          title = if (isBn) "বাইকের ছবি যোগ করুন" else "Add Bike Image",
          subtitle = if (isBn) "গোপন Image Manager • PIN প্রয়োজন" else "Hidden image manager • PIN required",
          onClick = onOpenImageUpload,
          modifier = Modifier.testTag("more_hidden_image_upload"),
        )
      }
    }

    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("more_app_updates"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
              Text(if (isBn) "অ্যাপ আপডেট" else "App Updates", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
              Text("Current v" + BuildConfig.VERSION_NAME, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
          }
          Text(updateMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
          Button(
            onClick = {
              scope.launch {
                checkingUpdate = true
                updateInfo = null
                try {
                  updateInfo = AppUpdateManager.checkForUpdate()
                  updateMessage = if (updateInfo == null) {
                    if (isBn) "তুমি সর্বশেষ ভার্সন ব্যবহার করছ।" else "You are using the latest release."
                  } else {
                    (if (isBn) "নতুন ভার্সন " else "Version ") + updateInfo!!.version + (if (isBn) " পাওয়া গেছে।" else " is available.")
                  }
                } catch (error: Exception) {
                  updateMessage = (if (isBn) "আপডেট চেক করা যায়নি: " else "Update check failed: ") + (error.message ?: "Network error")
                } finally {
                  checkingUpdate = false
                }
              }
            },
            enabled = !checkingUpdate,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.background),
          ) {
            if (checkingUpdate) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.background)
              Spacer(Modifier.width(8.dp))
            }
            Text(if (checkingUpdate) "Checking..." else if (isBn) "আপডেট চেক করো" else "Check for updates")
          }
          if (updateInfo != null) {
            if (updateInfo!!.releaseNotes.isNotBlank()) {
              Text(updateInfo!!.releaseNotes.take(900), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            if (downloadingUpdate) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.material3.LinearProgressIndicator(
                  progress = { downloadPercent / 100f },
                  modifier = Modifier.fillMaxWidth(),
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text(
                  text = if (isBn) "ডাউনলোড হচ্ছে… $downloadPercent%" else "Downloading… $downloadPercent%",
                  color = MaterialTheme.colorScheme.primary,
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
            Button(
              onClick = {
                val readyUri = downloadedApkUri
                if (readyUri != null) {
                  val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
                  if (!canInstall) {
                    updateMessage = if (isBn) "এই অ্যাপের জন্য Install unknown apps অনুমতি চালু করো, তারপর Install চাপো।" else "Allow this app to install unknown apps, return here, then tap Install."
                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))) }
                  } else {
                    runCatching { context.startActivity(AppUpdateManager.createInstallIntent(context, readyUri)) }
                      .onFailure { updateMessage = it.message ?: "Android installer could not be opened." }
                  }
                } else if (!downloadingUpdate) {
                  val info = updateInfo!!
                  scope.launch {
                    downloadingUpdate = true
                    downloadPercent = 0
                    updateMessage = if (isBn) "নিরাপদ APK ডাউনলোড শুরু হচ্ছে…" else "Starting secure APK download…"
                    try {
                      val id = AppUpdateManager.enqueueDownload(context, info)
                      var finished = false
                      while (!finished) {
                        val status = AppUpdateManager.getDownloadProgress(context, id)
                        if (status == null) {
                          updateMessage = if (isBn) "ডাউনলোড পাওয়া যায়নি। আবার চেষ্টা করো।" else "Download could not be found. Please retry."
                          finished = true
                        } else {
                          downloadPercent = status.percent
                          when (status.status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                              downloadedApkUri = status.apkUri
                              updateMessage = if (isBn) "ডাউনলোড সম্পন্ন। Android installer খোলা হচ্ছে…" else "Download complete. Opening Android installer…"
                              val ready = status.apkUri
                              if (ready != null) {
                                val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
                                if (canInstall) {
                                  runCatching { context.startActivity(AppUpdateManager.createInstallIntent(context, ready)) }
                                    .onFailure { updateMessage = it.message ?: "Android installer could not be opened. Tap Install Update to retry." }
                                } else {
                                  updateMessage = if (isBn) "ডাউনলোড সম্পন্ন। Install unknown apps অনুমতি চালু করে ফিরে এসে Install চাপো।" else "Download complete. Allow this app to install unknown apps, return here, then tap Install."
                                  runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))) }
                                }
                              }
                              finished = true
                            }
                            DownloadManager.STATUS_FAILED -> {
                              updateMessage = (if (isBn) "ডাউনলোড ব্যর্থ: " else "Download failed: ") + status.reason
                              finished = true
                            }
                            else -> delay(650)
                          }
                        }
                      }
                    } catch (error: Exception) {
                      updateMessage = error.message ?: "Download could not be started."
                    } finally {
                      downloadingUpdate = false
                    }
                  }
                }
              },
              enabled = !checkingUpdate && !downloadingUpdate,
              modifier = Modifier.fillMaxWidth(),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.background),
            ) {
              Text(
                when {
                  downloadingUpdate -> if (isBn) "ডাউনলোড হচ্ছে…" else "Downloading…"
                  downloadedApkUri != null -> if (isBn) "Install Update" else "Install Update"
                  else -> if (isBn) "Download & Install" else "Download & Install"
                }
              )
            }
            Text(
              text = if (isBn) "ডাউনলোডের অগ্রগতি এখানেই দেখাবে। Android শেষ ধাপে তোমার Install confirmation চাইবে।" else "Download progress stays here. Android will ask you to confirm the final installation.",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }
    }

    // Settings Card (Language + Notifications)
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .testTag("more_language_row")
                .clickable(onClick = onToggleLanguage),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column {
                Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                  text = if (isBn) "বাংলা (Bangla)" else "English",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Text(
              text = if (isBn) "EN" else "বাংলা",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (isBn) "থিম" else "Appearance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(
                AppThemeMode.SYSTEM to (if (isBn) "সিস্টেম" else "System"),
                AppThemeMode.LIGHT to (if (isBn) "লাইট" else "Light"),
                AppThemeMode.DARK to (if (isBn) "ডার্ক" else "Dark"),
              ).forEach { (mode, label) ->
                FilterChip(
                  selected = settings.themeMode == mode,
                  onClick = { onChangeTheme(mode) },
                  label = { Text(label) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.background,
                  ),
                  modifier = Modifier.testTag("theme_${mode.code}"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column {
                Text(strings.notificationsToggle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                  text = if (isBn) "স্বয়ংক্রিয় ব্যাকগ্রাউন্ড সিঙ্ক অ্যালার্ট" else "Daily background price & launch alerts",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = settings.notificationsEnabled,
              onCheckedChange = { wantEnable ->
                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  val granted =
                    ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    onToggleNotifications(true)
                  } else {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                } else {
                  onToggleNotifications(wantEnable)
                }
              },
              colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary, checkedThumbColor = MaterialTheme.colorScheme.background),
            )
          }

          if (permissionDeniedNote) {
            Text(
              text =
                if (isBn) "নোটিফিকেশন অনুমতি দেওয়া হয়নি। আপনি অ্যাপের ভেতরেই সব আপডেট দেখতে পারবেন।"
                else "Notification permission denied. In-app alerts remain active inside Alerts & Updates.",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // App maintenance, release notes and device diagnostics.
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("more_advanced_settings"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
      ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(if (isBn) "অ্যাপ টুলস ও তথ্য" else "App Tools & Information", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
          Button(
            onClick = {
              context.imageLoader.memoryCache?.clear()
              cacheMessage = if (isBn) "অস্থায়ী image memory cache পরিষ্কার হয়েছে।" else "Temporary image memory cache cleared."
            },
            modifier = Modifier.fillMaxWidth().testTag("clear_image_cache"),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
          ) {
            Text(if (isBn) "ইমেজ ক্যাশ পরিষ্কার" else "Clear Image Cache")
          }
          if (cacheMessage.isNotBlank()) {
            Text(cacheMessage, style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
          }
          Row(
            modifier = Modifier.fillMaxWidth().clickable { showChangelog = !showChangelog }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(Modifier.weight(1f)) {
              Text(if (isBn) "নতুন কী এসেছে" else "What's New", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
              Text(if (isBn) "এই সংস্করণের পরিবর্তনসমূহ" else "Release notes for this version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (showChangelog) "−" else "+", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
          }
          AnimatedVisibility(visible = showChangelog) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
              listOf(
                if (isBn) "হোমের ভাসমান বাইক ছবির overlap ঠিক করা হয়েছে।" else "Fixed the misplaced floating motorcycle image on Home.",
                if (isBn) "নতুন animated floating bottom navigation।" else "Introduced a redesigned animated floating bottom navigation.",
                if (isBn) "Settings-এ image cache clear ও app diagnostics যোগ হয়েছে।" else "Added image-cache cleanup and app diagnostics in Settings.",
                if (isBn) "UI spacing, responsiveness ও stability উন্নত করা হয়েছে।" else "Improved layout responsiveness and stability.",
              ).forEach { note ->
                Text("• $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
          androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
          Text(
            text = "MotopediaBD  v${BuildConfig.VERSION_NAME}  •  Build ${BuildConfig.VERSION_CODE}\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n${if (isBn) "কোনো অ্যাকাউন্ট প্রয়োজন নেই" else "No account required • Local favorites and preferences"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Cloud Sync Status Card
    item {
      val cloudConfigured = SupabaseClientFactory.isConfigured()
      val formattedTime =
        if (settings.lastSyncEpochMs > 0L) {
          SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(settings.lastSyncEpochMs))
        } else {
          "Seed Initialized"
        }

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = VerifiedEmerald)
            Text(strings.cloudSyncStatus, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
          }

          Text(
            text =
              if (cloudConfigured) "Supabase Live Sync Connected • Last sync: $formattedTime"
              else "Verified Offline Seed Mode • Configure SUPABASE_URL & SUPABASE_ANON_KEY in Secrets for live daily sync.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          when (syncUiState) {
            is SyncUiState.Syncing -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                Text("Syncing...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
              }
            }
            is SyncUiState.Done -> {
              val statusMsg =
                when (val r = syncUiState.result) {
                  is SyncResult.Success ->
                    "Synced (${r.newModelsCount} new, ${r.priceChangesCount} price updates, ${r.newNewsCount} news, ${r.imageUrlsFetchedCount} image URLs)"
                  is SyncResult.OfflineSeedMode -> "Running on bundled verified Bangladesh dataset"
                  is SyncResult.Error -> r.message
                }
              Text(text = statusMsg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            else -> {}
          }

          Button(
            onClick = onSyncNow,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_now_button"),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.background),
          ) {
            Text(strings.syncNow)
          }
        }
      }
    }

    // App credit — intentionally the final section in More.
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("more_app_credit"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = if (isBn) "অ্যাপ ক্রেডিট" else "APP CREDIT",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "ORION",
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Built with 🩵",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun MoreMenuCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
