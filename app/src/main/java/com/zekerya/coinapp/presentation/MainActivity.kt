package com.zekerya.coinapp.presentation

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Base64
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.zekerya.coinapp.R
import com.zekerya.coinapp.data.service.CryptoAPI
import com.zekerya.coinapp.domain.model.CoinModel
import com.zekerya.coinapp.presentation.adapter.RecyclerViewAdapter
import dagger.hilt.android.AndroidEntryPoint
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var cryptoAPI: CryptoAPI
    private var allCoinsMasterList = ArrayList<CoinModel>()
    private var rawFullListFromApi = ArrayList<CoinModel>()
    private var recyclerViewAdapter: RecyclerViewAdapter? = null
    private lateinit var sharedPreferences: SharedPreferences
    private var currentTab = "ALL"

    private val handler = Handler(Looper.getMainLooper())
    private val runnable = object : Runnable {
        override fun run() {
            loadData()
            handler.postDelayed(this, 3000)
        }
    }

    private val popularCoins = listOf(
        "BTCUSDT", "ETHUSDT", "BNBUSDT", "SOLUSDT", "XRPUSDT",
        "ADAUSDT", "AVAXUSDT", "DOGEUSDT", "DOTUSDT", "LINKUSDT",
        "TRXUSDT", "MATICUSDT", "LTCUSDT", "BCHUSDT", "SHIBUSDT"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 🎯 İHSAN HOCANIN İSTEDİĞİ YER: BİLDİRİMDEN (DEEP LINK) GELİŞ KONTROLÜ
        val gelenCoin = intent.getStringExtra("coinName")
        if (gelenCoin != null) {
            val detailIntent = Intent(this, DetailActivity::class.java)
            detailIntent.putExtra("coinName", gelenCoin)
            detailIntent.putExtra("coinPrice", "Yükleniyor...") // Fiyat api'den gelene kadar ekranda bu yazsın
            startActivity(detailIntent)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "coinapp_notification_channel"
            val channelName = "CoinApp Bildirimleri"
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        checkNotificationPermission()

        FirebaseMessaging.getInstance().subscribeToTopic("all")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    println("FCM: Bildirim kanalına başarıyla abone olundu!")
                }
            }

        sharedPreferences = getSharedPreferences("CoinAppFavs", Context.MODE_PRIVATE)
        val recyclerView: RecyclerView = findViewById(R.id.recyclerView)
        val searchEditText: EditText = findViewById(R.id.searchEditText)
        val btnAll: Button = findViewById(R.id.btnAll)
        val btnPopular: Button = findViewById(R.id.btnPopular)
        val btnFavorites: Button = findViewById(R.id.btnFavorites)

        fetchFavoritesFromCloud()

        val imgLogout = findViewById<ImageView>(R.id.imgLogout)
        imgLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        val imgProfile = findViewById<ImageView>(R.id.imgProfile)
        imgProfile.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            startActivity(intent)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)

        btnAll.setOnClickListener {
            currentTab = "ALL"
            updateList(allCoinsMasterList)
        }

        btnPopular.setOnClickListener {
            currentTab = "POPULAR"
            val filtered = rawFullListFromApi.filter { popularCoins.contains(it.currency) }
            updateList(filtered)
        }

        btnFavorites.setOnClickListener {
            currentTab = "FAV"
            showOnlyFavorites()
        }

        handler.post(runnable)

        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val imgProfile = findViewById<ImageView>(R.id.imgProfile)
        val currentUser = FirebaseAuth.getInstance().currentUser

        if (currentUser != null) {
            val db = FirebaseFirestore.getInstance()
            db.collection("Users").document(currentUser.uid).get().addOnSuccessListener { document ->
                val base64String = document.getString("profilePicBase64")
                if (base64String != null) {
                    val imageBytes = Base64.decode(base64String, Base64.DEFAULT)
                    val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

                    imgProfile.imageTintList = null
                    Glide.with(this)
                        .load(decodedImage)
                        .circleCrop()
                        .into(imgProfile)
                }
            }
        }
    }

    private fun fetchFavoritesFromCloud() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val db = FirebaseFirestore.getInstance()
            db.collection("Users").document(currentUser.uid).collection("Favorites")
                .get()
                .addOnSuccessListener { documents ->
                    val editor = sharedPreferences.edit()
                    editor.clear()
                    for (document in documents) {
                        val coinName = document.getString("coinName")
                        if (coinName != null) {
                            editor.putBoolean(coinName, true)
                        }
                    }
                    editor.apply()
                    recyclerViewAdapter?.notifyDataSetChanged()
                }
        }
    }

    private fun showOnlyFavorites() {
        val favs = rawFullListFromApi.filter { sharedPreferences.getBoolean(it.currency, false) }
        updateList(favs)
    }

    private fun updateList(newList: List<CoinModel>) {
        recyclerViewAdapter?.updateData(newList)
    }

    private fun filter(text: String) {
        val filtered = rawFullListFromApi.filter { it.currency.lowercase().contains(text.lowercase()) }
        updateList(filtered.take(50))
    }

    private fun loadData() {
        cryptoAPI.getData().enqueue(object : Callback<List<CoinModel>> {
            override fun onResponse(call: Call<List<CoinModel>>, response: Response<List<CoinModel>>) {
                if (response.isSuccessful) {
                    response.body()?.let { responseList ->
                        rawFullListFromApi = ArrayList(responseList)
                        allCoinsMasterList = ArrayList(responseList.filter { it.currency.endsWith("USDT") }.take(50))

                        if (recyclerViewAdapter == null) {
                            recyclerViewAdapter = RecyclerViewAdapter(allCoinsMasterList, sharedPreferences) {
                                if (currentTab == "FAV") showOnlyFavorites()
                            }
                            findViewById<RecyclerView>(R.id.recyclerView).adapter = recyclerViewAdapter
                        } else {
                            when (currentTab) {
                                "ALL" -> updateList(allCoinsMasterList)
                                "POPULAR" -> {
                                    val filtered = rawFullListFromApi.filter { popularCoins.contains(it.currency) }
                                    updateList(filtered)
                                }
                                "FAV" -> showOnlyFavorites()
                            }
                        }
                    }
                }
            }
            override fun onFailure(call: Call<List<CoinModel>>, t: Throwable) {}
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(runnable)
    }
}