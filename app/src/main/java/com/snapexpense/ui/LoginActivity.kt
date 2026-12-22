package com.snapexpense.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.snapexpense.MainActivity
import com.snapexpense.R
import com.snapexpense.data.Pengaturan

class LoginActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvPin: TextView
    private lateinit var btnLanjut: TextView
    private var animator: ObjectAnimator? = null
    private var promptAktif = false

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

        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvStatus = findViewById(R.id.tv_status)
        tvPin = findViewById(R.id.tv_pin)
        btnLanjut = findViewById(R.id.btn_lanjut)

        findViewById<View>(R.id.btn_sidik).setOnClickListener { mulaiSidikJari() }
        tvPin.setOnClickListener { tampilkanPrompt(denganKredensial = true) }
        btnLanjut.setOnClickListener { masukKeBeranda() }

        // Cincin putus-putus berputar pelan
        animator = ObjectAnimator.ofFloat(findViewById<View>(R.id.ring_putus), View.ROTATION, 0f, 360f).apply {
            duration = 16000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }

        // Permintaan sidik jari langsung tampil saat layar dibuka
        if (savedInstanceState == null && perangkatAman()) {
            window.decorView.post { mulaiSidikJari() }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::tvPin.isInitialized) return // layar ini langsung dialihkan, tidak perlu diperbarui
        perbaruiOpsi()
    }

    override fun onDestroy() {
        animator?.cancel()
        super.onDestroy()
    }

    // ---------- Pilihan masuk ----------

    private fun perangkatAman(): Boolean =
        (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure

    private fun perbaruiOpsi() {
        val aman = perangkatAman()
        tvPin.visibility = if (aman) View.VISIBLE else View.GONE
        btnLanjut.visibility = if (aman) View.GONE else View.VISIBLE
        if (!aman) {
            tampilkanPesan(
                "Perangkat ini belum memiliki sidik jari atau kunci layar. " +
                        "Aktifkan di Pengaturan HP agar data Anda terlindungi.",
                galat = false
            )
        }
    }

    private fun mulaiSidikJari() {
        if (promptAktif) return
        val kemampuan = BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        when (kemampuan) {
            BiometricManager.BIOMETRIC_SUCCESS -> tampilkanPrompt(denganKredensial = false)
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> tampilkanPesan(
                "Belum ada sidik jari yang terdaftar di perangkat. " +
                        "Daftarkan di Pengaturan HP, atau gunakan PIN atau pola.",
                galat = false
            )
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> tampilkanPesan(
                "Perangkat ini tidak memiliki sensor sidik jari. Gunakan PIN atau pola.",
                galat = false
            )
            else -> tampilkanPesan(
                "Sidik jari belum dapat dipakai saat ini. Gunakan PIN atau pola perangkat.",
                galat = true
            )
        }
    }

    private fun tampilkanPrompt(denganKredensial: Boolean) {
        if (promptAktif) return
        promptAktif = true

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
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED ->
                            tampilkanPesan("Ketuk lingkaran sidik jari untuk mencoba lagi.", galat = false)

                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                            tampilkanPesan(
                                "Terlalu banyak percobaan. Gunakan PIN atau pola perangkat.",
                                galat = true
                            )

                        else -> tampilkanPesan(errString.toString(), galat = true)
                    }
                }

                // Sidik jari tidak cocok: kotak dialog tetap terbuka, pengguna bisa mencoba lagi
                override fun onAuthenticationFailed() {
                    tampilkanPesan("Sidik jari tidak dikenali. Coba lagi.", galat = true)
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Masuk ke SnapExpense")
            .setSubtitle(
                if (denganKredensial) "Masukkan PIN, pola, atau sandi perangkat"
                else "Sentuh sensor sidik jari"
            )
            .apply {
                if (!denganKredensial) {
                    setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    setNegativeButtonText("Batal")
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                } else {
                    @Suppress("DEPRECATION")
                    setDeviceCredentialAllowed(true)
                }
            }
            .build()

        prompt.authenticate(info)
    }

    // ---------- Tampilan ----------

    private fun tampilkanPesan(teks: String, galat: Boolean) {
        tvStatus.text = teks
        tvStatus.setTextColor(
            ContextCompat.getColor(this, if (galat) R.color.snap_error else R.color.snap_text_muted)
        )
        tvStatus.visibility = View.VISIBLE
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