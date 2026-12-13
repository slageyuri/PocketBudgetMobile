package com.example.pocketbudget.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeScreenRoute: NavKey

@Serializable
data object HistoryScreenRoute: NavKey

@Serializable
data object ReportScreenRoute: NavKey

@Serializable
data object BudgetsScreenRoute: NavKey

@Serializable
data object AddExpenseScreenRoute: NavKey

@Serializable
data class EditExpenseScreenRoute(val expenseId: Long): NavKey
