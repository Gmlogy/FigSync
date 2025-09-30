package com.zegoggles.smssync.api

// --- ADD THESE IMPORTS ---
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * A singleton object to provide a single, configured instance of our ApiService.
 */
object RetrofitClient {

    // IMPORTANT: Replace this with your actual API Gateway Invoke URL from AWS.
    // It MUST end with a forward slash '/'.
    private const val BASE_URL = "https://jt1d4gvhah.execute-api.us-east-1.amazonaws.com/"

    // Use 'lazy' to ensure the Retrofit instance is created only once, when it's first needed.
    val instance: ApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()) // Use Gson to convert data classes to/from JSON
            .build()

        retrofit.create(ApiService::class.java)
    }
}