package com.example.pocketbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.pocketbudget.ui.navigation.AddExpenseScreenRoute
import com.example.pocketbudget.ui.navigation.BudgetsScreenRoute
import com.example.pocketbudget.ui.navigation.EditExpenseScreenRoute
import com.example.pocketbudget.ui.navigation.HistoryScreenRoute
import com.example.pocketbudget.ui.navigation.HomeScreenRoute
import com.example.pocketbudget.ui.navigation.ReportScreenRoute
import com.example.pocketbudget.ui.screen.addexpense.AddExpenseScreen
import com.example.pocketbudget.ui.screen.budgets.BudgetsScreen
import com.example.pocketbudget.ui.screen.history.HistoryScreen
import com.example.pocketbudget.ui.screen.home.HomeScreen
import com.example.pocketbudget.ui.screen.report.ReportScreen
import com.example.pocketbudget.ui.theme.PocketBudgetTheme
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Firebase + App Check for Gemini (as in the GenAIDemo).
        // The debug provider prints a token to Logcat that has to be registered in the Firebase console.
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        enableEdgeToEdge()
        setContent {
            PocketBudgetTheme {
                NavGraph(
                    modifier = Modifier,
                )
            }
        }
    }
}

@Composable
fun NavGraph(modifier: Modifier = Modifier) {
    // the navigation starts with the home screen, and Home always stays at the bottom of the back stack,
    // so Back from any tab goes to Home
    val backStack = rememberNavBackStack(HomeScreenRoute)
    val currentRoute = backStack.lastOrNull()

    // the Add and Edit screens are full screen: no bottom bar, no + button
    val showBars = currentRoute != AddExpenseScreenRoute && currentRoute !is EditExpenseScreenRoute

    fun openTab(route: NavKey) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (route != HomeScreenRoute) backStack.add(route)
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBars) {
                BottomNavBar(currentRoute = currentRoute, onTabClick = { openTab(it) })
            }
        },
        floatingActionButton = {
            if (showBars) {
                FloatingActionButton(onClick = { backStack.add(AddExpenseScreenRoute) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add expense")
                }
            }
        }
    ) { innerPadding ->
        // every screen has its own Scaffold + TopAppBar, so here only the bottom bar's space is used up
        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())

        // NavDisplay shows the screen that is on the top of the back stack
        NavDisplay(
            modifier = Modifier
                .padding(bottomPadding)
                .consumeWindowInsets(bottomPadding),
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<HomeScreenRoute> {
                    HomeScreen(
                        onSeeAll = { openTab(HistoryScreenRoute) },
                        onSetBudget = { openTab(BudgetsScreenRoute) }
                    )
                }
                entry<HistoryScreenRoute> {
                    HistoryScreen(onEdit = { id -> backStack.add(EditExpenseScreenRoute(id)) })
                }
                entry<ReportScreenRoute> {
                    ReportScreen()
                }
                entry<BudgetsScreenRoute> {
                    BudgetsScreen()
                }
                entry<AddExpenseScreenRoute> {
                    AddExpenseScreen(
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                entry<EditExpenseScreenRoute> { route ->
                    AddExpenseScreen(
                        onBack = { backStack.removeLastOrNull() },
                        expenseId = route.expenseId
                    )
                }
            }
        )
    }
}

@Composable
fun BottomNavBar(currentRoute: NavKey?, onTabClick: (NavKey) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == HomeScreenRoute,
            onClick = { onTabClick(HomeScreenRoute) },
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("Home") }
        )
        NavigationBarItem(
            selected = currentRoute == HistoryScreenRoute,
            onClick = { onTabClick(HistoryScreenRoute) },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text("History") }
        )
        NavigationBarItem(
            selected = currentRoute == ReportScreenRoute,
            onClick = { onTabClick(ReportScreenRoute) },
            icon = { Icon(painterResource(R.drawable.ic_chart), contentDescription = null) },
            label = { Text("Report") }
        )
        NavigationBarItem(
            selected = currentRoute == BudgetsScreenRoute,
            onClick = { onTabClick(BudgetsScreenRoute) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Budgets") }
        )
    }
}
