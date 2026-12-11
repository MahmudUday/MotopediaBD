package com.example.update

import android.app.DownloadManager
import android.content.Context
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
    val latestVersion = release.tagName.removePrefix("v").trim()
    if (compareVersions(latestVersion, BuildConfig.VERSION_NAME) <= 0) return@withContext null
    val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
      ?: throw IOException("The latest GitHub Release does not contain an APK asset.")
    if (!apk.browserDownloadUrl.startsWith("https://github.com/")) {
      throw IOException("The release APK URL is not a trusted GitHub download URL.")
    }
    AppUpdateInfo(
      version = latestVersion,
      releaseNotes = release.body.orEmpty(),
      releaseUrl = release.htmlUrl,
      apkUrl = apk.browserDownloadUrl,
    )
  }

  fun enqueueDownload(context: Context, info: AppUpdateInfo): Long {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val fileName = "MotopediaBD-${info.version}.apk"
    val request = DownloadManager.Request(Uri.parse(info.apkUrl))
      .setTitle("MotopediaBD ${info.version}")
      .setDescription("Downloading app update")
      .setMimeType("application/vnd.android.package-archive")
      .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
      .setAllowedOverMetered(true)
      .setAllowedOverRoaming(false)
      .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
    val id = manager.enqueue(request)
    context.getSharedPreferences("motopedia_app_updates", Context.MODE_PRIVATE)
      .edit()
      .putLong("latest_download_id", id)
      .apply()
    return id
  }

  private fun compareVersions(left: String, right: String): Int {
    val a = left.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val b = right.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
      val diff = (a.getOrNull(i) ?: 0).compareTo(b.getOrNull(i) ?: 0)
      if (diff != 0) return diff
    }
    return 0
  }
}
