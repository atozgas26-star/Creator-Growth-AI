package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CreatorDatabase
import com.example.data.local.LocalPreferencesRepository
import com.example.data.repository.AdminFirestoreRepository
import com.example.data.repository.AiCreatorRepository
import com.example.data.repository.CreatorFirestoreRepository
import com.example.data.repository.YouTubeRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object ServiceLocator {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val youTubeDataApi: YouTubeDataApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeDataApi::class.java)
    }

    val youTubeAnalyticsApi: YouTubeAnalyticsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://youtubeanalytics.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeAnalyticsApi::class.java)
    }

    val revokeApi: GoogleOAuthRevokeApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://oauth2.googleapis.com/")
            .client(okHttpClient)
            .build()
            .create(GoogleOAuthRevokeApi::class.java)
    }

    val youTubeOAuthManager: YouTubeOAuthManager by lazy {
        YouTubeOAuthManager(revokeApi)
    }

    val youTubeRepository: YouTubeRepository by lazy {
        YouTubeRepository(youTubeDataApi, youTubeAnalyticsApi)
    }

    val aiCreatorRepository: AiCreatorRepository by lazy {
        AiCreatorRepository()
    }

    fun firestore(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))

    fun firestoreRepository(context: Context): CreatorFirestoreRepository =
        CreatorFirestoreRepository(firestore(context))

    fun adminRepository(context: Context): AdminFirestoreRepository =
        AdminFirestoreRepository(firestore(context))

    fun database(context: Context): CreatorDatabase =
        CreatorDatabase.getInstance(context)

    fun localPrefs(context: Context): LocalPreferencesRepository =
        LocalPreferencesRepository(context.applicationContext)
}
