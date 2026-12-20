package com.snapexpense.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.snapexpense.R

// Donut chart sederhana: cincin abu muda + potongan warna sesuai nilai
class DonutChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val area = RectF()
    private val ketebalan = 18f * resources.displayMetrics.density
    private val warnaTrack = ContextCompat.getColor(context, R.color.snap_donut_track)
    private val warnaBawaan = listOf(
        ContextCompat.getColor(context, R.color.snap_chart_1),
        ContextCompat.getColor(context, R.color.snap_chart_2),
        ContextCompat.getColor(context, R.color.snap_chart_3),
        ContextCompat.getColor(context, R.color.snap_chart_4)
    )

    private var nilai: List<Float> = emptyList()
    private var warna: List<Int> = warnaBawaan

    fun setData(nilai: List<Float>, warna: List<Int> = warnaBawaan) {
        this.nilai = nilai
        this.warna = warna
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val sisi = minOf(width, height).toFloat()
        val tepi = ketebalan / 2f
        val kiri = (width - sisi) / 2f
        val atas = (height - sisi) / 2f
        area.set(kiri + tepi, atas + tepi, kiri + sisi - tepi, atas + sisi - tepi)
        paint.strokeWidth = ketebalan

        // Cincin dasar
        paint.color = warnaTrack
        canvas.drawArc(area, 0f, 360f, false, paint)

        // Di pratinjau Android Studio, tampilkan contoh data agar bentuknya terlihat
        val data = if (isInEditMode && nilai.isEmpty()) listOf(42f, 28f, 18f, 12f) else nilai
        val total = data.sum()
        if (total <= 0f) return

        val jumlahAktif = data.count { it > 0f }
        val celah = if (jumlahAktif > 1) 3f else 0f

        var mulai = -90f
        data.forEachIndexed { i, v ->
            if (v <= 0f) return@forEachIndexed
            val sapu = v / total * 360f
            paint.color = warna[i % warna.size]
            canvas.drawArc(area, mulai + celah / 2f, sapu - celah, false, paint)
            mulai += sapu
        }
    }
}