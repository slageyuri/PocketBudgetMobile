package com.example.pocketbudget.ui.screen.addexpense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DAY_MILLIS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    onBack: () -> Unit,
    expenseId: Long? = null,    // null = add a new expense, otherwise edit this one
    viewModel: AddExpenseViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val quickLogState = viewModel.quickLogUiState

    LaunchedEffect(expenseId) {
        if (expenseId != null) viewModel.load(expenseId)
    }

    // Gemini failed -> show the Snackbar once, the form stays untouched
    LaunchedEffect(quickLogState) {
        if (quickLogState is QuickLogUiState.Error) {
            snackbarHostState.showSnackbar(quickLogState.errorMessage)
            viewModel.resetQuickLogState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEditing) "Edit expense" else "Add expense") },
                navigationIcon = {
                    IconButton(onClick = { onBack() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Button(
                onClick = { viewModel.saveExpense(onSaved = onBack) },
                enabled = viewModel.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
                    .height(52.dp)
            ) {
                Text("Save", style = MaterialTheme.typography.titleMedium)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // quick log is only for new expenses
            if (expenseId == null) {
                QuickLogCard(
                    text = viewModel.quickText,
                    loading = quickLogState is QuickLogUiState.Loading,
                    onTextChange = { viewModel.onQuickTextChange(it) },
                    onSubmit = { viewModel.quickLog() }
                )
            }

            // amount
            Column {
                OutlinedTextField(
                    value = viewModel.amountText,
                    onValueChange = { viewModel.onAmountChange(it) },
                    label = { Text("Amount") },
                    placeholder = { Text("0") },
                    suffix = { Text(viewModel.currency.symbol) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    supportingText = viewModel.approxInMain(settings)?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                AiHint(AiField.AMOUNT in viewModel.aiFilled)
            }

            // currency
            Column {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Currency.entries.forEachIndexed { index, c ->
                        SegmentedButton(
                            selected = viewModel.currency == c,
                            onClick = { viewModel.onCurrencyChange(c) },
                            shape = SegmentedButtonDefaults.itemShape(index, Currency.entries.size)
                        ) {
                            Text("${c.name} ${c.symbol}")
                        }
                    }
                }
                AiHint(AiField.CURRENCY in viewModel.aiFilled)
            }

            // category
            Column {
                Text("Category", style = MaterialTheme.typography.titleMedium)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // fixed height: a lazy grid can't be inside a scrolling Column otherwise
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .padding(top = 8.dp)
                ) {
                    items(Category.entries) { c ->
                        CategoryCell(
                            category = c,
                            selected = viewModel.category == c,
                            onClick = { viewModel.onCategoryChange(c) }
                        )
                    }
                }
                AiHint(AiField.CATEGORY in viewModel.aiFilled)
            }

            // date
            Column {
                Text("Date", style = MaterialTheme.typography.titleMedium)
                DateChips(selected = viewModel.date, onSelect = { viewModel.onDateChange(it) })
                AiHint(AiField.DATE in viewModel.aiFilled)
            }

            // note
            Column {
                OutlinedTextField(
                    value = viewModel.note,
                    onValueChange = { viewModel.onNoteChange(it) },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                AiHint(AiField.NOTE in viewModel.aiFilled)
            }
        }
    }
}

@Composable
fun QuickLogCard(
    text: String,
    loading: Boolean,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("✨ Quick log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = { Text("lunch with Ana 3500 ft yesterday") },
                    enabled = !loading,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = onSubmit, enabled = !loading && text.isNotBlank()) {
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("✨")
                }
            }
            Text(
                "Gemini fills the form below. Check it, then tap Save.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun AiHint(visible: Boolean) {
    if (visible) {
        Text(
            "✨ filled by AI, check me",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        )
    }
}

@Composable
fun CategoryCell(category: Category, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) category.color.copy(alpha = 0.18f)
            else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = if (selected) BorderStroke(2.dp, category.color) else null,
        modifier = Modifier.height(84.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(category.emoji, style = MaterialTheme.typography.titleLarge)
            Text(
                category.label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateChips(selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    var showPicker by rememberSaveable { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = selected == today, onClick = { onSelect(today) }, label = { Text("Today") })
        FilterChip(selected = selected == yesterday, onClick = { onSelect(yesterday) }, label = { Text("Yesterday") })
        val other = selected != today && selected != yesterday
        FilterChip(
            selected = other,
            onClick = { showPicker = true },
            leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, Modifier.size(18.dp)) },
            label = { Text(if (other) formatDate(selected) else "Pick date") }
        )
    }

    if (showPicker) {
        // the DatePicker works with UTC milliseconds; future days can't be picked
        val todayMillis = today.toEpochDay() * DAY_MILLIS
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selected.toEpochDay() * DAY_MILLIS,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onSelect(LocalDate.ofEpochDay(it / DAY_MILLIS)) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = state)
        }
    }
}

// 2026-12-03 -> "Dec 3, 2026"
fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
