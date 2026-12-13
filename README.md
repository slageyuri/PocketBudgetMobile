# Pocket Budget

Android expense tracker (Kotlin + Jetpack Compose) for the Mobile Software Development final project.
Log expenses in **USD / EUR / HUF**, set a monthly budget, and see what's left, your pace and how much you can
safely spend per day. Exchange rates come live from the Frankfurter API, and a Gemini "quick log" turns a sentence
like *"lunch with Ana 3500 ft yesterday"* into a filled-in form.

## Features
| Screen | What it does |
|---|---|
| **Home** | Left this month, custom Canvas pace bar (pace marker = day of month / days in month), safe-to-spend per day, spent this week, status chip (On track / Ahead of pace / Over budget), over-limit warning, 4 most recent expenses |
| **Add** | Amount (decimal keyboard), currency segmented buttons (remembers the last one), 8 categories in a grid, Today / Yesterday / date picker, note. Save is disabled until amount > 0 and a category is picked. Shows "≈ $X" when the currency differs from the main currency |
| **✨ Quick log** | Gemini (Firebase AI Logic) parses free text into JSON (structured output); the result is validated and fills the form. Filled fields show "✨ filled by AI, check me". **The AI never saves** — the user taps Save |
| **History** | Expenses grouped by day (sticky date headers with day totals), Edit button (or tap a row) to edit it, Delete with confirmation dialog |
| **Edit** | The Edit button (or tapping a History row) opens the Add form filled with that expense (no quick log). Save updates it; its saved exchange rate is kept unless the currency is changed |
| **Report** | Vico column chart of this month's spending per category + per-category limit bars (red when over) |
| **Budgets** | Main currency, monthly budget, optional per-category limits, current rates + Refresh. Debug builds have a "add demo expenses" button |

## Money rules (`util/Money.kt`, `util/BudgetMath.kt`)
- Rates are stored as *units per 1 USD*. Each expense stores the rate that was current when it was saved (`rateToUsd`).
- Value of an expense in the main currency = `amount / rateToUsd × todayRate(main)`.
- Budget and limits are stored in the main currency; changing the main currency converts them at the current rate.
- `pace = budget × dayOfMonth / daysInMonth`, `safePerDay = max(left, 0) / daysLeft (incl. today)`, week = Monday → today.
- "Ahead of pace" = spent more than 110 % of the pace.

## Tech stack
Compose + Material 3, Navigation 3, Hilt (KSP), Room, DataStore Preferences, Retrofit + kotlinx-serialization,
Vico 3.3.1, Firebase AI Logic (`firebase-ai`, model `gemini-3.5-flash-lite`). minSdk 26 (for `java.time`).

The code follows the structure of the course projects (WeatherApp, HttpDemo, TodoApp, GenAIDemo):

```
MainActivity.kt   @AndroidEntryPoint activity + NavGraph() (NavDisplay, bottom bar, + button)
MainApplication.kt  @HiltAndroidApp
data/      Expense (Room entity), ExpenseDAO, AppDatabase, Converters, Currency, Category,
           Rates, RatesResponse (@Serializable API answer), SettingsRepository (DataStore),
           ParsedExpense + ParsedExpenseValidator (checks Gemini's answer)
network/   FrankfurterAPI (Retrofit interface)
di/        APIModule, DatabaseModule, DataStoreModule
util/      Money, BudgetMath
ui/navigation/MainNav.kt   @Serializable routes (HomeScreenRoute, ..., EditExpenseScreenRoute(expenseId))
ui/screen/<screen>/        <Screen>Screen.kt (own Scaffold + TopAppBar) + <Screen>ViewModel.kt (@HiltViewModel)
           home (+ PaceBar), history, report (+ CategoryChart), budgets, addexpense (also used to edit)
ui/components/ExpenseRow.kt  ExpenseRow + CategoryBadge (used by several screens)
ui/theme/  Color, Theme, Type
```

Gemini works like in GenAIDemo: `AddExpenseViewModel` creates the `generativeModel` (Firebase AI Logic) itself.
Network calls work like in WeatherApp / HttpDemo: the ViewModel calls the Retrofit API directly and exposes a sealed
`UiState` (`RatesUiState` in Budgets, `QuickLogUiState` for Gemini) through `mutableStateOf`.
Room/DataStore data is exposed as `StateFlow` and read with `collectAsState()` (as in the Shopping List homework).

## Screenshots
| Home | Add + ✨ Quick log | History |
|---|---|---|
| <img src="docs/screenshots/home.png" width="250"> | <img src="docs/screenshots/quicklog.png" width="250"> | <img src="docs/screenshots/history.png" width="250"> |

| Report | Budgets |
|---|---|
| <img src="docs/screenshots/report.png" width="250"> | <img src="docs/screenshots/budgets.png" width="250"> |

## Setup
Open the project in Android Studio and run the `app` configuration. Nothing else is needed: the Gemini quick log
works on any emulator or device.

- `app/google-services.json` (Firebase project config) is included, and no API key is stored in the code.
  Firebase AI Logic uses the Firebase project config.
- The app installs the debug App Check provider (as in the course GenAIDemo). App Check enforcement is
  **turned off** for Firebase AI Logic while the project is being graded, so a new device does not need its debug
  token registered. (The provider still prints a `Firebase App Check debug token` line to Logcat; it can be ignored.)
- If the ✨ quick log shows "Couldn't read that, please fill it in by hand" for a normal sentence, check your network
  connection. The rest of the app (and manual entry) works offline.

## Tests
```
./gradlew testDebugUnitTest
```
- `MoneyTest` — conversions, saved-rate vs today's rate, HUF/USD rounding, formatting, budget math at month start,
  middle and end, over budget, ahead of pace, week crossing a month boundary.
- `ExpenseParserValidationTest` — Gemini output validation: valid JSON, missing/zero amount, bad category → Other,
  bad/future date → today, unknown currency → fallback, markdown-fenced JSON, junk → null.

### Manual demo script
1. Budgets → main currency USD, budget 600 → Save. Add 3500 HUF *Eating out* yesterday and €12 *Groceries* today;
   check Home left / pace / safe-per-day against the hand calculation.
2. Restart the app — data is still there. Tap Edit on an expense in History, change the amount, Save — History and Home update. Delete one expense in History — Home updates.
3. Budgets → Refresh shows today's rate date. Airplane mode → add an expense: cached rates are used, no crash.
4. Report bars match the History totals per category.
5. Quick log: "lunch with Ana 3500 ft yesterday" → 3500 / HUF / Eating out / yesterday / "Lunch with Ana";
   "uber 8.5 dollars" → USD / Transport / today; "asdf" → error Snackbar, form unchanged. Nothing is saved until Save.
