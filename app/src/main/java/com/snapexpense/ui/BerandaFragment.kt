package com.snapexpense.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.snapexpense.MainActivity
import com.snapexpense.R
import com.snapexpense.data.AppDatabase
import com.snapexpense.data.Pengaturan
import com.snapexpense.data.RingkasanBulan
import com.snapexpense.data.Transaksi
import com.snapexpense.data.TransaksiDao
import com.snapexpense.data.akhirBulan
import com.snapexpense.data.awalBulan
import com.snapexpense.data.bawaSisaKeBulanIni
import com.snapexpense.data.bulanSebelumnya
import com.snapexpense.data.hitungRingkasan
import com.snapexpense.data.kunciBulan
import com.snapexpense.data.localeIndonesia
import com.snapexpense.data.namaBulan
import com.snapexpense.data.rupiah
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar

class BerandaFragment : Fragment(R.layout.fragment_beranda) {

    private val formatAngka = NumberFormat.getInstance(localeIndonesia)
    private val formatDesimal = NumberFormat.getInstance(localeIndonesia).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

    // Urutan sama dengan legenda dan warna donut: Makanan, Transportasi, Belanja, Lainnya
    private val daftarKategori = listOf("Makanan", "Transportasi", "Belanja")

    private var sudahCekRekap = false
    private lateinit var dao: TransaksiDao

    private lateinit var tvSapaan: TextView
    private lateinit var tvSaldo: TextView
    private lateinit var tvPemasukan: TextView
    private lateinit var tvPengeluaran: TextView
    private lateinit var tvBulanRingkasan: TextView
    private lateinit var tvTotalDonut: TextView
    private lateinit var tvKosongTerbaru: TextView
    private lateinit var bannerSaldo: View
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
        bannerSaldo = view.findViewById(R.id.banner_saldo)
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
        view.findViewById<View>(R.id.btn_menu_saldo).setOnClickListener { tampilkanMenuSaldo(it) }
        view.findViewById<View>(R.id.btn_tambah_saldo_banner).setOnClickListener { bukaTambahSaldo() }

