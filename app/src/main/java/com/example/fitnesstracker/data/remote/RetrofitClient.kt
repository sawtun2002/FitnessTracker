package com.example.fitnesstracker.data.remote

import com.example.fitnesstracker.BuildConfig
import com.example.fitnesstracker.FitnessTrackerApp
import com.example.fitnesstracker.util.SessionManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // 10.0.2.2 is the Android emulator's alias for the host machine's localhost.
    // Swap this for your real server IP/domain once deployed (e.g. XAMPP on your
    // machine, or a hosted LAMP server) - see backend/README.md.
    private const val BASE_URL = "http://10.0.2.2/fitness_tracker_api/"

    // Full request/response bodies (including plaintext login/register passwords)
    // must never reach Logcat in a release build - only log bodies in debug.
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
    }

    // The backend rejects expired tokens with 401 (see db_connect.php's authenticate()).
    // Centralized here rather than checked in every repository call site: clear the
    // stored token so sync silently pauses - offline data stays fully usable - until
    // the user logs in again and gets a fresh one. No refresh-token flow by design;
    // see the class-level note on AuthRepository re: keeping the bearer token simple.
    private val authExpiryInterceptor = Interceptor { chain ->
        val response = chain.proceed(chain.request())
        if (response.code == 401) {
            SessionManager(FitnessTrackerApp.instance).authToken = null
        }
        response
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .addInterceptor(authExpiryInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val api: FitnessApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FitnessApiService::class.java)
    }
}
