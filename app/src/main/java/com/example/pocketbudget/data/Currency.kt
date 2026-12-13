package com.example.pocketbudget.data

enum class Currency(val symbol: String, val decimals: Int) {
    USD("$", 2),
    EUR("€", 2),
    HUF("Ft", 0);
}
