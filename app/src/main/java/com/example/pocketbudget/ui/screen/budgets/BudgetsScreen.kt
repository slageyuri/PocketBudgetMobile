package com.example.pocketbudget.ui.screen.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.pocketbudget.BuildConfig
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Rates
import com.example.pocketbudget.ui.components.CategoryBadge
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val main = settings?.mainCurrency ?: Currency.USD

    viewModel.message?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Budgets") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            SettingsCard {
                Text("Main currency", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Totals are shown in this currency. Changing it converts your budget and limits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Currency.entries.forEachIndexed { index, c ->
                        SegmentedButton(
                            selected = main == c,
                            onClick = { viewModel.changeMainCurrency(c) },
                            shape = SegmentedButtonDefaults.itemShape(index, Currency.entries.size)
                        ) { Text(c.name) }
                    }
                }
            }

            SettingsCard {
                Text("Monthly budget", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = viewModel.budgetText,
                    onValueChange = { viewModel.onBudgetChange(it) },
                    placeholder = { Text("e.g. 600") },
                    suffix = { Text(main.symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text("Limits per category (optional)", style = MaterialTheme.typography.titleMedium)
                Category.entries.forEach { c ->
                    LimitRow(
                        category = c,
                        text = viewModel.limitTexts[c].orEmpty(),
                        currency = main,
                        onTextChange = { viewModel.onLimitChange(c, it) }
                    )
                }
                Button(onClick = { viewModel.saveBudget() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Save")
                }
            }

            RatesCard(
                rates = settings?.rates,
                ratesUiState = viewModel.ratesUiState,
                onRefresh = { viewModel.refreshRates() }
            )

            if (BuildConfig.DEBUG) {
                TextButton(onClick = { viewModel.addDemoData() }) { Text("Debug: add demo expenses") }
            }
            // room for the + button
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
fun LimitRow(
    category: Category,
    text: String,
    currency: Currency,
    onTextChange: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CategoryBadge(category)
        Spacer(Modifier.width(12.dp))
        // weight(1f) = take all the free space, so the text field is pushed to the right
        Text(category.label, Modifier.weight(1f))
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text("No limit") },
            suffix = { Text(currency.symbol) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(150.dp)
        )
    }
}

@Composable
fun RatesCard(rates: Rates?, ratesUiState: RatesUiState, onRefresh: () -> Unit) {
    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Exchange rates", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onRefresh, enabled = ratesUiState !is RatesUiState.Loading) {
                if (ratesUiState is RatesUiState.Loading) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Refresh")
            }
        }

        if (rates != null) {
            Text("1 USD = ${String.format(Locale.US, "%.4f", rates.eur)} EUR")
            Text("1 USD = ${String.format(Locale.US, "%.2f", rates.huf)} HUF")
            Text(
                if (rates.date != null) "Rates from ${rates.date} (Frankfurter / ECB)"
                else "Default rates, refresh when online",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (ratesUiState) {
            is RatesUiState.Init -> {}
            is RatesUiState.Loading -> {}
            is RatesUiState.Error -> Text(
                ratesUiState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            is RatesUiState.Success -> Text(
                "Updated ✓",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(6.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}