        dao = AppDatabase.getInstance(requireContext().applicationContext).transaksiDao()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.getSemua().collect { tampilkan(it) }
            }
        }
    }

    // ---------- Menu dan navigasi ----------

    private fun tampilkanMenuSaldo(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add(0, 1, 0, "Tambah saldo")
        popup.menu.add(0, 2, 1, "Rekap bulanan")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> bukaTambahSaldo()
                2 -> startActivity(Intent(requireContext(), RekapActivity::class.java))
            }
            true
        }
        popup.show()
    }

    private fun bukaTambahSaldo() {
        startActivity(
            Intent(requireContext(), InputManualActivity::class.java)
                .putExtra(InputManualActivity.EXTRA_JENIS, InputManualActivity.JENIS_PEMASUKAN)
        )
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

        val awal = awalBulan()
        val awalMs = awal.timeInMillis
        val akhirMs = akhirBulan(awal)
        val bulanIni = daftar.filter { it.tanggal in awalMs..akhirMs }

        // Sisa saldo bulan ini = saldo yang dimasukkan dikurangi pengeluaran bulan ini
        val ringkasan = hitungRingkasan(daftar, awal)
        tvSaldo.text = rupiah(ringkasan.sisa)
        tvPemasukan.text = rupiah(ringkasan.saldoMasuk)
        tvPengeluaran.text = rupiah(ringkasan.pengeluaran)

        // Pengingat muncul selama bulan ini belum punya saldo
        bannerSaldo.visibility = if (bulanIni.none { it.jenis == "PEMASUKAN" }) View.VISIBLE else View.GONE

        // Ringkasan pengeluaran per kategori (kategori lain masuk "Lainnya")
        val pengeluaranBulan = bulanIni.filter { it.jenis != "PEMASUKAN" }
        val perKategori = LongArray(4)
        pengeluaranBulan.forEach { t ->
            val i = daftarKategori.indexOf(t.kategori)
            perKategori[if (i < 0) 3 else i] += t.nominal
        }
        tvBulanRingkasan.text = namaBulan(awal)
        donut.setData(perKategori.map { it.toFloat() })
        val persen = hitungPersen(perKategori.toList())
        tvPersen.forEachIndexed { i, tv -> tv.text = "${persen[i]}%" }
        tvTotalDonut.text = ringkas(ringkasan.pengeluaran)

        // Riwayat terakhir: 5 transaksi terbaru
        isiTerbaru(daftar.take(5))
        tvKosongTerbaru.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
        listTerbaru.visibility = if (daftar.isEmpty()) View.GONE else View.VISIBLE

        // Rekap bulan lalu ditawarkan sekali saja per bulan
        if (!sudahCekRekap) {
            sudahCekRekap = true
            cekRekapBulanLalu(daftar)
        }
    }

    private fun isiTerbaru(data: List<Transaksi>) {
        listTerbaru.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        data.forEachIndexed { index, t ->
            val baris = inflater.inflate(R.layout.item_transaksi, listTerbaru, false)

            val (ikon, warna, warnaLatar) = gayaTransaksi(t)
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

    // ---------- Rekap otomatis bulan lalu ----------

    private fun cekRekapBulanLalu(daftar: List<Transaksi>) {
        val konteks = requireContext()
        val awalLalu = bulanSebelumnya(awalBulan())
        val kunci = kunciBulan(awalLalu)
        if (Pengaturan.rekapTerakhir(konteks) == kunci) return

        val ringkasan = hitungRingkasan(daftar, awalLalu)
        if (ringkasan.saldoMasuk == 0L && ringkasan.pengeluaran == 0L) return // tidak ada data bulan lalu

        Pengaturan.simpanRekapTerakhir(konteks, kunci)
        tampilkanDialogRekap(awalLalu, ringkasan)
    }

    private fun tampilkanDialogRekap(awalLalu: Calendar, r: RingkasanBulan) {
        val konteks = requireContext()
        val kunci = kunciBulan(awalLalu)
        val pesan = "Saldo masuk: ${rupiah(r.saldoMasuk)}\n" +
                "Total pengeluaran: ${rupiah(r.pengeluaran)}\n" +
                "Sisa saldo: ${rupiah(r.sisa)}"

        val dialog = MaterialAlertDialogBuilder(konteks)
            .setTitle("Rekap ${namaBulan(awalLalu)}")
            .setMessage(pesan)
            .setNegativeButton("Tutup", null)
            .setNeutralButton("Lihat rekap") { _, _ ->
                startActivity(
                    Intent(konteks, RekapActivity::class.java)
                        .putExtra(RekapActivity.EXTRA_MUNDUR, 1)
                )
            }

        if (r.sisa > 0 && !Pengaturan.sisaSudahDibawa(konteks, kunci)) {
            dialog.setPositiveButton("Bawa sisa ke bulan ini") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    bawaSisaKeBulanIni(konteks.applicationContext, dao, awalLalu, r.sisa)
                    Toast.makeText(konteks, "Sisa saldo dibawa ke bulan ini", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()
    }

    // ---------- Pembantu ----------

    private fun sapaan(jam: Int): String = when (jam) {
        in 4..10 -> "Selamat pagi,"
        in 11..14 -> "Selamat siang,"
        in 15..17 -> "Selamat sore,"
        else -> "Selamat malam,"
    }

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

    // Saldo yang dimasukkan tampil dengan ikon dompet hijau
    private fun gayaTransaksi(t: Transaksi): Triple<Int, Int, Int> =
        if (t.jenis == "PEMASUKAN") {
            Triple(R.drawable.ic_wallet, R.color.snap_green, R.color.snap_green_bg)
        } else {
            gayaKategori(t.kategori)
        }

    private fun gayaKategori(kategori: String): Triple<Int, Int, Int> = when (kategori) {
        "Makanan" -> Triple(R.drawable.ic_cafe, R.color.snap_orange, R.color.snap_orange_bg)
        "Transportasi" -> Triple(R.drawable.ic_car, R.color.snap_blue, R.color.snap_blue_bg)
        "Belanja" -> Triple(R.drawable.ic_bag, R.color.snap_purple, R.color.snap_purple_bg)
        else -> Triple(R.drawable.ic_bolt, R.color.snap_green, R.color.snap_green_bg)
    }
}