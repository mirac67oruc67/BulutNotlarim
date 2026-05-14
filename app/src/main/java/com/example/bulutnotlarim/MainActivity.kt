package com.example.bulutnotlarim

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class MainActivity : AppCompatActivity() {

    // Firebase Araçlarımız (Eski konulardan hatırlayın: 'lateinit' sonradan değer atayacağımız anlamına gelir)
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var veritabani: DatabaseReference

    // Arayüz Elemanlarımız
    private lateinit var tvHosgeldin: TextView
    private lateinit var btnGoogleGiris: Button
    private lateinit var veriGirisAlani: LinearLayout
    private lateinit var etGizliNot: EditText
    private lateinit var btnBulutaKaydet: Button

    // Modern Android'de diğer uygulamalardan (Google Giriş Ekranı gibi) sonuç almak için bunu kullanıyoruz.
    private val googleGirisBaslatici = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                // Google hesabını başarıyla aldık, şimdi bu hesabı Firebase'e tanıtacağız.
                val hesap = task.getResult(ApiException::class.java)!!
                firebaseIleGirisYap(hesap.idToken!!)
            } catch (e: ApiException) {
                Toast.makeText(this, "Giriş Başarısız!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Bileşenleri Tanıtma
        tvHosgeldin = findViewById(R.id.tvHosgeldin)
        btnGoogleGiris = findViewById(R.id.btnGoogleGiris)
        veriGirisAlani = findViewById(R.id.veriGirisAlani)
        etGizliNot = findViewById(R.id.etGizliNot)
        btnBulutaKaydet = findViewById(R.id.btnBulutaKaydet)

        // Firebase ve Google SignIn Ayarlarını Başlatma
        auth = FirebaseAuth.getInstance()
        veritabani = FirebaseDatabase.getInstance().reference

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id)) // Bu ID'yi Firebase otomatik oluşturdu!
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        // Eğer kullanıcı zaten giriş yapmışsa, direkt ekranı güncelle
        if (auth.currentUser != null) {
            arayuzuGuncelle()
        }

        // GİRİŞ YAP BUTONU TIKLAMASI
        btnGoogleGiris.setOnClickListener {
            // Google'ın kendi hesap seçme ekranını açar (Örtük Niyet - Implicit Intent mantığı)
            val niyet = googleSignInClient.signInIntent
            googleGirisBaslatici.launch(niyet)
        }

        // BULUTA KAYDET BUTONU TIKLAMASI
        btnBulutaKaydet.setOnClickListener {
            val not = etGizliNot.text.toString()
            val mevcutKullaniciId = auth.currentUser?.uid // Giriş yapan kullanıcının benzersiz ID'si

            if (not.isNotEmpty() && mevcutKullaniciId != null) {
                // Realtime Database'e Kayıt İşlemi!
                // Mantık: Kullanicilar Tablosu -> Ali'nin ID'si -> GizliNot = "Yazdığı Metin"
                veritabani.child("Kullanicilar").child(mevcutKullaniciId).child("GizliNot").setValue(not)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Buluta Kaydedildi! ☁️", Toast.LENGTH_SHORT).show()
                        etGizliNot.text.clear()
                    }
            } else {
                Toast.makeText(this, "Not boş olamaz!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Google'dan aldığımız anahtarı Firebase'e verip oturum açtığımız özel metodumuz.
    private fun firebaseIleGirisYap(idToken: String) {
        val kimlikKaniti = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(kimlikKaniti)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Firebase'e Bağlanıldı!", Toast.LENGTH_SHORT).show()
                    arayuzuGuncelle()
                } else {
                    Toast.makeText(this, "Firebase Hatası!", Toast.LENGTH_SHORT).show()
                }
            }
    }

    // Kullanıcı giriş yaptığında butonları gizleyip/gösteren metodumuz (Eski if/else pratikleri)
    private fun arayuzuGuncelle() {
        val kullanici = auth.currentUser
        if (kullanici != null) {
            // Kullanıcı var! Butonu gizle, not alanını göster.
            tvHosgeldin.text = "Hoş Geldin, ${kullanici.displayName}!"
            btnGoogleGiris.visibility = View.GONE
            veriGirisAlani.visibility = View.VISIBLE
        }
    }
}
