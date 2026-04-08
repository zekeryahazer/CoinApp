package com.zekerya.coinapp.presentation

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.zekerya.coinapp.R
import java.io.ByteArrayOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var imgProfilePic: ImageView
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // 🌟 SİHİRLİ DEĞİŞKEN: Resmi ekranda tam boy gösterebilmek için önce hafızada tutuyoruz
    private var currentProfileBitmap: Bitmap? = null

    // 🚀 GALERİYİ AÇAN KURYEMİZ
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imgProfilePic.imageTintList = null
            Glide.with(this).load(uri).circleCrop().into(imgProfilePic)

            // Resmi tam ekran gösterebilmek için orijinal halini yakalıyoruz
            try {
                val inputStream = contentResolver.openInputStream(uri)
                currentProfileBitmap = BitmapFactory.decodeStream(inputStream)
            } catch (e: Exception) { }

            // Hacker taktiğiyle buluta yolluyoruz
            uploadImageToDatabase(uri)
        } else {
            Toast.makeText(this, "Fotoğraf seçilmedi.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val imgBack = findViewById<ImageView>(R.id.imgBackProfile)
        val txtEmail = findViewById<TextView>(R.id.txtUserEmail)
        val btnUpload = findViewById<Button>(R.id.btnUploadPhoto)
        imgProfilePic = findViewById(R.id.imgProfilePic)

        imgBack.setOnClickListener { finish() }

        val currentUser = auth.currentUser
        if (currentUser != null) {
            txtEmail.text = currentUser.email

            // ☁️ SAYFA AÇILINCA BULUTTAN RESMİ ÇEK!
            db.collection("Users").document(currentUser.uid).get().addOnSuccessListener { document ->
                val base64String = document.getString("profilePicBase64")
                if (base64String != null) {
                    val imageBytes = Base64.decode(base64String, Base64.DEFAULT)
                    val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

                    currentProfileBitmap = decodedImage // Tam ekran şovu için hafızaya al!

                    imgProfilePic.imageTintList = null
                    Glide.with(this).load(decodedImage).circleCrop().into(imgProfilePic)
                }
            }
        }

        btnUpload.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        // 📸 İŞTE SENİN İSTEDİĞİN O EFSANE ÖZELLİK: RESME TIKLAMA!
        imgProfilePic.setOnClickListener {
            if (currentProfileBitmap != null) {
                showFullScreenImage(currentProfileBitmap!!)
            } else {
                Toast.makeText(this, "Önce bir VIP fotoğrafı yüklemelisin! 😎", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 🌌 TAM EKRAN GÖSTERME SİHRİ (Siyah arka planlı havalı açılış)
    private fun showFullScreenImage(bitmap: Bitmap) {
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val fullScreenImageView = ImageView(this)
        fullScreenImageView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        // Resmi ekranın ortasına ekranı kaplayacak şekilde orantılı yerleştirir
        fullScreenImageView.scaleType = ImageView.ScaleType.FIT_CENTER
        fullScreenImageView.setImageBitmap(bitmap)

        // Ekrana (resme) bir kez daha tıklarsan o siyah ekran fiyuvv diye geri kapanır
        fullScreenImageView.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setContentView(fullScreenImageView)
        dialog.show()
    }

    // 🔥 HACKER TAKTİĞİ: Resmi Metne Çevirip Buluta Kaydetme
    private fun uploadImageToDatabase(imageUri: Uri) {
        try {
            val user = auth.currentUser ?: return
            val inputStream = contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)

            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 400, 400, true)

            val baos = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos)
            val imageBytes = baos.toByteArray()

            val base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT)

            Toast.makeText(this, "Hacker taktiğiyle buluta yükleniyor... ⏳", Toast.LENGTH_SHORT).show()

            val data = hashMapOf("profilePicBase64" to base64Image)
            db.collection("Users").document(user.uid).set(data, SetOptions.merge())
                .addOnSuccessListener {
                    Toast.makeText(this, "VIP Profil Kaydedildi! 🎉", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Bir hata oldu.", Toast.LENGTH_SHORT).show()
                }
        } catch (e: Exception) {
            Toast.makeText(this, "Hata: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}