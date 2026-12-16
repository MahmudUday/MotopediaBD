package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApiService {

  @GET("rest/v1/brands")
  suspend fun getBrands(
    @Query("select") select: String = "*",
    @Query("is_active") isActive: String = "eq.true",
  ): List<BrandDto>

  @GET("rest/v1/models")
  suspend fun getModels(
    @Query("select") select: String = "*",
    // Include provisional models too: variants/images may reference them, and
    // existing installs need these parent rows before child records are synced.
    @Query("verification_status") status: String = "neq.disputed",
    @Query("order") order: String = "popularity_score.desc,id.asc",
    @Query("limit") limit: Int = 200,
    @Query("offset") offset: Int = 0,
  ): List<ModelDto>

  @GET("rest/v1/model_variants")
  suspend fun getVariants(
    @Query("select") select: String = "*",
    @Query("verification_status") status: String = "neq.disputed",
    @Query("order") order: String = "id.asc",
    @Query("limit") limit: Int = 500,
    @Query("offset") offset: Int = 0,
  ): List<VariantDto>

  @GET("rest/v1/model_images")
  suspend fun getImages(
    @Query("select") select: String = "*",
    @Query("verification_status") status: String = "eq.verified",
    @Query("reuse_allowed") reuseAllowed: String = "eq.true",
    @Query("permission_status") permissionStatus: String = "in.(manufacturer_authorized,distributor_authorized,editorial_permitted)",
    @Query("order") order: String = "id.asc",
    @Query("limit") limit: Int = 100,
    @Query("offset") offset: Int = 0,
  ): List<ModelImageDto>

  @GET("rest/v1/price_history")
  suspend fun getPriceHistory(
    @Query("select") select: String = "*",
    @Query("order") order: String = "recorded_at.desc,id.asc",
    @Query("limit") limit: Int = 300,
    @Query("offset") offset: Int = 0,
  ): List<PriceHistoryDto>

  @GET("rest/v1/news_articles")
  suspend fun getNews(
    @Query("select") select: String = "*",
    @Query("verification_status") status: String = "eq.verified",
    @Query("order") order: String = "published_at.desc,id.asc",
    @Query("limit") limit: Int = 100,
    @Query("offset") offset: Int = 0,
  ): List<NewsDto>

  @GET("rest/v1/showrooms")
  suspend fun getShowrooms(
    @Query("select") select: String = "*",
    @Query("order") order: String = "id.asc",
    @Query("limit") limit: Int = 200,
    @Query("offset") offset: Int = 0,
  ): List<ShowroomDto>

  @GET("rest/v1/guides")
  suspend fun getGuides(@Query("select") select: String = "*"): List<GuideDto>

  @GET("rest/v1/encyclopedia_entries")
  suspend fun getEncyclopedia(@Query("select") select: String = "*"): List<EncyclopediaDto>

  @POST("functions/v1/upload-bike-image")
  suspend fun verifyBikeImagePin(
    @Header("x-bike-image-pin") pin: String,
    @Header("x-validate-only") validateOnly: String = "true",
    @Body body: RequestBody,
  ): Response<ResponseBody>

  @Multipart
  @POST("functions/v1/upload-bike-image")
  suspend fun uploadBikeImage(
    @Header("x-bike-image-pin") pin: String,
    @Part("model_id") modelId: RequestBody,
    @Part image: MultipartBody.Part,
  ): Response<ResponseBody>

  @POST("functions/v1/submit-correction")
  suspend fun submitCorrection(@Body body: CorrectionRequestDto): Response<CorrectionResponseDto>
}
