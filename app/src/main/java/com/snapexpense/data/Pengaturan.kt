package com.snapexpense.data

import android.content.Context

// Penyimpan pengaturan sederhana yang tersimpan di HP
object Pengaturan {
    private const val BERKAS = "pengaturan_snapexpense"
    private const val KUNCI_NAMA = "nama_pengguna"
    private const val KUNCI_REKAP = "rekap_terakhir"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)

    // ----- Nama pengguna -----
    fun ambilNama(context: Context): String =
        prefs(context).getString(KUNCI_NAMA, "") ?: ""

    fun sudahAdaNama(context: Context): Boolean = ambilNama(context).isNotBlank()

    fun simpanNama(context: Context, nama: String) {
        prefs(context).edit().putString(KUNCI_NAMA, nama.trim()).apply()
    }

    // ----- Rekap bulanan -----
    // Bulan terakhir (format yyyy-MM) yang rekapnya sudah ditampilkan otomatis
    fun rekapTerakhir(context: Context): String =
        prefs(context).getString(KUNCI_REKAP, "") ?: ""

    fun simpanRekapTerakhir(context: Context, kunci: String) {
        prefs(context).edit().putString(KUNCI_REKAP, kunci).apply()
    }

    // Menandai bahwa sisa saldo suatu bulan sudah dibawa ke bulan berikutnya
    fun sisaSudahDibawa(context: Context, kunci: String): Boolean =
        prefs(context).getBoolean("sisa_dibawa_$kunci", false)

    fun tandaiSisaDibawa(context: Context, kunci: String) {
        prefs(context).edit().putBoolean("sisa_dibawa_$kunci", true).apply()
    }
}