package com.example.pocketbudget.data


import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// {"amount":1.0,"base":"USD","date":"2026-12-11","rates":{"EUR":0.9242,"HUF":340.51}}
@Serializable
data class RatesResponse(
  @SerialName("amount")
  var amount: Double? = null,
  @SerialName("base")
  var base: String? = null,
  @SerialName("date")
  var date: String? = null,
  @SerialName("rates")
  var rates: Map<String, Double>? = null
)
