package com.kelompok.sigapwarga.ui.list

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kelompok.sigapwarga.R
import com.kelompok.sigapwarga.data.local.ReportEntity
import com.kelompok.sigapwarga.data.local.SessionManager
import com.kelompok.sigapwarga.databinding.FragmentReportListBinding
import com.kelompok.sigapwarga.worker.ReportSyncAndReminderWorker

class ReportListFragment : Fragment() {
    private var _binding: FragmentReportListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReportViewModel by viewModels()

    private var currentReportsCache: List<ReportEntity> = emptyList()
    private var isSecondaryFilterActive = false
    private var selectedSectorFilter: String? = null
    private var currentToast: Toast? = null


    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReportListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val session = viewModel.sessionManager
        val role = session.getUserRole()

        when (role) {
            SessionManager.ROLE_ADMIN -> {
                binding.tvUserGreeting.text = "Dashboard Petugas Dinas"
                binding.tvUserSubInfo.text = "Administrator Pringsewu • Live Firebase"
                binding.fabAddReport.visibility = View.GONE
                binding.btnFilterMineOrVerify.text = "Perlu Verifikasi"
            }
            SessionManager.ROLE_CITIZEN -> {
                binding.tvUserGreeting.text = "Halo, ${session.getUserName()}"
                binding.tvUserSubInfo.text = "Warga Terdaftar • Live Firebase"
                binding.fabAddReport.visibility = View.VISIBLE
                binding.btnFilterMineOrVerify.text = "Laporan Saya"
            }
            else -> {
                val sisaKuota = session.getRemainingGuestQuota()
                binding.tvUserGreeting.text = "Mode Tamu (Anonim)"
                binding.tvUserSubInfo.text = "Sisa kuota darurat hari ini: $sisaKuota/2 laporan"
                binding.fabAddReport.visibility = View.VISIBLE
                binding.btnFilterMineOrVerify.visibility = View.GONE
            }
        }

        val adapter = ReportAdapter { report ->
            val bundle = Bundle().apply { putString("reportUuid", report.reportUuid) }
            findNavController().navigate(R.id.action_list_to_detail, bundle)
        }
        binding.rvReports.layoutManager = LinearLayoutManager(requireContext())
        binding.rvReports.adapter = adapter

        viewModel.allReports.observe(viewLifecycleOwner) { list ->
            currentReportsCache = list
            updateStats(list)
            applyFilter(adapter)
        }

        // Saat pertama dibuka, aktifkan warna oranye pada tombol "Semua"
        updateFilterButtonStyle(binding.btnFilterAll)

        // 1. Tombol DARURAT SOS / CALL CENTER
        binding.btnEmergencySos.setOnClickListener {
            showEmergencyCallCenterDialog()
        }

        binding.cardCatInfrastruktur.setOnClickListener {
            selectedSectorFilter = "Infrastruktur"
            isSecondaryFilterActive = false
            updateFilterButtonStyle(null)
            applyFilter(adapter)
            showInstantToast("Menampilkan kategori: Infrastruktur")
        }

        binding.cardCatLingkungan.setOnClickListener {
            selectedSectorFilter = "Lingkungan"
            isSecondaryFilterActive = false
            updateFilterButtonStyle(null)
            applyFilter(adapter)
            showInstantToast("Menampilkan kategori: Lingkungan")
        }

        binding.cardCatKeamanan.setOnClickListener {
            selectedSectorFilter = "Keamanan"
            isSecondaryFilterActive = false
            updateFilterButtonStyle(null)
            applyFilter(adapter)
            showInstantToast("Menampilkan kategori: Keamanan")
        }

        binding.cardCatLainnya.setOnClickListener {
            selectedSectorFilter = "Lainnya"
            isSecondaryFilterActive = false
            updateFilterButtonStyle(null)
            applyFilter(adapter)
            showInstantToast("Menampilkan kategori: Lainnya")
        }


        // 3. Tombol Filter Semua & Laporan Saya / Perlu Verifikasi
        binding.btnFilterAll.setOnClickListener {
            isSecondaryFilterActive = false
            selectedSectorFilter = null
            updateFilterButtonStyle(binding.btnFilterAll)
            applyFilter(adapter)
        }

        binding.btnFilterMineOrVerify.setOnClickListener {
            isSecondaryFilterActive = true
            selectedSectorFilter = null
            updateFilterButtonStyle(binding.btnFilterMineOrVerify)
            applyFilter(adapter)
        }

