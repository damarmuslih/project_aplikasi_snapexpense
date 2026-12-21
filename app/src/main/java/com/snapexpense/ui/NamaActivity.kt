package com.snapexpense.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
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
        enableEdgeToEdge()
        setContentView(R.layout.activity_nama)

        // Sisakan ruang untuk bilah sistem dan keyboard agar isian tidak tertutup
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.nama_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, keyboard.bottom))
            insets
        }

        val etNama = findViewById<EditText>(R.id.et_nama)
        val btnMulai = findViewById<Button>(R.id.btn_mulai)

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