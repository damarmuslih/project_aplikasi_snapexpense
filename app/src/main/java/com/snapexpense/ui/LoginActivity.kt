package com.snapexpense.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.graphics.Color
import androidx.activity.SystemBarStyle
import com.snapexpense.MainActivity
import com.snapexpense.R
import com.snapexpense.data.Pengaturan

class LoginActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvPin: TextView
    private lateinit var btnLanjut: TextView
    private var animator: ObjectAnimator? = null
    private var promptAktif = false

    // Hasil dari halaman kunci layar bawaan HP (PIN, pola, atau sandi)
    private val peluncurKunciLayar =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { hasil ->
            if (hasil.resultCode == RESULT_OK) masukKeBeranda()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pengguna baru: belum ada data yang perlu dilindungi, langsung ke pengisian nama
        if (!Pengaturan.sudahAdaNama(this)) {
            Sesi.terautentikasi = true
            startActivity(Intent(this, NamaActivity::class.java))
            finish()
            return
        }
        // Sudah masuk pada sesi ini
        if (Sesi.terautentikasi) {
            masukKeBeranda()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvStatus = findViewById(R.id.tv_status)
        tvPin = findViewById(R.id.tv_pin)
        btnLanjut = findViewById(R.id.btn_lanjut)

        // Tidak ada pop-up otomatis: sidik jari baru diminta setelah lingkaran diketuk
        findViewById<View>(R.id.btn_sidik).setOnClickListener { mulaiSidikJari() }
        tvPin.setOnClickListener { mintaKunciLayar() }
        btnLanjut.setOnClickListener { masukKeBeranda() }

        // Cincin putus-putus berputar pelan
        animator = ObjectAnimator.ofFloat(findViewById<View>(R.id.ring_putus), View.ROTATION, 0f, 360f).apply {
            duration = 16000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::tvPin.isInitialized) return // layar ini langsung dialihkan
        perbaruiOpsi()
    }

    override fun onDestroy() {
        animator?.cancel()
        super.onDestroy()
    }

    // ---------- Pilihan masuk ----------

    private fun pengelolaKunci() = getSystemService(KEYGUARD_SERVICE) as KeyguardManager

    private fun perbaruiOpsi() {
        val aman = pengelolaKunci().isDeviceSecure
        tvPin.visibility = if (aman) View.VISIBLE else View.GONE
        btnLanjut.visibility = if (aman) View.GONE else View.VISIBLE
        if (!aman) {
            tampilkanPesan("HP belum punya kunci layar. Aktifkan di Pengaturan.", galat = false)
        }
    }

    // Halaman kunci layar bawaan HP, langsung terbuka tanpa kotak sidik jari
    private fun mintaKunciLayar() {
        val intent = pengelolaKunci().createConfirmDeviceCredentialIntent(
            "Masukkan kunci layar",
            "Masukkan PIN, pola, atau sandi sesuai dengan kunci layar HP Anda."
        )
        if (intent == null) {
            tampilkanPesan("HP belum punya kunci layar. Aktifkan di Pengaturan.", galat = false)
            return
        }
        sembunyikanPesan()
        peluncurKunciLayar.launch(intent)
    }

    private fun mulaiSidikJari() {
        if (promptAktif) return
        val kemampuan = BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        when (kemampuan) {
            BiometricManager.BIOMETRIC_SUCCESS -> tampilkanPrompt()
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> tampilkanPesan(
                "Belum ada sidik jari terdaftar. Gunakan PIN atau pola.", galat = false
            )
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> tampilkanPesan(
                "HP ini tidak punya sensor sidik jari. Gunakan PIN atau pola.", galat = false
            )
            else -> tampilkanPesan(
                "Sidik jari belum bisa dipakai. Gunakan PIN atau pola.", galat = true
            )
        }
    }

    private fun tampilkanPrompt() {
        promptAktif = true
        sembunyikanPesan()

        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    promptAktif = false
                    masukKeBeranda()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    promptAktif = false
                    when (errorCode) {
                        // Dibatalkan pengguna: tidak perlu pesan
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> Unit

                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                            tampilkanPesan("Terlalu banyak percobaan. Gunakan PIN atau pola.", galat = true)

                        else -> tampilkanPesan(errString.toString(), galat = true)
                    }
                }

                // Sidik jari tidak cocok: kotak tetap terbuka, pengguna bisa mencoba lagi
                override fun onAuthenticationFailed() {
                    tampilkanPesan("Sidik jari tidak dikenali. Coba lagi.", galat = true)
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Masuk dengan sidik jari")
            .setDescription("Tempelkan jari Anda pada sensor sidik jari di HP.")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Batal")
            .build()

        prompt.authenticate(info)
    }

    // ---------- Tampilan ----------

    private fun tampilkanPesan(teks: String, galat: Boolean) {
        tvStatus.text = teks
        tvStatus.setTextColor(
            ContextCompat.getColor(this, if (galat) R.color.snap_pesan_galat else R.color.snap_pesan_biasa)
        )
        tvStatus.visibility = View.VISIBLE
    }

    private fun sembunyikanPesan() {
        tvStatus.visibility = View.GONE
    }

    private fun masukKeBeranda() {
        Sesi.terautentikasi = true
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}