        binding.fabAddReport.setOnClickListener {
            if (role == SessionManager.ROLE_GUEST && session.getRemainingGuestQuota() <= 0) {
                Toast.makeText(
                    requireContext(),
                    "Kuota tamu hari ini habis (maks. 2 laporan). Silakan daftar/login untuk melapor tanpa batas.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }
            findNavController().navigate(R.id.action_list_to_add)
        }

        binding.btnSyncWorkerNow.setOnClickListener {
            val work = OneTimeWorkRequestBuilder<ReportSyncAndReminderWorker>().build()
            WorkManager.getInstance(requireContext()).enqueue(work)
            Toast.makeText(requireContext(), "WorkManager sinkronisasi & notifikasi dijalankan!", Toast.LENGTH_SHORT).show()
        }

        binding.btnLogout.setOnClickListener {
            session.logout()
            findNavController().navigate(R.id.action_list_to_login)
        }
    }

    private fun updateFilterButtonStyle(activeBtn: MaterialButton?) {
        val orangeColor = Color.parseColor("#FF6600")
        val navyColor = Color.parseColor("#0E2145")
        val whiteColor = Color.WHITE
        val borderColor = Color.parseColor("#CBD5E1")

        val filterButtons = listOf(
            binding.btnFilterAll,
            binding.btnFilterMineOrVerify
        )

        filterButtons.forEach { button ->
            if (button == activeBtn) {
                button.backgroundTintList = ColorStateList.valueOf(orangeColor)
                button.setTextColor(whiteColor)
                button.strokeWidth = 0
            } else {
                button.backgroundTintList = ColorStateList.valueOf(whiteColor)
                button.setTextColor(navyColor)
                button.strokeColor = ColorStateList.valueOf(borderColor)
                button.strokeWidth = 3
            }
        }
    }

    private fun showInstantToast(message: String) {
        currentToast?.cancel() // Langsung tutup notifikasi sebelumnya
        currentToast = Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT)
        currentToast?.show()
    }
    private fun showEmergencyCallCenterDialog() {
        val emergencyContacts = arrayOf(
            "🚨 Layanan Darurat Nasional (112)",
            "🚓 Polres Pringsewu (0729-21110)",
            "🚒 Pemadam Kebakaran Pringsewu (0729-21113)",
            "🏥 RSUD Pringsewu / Ambulans (0729-21032)",
            "⚡ Call Center PLN Gangguan Listrik (123)",
            "🌊 BPBD Kabupaten Pringsewu (0811-7200-112)"
        )

        val phoneNumbers = arrayOf(
            "112",
            "072921110",
            "072921113",
            "072921032",
            "123",
            "08117200112"
        )

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Kontak Darurat & Call Center")
            .setItems(emergencyContacts) { _, which ->
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phoneNumbers[which]}"))
                startActivity(dialIntent)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun updateStats(list: List<ReportEntity>) {
        val total = list.size
        val pending = list.count { it.status == "Perlu Verifikasi" || it.status == "Menunggu Tindak Lanjut" }
        val process = list.count { it.status == "Sedang Diproses" }
        val done = list.count { it.status == "Selesai Diperbaiki" }
        binding.tvStatsSummary.text = "Total: $total  |  Menunggu: $pending  |  Diproses: $process  |  Selesai: $done"
    }

    private fun applyFilter(adapter: ReportAdapter) {
        val session = viewModel.sessionManager
        val isAdmin = session.getUserRole() == SessionManager.ROLE_ADMIN

        val filtered = when {
            selectedSectorFilter != null -> {
                if (selectedSectorFilter.equals("Lainnya", ignoreCase = true)) {
                    // Menampilkan sektor yang mengandung "Lainnya" ATAU sektor di luar 3 kategori utama
                    currentReportsCache.filter {
                        it.sector.contains("Lainnya", ignoreCase = true) ||
                                (!it.sector.contains("Infrastruktur", ignoreCase = true) &&
                                        !it.sector.contains("Lingkungan", ignoreCase = true) &&
                                        !it.sector.contains("Keamanan", ignoreCase = true))
                    }
                } else {
                    // Cocokkan kata kunci (misal "Lingkungan" cocok dengan "Lingkungan & Sampah")
                    currentReportsCache.filter {
                        it.sector.contains(selectedSectorFilter!!, ignoreCase = true)
                    }
                }
            }
            isSecondaryFilterActive && isAdmin -> {
                // Admin melihat semua laporan baru yang belum diproses (baik dari Warga maupun Tamu)
                currentReportsCache.filter {
                    it.status == "Perlu Verifikasi" || it.status == "Menunggu Tindak Lanjut"
                }
            }
            isSecondaryFilterActive -> {
                currentReportsCache.filter { it.reporterEmail == session.getUserEmail() }
            }
            else -> currentReportsCache
        }

        adapter.submitList(filtered)

        if (filtered.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = when {
                isAdmin && isSecondaryFilterActive ->
                    "Tidak ada laporan yang perlu diverifikasi atau menunggu tindak lanjut saat ini."
                isAdmin ->
                    "Belum ada laporan warga yang masuk dari Firebase."
                selectedSectorFilter != null ->
                    "Belum ada laporan untuk kategori $selectedSectorFilter."
                isSecondaryFilterActive ->
                    "Anda belum memiliki riwayat laporan.\nTekan tombol + untuk membuat laporan baru."
                else ->
                    "Belum ada laporan masuk dari Firebase.\nTekan tombol + untuk membuat laporan baru."
            }
        } else {
            binding.tvEmptyState.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        currentToast?.cancel()
        _binding = null
    }
}
