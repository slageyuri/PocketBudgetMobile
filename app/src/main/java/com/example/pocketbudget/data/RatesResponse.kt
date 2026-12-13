package com.example.pocketbudget.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
