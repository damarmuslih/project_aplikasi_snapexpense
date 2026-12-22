package com.snapexpense.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.snapexpense.R
import com.snapexpense.data.AppDatabase
import com.snapexpense.data.Transaksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class RiwayatFragment : Fragment(R.layout.fragment_riwayat) {

    private val localeId: Locale = Locale.forLanguageTag("id-ID")
    private val formatAngka = NumberFormat.getInstance(localeId)
    private val formatPersen = NumberFormat.getInstance(localeId).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }
    private val formatBulan = SimpleDateFormat("MMMM yyyy", localeId)
    private val formatTanggal = SimpleDateFormat("d MMM yyyy", localeId)
    private val formatHariBulan = SimpleDateFormat("d MMM", localeId)
    private val formatJam = SimpleDateFormat("HH.mm", localeId)

    private var bulanDipilih: Calendar = awalBulan(Calendar.getInstance())
    private var jobData: Job? = null

    private lateinit var tvBulan: TextView
    private lateinit var tvLabelBulan: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvPersen: TextView
    private lateinit var tvTanggalHariIni: TextView
    private lateinit var tvKosong: TextView
    private lateinit var sectionHariIni: View
    private lateinit var sectionSebelumnya: View
    private lateinit var listHariIni: LinearLayout
    private lateinit var listSebelumnya: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvBulan = view.findViewById(R.id.tv_bulan)
        tvLabelBulan = view.findViewById(R.id.tv_label_bulan)
        tvTotal = view.findViewById(R.id.tv_total)
        tvPersen = view.findViewById(R.id.tv_persen)
        tvTanggalHariIni = view.findViewById(R.id.tv_tanggal_hari_ini)
        tvKosong = view.findViewById(R.id.tv_kosong)
        sectionHariIni = view.findViewById(R.id.section_hari_ini)
        sectionSebelumnya = view.findViewById(R.id.section_sebelumnya)
        listHariIni = view.findViewById(R.id.list_hari_ini)
        listSebelumnya = view.findViewById(R.id.list_sebelumnya)

        view.findViewById<View>(R.id.picker_bulan).setOnClickListener { tampilkanPilihanBulan(it) }

        muatData()
    }

    // ---------- Tanggal ----------

    private fun awalBulan(sumber: Calendar): Calendar =
        (sumber.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    // Milidetik terakhir pada bulan yang sama dengan "awal"
    private fun akhirBulan(awal: Calendar): Long =
        (awal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            add(Calendar.MILLISECOND, -1)
        }.timeInMillis

    private fun kalender(waktu: Long): Calendar =
        Calendar.getInstance().apply { timeInMillis = waktu }

    private fun samaHari(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun labelWaktu(waktu: Long): String {
        val t = kalender(waktu)
        val sekarang = Calendar.getInstance()
        val kemarin = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val jam = formatJam.format(Date(waktu))
        return when {
            samaHari(t, sekarang) -> "Hari ini, $jam"
            samaHari(t, kemarin) -> "Kemarin, $jam"
            else -> "${formatHariBulan.format(Date(waktu))}, $jam"
        }
    }

    // ---------- Pemilih bulan ----------

    private fun tampilkanPilihanBulan(anchor: View) {
        val sekarang = awalBulan(Calendar.getInstance())
        val daftarBulan = (0 until 12).map { selisih ->
            (sekarang.clone() as Calendar).apply { add(Calendar.MONTH, -selisih) }
        }

        val popup = PopupMenu(requireContext(), anchor)
        daftarBulan.forEachIndexed { i, bulan ->
            popup.menu.add(0, i, i, formatBulan.format(bulan.time))
        }
        popup.setOnMenuItemClickListener { item ->
            bulanDipilih = daftarBulan[item.itemId]
            muatData()
            true
        }
        popup.show()
    }

    // ---------- Memuat data dari Room ----------

    private fun muatData() {
        jobData?.cancel()

        val awal = bulanDipilih.timeInMillis
        val akhir = akhirBulan(bulanDipilih)
        val awalLalu = (bulanDipilih.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val akhirLalu = akhirBulan(awalLalu)

        val dao = AppDatabase.getInstance(requireContext().applicationContext).transaksiDao()

        jobData = viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    dao.getByRentang(awal, akhir),
                    dao.totalPengeluaran(awal, akhir),
                    dao.totalPengeluaran(awalLalu.timeInMillis, akhirLalu)
                ) { daftar, total, totalLalu -> Triple(daftar, total, totalLalu) }
                    .collect { (daftar, total, totalLalu) -> tampilkan(daftar, total, totalLalu) }
            }
        }
    }

    // ---------- Menampilkan ke layar ----------

    private fun rupiah(nominal: Long): String = "Rp " + formatAngka.format(nominal)

    private fun tampilkan(daftar: List<Transaksi>, total: Long, totalLalu: Long) {
        val namaBulan = formatBulan.format(bulanDipilih.time)
        tvBulan.text = namaBulan
        tvLabelBulan.text = namaBulan
        tvTotal.text = rupiah(total)

        // Persen dibanding bulan sebelumnya (disembunyikan jika bulan lalu kosong)
        if (totalLalu > 0) {
            val persen = (total - totalLalu) * 100.0 / totalLalu
            val teks = formatPersen.format(abs(persen))
            tvPersen.text = when {
                persen < 0 -> "↓ $teks%"
                persen > 0 -> "↑ $teks%"
                else -> "$teks%"
            }
            tvPersen.visibility = View.VISIBLE
        } else {
            tvPersen.visibility = View.GONE
        }

        val sekarang = Calendar.getInstance()
        val (hariIni, sebelumnya) = daftar.partition { samaHari(kalender(it.tanggal), sekarang) }

        tvTanggalHariIni.text = formatTanggal.format(Date())
        isiDaftar(listHariIni, hariIni)
        isiDaftar(listSebelumnya, sebelumnya)

        sectionHariIni.visibility = if (hariIni.isEmpty()) View.GONE else View.VISIBLE
        sectionSebelumnya.visibility = if (sebelumnya.isEmpty()) View.GONE else View.VISIBLE
        tvKosong.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun isiDaftar(wadah: LinearLayout, data: List<Transaksi>) {
        wadah.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        data.forEachIndexed { index, t ->
            val baris = inflater.inflate(R.layout.item_transaksi, wadah, false)

            val (ikon, warna, warnaLatar) = gayaTransaksi(t)
            val ivIcon = baris.findViewById<ImageView>(R.id.iv_icon)
            ivIcon.setImageResource(ikon)
            ivIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), warna))
            ivIcon.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), warnaLatar))

            // Judul memakai catatan; jika kosong memakai nama kategori
            baris.findViewById<TextView>(R.id.tv_judul).text =
                if (t.catatan.isNullOrBlank()) t.kategori else t.catatan
            baris.findViewById<TextView>(R.id.tv_waktu).text = labelWaktu(t.tanggal)

            val tvNominal = baris.findViewById<TextView>(R.id.tv_nominal)
            if (t.jenis == "PEMASUKAN") {
                tvNominal.text = "+${rupiah(t.nominal)}"
                tvNominal.setTextColor(ContextCompat.getColor(requireContext(), R.color.snap_green))
            } else {
                tvNominal.text = "-${rupiah(t.nominal)}"
            }

            // Garis pemisah tidak ditampilkan pada baris terakhir
            baris.findViewById<View>(R.id.divider).visibility =
                if (index == data.lastIndex) View.GONE else View.VISIBLE

            wadah.addView(baris)
        }
    }

    // Saldo yang dimasukkan tampil dengan ikon dompet hijau
    private fun gayaTransaksi(t: Transaksi): Triple<Int, Int, Int> =
        if (t.jenis == "PEMASUKAN") {
            Triple(R.drawable.ic_wallet, R.color.snap_green, R.color.snap_green_bg)
        } else {
            gayaKategori(t.kategori)
        }

    // Ikon, warna ikon, dan warna latar untuk tiap kategori
    private fun gayaKategori(kategori: String): Triple<Int, Int, Int> = when (kategori) {
        "Makanan" -> Triple(R.drawable.ic_cafe, R.color.snap_orange, R.color.snap_orange_bg)
        "Transportasi" -> Triple(R.drawable.ic_car, R.color.snap_blue, R.color.snap_blue_bg)
        "Belanja" -> Triple(R.drawable.ic_bag, R.color.snap_purple, R.color.snap_purple_bg)
        else -> Triple(R.drawable.ic_bolt, R.color.snap_green, R.color.snap_green_bg)
    }
}