package com.example.pocketbudget.network


import com.example.pocketbudget.data.RatesResponse
import retrofit2.http.GET
import retrofit2.http.Query


// https://api.frankfurter.dev/v1/latest?base=USD&symbols=EUR,HUF
// free, no API key needed
interface FrankfurterAPI {

    @GET("v1/latest")
    suspend fun getLatestRates(
        @Query("base") base: String,
        @Query("symbols") symbols: String
    ): RatesResponse
}
