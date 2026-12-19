package com.snapexpense.ui

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.ScrollView
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.snapexpense.R
import com.snapexpense.data.AppDatabase
import com.snapexpense.data.Transaksi
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class InputManualActivity : AppCompatActivity() {

    private lateinit var etNominal: EditText
    private lateinit var etCatatan: EditText
    private lateinit var tvKategori: TextView
    private lateinit var tvCounter: TextView
    private lateinit var btnSimpan: Button

    private val daftarKategori = listOf("Makanan", "Transportasi", "Belanja", "Lainnya")
    private val formatAngka = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_input_manual)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.input_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            // Jika keyboard muncul, ruang bawah layar disisakan setinggi keyboard
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, keyboard.bottom))
            insets
        }

        etNominal = findViewById(R.id.et_nominal)
        etCatatan = findViewById(R.id.et_catatan)
        tvKategori = findViewById(R.id.tv_kategori)
        tvCounter = findViewById(R.id.tv_counter)
        btnSimpan = findViewById(R.id.btn_simpan)

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<View>(R.id.card_nominal).setOnClickListener { fokusKeNominal() }

        // Saat kolom catatan disentuh, gulir ke bawah supaya isiannya tidak tertutup keyboard
        val scroll = findViewById<ScrollView>(R.id.scroll_input)
        etCatatan.setOnFocusChangeListener { _, punyaFokus ->
            if (punyaFokus) {
                scroll.postDelayed({
                    scroll.smoothScrollTo(0, scroll.getChildAt(0).height)
                }, 300)
            }
        }
        pasangFormatNominal()
        pasangPenghitungCatatan()
        pasangDropdownKategori()
        btnSimpan.setOnClickListener { simpan() }

        perbaruiTombol()
    }

    private fun fokusKeNominal() {
        etNominal.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(etNominal, 0)
    }

    // Mengubah 1250000 menjadi 1.250.000 saat mengetik
    private fun pasangFormatNominal() {
        etNominal.addTextChangedListener(object : TextWatcher {
            private var sedangMengubah = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (sedangMengubah) return
                sedangMengubah = true

                val angka = s.toString().filter { it.isDigit() }.trimStart('0').take(11)
                val tampil = if (angka.isEmpty()) "" else formatAngka.format(angka.toLong())
                etNominal.setText(tampil)
                etNominal.setSelection(tampil.length)

                sedangMengubah = false
                perbaruiTombol()
            }
        })
    }

    private fun ambilNominal(): Long =
        etNominal.text.toString().filter { it.isDigit() }.toLongOrNull() ?: 0L

    // Menampilkan 0/100, 12/100, dst.
    private fun pasangPenghitungCatatan() {
        etCatatan.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                tvCounter.text = "${s?.length ?: 0}/100"
            }
        })
    }

    private fun pasangDropdownKategori() {
        findViewById<View>(R.id.field_kategori).setOnClickListener { anchor ->
            val popup = PopupMenu(this, anchor)
            daftarKategori.forEach { popup.menu.add(it) }
            popup.setOnMenuItemClickListener { item ->
                tvKategori.text = item.title
                true
            }
            popup.show()
        }
    }

    // Tombol aktif (biru tua) hanya jika nominal lebih dari 0
    private fun perbaruiTombol() {
        btnSimpan.isEnabled = ambilNominal() > 0
    }

    private fun simpan() {
        val nominal = ambilNominal()
        if (nominal <= 0) return

        val transaksi = Transaksi(
            jenis = "PENGELUARAN",
            nominal = nominal,
            kategori = tvKategori.text.toString(),
            catatan = etCatatan.text.toString().trim().ifEmpty { null },
            tanggal = System.currentTimeMillis()
        )

        btnSimpan.isEnabled = false // cegah tersimpan dua kali
        lifecycleScope.launch {
            AppDatabase.getInstance(applicationContext).transaksiDao().insert(transaksi)
            Toast.makeText(this@InputManualActivity, "Pengeluaran tersimpan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}