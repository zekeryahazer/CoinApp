package com.zekerya.coinapp.domain.model

import com.google.gson.annotations.SerializedName

data class CoinModel(
    @SerializedName("symbol")
    val currency: String,
    val price: String
)