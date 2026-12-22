package com.snapexpense.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.snapexpense.MainActivity
import com.snapexpense.R
import com.snapexpense.data.Pengaturan

class NamaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Latar atas berwarna gelap, jadi ikon status bar dibuat terang
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_nama)

        val root = findViewById<ScrollView>(R.id.nama_root)
        val hero = findViewById<View>(R.id.hero)
        val sheet = findViewById<View>(R.id.sheet)
        val etNama = findViewById<EditText>(R.id.et_nama)
        val btnMulai = findViewById<Button>(R.id.btn_mulai)
        val dasarBawah = sheet.paddingBottom

        // Gulir ke dasar layar agar isian nama dan tombol Mulai terlihat di atas keyboard
        fun gulirKeBawah(tunda: Long) {
            root.postDelayed({
                root.smoothScrollTo(0, root.getChildAt(0).height)
            }, tunda)
        }

        var keyboardSebelumnya = false

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            val keyboardTampil = keyboard.bottom > 0

            // Bagian biru turun setinggi status bar
            hero.setPadding(0, bars.top, 0, 0)

            // Keyboard tampil: layar disusutkan setinggi keyboard.
            // Keyboard tersembunyi: kartu putih memanjang sampai di belakang tombol navigasi.
            v.setPadding(0, 0, 0, if (keyboardTampil) keyboard.bottom else 0)
            val tambahanBawah = if (keyboardTampil) 0 else bars.bottom
            sheet.setPadding(
                sheet.paddingLeft,
                sheet.paddingTop,
                sheet.paddingRight,
                dasarBawah + tambahanBawah
            )

            if (keyboardTampil && !keyboardSebelumnya) gulirKeBawah(150)
            keyboardSebelumnya = keyboardTampil
            insets
        }

        // Pengaman: saat kolom nama disentuh, gulir lagi setelah keyboard selesai muncul
        etNama.setOnFocusChangeListener { _, punyaFokus ->
            if (punyaFokus) gulirKeBawah(400)
        }

        fun simpanDanLanjut() {
            val nama = etNama.text.toString().trim()
            if (nama.isEmpty()) return
            Pengaturan.simpanNama(this@NamaActivity, nama)
            startActivity(Intent(this@NamaActivity, MainActivity::class.java))
            finish()
        }

        // Tombol Mulai aktif hanya jika nama sudah diisi
        etNama.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                btnMulai.isEnabled = !s.isNullOrBlank()
            }
        })

        etNama.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                simpanDanLanjut()
                true
            } else false
        }
        btnMulai.setOnClickListener { simpanDanLanjut() }
    }
}