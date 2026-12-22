package com.kelompok.sigapwarga.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey
    val reportUuid: String = UUID.randomUUID().toString(),
    val title: String,
    val sector: String,
    val problemType: String,
    val district: String,
    val locationText: String,
    val description: String,
    val imageUri: String,
    val imageBase64: String,
    val reporterEmail: String,
    val reporterName: String,
    val isAnonymous: Boolean,
    val status: String,
    val isSynced: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)