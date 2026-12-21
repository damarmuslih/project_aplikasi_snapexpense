package com.snapexpense.data

import android.content.Context

// Penyimpan pengaturan sederhana yang tersimpan di HP (nama pengguna, dan lainnya nanti)
object Pengaturan {
    private const val BERKAS = "pengaturan_snapexpense"
    private const val KUNCI_NAMA = "nama_pengguna"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)

    fun ambilNama(context: Context): String =
        prefs(context).getString(KUNCI_NAMA, "") ?: ""

    fun sudahAdaNama(context: Context): Boolean = ambilNama(context).isNotBlank()

    fun simpanNama(context: Context, nama: String) {
        prefs(context).edit().putString(KUNCI_NAMA, nama.trim()).apply()
    }
}