package com.example.pocketbudget.data

// the 3 supported currencies; HUF has no decimals (nobody pays 3500.50 Ft)
enum class Currency(val symbol: String, val decimals: Int) {
    USD("$", 2),
    EUR("€", 2),
    HUF("Ft", 0);
}
