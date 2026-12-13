package com.example.pocketbudget.network

import com.example.pocketbudget.data.RatesResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface FrankfurterAPI {
    @GET("v1/latest")
    suspend fun getLatestRates(
        @Query("base") base: String,
        @Query("symbols") symbols: String
    ): RatesResponse
}
