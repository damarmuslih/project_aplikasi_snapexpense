package com.snapexpense.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import android.text.InputFilter
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import com.snapexpense.MainActivity
import com.snapexpense.R
import com.snapexpense.data.AppDatabase
import com.snapexpense.data.Transaksi
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.snapexpense.data.Pengaturan
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

class BerandaFragment : Fragment(R.layout.fragment_beranda) {

    private val localeId: Locale = Locale.forLanguageTag("id-ID")
    private val formatAngka = NumberFormat.getInstance(localeId)
    private val formatDesimal = NumberFormat.getInstance(localeId).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }
    private val formatBulan = SimpleDateFormat("MMMM yyyy", localeId)

    // Urutan sama dengan legenda dan warna donut: Makanan, Transportasi, Belanja, Lainnya
    private val daftarKategori = listOf("Makanan", "Transportasi", "Belanja")

    private lateinit var tvSapaan: TextView
    private lateinit var tvSaldo: TextView
    private lateinit var tvPemasukan: TextView
    private lateinit var tvPengeluaran: TextView
    private lateinit var tvBulanRingkasan: TextView
    private lateinit var tvTotalDonut: TextView
    private lateinit var tvKosongTerbaru: TextView
    private lateinit var donut: DonutChartView
    private lateinit var listTerbaru: LinearLayout
    private lateinit var tvPersen: List<TextView>

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvSapaan = view.findViewById(R.id.tv_sapaan)
        tvSaldo = view.findViewById(R.id.tv_saldo)
        tvPemasukan = view.findViewById(R.id.tv_pemasukan)
        tvPengeluaran = view.findViewById(R.id.tv_pengeluaran)
        tvBulanRingkasan = view.findViewById(R.id.tv_bulan_ringkasan)
        tvTotalDonut = view.findViewById(R.id.tv_total_donut)
        tvKosongTerbaru = view.findViewById(R.id.tv_kosong_terbaru)
        donut = view.findViewById(R.id.donut)
        listTerbaru = view.findViewById(R.id.list_terbaru)
        tvPersen = listOf(
            view.findViewById(R.id.tv_pct_makanan),
            view.findViewById(R.id.tv_pct_transportasi),
            view.findViewById(R.id.tv_pct_belanja),
            view.findViewById(R.id.tv_pct_lainnya)
        )

        val tvNama = view.findViewById<TextView>(R.id.tv_nama)
        tvNama.text = Pengaturan.ambilNama(requireContext())
        tvNama.setOnClickListener { tampilkanDialogNama(tvNama) }

        view.findViewById<View>(R.id.btn_bahasa).setOnClickListener {
            Toast.makeText(requireContext(), "Bahasa Indonesia sedang digunakan", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btn_notif).setOnClickListener {
            Toast.makeText(requireContext(), "Belum ada notifikasi", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btn_lihat_semua).setOnClickListener {
            (requireActivity() as? MainActivity)?.bukaRiwayat()
        }

        val dao = AppDatabase.getInstance(requireContext().applicationContext).transaksiDao()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.getSemua().collect { tampilkan(it) }
            }
        }
    }

    // Ketuk nama di Beranda untuk mengubahnya
    private fun tampilkanDialogNama(tvNama: TextView) {
        val konteks = requireContext()
        val kerapatan = resources.displayMetrics.density

        val input = EditText(konteks).apply {
            setText(Pengaturan.ambilNama(konteks))
            setSelection(text.length)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            filters = arrayOf(InputFilter.LengthFilter(30))
            setSingleLine()
        }
        val wadah = FrameLayout(konteks).apply {
            val sisi = (24 * kerapatan).toInt()
            setPadding(sisi, (8 * kerapatan).toInt(), sisi, 0)
            addView(
                input,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        MaterialAlertDialogBuilder(konteks)
            .setTitle("Ubah nama")
            .setView(wadah)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = input.text.toString().trim()
                if (nama.isNotEmpty()) {
                    Pengaturan.simpanNama(konteks, nama)
                    tvNama.text = nama
                }
            }
            .show()
    }

    // ---------- Menghitung dan menampilkan ----------

    private fun tampilkan(daftar: List<Transaksi>) {
        val sekarang = Calendar.getInstance()
        tvSapaan.text = sapaan(sekarang.get(Calendar.HOUR_OF_DAY))

        // Batas bulan berjalan
        val awal = (sekarang.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val awalMs = awal.timeInMillis
        val akhirMs = (awal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            add(Calendar.MILLISECOND, -1)
        }.timeInMillis

        // Sisa saldo = seluruh pemasukan dikurangi seluruh pengeluaran
        val masukSemua = daftar.filter { it.jenis == "PEMASUKAN" }.sumOf { it.nominal }
        val keluarSemua = daftar.filter { it.jenis != "PEMASUKAN" }.sumOf { it.nominal }
        tvSaldo.text = rupiah(masukSemua - keluarSemua)

        // Pemasukan dan pengeluaran bulan ini
        val bulanIni = daftar.filter { it.tanggal in awalMs..akhirMs }
        val masukBulan = bulanIni.filter { it.jenis == "PEMASUKAN" }.sumOf { it.nominal }
        val pengeluaranBulan = bulanIni.filter { it.jenis != "PEMASUKAN" }
        val keluarBulan = pengeluaranBulan.sumOf { it.nominal }
        tvPemasukan.text = rupiah(masukBulan)
        tvPengeluaran.text = rupiah(keluarBulan)

        // Ringkasan pengeluaran per kategori (kategori lain masuk "Lainnya")
        val perKategori = LongArray(4)
        pengeluaranBulan.forEach { t ->
            val i = daftarKategori.indexOf(t.kategori)
            perKategori[if (i < 0) 3 else i] += t.nominal
        }
        tvBulanRingkasan.text = formatBulan.format(sekarang.time)
        donut.setData(perKategori.map { it.toFloat() })
        val persen = hitungPersen(perKategori.toList())
        tvPersen.forEachIndexed { i, tv -> tv.text = "${persen[i]}%" }
        tvTotalDonut.text = ringkas(keluarBulan)

        // Riwayat terakhir: 5 transaksi terbaru
        isiTerbaru(daftar.take(5))
        tvKosongTerbaru.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
        listTerbaru.visibility = if (daftar.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun isiTerbaru(data: List<Transaksi>) {
        listTerbaru.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        data.forEachIndexed { index, t ->
            val baris = inflater.inflate(R.layout.item_transaksi, listTerbaru, false)

            val (ikon, warna, warnaLatar) = gayaKategori(t.kategori)
            val ivIcon = baris.findViewById<ImageView>(R.id.iv_icon)
            ivIcon.setImageResource(ikon)
            ivIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), warna))
            ivIcon.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), warnaLatar))

            baris.findViewById<TextView>(R.id.tv_judul).text =
                if (t.catatan.isNullOrBlank()) t.kategori else t.catatan
            baris.findViewById<TextView>(R.id.tv_waktu).text = t.kategori

            val tvNominal = baris.findViewById<TextView>(R.id.tv_nominal)
            if (t.jenis == "PEMASUKAN") {
                tvNominal.text = "+${rupiah(t.nominal)}"
                tvNominal.setTextColor(ContextCompat.getColor(requireContext(), R.color.snap_green))
            } else {
                tvNominal.text = "-${rupiah(t.nominal)}"
            }

            baris.findViewById<View>(R.id.divider).visibility =
                if (index == data.lastIndex) View.GONE else View.VISIBLE

            listTerbaru.addView(baris)
        }
    }

    // ---------- Pembantu ----------

    private fun sapaan(jam: Int): String = when (jam) {
        in 4..10 -> "Selamat pagi,"
        in 11..14 -> "Selamat siang,"
        in 15..17 -> "Selamat sore,"
        else -> "Selamat malam,"
    }

    // Contoh: 1250000 -> "Rp 1.250.000"; angka negatif -> "-Rp 65.000"
    private fun rupiah(nominal: Long): String =
        (if (nominal < 0) "-" else "") + "Rp " + formatAngka.format(abs(nominal))

    // Contoh: 3274250 -> "Rp 3,27 jt"; 65000 -> "Rp 65 rb"
    private fun ringkas(nominal: Long): String = when {
        nominal >= 1_000_000L -> "Rp " + formatDesimal.format(nominal / 1_000_000.0) + " jt"
        nominal >= 1_000L -> "Rp " + formatAngka.format(nominal / 1_000) + " rb"
        else -> "Rp $nominal"
    }

    // Persen dibulatkan sedemikian rupa sehingga totalnya tepat 100
    private fun hitungPersen(nilai: List<Long>): List<Int> {
        val total = nilai.sum()
        if (total <= 0L) return nilai.map { 0 }
        val hasil = nilai.map { (it * 100 / total).toInt() }.toMutableList()
        var sisa = 100 - hasil.sum()
        val urutan = nilai.indices.sortedByDescending { nilai[it] * 100 % total }
        for (i in urutan) {
            if (sisa <= 0) break
            hasil[i] += 1
            sisa--
        }
        return hasil
    }

    private fun gayaKategori(kategori: String): Triple<Int, Int, Int> = when (kategori) {
        "Makanan" -> Triple(R.drawable.ic_cafe, R.color.snap_orange, R.color.snap_orange_bg)
        "Transportasi" -> Triple(R.drawable.ic_car, R.color.snap_blue, R.color.snap_blue_bg)
        "Belanja" -> Triple(R.drawable.ic_bag, R.color.snap_purple, R.color.snap_purple_bg)
        else -> Triple(R.drawable.ic_bolt, R.color.snap_green, R.color.snap_green_bg)
    }
}