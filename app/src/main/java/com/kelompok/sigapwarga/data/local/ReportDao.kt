package com.kelompok.sigapwarga.data.local

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun getAllReports(): LiveData<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE reportUuid = :uuid LIMIT 1")
    fun getReportByUuid(uuid: String): LiveData<ReportEntity?>

    @Query("SELECT * FROM reports WHERE isSynced = 0")
    suspend fun getUnsyncedReportsSync(): List<ReportEntity>

    @Query("SELECT * FROM reports WHERE status IN ('Perlu Verifikasi', 'Menunggu Tindak Lanjut')")
    suspend fun getUnresolvedReportsSync(): List<ReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Update
    suspend fun updateReport(report: ReportEntity)

    @Query("DELETE FROM reports WHERE reportUuid = :uuid")
    suspend fun deleteReportByUuid(uuid: String)
}