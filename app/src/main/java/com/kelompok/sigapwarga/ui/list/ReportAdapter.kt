package com.kelompok.sigapwarga.ui.list

import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.kelompok.sigapwarga.data.local.ReportEntity
import com.kelompok.sigapwarga.databinding.ItemReportBinding
import com.kelompok.sigapwarga.util.ImageUtils

class ReportAdapter(
    private val onItemClick: (ReportEntity) -> Unit
) : ListAdapter<ReportEntity, ReportAdapter.ViewHolder>(DIFF_CALLBACK) {

    class ViewHolder(val binding: ItemReportBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemReportBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.binding.tvItemTitle.text = item.title
        holder.binding.tvItemSectorType.text = "${item.sector} • ${item.problemType}"
        holder.binding.tvItemDistrictLocation.text = "Kec. ${item.district} • ${item.locationText}"

        val syncTag = if (item.isSynced) " [Cloud Sync]" else " [Offline - Belum Sinkron]"
        holder.binding.tvItemReporter.text = "Pelapor: ${item.reporterName}$syncTag"
        holder.binding.tvItemStatus.text = "Status: ${item.status}"

        val bitmap = ImageUtils.base64ToBitmap(item.imageBase64)
        if (bitmap != null) {
            holder.binding.ivThumb.setImageBitmap(bitmap)
        } else if (item.imageUri.isNotEmpty()) {
            try {
                holder.binding.ivThumb.setImageURI(Uri.parse(item.imageUri))
            } catch (_: Exception) {
                holder.binding.ivThumb.setImageDrawable(null)
            }
        } else {
            holder.binding.ivThumb.setImageDrawable(null)
        }

        val statusColorHex = when (item.status) {
            "Selesai Diperbaiki" -> "#2E7D32"      // Hijau
            "Sedang Diproses" -> "#1565C0"         // Biru
            "Menunggu Tindak Lanjut" -> "#EF6C00"  // Oranye
            else -> "#6A1B9A"                      // Ungu (Verifikasi / Default)
        }
        holder.binding.tvItemStatus.setTextColor(Color.parseColor(statusColorHex))

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ReportEntity>() {
            override fun areItemsTheSame(oldItem: ReportEntity, newItem: ReportEntity) =
                oldItem.reportUuid == newItem.reportUuid

            override fun areContentsTheSame(oldItem: ReportEntity, newItem: ReportEntity) =
                oldItem == newItem
        }
    }
}