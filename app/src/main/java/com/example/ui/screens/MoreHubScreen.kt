package com.example.ui.screens

import android.Manifest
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
import com.example.data.local.AppLanguage
import com.example.data.local.UserSettings
import com.example.data.remote.SupabaseClientFactory
import com.example.data.repository.SyncResult
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.IceAccent
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.SyncUiState
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import kotlinx.coroutines.launch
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
  onSyncNow: () -> Unit,
) {
  val context = LocalContext.current
  val isBn = settings.language == AppLanguage.BN
  var permissionDeniedNote by remember { mutableStateOf(false) }
  var checkingUpdate by remember { mutableStateOf(false) }
  var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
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
    modifier = Modifier.fillMaxSize().background(AmoledBlack),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(strings.navMore, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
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
      MoreMenuCard(
        icon = Icons.Filled.Calculate,
        title = strings.budgetFinder,
        subtitle = if (isBn) "বাজেট ও ব্যবহার অনুযায়ী সেরা বাইক খুঁজুন" else "Find best motorcycles for your BDT budget",
        onClick = onOpenBudgetFinder,
        modifier = Modifier.testTag("more_budget_finder"),
      )
    }
    item {
      MoreMenuCard(
        icon = Icons.Filled.Storefront,
        title = strings.showroomDirectory,
        subtitle = if (isBn) "৮টি বিভাগের অনুমোদিত শোরুম ও ঠিকানা" else "Authorized Bangladesh distributors across 8 divisions",
        onClick = onOpenShowrooms,
        modifier = Modifier.testTag("more_showrooms"),
      )
    }
    item {
      MoreMenuCard(
        icon = Icons.Filled.Build,
        title = strings.maintenanceGuides,
        subtitle = if (isBn) "ব্রেক-ইন, বর্ষায় চেইন যত্ন ও ব্রেক ট্রাবলশুটিং" else "Oil intervals, monsoon care, FI & brake troubleshooting",
        onClick = onOpenGuides,
        modifier = Modifier.testTag("more_guides"),
      )
    }
    item {
      MoreMenuCard(
        icon = Icons.AutoMirrored.Filled.MenuBook,
        title = strings.techEncyclopedia,
        subtitle = if (isBn) "ABS, স্লিপার ক্লাচ, DOHC, USD ফর্ক ও টর্ক" else "ABS, Slipper Clutch, DOHC, Cooling & Torque explained",
        onClick = onOpenEncyclopedia,
        modifier = Modifier.testTag("more_encyclopedia"),
      )
    }
    item {
      MoreMenuCard(
        icon = Icons.Filled.Notifications,
        title = strings.notifications,
        subtitle = if (isBn) "${unreadNotifications}টি অপঠিত অ্যালার্ট" else "$unreadNotifications unread price & launch alerts",
        onClick = onOpenNotifications,
        modifier = Modifier.testTag("more_notifications"),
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
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteBorder),
      ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = IceAccent)
            Column(Modifier.weight(1f)) {
              Text(if (isBn) "অ্যাপ আপডেট" else "App Updates", color = PureWhite, style = MaterialTheme.typography.titleMedium)
              Text("Current v" + BuildConfig.VERSION_NAME, color = SilverSecondary, style = MaterialTheme.typography.labelSmall)
            }
          }
          Text(updateMessage, color = SilverSecondary, style = MaterialTheme.typography.bodySmall)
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
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack),
          ) {
            if (checkingUpdate) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AmoledBlack)
              Spacer(Modifier.width(8.dp))
            }
            Text(if (checkingUpdate) "Checking..." else if (isBn) "আপডেট চেক করো" else "Check for updates")
          }
          if (updateInfo != null) {
            if (updateInfo!!.releaseNotes.isNotBlank()) {
              Text(updateInfo!!.releaseNotes.take(900), color = SilverSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Button(
              onClick = {
                val info = updateInfo!!
                val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
                if (!canInstall) {
                  updateMessage = if (isBn) "Install unknown apps অনুমতি চালু করে আবার চাপো।" else "Allow this app to install unknown apps, then tap again."
                  runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))) }
                } else {
                  runCatching {
                    AppUpdateManager.enqueueDownload(context, info)
                    updateMessage = if (isBn) "ডাউনলোড শুরু হয়েছে। শেষ হলে নোটিফিকেশন থেকে Install করো।" else "Download started. Tap the notification when it finishes to install."
                  }.onFailure { updateMessage = it.message ?: "Download could not be started." }
                }
              },
              modifier = Modifier.fillMaxWidth(),
              colors = ButtonDefaults.buttonColors(containerColor = IceAccent, contentColor = AmoledBlack),
            ) { Text("Download & Install") }
            Text(
              text = if (isBn) "Android ইনস্টল করার আগে তোমার অনুমতি চাইবে।" else "Android will ask you to confirm installation; silent installation is not allowed for regular apps.",
              color = SilverSecondary,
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
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteBorder),
      ) {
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
              Icon(Icons.Filled.Translate, contentDescription = null, tint = IceAccent)
              Column {
                Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text(
                  text = if (isBn) "বাংলা (Bangla)" else "English",
                  style = MaterialTheme.typography.bodyMedium,
                  color = SilverSecondary,
                )
              }
            }
            Text(
              text = if (isBn) "EN" else "বাংলা",
              style = MaterialTheme.typography.labelLarge,
              color = IceAccent,
            )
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
              Icon(Icons.Filled.Notifications, contentDescription = null, tint = IceAccent)
              Column {
                Text(strings.notificationsToggle, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text(
                  text = if (isBn) "স্বয়ংক্রিয় ব্যাকগ্রাউন্ড সিঙ্ক অ্যালার্ট" else "Daily background price & launch alerts",
                  style = MaterialTheme.typography.bodyMedium,
                  color = SilverSecondary,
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
              colors = SwitchDefaults.colors(checkedTrackColor = IceAccent, checkedThumbColor = AmoledBlack),
            )
          }

          if (permissionDeniedNote) {
            Text(
              text =
                if (isBn) "নোটিফিকেশন অনুমতি দেওয়া হয়নি। আপনি অ্যাপের ভেতরেই সব আপডেট দেখতে পারবেন।"
                else "Notification permission denied. In-app alerts remain active inside Alerts & Updates.",
              style = MaterialTheme.typography.labelMedium,
              color = SilverSecondary,
            )
          }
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
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteBorder),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = VerifiedEmerald)
            Text(strings.cloudSyncStatus, style = MaterialTheme.typography.titleMedium, color = PureWhite)
          }

          Text(
            text =
              if (cloudConfigured) "Supabase Live Sync Connected • Last sync: $formattedTime"
              else "Verified Offline Seed Mode • Configure SUPABASE_URL & SUPABASE_ANON_KEY in Secrets for live daily sync.",
            style = MaterialTheme.typography.bodyMedium,
            color = SilverSecondary,
          )

          when (syncUiState) {
            is SyncUiState.Syncing -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = IceAccent)
                Text("Syncing...", style = MaterialTheme.typography.labelMedium, color = IceAccent)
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
              Text(text = statusMsg, style = MaterialTheme.typography.labelMedium, color = IceAccent)
            }
            else -> {}
          }

          Button(
            onClick = onSyncNow,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_now_button"),
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack),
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
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteBorder),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = if (isBn) "অ্যাপ ক্রেডিট" else "APP CREDIT",
            style = MaterialTheme.typography.labelMedium,
            color = SilverSecondary,
          )
          Text(
            text = "ORION",
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
            color = PureWhite,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelMedium,
            color = IceAccent,
          )
          Text(
            text = "Built with 🩵",
            style = MaterialTheme.typography.bodyMedium,
            color = SilverSecondary,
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
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
    border = BorderStroke(1.dp, GraphiteBorder),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(GraphiteElevated),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = IceAccent, modifier = Modifier.size(20.dp))
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SilverSecondary)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SilverSecondary)
    }
  }
}
