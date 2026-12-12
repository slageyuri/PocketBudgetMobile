package com.example.pocketbudget.ui.screen.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.example.pocketbudget.ui.components.CategoryBadge
import com.example.pocketbudget.util.Money
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: ReportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report · " + state.month.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))) },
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
            if (state.loading) return@Column

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Spending per category", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Total: ${Money.format(state.total, state.mainCurrency)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.total > 0) {
                        CategoryChart(state.totals, modifier = Modifier.fillMaxWidth().height(220.dp))
                    } else {
                        Text(
                            "No expenses this month yet.",
                            modifier = Modifier.padding(vertical = 24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // categories with spending or a limit, biggest first
            val rows = state.totals
                .filter { it.spent > 0 || it.limit != null }
                .sortedByDescending { it.spent }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(6.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Categories", style = MaterialTheme.typography.titleMedium)
                    if (rows.isEmpty()) {
                        Text("Nothing to show yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    rows.forEach { CategoryLimitRow(it, state.mainCurrency) }
                }
            }
            // room for the + button
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
fun CategoryLimitRow(item: CategoryTotal, currency: Currency) {
    val barColor = if (item.overLimit) MaterialTheme.colorScheme.error else item.category.color

    Row(verticalAlignment = Alignment.CenterVertically) {
        CategoryBadge(item.category)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(item.category.label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Text(
                    Money.format(item.spent, currency) +
                            (item.limit?.let { " / " + Money.format(it, currency) } ?: ""),
                    color = if (item.overLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (item.overLimit) FontWeight.Bold else FontWeight.Normal
                )
            }
            val limit = item.limit
            if (limit != null) {
                LinearProgressIndicator(
                    progress = { (item.spent / limit).toFloat().coerceIn(0f, 1f) },
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                )
                if (item.overLimit) {
                    Text(
                        "Over by " + Money.format(item.spent - limit, currency),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text(
                    "No limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
