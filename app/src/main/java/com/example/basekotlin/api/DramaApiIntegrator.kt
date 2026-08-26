package com.example.basekotlin.api

import android.content.Context
import com.sulotion.security.KeyStoreManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object DramaApiIntegrator {

    private var retrofit: Retrofit? = null

    fun createHeaders(context: Context): KeyStoreManager.TimeBoundApiHeaders {
        val configManager = ConfigManager(context)
        return KeyStoreManager.createHeader(
            apiKey = configManager.getApiKeyToken(),
            packageName = configManager.getPackageName(),
            deviceId = DramaBanner.getDeviceId(context),
            requestId = DramaBanner.getRequestId(),
            timestampMillis = DramaBanner.getCurrentTimeMillis(),
            apiKeyEncryption = configManager.getApiKeyEncryption()
        )
    }

    /**
     * Call this once (e.g., in Application onCreate or Activity onCreate) to get the API service
     */
    fun getService(context: Context): SeriesService {
        if (retrofit != null) {
            return retrofit!!.create(SeriesService::class.java)
        }

        val configManager = ConfigManager(context)
        val baseUrl = configManager.getBaseUrl()

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        retrofit = Retrofit.Builder()
            .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit!!.create(SeriesService::class.java)
    }
}
