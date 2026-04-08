package com.zekerya.coinapp.presentation.adapter

import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zekerya.coinapp.R
import com.zekerya.coinapp.domain.model.CoinModel
import com.zekerya.coinapp.presentation.DetailActivity

class RecyclerViewAdapter(
    private var coinList: List<CoinModel>,
    private val sharedPreferences: SharedPreferences,
    private val onListChanged: (List<CoinModel>) -> Unit
) : RecyclerView.Adapter<RecyclerViewAdapter.RowHolder>() {

    // Firebase instance'ları
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    class RowHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textName: TextView = view.findViewById(R.id.text_name)
        val textPrice: TextView = view.findViewById(R.id.text_price)
        val imgFavorite: ImageView = view.findViewById(R.id.img_favorite)
        val coinLogo: ImageView = view.findViewById(R.id.coinLogo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.row_layout, parent, false)
        return RowHolder(view)
    }

    override fun getItemCount(): Int = coinList.size

    override fun onBindViewHolder(holder: RowHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty()) {
            val newPrice = payloads.first() as String
            holder.textPrice.text = newPrice
        } else {
            onBindViewHolder(holder, position)
        }
    }

    override fun onBindViewHolder(holder: RowHolder, position: Int) {
        val currentCoin = coinList[position]
        holder.textName.text = currentCoin.currency
        holder.textPrice.text = currentCoin.price










        // Coin logosunu çekiyoruz, eğer OKX sunucusunda yoksa ui-avatars'tan isme göre default ikon üretiyor
        val coinSymbol = currentCoin.currency.replace("USDT", "").lowercase()
        val imageUrl = "https://static.okx.com/cdn/oksupport/asset/currency/icon/${coinSymbol}.png"
        val fallbackUrl = "https://ui-avatars.com/api/?name=${coinSymbol.uppercase()}&background=random&color=fff&rounded=true&bold=true"

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .error(
                Glide.with(holder.itemView.context)
                    .load(fallbackUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
            )
            .into(holder.coinLogo)

        // Favori kontrolü ve UI güncellemesi
        val isFavorite = sharedPreferences.getBoolean(currentCoin.currency, false)
        holder.imgFavorite.setImageResource(
            if (isFavorite) android.R.drawable.btn_star_big_on
            else android.R.drawable.btn_star_big_off
        )
////





/// favoriler kısmı

        holder.imgFavorite.setOnClickListener {
            val status = sharedPreferences.getBoolean(currentCoin.currency, false)
            val newStatus = !status

            // Önce lokalde (cihazda) güncelliyoruz ki kullanıcı arayüzde anında görsün
            sharedPreferences.edit().putBoolean(currentCoin.currency, newStatus).apply()
            notifyItemChanged(position)
            onListChanged(coinList)

            // Kullanıcı giriş yapmışsa Firestore'a da kaydediyoruz/siliyoruz
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val docRef = db.collection("Users").document(currentUser.uid)
                    .collection("Favorites").document(currentCoin.currency)

                if (newStatus) {
                    val favoriteData = hashMapOf(
                        "coinName" to currentCoin.currency,
                        "coinPrice" to currentCoin.price,
                        "timestamp" to System.currentTimeMillis()
                    )
                    docRef.set(favoriteData).addOnSuccessListener {
                        Toast.makeText(holder.itemView.context, "${currentCoin.currency} favorilere eklendi", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    docRef.delete().addOnSuccessListener {
                        Toast.makeText(holder.itemView.context, "${currentCoin.currency} favorilerden çıkarıldı", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(holder.itemView.context, "Oturum açmadığınız için buluta kaydedilmedi.", Toast.LENGTH_SHORT).show()
            }
        }

        // Satıra tıklanınca detay sayfasına yönlendiriyoruz
        holder.itemView.setOnClickListener {
            val intent = android.content.Intent(holder.itemView.context, DetailActivity::class.java)
            intent.putExtra("coinName", currentCoin.currency)
            intent.putExtra("coinPrice", currentCoin.price)
            holder.itemView.context.startActivity(intent)
        }
    }



    ////

    // Listeyi güncellerken ekranın titremesini engellemek için DiffUtil kullanıyoruz
    // Sadece fiyatı değişen item'ları update ediyor
    fun updateData(newItems: List<CoinModel>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = coinList.size
            override fun getNewListSize() = newItems.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) = coinList[oldPos].currency == newItems[newPos].currency
            override fun areContentsTheSame(oldPos: Int, newPos: Int) = coinList[oldPos] == newItems[newPos]

            override fun getChangePayload(oldPos: Int, newPos: Int): Any? {
                val oldCoin = coinList[oldPos]
                val newCoin = newItems[newPos]
                if (oldCoin.currency == newCoin.currency && oldCoin.price != newCoin.price) {
                    return newCoin.price
                }
                return super.getChangePayload(oldPos, newPos)
            }
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        coinList = newItems
        diffResult.dispatchUpdatesTo(this)
    }

    fun filterList(newList: List<CoinModel>) {
        coinList = newList
        notifyDataSetChanged()
    }
}