package com.peetimer.app.data

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private var service: SupabaseService? = null
    private var currentUrl: String = ""

    val instance: SupabaseService?
        get() {
            if (!SupabaseConfig.isConfigured) return null
            
            if (service == null || currentUrl != SupabaseConfig.URL) {
                rebuild()
            }
            return service
        }

    private fun rebuild() {
        try {
            val authInterceptor = Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("apikey", SupabaseConfig.KEY)
                    .addHeader("Authorization", "Bearer ${SupabaseConfig.KEY}")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=minimal") 
                    .build()
                chain.proceed(request)
            }

            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(logging)
                .build()

            service = Retrofit.Builder()
                .baseUrl(SupabaseConfig.URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()
                .create(SupabaseService::class.java)
                
            currentUrl = SupabaseConfig.URL
        } catch (e: Exception) {
            e.printStackTrace()
            service = null
        }
    }
}
