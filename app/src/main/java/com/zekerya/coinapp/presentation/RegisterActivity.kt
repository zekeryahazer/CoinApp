package com.zekerya.coinapp.presentation

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zekerya.coinapp.R

class RegisterActivity : AppCompatActivity() {

    // SUNUM NOTU (2. HAFTA GÜNCELLEMESİ):
    // Geçen hafta sadece Auth (Kimlik Doğrulama) modülü tamamlanmıştı.
    // Bu hafta projeye "Kullanıcı Analitiği (Analytics)" ve "NoSQL Veritabanı (Firestore)" mimarileri eklendi.
    private lateinit var auth: FirebaseAuth
    private lateinit var analytics: FirebaseAnalytics
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Firebase servislerinin başlatılması
        auth = FirebaseAuth.getInstance()
        analytics = FirebaseAnalytics.getInstance(this)
        db = FirebaseFirestore.getInstance()

        // UI elemanlarının tanımlanması
        val registerEmail = findViewById<EditText>(R.id.registerEmail)
        val registerPassword = findViewById<EditText>(R.id.registerPassword)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val spinnerGender = findViewById<Spinner>(R.id.spinnerGender)
        val spinnerAge = findViewById<Spinner>(R.id.spinnerAge)
        val spinnerRegion = findViewById<Spinner>(R.id.spinnerRegion)

        // Açılır menülerin doldurulması
        setupSpinners(spinnerGender, spinnerAge, spinnerRegion)

        btnRegister.setOnClickListener {
            val email = registerEmail.text.toString()
            val password = registerPassword.text.toString()

            val selectedGender = spinnerGender.selectedItem.toString()
            val selectedAge = spinnerAge.selectedItem.toString()
            val selectedRegion = spinnerRegion.selectedItem.toString()

            // Form doğrulama: Eksik seçim kontrolü
            if (selectedGender.contains("Seçiniz") || selectedAge.contains("Seçiniz") || selectedRegion.contains("Seçiniz")) {
                Toast.makeText(this, "Lütfen tüm bilgileri seçiniz!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (email.isNotEmpty() && password.isNotEmpty()) {
                // Adım 1: Kullanıcının Firebase Auth üzerinde oluşturulması
                auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser


// 11

                        // SUNUM NOTU (BU HAFTA EKLENDİ - ANALYTICS ENTEGRASYONU):
                        // Sadece kimlik doğrulama yapılmıyor. Kullanıcının seçtiği demografik veriler
                        // "User Properties" (Kullanıcı Özellikleri) olarak Firebase Analytics'e etiketleniyor.
                        // Bu sayede ileride "Hangi bölgeden hangi yaş grubu uygulamayı daha çok kullanıyor?" analizi yapılabilecek.
                        analytics.setUserProperty("kullanici_yas_grubu", selectedAge)
                        analytics.setUserProperty("kullanici_cinsiyet", selectedGender)
                        analytics.setUserProperty("kullanici_bolgesi", selectedRegion)


                        //222


                        // SUNUM NOTU (BU HAFTA EKLENDİ - FIRESTORE VERİTABANI):
                        // Auth servisi kullanıcının yaşını, memleketini tutamadığı için bu ekstra veriler
                        // kaybolmasın diye bir HashMap oluşturulup Firestore veritabanına gönderiliyor.
                        val userData = hashMapOf(
                            "uid" to user?.uid,
                            "email" to email,
                            "yas_grubu" to selectedAge,
                            "cinsiyet" to selectedGender,
                            "bolge" to selectedRegion,
                            "kayit_tarihi" to com.google.firebase.Timestamp.now()
                        )

                        // TEKNİK BİLGİ (Sorulması halinde eklenecek detay):
                        // Verileri Firestore'a kaydederken rastgele bir ID atanmadı.
                        // Bunun yerine document(it.uid) kullanılarak klasör adı doğrudan kullanıcının UID'si yapıldı.
                        // Böylece veriler asla birbirine karışmıyor ve NoSQL mimarisinde ilişkisel bütünlük sağlanıyor.
                        user?.let {
                            db.collection("Users").document(it.uid).set(userData)
                                .addOnSuccessListener {
                                    Toast.makeText(this, "Kayıt Başarılı! Veritabanı güncellendi.", Toast.LENGTH_LONG).show()

                                    // Kayıt işlemi tamamen bitince ana sayfaya yönlendirme
                                    val intent = Intent(this, MainActivity::class.java)
                                    startActivity(intent)
                                    finish()
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(this, "Veritabanı hatası: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                        }
                    }
                }.addOnFailureListener { exception ->
                    Toast.makeText(this, exception.localizedMessage, Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "E-posta ve şifre boş bırakılamaz!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Arayüzdeki açılır menüleri (Spinner) XML'deki array listeleriyle dolduran yardımcı fonksiyon
    private fun setupSpinners(gender: Spinner, age: Spinner, region: Spinner) {
        ArrayAdapter.createFromResource(this, R.array.gender_array, android.R.layout.simple_spinner_item).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            gender.adapter = adapter
        }
        ArrayAdapter.createFromResource(this, R.array.age_array, android.R.layout.simple_spinner_item).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            age.adapter = adapter
        }
        ArrayAdapter.createFromResource(this, R.array.region_array, android.R.layout.simple_spinner_item).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            region.adapter = adapter
        }
    }
}