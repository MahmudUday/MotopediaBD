package com.example.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import com.example.BuildConfig
import com.example.data.remote.SupabaseClientFactory
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
  @Json(name = "tag_name") val tagName: String,
  @Json(name = "html_url") val htmlUrl: String,
  val body: String? = null,
  val draft: Boolean = false,
  @Json(name = "prerelease") val preRelease: Boolean = false,
  val assets: List<GitHubReleaseAssetDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAssetDto(
  val name: String,
  @Json(name = "browser_download_url") val browserDownloadUrl: String,
  @Json(name = "content_type") val contentType: String? = null,
)

private interface GitHubReleaseApi {
  @GET("repos/MahmudUday/MotopediaBD/releases/latest")
  suspend fun latestRelease(): GitHubReleaseDto
}

data class AppUpdateInfo(
  val version: String,
  val releaseNotes: String,
  val releaseUrl: String,
  val apkUrl: String,
)

data class AppDownloadProgress(
  val status: Int,
  val downloadedBytes: Long,
  val totalBytes: Long,
  val reason: Int,
  val apkUri: Uri?,
) {
  val percent: Int get() = if (totalBytes > 0L) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
}

object AppUpdateManager {
  private val api: GitHubReleaseApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.github.com/")
      .addConverterFactory(MoshiConverterFactory.create(SupabaseClientFactory.moshi))
      .build()
      .create(GitHubReleaseApi::class.java)
  }

  suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
    val release = api.latestRelease()
    if (release.draft || release.preRelease) throw IOException("The latest release is not a stable public release.")
    val latestVersion = release.tagName.removePrefix("v").trim()
    if (!latestVersion.matches(Regex("\\d+(\\.\\d+){1,3}"))) {
      throw IOException("The GitHub release has an invalid version tag.")
    }
    if (compareVersions(latestVersion, BuildConfig.VERSION_NAME) <= 0) return@withContext null

    val expectedName = "MOTOPEDIA-BD-v$latestVersion-release.apk"
    val apk = release.assets.firstOrNull {
      it.name == expectedName && it.contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
    } ?: throw IOException("The latest stable release does not contain the expected APK: $expectedName")
    val trustedPrefix = "https://github.com/MahmudUday/MotopediaBD/releases/download/v$latestVersion/"
    if (!apk.browserDownloadUrl.startsWith(trustedPrefix)) {
      throw IOException("The release APK URL is not a trusted MotopediaBD download URL.")
    }
    if (!release.htmlUrl.startsWith("https://github.com/MahmudUday/MotopediaBD/releases/tag/")) {
      throw IOException("The release page URL is not trusted.")
    }

    AppUpdateInfo(latestVersion, release.body.orEmpty(), release.htmlUrl, apk.browserDownloadUrl)
  }

  fun enqueueDownload(context: Context, info: AppUpdateInfo): Long {
    val trustedPrefix = "https://github.com/MahmudUday/MotopediaBD/releases/download/v${info.version}/"
    require(info.apkUrl.startsWith(trustedPrefix)) { "Untrusted update download URL." }
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val request = DownloadManager.Request(Uri.parse(info.apkUrl))
      .setTitle("MotopediaBD ${info.version}")
      .setDescription("Downloading the signed app update")
      .setMimeType("application/vnd.android.package-archive")
      .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
      .setAllowedOverMetered(true)
      .setAllowedOverRoaming(false)
      .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "MotopediaBD-${info.version}.apk")
    val id = manager.enqueue(request)
    context.getSharedPreferences("motopedia_app_updates", Context.MODE_PRIVATE)
      .edit()
      .putLong("latest_download_id", id)
      .putString("latest_download_version", info.version)
      .apply()
    return id
  }

  fun getDownloadProgress(context: Context, downloadId: Long): AppDownloadProgress? {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
    return cursor.use { result ->
      if (!result.moveToFirst()) return@use null
      AppDownloadProgress(
        status = result.getInt(result.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
        downloadedBytes = result.getLong(result.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
        totalBytes = result.getLong(result.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
        reason = result.getInt(result.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)),
        apkUri = manager.getUriForDownloadedFile(downloadId),
      )
    }
  }

  fun createInstallIntent(context: Context, apkUri: Uri): Intent =
    Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(apkUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

  private fun compareVersions(left: String, right: String): Int {
    val a = left.split(".").map { it.toIntOrNull() ?: 0 }
    val b = right.split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
      val diff = (a.getOrNull(i) ?: 0).compareTo(b.getOrNull(i) ?: 0)
      if (diff != 0) return diff
    }
    return 0
  }
}
