package com.snapexpense.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.snapexpense.R

class PindaiFragment : Fragment(R.layout.fragment_pindai) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<View>(R.id.btn_input_manual).setOnClickListener {
            startActivity(Intent(requireContext(), InputManualActivity::class.java))
        }
    }
}