package edu.final_year.webmmobile.data.remote

import edu.final_year.webmmobile.data.local.TokenStore
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object NetworkModule {

    // Physical device on a different subnet than this Mac, so we tunnel over USB instead:
    // `adb reverse tcp:8080 tcp:8080` forwards the device's 127.0.0.1:8080 to the Mac's 8080.
    // Falls back to nothing automatically — re-run adb reverse after every USB reconnect.
    private const val BASE_URL = "http://127.0.0.1:8080/"

    private val json = Json { ignoreUnknownKeys = true }

    fun createApiService(tokenStore: TokenStore): ApiService {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        val converterFactory = json.asConverterFactory("application/json".toMediaType())

        // No AuthInterceptor here: AuthInterceptor uses this to call /api/auth/refresh, and that
        // call must never go through itself (it would try to refresh the refresh call).
        val refreshApi = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(OkHttpClient.Builder().addInterceptor(logging).build())
            .addConverterFactory(converterFactory)
            .build()
            .create(ApiService::class.java)

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore, refreshApi))
            .addInterceptor(logging)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(converterFactory)
            .build()

        return retrofit.create(ApiService::class.java)
    }
}
