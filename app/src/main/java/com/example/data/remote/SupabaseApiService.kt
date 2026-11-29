package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SupabaseApiService {

    // --- GoTrue Auth ---
    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: SupabaseSignUpRequest): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(@Body body: SupabaseSignInRequest): Response<SupabaseAuthResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(@Body body: SupabaseRecoverRequest): Response<Unit>

    @POST("auth/v1/logout")
    suspend fun signOut(@Header("Authorization") bearer: String): Response<Unit>

    // --- PostgREST Profiles ---
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseProfileDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("Authorization") bearer: String,
        @Body profile: SupabaseProfileDto
    ): Response<List<SupabaseProfileDto>>

    @DELETE("rest/v1/profiles")
    suspend fun deleteProfile(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // --- PostgREST Posts ---
    @GET("rest/v1/posts")
    suspend fun getPosts(
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<SupabasePostDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/posts")
    suspend fun upsertPost(
        @Header("Authorization") bearer: String,
        @Body post: SupabasePostDto
    ): Response<List<SupabasePostDto>>

    @PATCH("rest/v1/posts")
    suspend fun patchPost(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body fields: Map<String, @JvmSuppressWildcards Any?>
    ): Response<Unit>

    @DELETE("rest/v1/posts")
    suspend fun deletePost(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // --- PostgREST Stories ---
    @GET("rest/v1/stories")
    suspend fun getStories(
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<SupabaseStoryDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/stories")
    suspend fun upsertStory(
        @Header("Authorization") bearer: String,
        @Body story: SupabaseStoryDto
    ): Response<List<SupabaseStoryDto>>

    @DELETE("rest/v1/stories")
    suspend fun deleteStory(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // --- PostgREST Messages ---
    @GET("rest/v1/messages")
    suspend fun getMessages(
        @Header("Authorization") bearer: String,
        @Query("conversation_id") conversationFilter: String,
        @Query("order") order: String = "created_at.asc"
    ): Response<List<SupabaseMessageDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/messages")
    suspend fun insertMessage(
        @Header("Authorization") bearer: String,
        @Body message: SupabaseMessageDto
    ): Response<List<SupabaseMessageDto>>

    // --- Supabase Storage ---
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadMedia(
        @Header("Authorization") bearer: String,
        @Path("bucket") bucket: String,
        @Path("path", encoded = true) path: String,
        @Body body: RequestBody
    ): Response<Unit>
}

object SupabaseClientFactory {
    fun create(): SupabaseApiService? {
        if (!SupabaseConfig.isConfigured) return null

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val reqBuilder = original.newBuilder()
                    .header("apikey", SupabaseConfig.anonKey)
                    .header("Content-Type", "application/json")
                if (original.header("Authorization") == null) {
                    reqBuilder.header("Authorization", "Bearer ${SupabaseConfig.anonKey}")
                }
                chain.proceed(reqBuilder.build())
            }
            .addInterceptor(logging)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl("${SupabaseConfig.url}/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApiService::class.java)
    }
}
