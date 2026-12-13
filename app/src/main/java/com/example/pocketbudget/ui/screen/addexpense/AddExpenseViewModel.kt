package com.example.pocketbudget.ui.screen.addexpense

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.ParsedExpense
import com.example.pocketbudget.data.ParsedExpenseValidator
import com.example.pocketbudget.data.Settings
import com.example.pocketbudget.data.SettingsDAO
import com.example.pocketbudget.util.Money
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.LocalDate
import javax.inject.Inject

sealed interface QuickLogUiState {
    object Init : QuickLogUiState
    object Loading : QuickLogUiState
    object Success : QuickLogUiState
    data class Error(val errorMessage: String) : QuickLogUiState
}

enum class AiField { AMOUNT, CURRENCY, CATEGORY, DATE, NOTE }

@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    val expenseDao: ExpenseDAO,
    val settingsDao: SettingsDAO
) : ViewModel() {
    // by lazy: the model is only created the first time the quick log is used, not when the screen opens
    private val generativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = expenseSchema
                    temperature = 0f
                    maxOutputTokens = 256
                }
            )
    }

    private val savedSettings: Flow<Settings> = settingsDao.getSettings().map { it ?: Settings() }

    val settings: StateFlow<Settings?> =
        savedSettings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var quickLogUiState: QuickLogUiState by mutableStateOf(QuickLogUiState.Init)

    var amountText by mutableStateOf("")
        private set
    var currency by mutableStateOf(Currency.USD)
        private set
    var category by mutableStateOf<Category?>(null)
        private set
    var date: LocalDate by mutableStateOf(LocalDate.now())
        private set
    var note by mutableStateOf("")
        private set
    var quickText by mutableStateOf("")
        private set
    var aiFilled by mutableStateOf(emptySet<AiField>())
        private set

    private var editing: Expense? = null
    val isEditing: Boolean get() = editing != null

    private var saving by mutableStateOf(false)
    private var currencyTouched = false

    init {
        viewModelScope.launch {
            val last = savedSettings.first().lastCurrency
            if (!currencyTouched) currency = last
        }
    }

    fun load(expenseId: Long) {
        if (editing != null) return
        viewModelScope.launch {
            val expense = expenseDao.getById(expenseId) ?: return@launch
            editing = expense
            amountText = formatForInput(expense.amount)
            currency = expense.currency
            currencyTouched = true
            category = expense.category
            date = expense.date
            note = expense.note
        }
    }

    val amount: Double? get() = Money.parseAmount(amountText)

    val canSave: Boolean
        get() = (amount ?: 0.0) > 0 && category != null && !saving &&
                quickLogUiState != QuickLogUiState.Loading

    fun onAmountChange(text: String) {
        if (text.all { it.isDigit() || it == '.' || it == ',' } && text.count { it == '.' || it == ',' } <= 1) {
            amountText = text
            aiFilled = aiFilled - AiField.AMOUNT
        }
    }

    fun onCurrencyChange(value: Currency) {
        currencyTouched = true
        currency = value
        aiFilled = aiFilled - AiField.CURRENCY
    }

    fun onCategoryChange(value: Category) {
        category = value
        aiFilled = aiFilled - AiField.CATEGORY
    }

    fun onDateChange(value: LocalDate) {
        date = value
        aiFilled = aiFilled - AiField.DATE
    }

    fun onNoteChange(value: String) {
        note = value
        aiFilled = aiFilled - AiField.NOTE
    }

    fun onQuickTextChange(value: String) {
        quickText = value
    }

    fun approxInMain(settings: Settings?): String? {
        val value = amount ?: return null
        if (settings == null || value <= 0 || currency == settings.mainCurrency) return null
        val converted = Money.convert(
            value,
            settings.rates.rateFor(currency),
            settings.rates.rateFor(settings.mainCurrency)
        )
        return "≈ " + Money.format(converted, settings.mainCurrency)
    }

    fun quickLog() {
        val text = quickText.trim()
        if (text.isEmpty() || quickLogUiState == QuickLogUiState.Loading) return
        quickLogUiState = QuickLogUiState.Loading

        viewModelScope.launch {
            try {
                val today = LocalDate.now()
                val result = withTimeout(30_000) {
                    generativeModel.generateContent(buildPrompt(text, today))
                }
                val parsed = ParsedExpenseValidator.validate(result.text ?: "", today, currency)
                if (parsed == null) {
                    quickLogUiState = QuickLogUiState.Error("Couldn't read that, please fill it in by hand")
                } else {
                    fillForm(parsed)
                    quickLogUiState = QuickLogUiState.Success
                }
            } catch (e: Exception) {
                e.printStackTrace()
                quickLogUiState = QuickLogUiState.Error("Couldn't read that, please fill it in by hand")
            }
        }
    }

    fun resetQuickLogState() {
        quickLogUiState = QuickLogUiState.Init
    }

    private fun fillForm(parsed: ParsedExpense) {
        val filled = mutableSetOf(AiField.CURRENCY, AiField.CATEGORY, AiField.DATE)
        parsed.amount?.let {
            amountText = formatForInput(Money.round(it, parsed.currency))
            filled += AiField.AMOUNT
        }
        currency = parsed.currency
        currencyTouched = true
        category = parsed.category
        date = parsed.date
        if (parsed.note.isNotBlank()) {
            note = parsed.note
            filled += AiField.NOTE
        }
        aiFilled = filled
    }

    private fun formatForInput(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else value.toBigDecimal().stripTrailingZeros().toPlainString()

    fun saveExpense(onSaved: () -> Unit) {
        val value = amount ?: return
        val selectedCategory = category ?: return
        if (!canSave) return
        saving = true

        viewModelScope.launch {
            val rates = savedSettings.first().rates
            val original = editing
            if (original != null) {
                expenseDao.update(
                    original.copy(
                        amount = Money.round(value, currency),
                        currency = currency,
                        rateToUsd = if (currency == original.currency) original.rateToUsd else rates.rateFor(currency),
                        category = selectedCategory,
                        note = note.trim(),
                        date = date
                    )
                )
            } else {
                expenseDao.insert(
                    Expense(
                        amount = Money.round(value, currency),
                        currency = currency,
                        rateToUsd = rates.rateFor(currency),
                        category = selectedCategory,
                        note = note.trim(),
                        date = date
                    )
                )
            }
            settingsDao.save(savedSettings.first().copy(lastCurrency = currency))
            onSaved()
        }
    }
}

