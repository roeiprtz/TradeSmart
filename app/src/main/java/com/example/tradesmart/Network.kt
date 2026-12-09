package com.example.tradesmart

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

object Config {
    const val ALPHA_KEY = "GEVM5IVSKR9Q5J98"
    const val GEMINI_KEY = "AQ.Ab8RN6IlHmfKUXp-JYJp_hI-iR50vciRumE7kPsdkRql3_Cyhw"
    const val GEMINI_MODEL = "gemini-3.6-flash"
}

interface AlphaApi {
    @GET("query?function=GLOBAL_QUOTE")
    suspend fun quote(@Query("symbol") symbol: String, @Query("apikey") key: String): QuoteResponse
}

interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun ask(
        @Path("model") model: String,
        @Query("key") key: String,
        @Body body: GeminiRequest
    ): GeminiResponse
}

object Network {
    val alpha: AlphaApi = Retrofit.Builder()
        .baseUrl("https://www.alphavantage.co/")
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(AlphaApi::class.java)

    // Gemini can take longer than the default 10s, especially with a structured (JSON) answer
    private val slowClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    val gemini: GeminiApi = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(slowClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(GeminiApi::class.java)
}