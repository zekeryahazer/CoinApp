package com.zekerya.coinapp.domain.model

// Coin bilgilerini tuttuğumuz şablonumuz
data class Coin(
    val id: String = "",
    val name: String = "",
    val price: String = "",
    var isFavorite: Boolean = false // Yıldızın dolu mu boş mu olduğunu tutacak
)