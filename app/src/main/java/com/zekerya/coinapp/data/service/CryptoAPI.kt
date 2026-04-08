package com.zekerya.coinapp.data.service

import com.zekerya.coinapp.domain.model.CoinModel
import retrofit2.Call
import retrofit2.http.GET

interface CryptoAPI {
    @GET("api/v3/ticker/price")  //end point
    fun getData(): Call<List<CoinModel>>
}