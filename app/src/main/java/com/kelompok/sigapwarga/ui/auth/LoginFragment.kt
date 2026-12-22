package com.kelompok.sigapwarga.ui.auth

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.kelompok.sigapwarga.R
import com.kelompok.sigapwarga.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (viewModel.sessionManager.isLoggedIn()) {
            findNavController().navigate(R.id.action_login_to_list)
            return
        }

        viewModel.authSuccess.observe(viewLifecycleOwner) { success ->
            if (success) {
                findNavController().navigate(R.id.action_login_to_list)
            }
        }

        viewModel.authError.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etLoginEmail.text.toString()
            val password = binding.etLoginPassword.text.toString()
            viewModel.loginWithEmail(email, password)
        }

        binding.tvGoRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }

        binding.btnContinueGoogle.setOnClickListener {
            showGoogleAccountDialog()
        }

        binding.btnGuestMode.setOnClickListener {
            viewModel.enterGuestMode()
            Toast.makeText(requireContext(), "Masuk sebagai Tamu Anonim (Offline Ready)", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showGoogleAccountDialog() {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }
        val etName = EditText(requireContext()).apply { hint = "Nama Profil Google (misal: Shafa Nazwa)" }
        val etEmail = EditText(requireContext()).apply { hint = "Alamat Gmail (misal: shafa@gmail.com)" }
        layout.addView(etName)
        layout.addView(etEmail)

        AlertDialog.Builder(requireContext())
            .setTitle("Pilih Akun Google")
            .setMessage("Masuk cepat sebagai Warga Terdaftar menggunakan akun Google:")
            .setView(layout)
            .setPositiveButton("Lanjutkan") { _, _ ->
                val name = etName.text.toString().ifBlank { "Warga Google" }
                val email = etEmail.text.toString().trim()
                if (email.contains("@")) {
                    viewModel.loginWithGoogleProfile(name, email)
                } else {
                    Toast.makeText(requireContext(), "Masukkan alamat Gmail yang valid", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}