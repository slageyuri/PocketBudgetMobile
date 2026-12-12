package com.example.pocketbudget.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.ui.components.ExpenseRow
import com.example.pocketbudget.ui.theme.Amber
import com.example.pocketbudget.util.Money
import com.example.pocketbudget.util.MonthSummary
import com.example.pocketbudget.util.PaceStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSeeAll: () -> Unit,
    onSetBudget: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            val summary = state.summary
            if (state.loading || summary == null) return@Column

            if (summary.status == PaceStatus.NO_BUDGET) {
                SetBudgetCard(summary.spent, state.mainCurrency, onSetBudget)
            } else {
                BudgetCard(summary, state.mainCurrency)
                Row {
                    InfoCard("Safe to spend / day", Money.format(summary.safePerDay, state.mainCurrency), Modifier.weight(1f))
                    InfoCard("Spent this week", Money.format(summary.spentThisWeek, state.mainCurrency), Modifier.weight(1f))
                }
            }

            if (state.overLimit.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().padding(6.dp)
                ) {
                    Text(
                        "Over the limit: " + state.overLimit.joinToString { "${it.emoji} ${it.label}" },
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            RecentCard(state, onSeeAll)

            // room for the + button
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
fun BudgetCard(summary: MonthSummary, currency: Currency) {
    val statusColor = when (summary.status) {
        PaceStatus.OVER -> MaterialTheme.colorScheme.error
        PaceStatus.AHEAD -> Amber
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(6.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (summary.left >= 0) "Left this month" else "Over budget by",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AssistChip(
                    onClick = {},
                    label = { Text(summary.status.label) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = statusColor.copy(alpha = 0.12f),
                        labelColor = statusColor
                    ),
                    border = null
                )
            }
            Text(
                Money.format(kotlin.math.abs(summary.left), currency),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (summary.left < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${Money.format(summary.spent, currency)} of ${Money.format(summary.budget, currency)} spent",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PaceBar(
                spentFraction = summary.spentFraction,
                paceFraction = summary.paceFraction,
                fillColor = statusColor
            )
            Text(
                "Day ${summary.dayOfMonth} of ${summary.daysInMonth} · pace ${Money.format(summary.pace, currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SetBudgetCard(spent: Double, currency: Currency, onSetBudget: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(6.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Set your budget", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Pick a monthly budget to see what's left, your pace and how much you can spend per day.",
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (spent > 0) {
                Text("Spent this month: ${Money.format(spent, currency)}", fontWeight = FontWeight.SemiBold)
            }
            Button(onClick = onSetBudget) { Text("Set budget") }
        }
    }
}

@Composable
fun RecentCard(state: HomeUiState, onSeeAll: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(6.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (state.hasExpenses) TextButton(onClick = onSeeAll) { Text("See all") }
            }
            if (!state.hasExpenses) {
                Text(
                    "No expenses yet. Tap + to add your first one.",
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            state.recent.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider()
                ExpenseRow(
                    expense = item.expense,
                    mainCurrency = state.mainCurrency,
                    valueInMain = item.valueInMain,
                    subtitle = item.expense.category.label + " · " + relativeDay(item.expense.date)
                )
            }
        }
    }
}

@Composable
fun InfoCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.padding(6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

// today -> "Today", yesterday -> "Yesterday", otherwise "Thu, Dec 10"
fun relativeDay(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }
}
