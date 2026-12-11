package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object SupabaseClientFactory {

  val moshi: Moshi by lazy { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }

  fun isConfigured(): Boolean {
    val url = BuildConfig.SUPABASE_URL.trim()
    val key = BuildConfig.SUPABASE_ANON_KEY.trim()
    return url.startsWith("https://") &&
      !url.contains("YOUR_SUPABASE_URL") &&
      key.length > 20 &&
      !key.contains("YOUR_SUPABASE_ANON_KEY")
  }

  private val cachedApiService: SupabaseApiService? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    buildApiService()
  }

  fun createApiService(): SupabaseApiService? = cachedApiService

  private fun buildApiService(): SupabaseApiService? {
    if (!isConfigured()) return null
    val baseUrl =
      BuildConfig.SUPABASE_URL.trim().let { if (it.endsWith("/")) it else "$it/" }
    val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()

    val authInterceptor = Interceptor { chain ->
      val request =
        chain
          .request()
          .newBuilder()
          .addHeader("apikey", anonKey)
          .addHeader("Authorization", "Bearer $anonKey")
          .addHeader("Accept", "application/json")
          .build()
      chain.proceed(request)
    }

    val loggingInterceptor =
      HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
        redactHeader("apikey")
        redactHeader("Authorization")
      }

    val client =
      OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    return Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(client)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(SupabaseApiService::class.java)
  }
}
