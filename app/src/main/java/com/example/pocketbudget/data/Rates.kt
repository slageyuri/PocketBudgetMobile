package com.example.pocketbudget.data

// exchange rates as "units per 1 USD" (USD itself is always 1)
data class Rates(
    val eur: Double,
    val huf: Double,
    val date: String?   // date of the rates from the API, null = built-in defaults
) {
    fun rateFor(currency: Currency): Double = when (currency) {
        Currency.USD -> 1.0
        Currency.EUR -> eur
        Currency.HUF -> huf
    }

    companion object {
        // used before the first successful download (e.g. first start offline)
        val DEFAULT = Rates(eur = 0.869, huf = 328.5, date = null)

        // what we ask the API for
        const val BASE = "USD"
        const val SYMBOLS = "EUR,HUF"

        // API answer -> Rates, or null if a rate is missing / invalid
        fun fromResponse(response: RatesResponse): Rates? {
            val eur = response.rates?.get("EUR")
            val huf = response.rates?.get("HUF")
            if (eur == null || huf == null || eur <= 0 || huf <= 0) return null
            return Rates(eur, huf, response.date)
        }
    }
}
