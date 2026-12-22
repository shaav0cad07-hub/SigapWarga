package com.kelompok.sigapwarga.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kelompok.sigapwarga.data.local.ReportEntity
import com.kelompok.sigapwarga.data.local.SessionManager
import com.kelompok.sigapwarga.databinding.FragmentDetailReportBinding
import com.kelompok.sigapwarga.ui.list.ReportViewModel
import com.kelompok.sigapwarga.util.ImageUtils

class DetailReportFragment : Fragment() {
    private var _binding: FragmentDetailReportBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReportViewModel by activityViewModels()
    private var currentReport: ReportEntity? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val isAdmin = viewModel.sessionManager.getUserRole() == SessionManager.ROLE_ADMIN
        binding.layoutAdminControls.visibility = if (isAdmin) View.VISIBLE else View.GONE

        val reportUuid = arguments?.getString("reportUuid") ?: ""
        viewModel.getReportByUuid(reportUuid).observe(viewLifecycleOwner) { report ->
            if (report != null) {
                currentReport = report
                binding.tvDetailTitle.text = report.title
                binding.tvDetailSectorType.text = "${report.sector} • ${report.problemType}"
                binding.tvDetailLocation.text = "Lokasi: Kec. ${report.district}, ${report.locationText}"
                val syncStatus = if (report.isSynced) "Tersinkronisasi Firebase" else "Menunggu Sinkronisasi Offline"
                binding.tvDetailReporterSync.text = "Pelapor: ${report.reporterName} • $syncStatus"
                binding.tvDetailStatus.text = "Status Saat Ini: ${report.status}"
                binding.tvDetailDesc.text = report.description

                val bitmap = ImageUtils.base64ToBitmap(report.imageBase64)
                if (bitmap != null) {
                    binding.ivDetailPhoto.setImageBitmap(bitmap)
                } else if (report.imageUri.isNotEmpty()) {
                    try {
                        binding.ivDetailPhoto.setImageURI(Uri.parse(report.imageUri))
                    } catch (_: Exception) { }
                }

                binding.btnDeleteReport.visibility = if (viewModel.canDelete(report)) View.VISIBLE else View.GONE
            }
        }

        binding.btnOpenMaps.setOnClickListener {
            currentReport?.let {
                val query = Uri.encode("${it.locationText}, Kecamatan ${it.district}, Kabupaten Pringsewu, Lampung")
                val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))
                startActivity(mapIntent)
            }
        }

        binding.btnVerifyReport.setOnClickListener {
            currentReport?.let { report ->
                showStatusConfirmationDialog(
                    dialogTitle = "Konfirmasi Verifikasi Laporan",
                    dialogMessage = "Apakah Anda yakin ingin memverifikasi laporan \"${report.title}\" dan memasukkannya ke antrean tindak lanjut?",
                    positiveText = "Ya, Verifikasi",
                    newStatus = "Menunggu Tindak Lanjut",
                    toastMessage = "Laporan berhasil diverifikasi!"
                )
            }
        }

        binding.btnMarkProcessed.setOnClickListener {
            currentReport?.let { report ->
                showStatusConfirmationDialog(
                    dialogTitle = "Konfirmasi Proses Lapangan",
                    dialogMessage = "Apakah Anda yakin ingin menandai laporan \"${report.title}\" sebagai Sedang Diproses di lapangan?",
                    positiveText = "Ya, Proses",
                    newStatus = "Sedang Diproses",
                    toastMessage = "Status diperbarui: Sedang Diproses"
                )
            }
        }

        binding.btnMarkDone.setOnClickListener {
            currentReport?.let { report ->
                showStatusConfirmationDialog(
                    dialogTitle = "Konfirmasi Penyelesaian Laporan",
                    dialogMessage = "Apakah Anda yakin laporan \"${report.title}\" sudah selesai diperbaiki?",
                    positiveText = "Ya, Selesai",
                    newStatus = "Selesai Diperbaiki",
                    toastMessage = "Status diperbarui: Selesai Diperbaiki"
                )
            }
        }

        binding.btnDeleteReport.setOnClickListener {
            currentReport?.let { report ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Konfirmasi Hapus Laporan")
                    .setMessage("Apakah Anda yakin ingin menghapus laporan \"${report.title}\" secara permanen?")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Ya, Hapus") { _, _ ->
                        viewModel.deleteReport(report)
                        Toast.makeText(requireContext(), "Laporan berhasil dihapus", Toast.LENGTH_SHORT).show()
                        findNavController().navigateUp()
                    }
                    .show()
            }
        }
    }

    private fun showStatusConfirmationDialog(
        dialogTitle: String,
        dialogMessage: String,
        positiveText: String,
        newStatus: String,
        toastMessage: String
    ) {
        val report = currentReport ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(dialogTitle)
            .setMessage(dialogMessage)
            .setNegativeButton("Batal", null)
            .setPositiveButton(positiveText) { _, _ ->
                viewModel.updateReportStatus(report, newStatus)
                Toast.makeText(requireContext(), toastMessage, Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}