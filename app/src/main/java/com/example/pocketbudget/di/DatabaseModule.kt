package com.example.pocketbudget.di

import android.content.Context
import com.example.pocketbudget.data.AppDatabase
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.SettingsDAO
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext appContext: Context): AppDatabase {
        return AppDatabase.getDatabase(appContext)
    }

    @Provides
    @Singleton
    fun provideExpenseDao(appDatabase: AppDatabase): ExpenseDAO {
        return appDatabase.expenseDao()
    }

    @Provides
    @Singleton
    fun provideSettingsDao(appDatabase: AppDatabase): SettingsDAO {
        return appDatabase.settingsDao()
    }
}
