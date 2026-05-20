package com.example.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClient {
    const val BASE_URL = "https://venlyoczqvnvftfutinh.supabase.co/"
    const val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZlbmx5b2N6cXZudmZ0ZnV0aW5oIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzkyNjMzMjQsImV4cCI6MjA5NDgzOTMyNH0.-00IELzoDvDsFyBH-5SY2t56w9IG2tkmYI010290q7M"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor: HttpLoggingInterceptorByAgent = HttpLoggingInterceptorByAgent()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor.interceptor)
        .build()

    private val retrofitIndex: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val authService: SupabaseAuthService = retrofitIndex.create(SupabaseAuthService::class.java)
    val databaseService: SupabaseDatabaseService = retrofitIndex.create(SupabaseDatabaseService::class.java)
}

// Custom simple logger that bypasses typical Android logging tag checks for robust debugging 
class HttpLoggingInterceptorByAgent {
    val interceptor: HttpLoggingInterceptor = HttpLoggingInterceptor { message ->
        android.util.Log.d("SupabaseAPI", message)
    }.apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
}
