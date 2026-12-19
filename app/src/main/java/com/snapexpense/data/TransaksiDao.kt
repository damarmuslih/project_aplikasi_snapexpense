package com.snapexpense.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class TotalKategori(
    val kategori: String,
    val total: Long
)

@Dao
interface TransaksiDao {

    @Insert
    suspend fun insert(transaksi: Transaksi)

    @Update
    suspend fun update(transaksi: Transaksi)

    @Delete
    suspend fun delete(transaksi: Transaksi)

    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun getSemua(): Flow<List<Transaksi>>

    @Query("SELECT * FROM transaksi WHERE tanggal BETWEEN :awal AND :akhir ORDER BY tanggal DESC")
    fun getByRentang(awal: Long, akhir: Long): Flow<List<Transaksi>>

    @Query("SELECT COALESCE(SUM(nominal), 0) FROM transaksi WHERE jenis = :jenis")
    fun totalByJenis(jenis: String): Flow<Long>

    @Query(
        "SELECT COALESCE(SUM(nominal), 0) FROM transaksi " +
                "WHERE jenis = 'PENGELUARAN' AND tanggal BETWEEN :awal AND :akhir"
    )
    fun totalPengeluaran(awal: Long, akhir: Long): Flow<Long>

    @Query(
        "SELECT kategori, SUM(nominal) AS total FROM transaksi " +
                "WHERE jenis = 'PENGELUARAN' AND tanggal BETWEEN :awal AND :akhir " +
                "GROUP BY kategori"
    )
    fun totalPerKategori(awal: Long, akhir: Long): Flow<List<TotalKategori>>

    @Query("SELECT * FROM transaksi WHERE isSynced = 0")
    suspend fun getBelumSinkron(): List<Transaksi>
}