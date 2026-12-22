package com.snapexpense.ui

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity

// Menandai apakah pengguna sudah masuk pada sesi aplikasi ini.
// Nilainya kembali false setiap kali proses aplikasi dimatikan.
object Sesi {
    @Volatile
    var terautentikasi: Boolean = false
}

// Dipanggil di awal onCreate layar yang berisi data pengguna.
// Jika belum masuk, pengguna dikembalikan ke layar login.
fun AppCompatActivity.pastikanSudahMasuk(): Boolean {
    if (Sesi.terautentikasi) return true
    startActivity(
        Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
    finish()
    return false
}