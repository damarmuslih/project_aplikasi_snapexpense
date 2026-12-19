package com.snapexpense.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transaksi")
data class Transaksi(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val jenis: String,             // "PEMASUKAN" atau "PENGELUARAN"
    val nominal: Long,
    val kategori: String,
    val catatan: String? = null,
    val tanggal: Long,             // waktu dalam milidetik
    val fotoStruk: String? = null, // boleh kosong (input manual)
    val isSynced: Boolean = false
)