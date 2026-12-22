package com.snapexpense.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.snapexpense.R
import com.snapexpense.data.AppDatabase
import com.snapexpense.data.Pengaturan
import com.snapexpense.data.Transaksi
import com.snapexpense.data.awalBulan
import com.snapexpense.data.bawaSisaKeBulanIni
import com.snapexpense.data.hitungRingkasan
import com.snapexpense.data.kunciBulan
import com.snapexpense.data.namaBulan
import com.snapexpense.data.rupiah
import kotlinx.coroutines.launch
import java.util.Calendar

class RekapActivity : AppCompatActivity() {

    companion object {
        // Jumlah bulan mundur dari bulan berjalan (0 = bulan ini, 1 = bulan lalu)
        const val EXTRA_MUNDUR = "mundur"
    }

    private var bulanDipilih: Calendar = awalBulan()
    private var daftarTransaksi: List<Transaksi> = emptyList()

    private lateinit var tvBulan: TextView
    private lateinit var tvSisa: TextView
    private lateinit var tvMasuk: TextView
    private lateinit var tvKeluar: TextView
    private lateinit var tvTerpakai: TextView
    private lateinit var tvCatatan: TextView
    private lateinit var btnBawa: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!pastikanSudahMasuk()) return
        enableEdgeToEdge()
        setContentView(R.layout.activity_rekap)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rekap_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvBulan = findViewById(R.id.tv_bulan_rekap)
        tvSisa = findViewById(R.id.tv_sisa)
        tvMasuk = findViewById(R.id.tv_masuk)
        tvKeluar = findViewById(R.id.tv_keluar)
        tvTerpakai = findViewById(R.id.tv_terpakai)
        tvCatatan = findViewById(R.id.tv_catatan_rekap)
        btnBawa = findViewById(R.id.btn_bawa_sisa)

        val mundur = intent.getIntExtra(EXTRA_MUNDUR, 0)
        bulanDipilih = awalBulan().apply { add(Calendar.MONTH, -mundur) }

        findViewById<ImageButton>(R.id.btn_back_rekap).setOnClickListener { finish() }
        findViewById<View>(R.id.picker_bulan_rekap).setOnClickListener { tampilkanPilihanBulan(it) }

        val dao = AppDatabase.getInstance(applicationContext).transaksiDao()

        btnBawa.setOnClickListener {
            val ringkasan = hitungRingkasan(daftarTransaksi, bulanDipilih)
            btnBawa.isEnabled = false
            lifecycleScope.launch {
                bawaSisaKeBulanIni(applicationContext, dao, bulanDipilih, ringkasan.sisa)
                Toast.makeText(this@RekapActivity, "Sisa saldo dibawa ke bulan ini", Toast.LENGTH_SHORT).show()
                btnBawa.isEnabled = true
                perbarui()
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.getSemua().collect {
                    daftarTransaksi = it
                    perbarui()
                }
            }
        }
    }

    private fun tampilkanPilihanBulan(anchor: View) {
        val sekarang = awalBulan()
        val daftarBulan = (0 until 12).map { selisih ->
            (sekarang.clone() as Calendar).apply { add(Calendar.MONTH, -selisih) }
        }
        val popup = PopupMenu(this, anchor)
        daftarBulan.forEachIndexed { i, bulan -> popup.menu.add(0, i, i, namaBulan(bulan)) }
        popup.setOnMenuItemClickListener { item ->
            bulanDipilih = daftarBulan[item.itemId]
            perbarui()
            true
        }
        popup.show()
    }

    private fun perbarui() {
        val r = hitungRingkasan(daftarTransaksi, bulanDipilih)
        tvBulan.text = namaBulan(bulanDipilih)
        tvSisa.text = rupiah(r.sisa)
        tvMasuk.text = rupiah(r.saldoMasuk)
        tvKeluar.text = rupiah(r.pengeluaran)

        tvTerpakai.text = when {
            r.saldoMasuk > 0 -> "Terpakai ${r.pengeluaran * 100 / r.saldoMasuk}% dari saldo bulan ini"
            r.pengeluaran > 0 -> "Belum ada saldo yang dimasukkan bulan ini"
            else -> "Belum ada catatan di bulan ini"
        }

        // Tombol "Bawa sisa" hanya untuk bulan yang sudah lewat dan masih punya sisa
        val kunci = kunciBulan(bulanDipilih)
        val sudahLewat = bulanDipilih.timeInMillis < awalBulan().timeInMillis
        val sudahDibawa = Pengaturan.sisaSudahDibawa(this, kunci)
        btnBawa.visibility = if (sudahLewat && r.sisa > 0 && !sudahDibawa) View.VISIBLE else View.GONE
        tvCatatan.visibility = if (sudahLewat && sudahDibawa) View.VISIBLE else View.GONE
    }
}