private val expenseSchema: Schema = Schema.obj(
    mapOf(
        "amount" to Schema.double("The amount of money spent, a positive number"),
        "currency" to Schema.enumeration(Currency.entries.map { it.name }),
        "category" to Schema.enumeration(Category.entries.map { it.name }),
        "note" to Schema.string("Short description, max 6 words, first letter capitalized"),
        "date" to Schema.string("Date of the expense, format YYYY-MM-DD")
    ),
    optionalProperties = listOf("amount", "note")
)

private fun buildPrompt(text: String, today: LocalDate): String = """
    You turn a short sentence about a purchase into an expense record.
    Today is $today (${today.dayOfWeek.name.lowercase()}). Resolve relative dates like "yesterday" from it.
    If no date is mentioned, use today.
    Currencies: USD, EUR, HUF. Hints: "ft", "huf", "forint" -> HUF; "€", "eur", "euro" -> EUR;
    "$", "usd", "dollar", "bucks" -> USD. If no currency is mentioned, pick the most likely one.
    Categories (answer with the id):
    ${Category.entries.joinToString("\n") { "- ${it.name}: ${it.label}" }}
    Examples: supermarket/food shopping -> GROCERIES; restaurant, lunch, coffee, bar -> EATING_OUT;
    uber, taxi, bus, train, fuel -> TRANSPORT; cinema, concert, games -> FUN; clothes, electronics -> SHOPPING;
    rent, electricity, phone, internet -> BILLS; pharmacy, doctor, gym -> HEALTH.
    The note is a short description of what was bought, keep names of people.
    If the text does not describe an expense, leave out the amount and use category OTHER.

    Text: "$text"
""".trimIndent()
