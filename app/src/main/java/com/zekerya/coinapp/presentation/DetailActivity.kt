package com.zekerya.coinapp.presentation

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.zekerya.coinapp.R
import com.zekerya.coinapp.data.service.CryptoAPI
import com.zekerya.coinapp.domain.model.CoinModel
import dagger.hilt.android.AndroidEntryPoint
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import javax.inject.Inject

@AndroidEntryPoint
class DetailActivity : AppCompatActivity() {

    @Inject lateinit var cryptoAPI: CryptoAPI

    private lateinit var txtPrice: TextView
    private lateinit var lineChart: LineChart
    private var currentCoinName = ""
    private lateinit var timeButtons: List<TextView>

    // Grafiğin yenilenme aralığı (Başlangıç değeri 5D için 3 saniye)
    private var currentUpdateInterval: Long = 3000L

    // Canlı veri akışını sağlamak için Handler ve Runnable yapısı kuruyoruz
    private val handler = Handler(Looper.getMainLooper())
    private val runnable = object : Runnable {
        override fun run() {
            fetchSingleCoinPrice()
            handler.postDelayed(this, currentUpdateInterval) // Seçilen zaman dilimine göre döngüye girer
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        // UI bileşenlerinin tanımlanması
        val txtSymbol = findViewById<TextView>(R.id.txtDetailSymbol)
        txtPrice = findViewById<TextView>(R.id.txtDetailPrice)
        val imgBack = findViewById<ImageView>(R.id.imgBack)
        lineChart = findViewById(R.id.lineChart)

        // Intent ile gelen verileri karşılıyoruz
        currentCoinName = intent.getStringExtra("coinName") ?: "Bilinmiyor"
        val initialPrice = intent.getStringExtra("coinPrice") ?: "0.00"

        txtSymbol.text = currentCoinName
        txtPrice.text = initialPrice

        imgBack.setOnClickListener { finish() }

        // Zaman filtreleme butonlarını listeye alıyoruz
        timeButtons = listOf(
            findViewById(R.id.btn5m), findViewById(R.id.btn12h),
            findViewById(R.id.btn1d), findViewById(R.id.btn3d),
            findViewById(R.id.btn1w), findViewById(R.id.btn1m),
            findViewById(R.id.btn3m)
        )

        timeButtons.forEach { button ->
            button.setOnClickListener {
                changeTimeFilter(button) // Seçilen butonun rengini güncelle

                // Dinamik polling (veri çekme) aralığı. Süre uzadıkça istek sıklığını azaltıyoruz ki batarya/veri dostu olsun.
                currentUpdateInterval = when (button.id) {
                    R.id.btn5m -> 3000L       // 5 Dakika -> 3 Saniyede bir
                    R.id.btn12h -> 15000L     // 12 Saat -> 15 Saniyede bir
                    R.id.btn1d -> 60000L      // 1 Gün -> 1 Dakikada bir
                    R.id.btn3d -> 180000L     // 3 Gün -> 3 Dakikada bir
                    R.id.btn1w -> 600000L     // 1 Hafta -> 10 Dakikada bir
                    R.id.btn1m -> 1800000L    // 1 Ay -> 30 Dakikada bir
                    R.id.btn3m -> 3600000L    // 3 Ay -> 1 Saatte bir
                    else -> 3000L
                }

                // Mevcut sayacı temizleyip, yeni aralık (interval) ile tekrar başlatıyoruz
                handler.removeCallbacks(runnable)
                handler.post(runnable)

                // Grafik tasarımını tazele
                setupLineChart(initialPrice.replace(",", ".").replace("$", "").toFloatOrNull() ?: 100f)
            }
        }

        // Açılışta grafiği ilk değeriyle çiziyoruz
        setupLineChart(initialPrice.replace(",", ".").replace("$", "").toFloatOrNull() ?: 100f)

        // Canlı veri çekme işlemini başlatıyoruz
        handler.post(runnable)
    }

    private fun fetchSingleCoinPrice() {
        if (currentCoinName == "Bilinmiyor") return

        // İlgili coinin anlık fiyatını API'den çekiyoruz
        cryptoAPI.getData().enqueue(object : Callback<List<CoinModel>> {
            override fun onResponse(call: Call<List<CoinModel>>, response: Response<List<CoinModel>>) {
                if (response.isSuccessful) {
                    response.body()?.let { responseList ->
                        val targetCoin = responseList.find { it.currency == currentCoinName }
                        targetCoin?.let {
                            txtPrice.text = it.price

                            // Gelen string formatlı fiyatı grafiğe ekleyebilmek için Float'a parse ediyoruz
                            val cleanPrice = it.price.replace(",", ".").replace("$", "").toFloatOrNull()
                            if (cleanPrice != null) {
                                updateChartLive(cleanPrice) // Grafiğe yeni noktayı ekle
                            }
                        }
                    }
                }
            }
            override fun onFailure(call: Call<List<CoinModel>>, t: Throwable) {
                // Hata durumu loglanabilir veya kullanıcıya bildirilebilir
            }
        })
    }

    private fun updateChartLive(newPrice: Float) {
        val data = lineChart.data
        if (data != null) {
            val set = data.getDataSetByIndex(0)

            // Yeni fiyatı grafiğin sonuna Entry olarak ekliyoruz
            set.addEntry(Entry(set.entryCount.toFloat(), newPrice))

            // Veri değişimini chart'a bildiriyoruz
            data.notifyDataChanged()
            lineChart.notifyDataSetChanged()

            // X ekseninde maksimum görünen nokta sayısını sınırlayıp, kamerayı en son eklenen veriye kaydırıyoruz
            lineChart.setVisibleXRangeMaximum(30f)
            lineChart.moveViewToX(set.entryCount.toFloat())
        }
    }

    private fun changeTimeFilter(selectedButton: TextView) {
        // Tüm butonları pasif renge çek
        timeButtons.forEach {
            it.setTextColor(Color.parseColor("#888888"))
            it.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
        // Seçilen butonu aktif renge (Mercan) ve Bold'a çek
        selectedButton.setTextColor(Color.parseColor("#FF7043"))
        selectedButton.setTypeface(null, android.graphics.Typeface.BOLD)
    }

    override fun onDestroy() {
        super.onDestroy()
        // Sayfa kapandığında arka planda api isteği atmaması ve memory leak yapmaması için handler'ı durduruyoruz
        handler.removeCallbacks(runnable)
    }

    private fun setupLineChart(basePrice: Float) {
        val entries = ArrayList<Entry>()
        var currentY = basePrice

        // Başlangıçta boş durmaması için baz fiyat etrafında dummy (rastgele) bir geçmiş veri oluşturuyoruz
        for (i in 0 until 20) {
            val change = (Math.random() - 0.5) * (basePrice * 0.005)
            currentY += change.toFloat()
            entries.add(Entry(i.toFloat(), currentY))
        }

        val mercanPembesi = Color.parseColor("#FF7043")
        val dataSet = LineDataSet(entries, "Fiyat")

        // Çizgi ve nokta tasarımları
        dataSet.color = mercanPembesi
        dataSet.lineWidth = 2.5f
        dataSet.setDrawCircles(false)
        dataSet.setDrawValues(false)
        dataSet.setDrawFilled(true)

        // Grafiğin altındaki gradient (renk geçişi) dolgusu
        val startColor = mercanPembesi
        val endColor = Color.parseColor("#121212")
        dataSet.fillDrawable = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(startColor, endColor)
        )
        dataSet.fillAlpha = 60
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER // Çizgileri yumuşat (Cubic Bezier)

        val lineData = LineData(dataSet)
        lineChart.data = lineData

        // Chart genel görünüm ayarları
        lineChart.setBackgroundColor(Color.parseColor("#121212"))
        lineChart.description.isEnabled = false
        lineChart.legend.isEnabled = false
        lineChart.setTouchEnabled(true)

        // Eksen ayarları
        lineChart.axisLeft.textColor = Color.WHITE
        lineChart.axisLeft.setDrawGridLines(false)
        lineChart.axisRight.isEnabled = false

        lineChart.xAxis.textColor = Color.WHITE
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.xAxis.setDrawGridLines(false)

        lineChart.invalidate() // Grafiği çiz
    }
}