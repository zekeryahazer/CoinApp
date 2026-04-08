package com.zekerya.coinapp.presentation

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.zekerya.coinapp.R

class LoginActivity : AppCompatActivity() {

    // Firebase Kimlik Doğrulama nesnesi
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Auth nesnesini initialize ediyoruz
        auth = FirebaseAuth.getInstance()



        //111

        // Kullanıcı daha önce giriş yapmış mı kontrolü
        if (auth.currentUser != null) {
            val intentMain = Intent(this, MainActivity::class.java)

            val extras = intent.extras
            if (extras != null) {
                // Bu kısım, Firebase'den yolladığımız bütün key-value'ları Toast ile görelim.
                var veriListesi = "Gelen Veriler:\n"
                for (key in extras.keySet()) {
                    veriListesi += "$key = ${extras.get(key)}\n"
                }

                // Eğer listenin içi boşsa, Firebase gerçekten veri göndermemiş demektir
                if (veriListesi == "Gelen Veriler:\n") {
                    veriListesi = "Gelen Veriler: BOMBOŞ! (Firebase'i kontrol et)"
                }

                // Toast süresini uzun yapalım ki okuyabilelim
                Toast.makeText(this, veriListesi, Toast.LENGTH_LONG).show()



                // Orijinal taksimiz (MainActivity) için coinName'i de cebimize almayı bırakmıyoruz




                val gelenCoin = extras.getString("coinName")
                if (gelenCoin != null) {
                    intentMain.putExtra("coinName", gelenCoin)
                }
            } else {
                Toast.makeText(this, "HATA: Intent Extras null geldi!", Toast.LENGTH_LONG).show()
            }

            startActivity(intentMain)
            finish()
            return // Oturum açıksa UI elemanlarını yüklemeye gerek yok
        }

        // Arayüzü bağlıyoruz
        setContentView(R.layout.activity_login)

        // XML'deki view elemanlarını tanımlıyoruz
        val emailText = findViewById<EditText>(R.id.emailText)
        val passwordText = findViewById<EditText>(R.id.passwordText)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val textGoToRegister = findViewById<TextView>(R.id.textGoToRegister)

        // Giriş yap butonuna tıklanınca çalışacak olaylar
        btnLogin.setOnClickListener {
            val email = emailText.text.toString()
            val password = passwordText.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                // Firebase Auth ile e-posta ve şifre doğrulama
                auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Hoş geldin!", Toast.LENGTH_LONG).show()

                        val intentMain = Intent(this, MainActivity::class.java)

                        // Giriş başarılı olduktan sonra da veriyi aktar
                        val extras = intent.extras
                        if (extras != null) {
                            val gelenCoin = extras.getString("coinName")
                            if (gelenCoin != null) {
                                intentMain.putExtra("coinName", gelenCoin)
                            }
                        }

                        startActivity(intentMain)
                        finish() // Geri tuşuna basınca tekrar login ekranı gelmemesi için
                    }
                }.addOnFailureListener { exception ->
                    // Hata durumunda Firebase'in hata mesajını kullanıcıya göster
                    Toast.makeText(this, exception.localizedMessage, Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "E-posta ve şifre boş olamaz!", Toast.LENGTH_SHORT).show()
            }
        }

        // Kayıt ol TextView'ına tıklanınca kayıt ekranına git
        textGoToRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }
}