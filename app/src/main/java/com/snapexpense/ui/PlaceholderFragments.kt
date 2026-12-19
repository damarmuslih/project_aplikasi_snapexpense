package com.snapexpense.ui

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment

private fun Fragment.layarSementara(nama: String): View =
    TextView(requireContext()).apply {
        text = nama
        textSize = 24f
        gravity = Gravity.CENTER
    }

class BerandaFragment : Fragment() {
    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) = layarSementara("Beranda")
}

class PindaiFragment : Fragment() {
    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) = layarSementara("Pindai")
}

class RiwayatFragment : Fragment() {
    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) = layarSementara("Riwayat")
}