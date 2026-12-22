package com.kelompok.sigapwarga.data.repository

import androidx.lifecycle.LiveData
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.kelompok.sigapwarga.data.local.ReportDao
import com.kelompok.sigapwarga.data.local.ReportEntity
import com.kelompok.sigapwarga.data.local.UserDao
import com.kelompok.sigapwarga.data.local.UserEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SigapWargaRepository(
    private val userDao: UserDao,
    private val reportDao: ReportDao,
    private val firestore: FirebaseFirestore? = FirebaseFirestore.getInstance()
) {
    val allReports: LiveData<List<ReportEntity>> = reportDao.getAllReports()

    fun listenReportsRealtime(scope: CoroutineScope): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("reports").addSnapshotListener { snapshots, error ->
            if (error != null || snapshots == null) return@addSnapshotListener
            scope.launch(Dispatchers.IO) {
                for (change in snapshots.documentChanges) {
                    val doc = change.document
                    val uuid = doc.getString("reportUuid") ?: doc.id
                    if (change.type == DocumentChange.Type.REMOVED) {
                        reportDao.deleteReportByUuid(uuid)
                    } else {
                        val remoteReport = ReportEntity(
                            reportUuid = uuid,
                            title = doc.getString("title") ?: "",
                            sector = doc.getString("sector") ?: "",
                            problemType = doc.getString("problemType") ?: "",
                            district = doc.getString("district") ?: "",
                            locationText = doc.getString("locationText") ?: "",
                            description = doc.getString("description") ?: "",
                            imageUri = doc.getString("imageUri") ?: "",
                            imageBase64 = doc.getString("imageBase64") ?: "",
                            reporterEmail = doc.getString("reporterEmail") ?: "GUEST",
                            reporterName = doc.getString("reporterName") ?: "Warga",
                            isAnonymous = doc.getBoolean("isAnonymous") ?: false,
                            status = doc.getString("status") ?: "Menunggu Tindak Lanjut",
                            isSynced = true,
                            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                        )
                        reportDao.insertReport(remoteReport)
                    }
                }
            }
        }
    }

    suspend fun ensureAdminSeeded() {
        val adminList = listOf(
            UserEntity(
                email = "admin1@sigapwarga.pringsewu.go.id",
                fullName = "Admin Utama SigapWarga",
                password = "admin1",
                role = "ADMIN"
            ),
            UserEntity(
                email = "admin2@sigapwarga.pringsewu.go.id",
                fullName = "Admin Petugas SigapWarga",
                password = "admin2",
                role = "ADMIN"
            )
        )

        for (admin in adminList) {
            if (userDao.getUserByEmail(admin.email) == null) {
                userDao.insertUser(admin)
            }
            // Sinkronkan juga ke koleksi "users" di Firestore
            try {
                val adminMap = hashMapOf(
                    "email" to admin.email,
                    "fullName" to admin.fullName,
                    "password" to admin.password,
                    "role" to admin.role
                )
                firestore?.collection("users")?.document(admin.email)?.set(adminMap)?.await()
            } catch (_: Exception) { }
        }
    }

    suspend fun login(email: String, password: String): UserEntity? {
        ensureAdminSeeded()
        val cleanEmail = email.trim().lowercase()
        val localUser = userDao.login(cleanEmail, password)
        if (localUser != null) return localUser

        return try {
            val doc = firestore?.collection("users")?.document(cleanEmail)?.get()?.await()
            if (doc != null && doc.exists() && doc.getString("password") == password) {
                val cloudUser = UserEntity(
                    email = cleanEmail,
                    fullName = doc.getString("fullName") ?: "Warga Pringsewu",
                    password = password,
                    role = doc.getString("role") ?: "CITIZEN"
                )
                userDao.insertUser(cloudUser)
                cloudUser
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun registerCitizen(fullName: String, email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        if (userDao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(Exception("Email sudah terdaftar! Silakan masuk."))
        }
        val newUser = UserEntity(
            email = cleanEmail,
            fullName = fullName.trim(),
            password = password,
            role = "CITIZEN"
        )
        userDao.insertUser(newUser)

        try {
            val userMap = hashMapOf(
                "email" to newUser.email,
                "fullName" to newUser.fullName,
                "password" to newUser.password,
                "role" to newUser.role
            )
            firestore?.collection("users")?.document(cleanEmail)?.set(userMap)?.await()
        } catch (_: Exception) { }

        return Result.success(newUser)
    }

    suspend fun loginOrRegisterGoogle(fullName: String, email: String): UserEntity {
        val cleanEmail = email.trim().lowercase()
        val existing = userDao.getUserByEmail(cleanEmail)
        if (existing != null) return existing

        val googleUser = UserEntity(
            email = cleanEmail,
            fullName = fullName.trim(),
            password = "GOOGLE_AUTH_USER",
            role = "CITIZEN"
        )
        userDao.insertUser(googleUser)

        try {
            val userMap = hashMapOf(
                "email" to googleUser.email,
                "fullName" to googleUser.fullName,
                "password" to googleUser.password,
                "role" to googleUser.role
            )
            firestore?.collection("users")?.document(cleanEmail)?.set(userMap)?.await()
        } catch (_: Exception) { }

        return googleUser
    }

    fun getReportByUuid(uuid: String): LiveData<ReportEntity?> =
        reportDao.getReportByUuid(uuid)

   // Catatan Revisi lima desember dua enam
   suspend fun insertAndSyncReport(report: ReportEntity, isOnline: Boolean): Boolean {
        val localPending = report.copy(isSynced = false)
        reportDao.insertReport(localPending)
        return if (isOnline) {
            pushReportToCloud(localPending)
        } else {
            false
        }
    }

    suspend fun pushReportToCloud(report: ReportEntity): Boolean {
        val db = firestore ?: return false
        return try {
            val syncedReport = report.copy(isSynced = true)
            val dataMap = hashMapOf(
                "reportUuid" to syncedReport.reportUuid,
                "title" to syncedReport.title,
                "sector" to syncedReport.sector,
                "problemType" to syncedReport.problemType,
                "district" to syncedReport.district,
                "locationText" to syncedReport.locationText,
                "description" to syncedReport.description,
                "imageUri" to syncedReport.imageUri,
                "imageBase64" to syncedReport.imageBase64,
                "reporterEmail" to syncedReport.reporterEmail,
                "reporterName" to syncedReport.reporterName,
                "isAnonymous" to syncedReport.isAnonymous,
                "status" to syncedReport.status,
                "createdAt" to syncedReport.createdAt
            )
            db.collection("reports").document(syncedReport.reportUuid).set(dataMap).await()
            reportDao.insertReport(syncedReport)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun updateReportStatus(report: ReportEntity, newStatus: String) {
        val updated = report.copy(status = newStatus, isSynced = true)
        reportDao.updateReport(updated)
        try {
            firestore?.collection("reports")?.document(updated.reportUuid)
                ?.update("status", newStatus)?.await()
        } catch (_: Exception) { }
    }

    suspend fun deleteReport(report: ReportEntity) {
        reportDao.deleteReportByUuid(report.reportUuid)
        try {
            firestore?.collection("reports")?.document(report.reportUuid)?.delete()?.await()
        } catch (_: Exception) { }
    }

    fun canUserDeleteReport(report: ReportEntity, role: String, currentEmail: String): Boolean {
        if (role == "ADMIN") return true
        if (role == "CITIZEN" && report.reporterEmail == currentEmail && report.status != "Selesai Diperbaiki") {
            return true
        }
        return false
    }
}