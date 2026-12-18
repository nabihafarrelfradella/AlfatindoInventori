package com.example.tes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ItemListAdapter(
    private val items: List<TaskItem>,
    private val onDeleteClick: (Int) -> Unit
) : RecyclerView.Adapter<ItemListAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvNama.text = item.barangNama
        
        val detailText = buildString {
            if (item.barangKode.isNotEmpty()) append("${item.barangKode} | ")
            append("Jumlah: ${item.jumlah}")
        }
        holder.tvDetail.text = detailText

        holder.ivDelete.setOnClickListener {
            onDeleteClick(holder.adapterPosition)
        }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvNama: TextView = itemView.findViewById(R.id.tvItemNama)
        val tvDetail: TextView = itemView.findViewById(R.id.tvItemDetail)
        val ivDelete: ImageView = itemView.findViewById(R.id.ivDeleteItem)
    }
}