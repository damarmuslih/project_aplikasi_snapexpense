package com.snapexpense.data

import android.content.Context
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

val localeIndonesia: Locale = Locale.forLanguageTag("id-ID")

// Ringkasan satu bulan: saldo yang dimasukkan dan pengeluaran
data class RingkasanBulan(val saldoMasuk: Long, val pengeluaran: Long) {
    val sisa: Long get() = saldoMasuk - pengeluaran
}

// Tanggal 1 bulan itu, pukul 00.00
fun awalBulan(sumber: Calendar = Calendar.getInstance()): Calendar =
    (sumber.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

// Milidetik terakhir pada bulan yang sama dengan "awal"
fun akhirBulan(awal: Calendar): Long =
    (awal.clone() as Calendar).apply {
        add(Calendar.MONTH, 1)
        add(Calendar.MILLISECOND, -1)
    }.timeInMillis

fun bulanSebelumnya(awal: Calendar): Calendar =
    (awal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }

fun kunciBulan(awal: Calendar): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(awal.time)

fun namaBulan(awal: Calendar): String =
    SimpleDateFormat("MMMM yyyy", localeIndonesia).format(awal.time)

fun hitungRingkasan(daftar: List<Transaksi>, awal: Calendar): RingkasanBulan {
    val dari = awal.timeInMillis
    val sampai = akhirBulan(awal)
    val bulan = daftar.filter { it.tanggal in dari..sampai }
    return RingkasanBulan(
        saldoMasuk = bulan.filter { it.jenis == "PEMASUKAN" }.sumOf { it.nominal },
        pengeluaran = bulan.filter { it.jenis != "PEMASUKAN" }.sumOf { it.nominal }
    )
}

// Contoh: 1250000 -> "Rp 1.250.000"; angka negatif -> "-Rp 65.000"
fun rupiah(nominal: Long): String =
    (if (nominal < 0) "-" else "") + "Rp " + NumberFormat.getInstance(localeIndonesia).format(abs(nominal))

// Membawa sisa saldo bulan lalu menjadi saldo masuk di bulan ini
suspend fun bawaSisaKeBulanIni(
    context: Context,
    dao: TransaksiDao,
    bulanAsal: Calendar,
    sisa: Long
) {
    if (sisa <= 0L) return
    dao.insert(
        Transaksi(
            jenis = "PEMASUKAN",
            nominal = sisa,
            kategori = "Saldo",
            catatan = "Sisa saldo ${namaBulan(bulanAsal)}",
            tanggal = System.currentTimeMillis()
        )
    )
    Pengaturan.tandaiSisaDibawa(context, kunciBulan(bulanAsal))
}