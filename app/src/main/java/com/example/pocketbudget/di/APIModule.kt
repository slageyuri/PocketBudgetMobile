package com.example.pocketbudget.di

import com.example.pocketbudget.network.FrankfurterAPI
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class APIModule {

    @Provides
    @Singleton
    fun provideFrankfurterAPIRetrofit(): Retrofit {
        val client = OkHttpClient.Builder()
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.frankfurter.dev/")
            .addConverterFactory(
                Json { ignoreUnknownKeys = true }.asConverterFactory(
                    "application/json".toMediaType()
                )
            )
            .client(client)
            .build()
    }

    @Provides
    @Singleton
    fun provideFrankfurterAPI(retrofit: Retrofit): FrankfurterAPI {
        return retrofit.create(FrankfurterAPI::class.java)
    }
}
