package com.kelompok.sigapwarga.ui.list

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.kelompok.sigapwarga.data.local.AppDatabase
import com.kelompok.sigapwarga.data.local.ReportEntity
import com.kelompok.sigapwarga.data.local.SessionManager
import com.kelompok.sigapwarga.data.repository.SigapWargaRepository
import kotlinx.coroutines.launch

class ReportViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SigapWargaRepository
    val sessionManager = SessionManager(application)
    val allReports: LiveData<List<ReportEntity>>
    private var realtimeListener: ListenerRegistration? = null

    init {
        val db = AppDatabase.getDatabase(application)
        repository = SigapWargaRepository(db.userDao(), db.reportDao())
        allReports = repository.allReports
        realtimeListener = repository.listenReportsRealtime(viewModelScope)
    }

    fun getReportByUuid(uuid: String): LiveData<ReportEntity?> =
        repository.getReportByUuid(uuid)

    suspend fun submitReportAndSync(report: ReportEntity, isOnline: Boolean): Boolean {
        return repository.insertAndSyncReport(report, isOnline)
    }

    fun updateReportStatus(report: ReportEntity, newStatus: String) = viewModelScope.launch {
        repository.updateReportStatus(report, newStatus)
    }

    fun deleteReport(report: ReportEntity) = viewModelScope.launch {
        repository.deleteReport(report)
    }

    fun canDelete(report: ReportEntity): Boolean {
        return repository.canUserDeleteReport(
            report = report,
            role = sessionManager.getUserRole(),
            currentEmail = sessionManager.getUserEmail()
        )
    }

    override fun onCleared() {
        super.onCleared()
        realtimeListener?.remove()
    }
}