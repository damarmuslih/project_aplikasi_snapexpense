package com.snapexpense

import androidx.core.content.res.ResourcesCompat
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.snapexpense.ui.BerandaFragment
import com.snapexpense.ui.PindaiFragment
import com.snapexpense.ui.RiwayatFragment
import com.snapexpense.data.Pengaturan
import com.snapexpense.ui.NamaActivity
import com.snapexpense.ui.pastikanSudahMasuk

class MainActivity : AppCompatActivity() {

    private enum class Tab { BERANDA, PINDAI, RIWAYAT }

    private var tabAktif: Tab? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!pastikanSudahMasuk()) return
        // Pengguna baru: minta nama dulu sebelum masuk ke aplikasi
        if (!Pengaturan.sudahAdaNama(this)) {
            startActivity(Intent(this, NamaActivity::class.java))
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Jarak tombol navigasi sistem hanya dihitung di menu bawah (sekali saja)
        val bar = findViewById<View>(R.id.bottom_bar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            bar.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        findViewById<View>(R.id.nav_beranda).setOnClickListener { pilih(Tab.BERANDA) }
        findViewById<View>(R.id.nav_pindai).setOnClickListener { pilih(Tab.PINDAI) }
        findViewById<View>(R.id.nav_riwayat).setOnClickListener { pilih(Tab.RIWAYAT) }

        val tabTersimpan = savedInstanceState?.getString(KUNCI_TAB)?.let { Tab.valueOf(it) }
        if (tabTersimpan == null) pilih(Tab.BERANDA) else perbaruiTampilan(tabTersimpan)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KUNCI_TAB, tabAktif?.name)
    }

    fun bukaRiwayat() = pilih(Tab.RIWAYAT)

    private fun pilih(tab: Tab) {
        if (tab == tabAktif) return
        val fragment: Fragment = when (tab) {
            Tab.BERANDA -> BerandaFragment()
            Tab.PINDAI -> PindaiFragment()
            Tab.RIWAYAT -> RiwayatFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
        perbaruiTampilan(tab)
    }

    private fun perbaruiTampilan(tab: Tab) {
        tabAktif = tab
        gayaItem(R.id.iv_nav_beranda, R.id.tv_nav_beranda, R.id.dot_beranda, tab == Tab.BERANDA)
        gayaItem(R.id.iv_nav_riwayat, R.id.tv_nav_riwayat, R.id.dot_riwayat, tab == Tab.RIWAYAT)
    }

    // Aktif: biru tua, label tebal, titik muncul. Tidak aktif: abu-abu.
    private fun gayaItem(ikonId: Int, labelId: Int, titikId: Int, aktif: Boolean) {
        val warna = ContextCompat.getColor(
            this, if (aktif) R.color.snap_navy else R.color.snap_nav_inactive
        )
        findViewById<ImageView>(ikonId).setColorFilter(warna)
        findViewById<TextView>(labelId).apply {
            setTextColor(warna)
            typeface = ResourcesCompat.getFont(
                this@MainActivity,
                if (aktif) R.font.manrope_bold else R.font.manrope_semibold
            )
        }
        findViewById<View>(titikId).visibility = if (aktif) View.VISIBLE else View.INVISIBLE
    }

    private companion object {
        const val KUNCI_TAB = "kunci_tab"
    }
}