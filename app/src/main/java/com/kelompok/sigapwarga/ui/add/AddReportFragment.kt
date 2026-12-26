package com.kelompok.sigapwarga.ui.add

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.kelompok.sigapwarga.data.local.ReportEntity
import com.kelompok.sigapwarga.data.local.SessionManager
import com.kelompok.sigapwarga.databinding.FragmentAddReportBinding
import com.kelompok.sigapwarga.ui.list.ReportViewModel
import com.kelompok.sigapwarga.util.ImageUtils
import com.kelompok.sigapwarga.worker.ReportSyncAndReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AddReportFragment : Fragment() {
    private var _binding: FragmentAddReportBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReportViewModel by activityViewModels()
    private var currentPhotoUri: Uri? = null

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && currentPhotoUri != null) {
            binding.ivPreviewPhoto.setImageURI(currentPhotoUri)
        }
    }

    private val requestCameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera()
        else Toast.makeText(requireContext(), "Izin kamera wajib diaktifkan untuk bukti laporan!", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupDropdownMenus()

        binding.btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                requestCameraPermission.launch(Manifest.permission.CAMERA)
            }
        }

        binding.btnSubmitReport.setOnClickListener {
            submitReport()
        }
    }

    private fun setupDropdownMenus() {
        val sectorMap = mapOf(
            "Infrastruktur & PJU" to listOf(
                "Jalan Berlubang / Rusak",
                "Jembatan Rusak",
                "Lampu PJU Mati",
                "Trotoar / Rambu Rusak",
                "Lainnya (Jelaskan di Deskripsi)"
            ),
            "Lingkungan & Sampah" to listOf(
                "Tumpukan Sampah Liar",
                "Pencemaran Limbah Cair / Bau",
                "Drainase / Selokan Tersumbat",
                "Lainnya (Jelaskan di Deskripsi)"
            ),
            "Kebencanaan & Ruang Publik" to listOf(
                "Banjir / Genangan Air",
                "Titik Rawan Longsor / Talud Retak",
                "Pohon Tumbang / Angin Kencang",
                "Kebakaran Lahan / Bangunan",
                "Ketertiban Ruang Hijau / Taman Kota",
                "Lainnya (Jelaskan di Deskripsi)"
            )
        )

        val sectors = sectorMap.keys.toList()
        binding.dropdownSector.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, sectors))

        binding.dropdownSector.setOnItemClickListener { _, _, position, _ ->
            val selectedSector = sectors[position]
            val problems = sectorMap[selectedSector] ?: emptyList()
            binding.dropdownProblemType.setText("", false)
            binding.dropdownProblemType.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, problems))
        }

        val districts = listOf(
            "Pringsewu", "Gadingrejo", "Pagelaran", "Pagelaran Utara",
            "Pardasuka", "Sukoharjo", "Adiluwih", "Banyumas", "Ambarawa"
        )
        binding.dropdownDistrict.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, districts))
    }

    private fun openCamera() {
        val imageDir = File(requireContext().filesDir, "images").apply { mkdirs() }
        val photoFile = File(imageDir, "sigapwarga_bukti_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            photoFile
        )
        currentPhotoUri = uri
        takePictureLauncher.launch(uri)
    }

    private fun submitReport() {
        val sector = binding.dropdownSector.text.toString().trim()
        val problemType = binding.dropdownProblemType.text.toString().trim()
        val district = binding.dropdownDistrict.text.toString().trim()
        val title = binding.etTitle.text.toString().trim()
        val location = binding.etLocation.text.toString().trim()
        val desc = binding.etDescription.text.toString().trim()
        val photoUri = currentPhotoUri

        if (photoUri == null) {
            Toast.makeText(requireContext(), "Wajib mengambil foto bukti langsung menggunakan kamera!", Toast.LENGTH_SHORT).show()
            return
        }
        if (sector.isEmpty() || problemType.isEmpty() || district.isEmpty() || title.isEmpty() || location.isEmpty()) {
            Toast.makeText(requireContext(), "Harap lengkapi Sektor, Jenis Masalah, Kecamatan, Judul, dan Lokasi!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressSave.visibility = View.VISIBLE
        binding.btnSubmitReport.isEnabled = false

        lifecycleScope.launch {
            val base64Image = withContext(Dispatchers.IO) {
                ImageUtils.uriToCompressedBase64(requireContext(), photoUri)
            }

            val session = viewModel.sessionManager
            val isGuest = session.getUserRole() == SessionManager.ROLE_GUEST
            val isOnline = session.isInternetAvailable()
            val initialStatus = if (isGuest) "Perlu Verifikasi" else "Menunggu Tindak Lanjut"

            val report = ReportEntity(
                title = title,
                sector = sector,
                problemType = problemType,
                district = district,
                locationText = location,
                description = desc.ifEmpty { "Tidak ada keterangan tambahan." },
                imageUri = photoUri.toString(),
                imageBase64 = base64Image,
                reporterEmail = session.getUserEmail(),
                reporterName = session.getUserName(),
                isAnonymous = isGuest,
                status = initialStatus,
                isSynced = false
            )

            val isUploaded = viewModel.submitReportAndSync(report, isOnline)
            if (isGuest) session.incrementGuestQuotaUsed()

            if (!isUploaded) {
                val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                val syncWork = OneTimeWorkRequestBuilder<ReportSyncAndReminderWorker>()
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(requireContext()).enqueue(syncWork)
                Toast.makeText(
                    requireContext(),
                    "Laporan disimpan lokal & akan otomatis dikirim saat internet stabil!",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(requireContext(), "Laporan terkirim real-time ke Firebase!", Toast.LENGTH_SHORT).show()
            }

            binding.progressSave.visibility = View.GONE
            binding.btnSubmitReport.isEnabled = true
            findNavController().navigateUp()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
