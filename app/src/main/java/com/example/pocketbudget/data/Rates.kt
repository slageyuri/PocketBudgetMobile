package com.example.pocketbudget.data

data class Rates(
    val eur: Double,
    val huf: Double,
    val date: String?
) {
    fun rateFor(currency: Currency): Double = when (currency) {
        Currency.USD -> 1.0
        Currency.EUR -> eur
        Currency.HUF -> huf
    }

    companion object {
        val DEFAULT = Rates(eur = 0.869, huf = 328.5, date = null)

        const val BASE = "USD"
        const val SYMBOLS = "EUR,HUF"

        fun fromResponse(response: RatesResponse): Rates? {
            val eur = response.rates?.get("EUR")
            val huf = response.rates?.get("HUF")
            if (eur == null || huf == null || eur <= 0 || huf <= 0) return null
            return Rates(eur, huf, response.date)
        }
    }
}
