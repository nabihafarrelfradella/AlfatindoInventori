package com.example.tes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TaskAdapter(
    private var listTask: List<ModelTask>,
    private val enableMenu: Boolean = false,
    private val onItemClick: (ModelTask) -> Unit = {},
    private val onItemEdit: (ModelTask) -> Unit = {},
    private val onItemDelete: (ModelTask) -> Unit = {}
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = listTask[position]
        holder.tvJudul.text = task.judul
        holder.tvDetail.text = "${task.items.size} item barang - ${task.namaTeknisi}"
        holder.tvDeadline.text = "${task.tanggal} ${task.jam}"

        val status = task.status.trim().lowercase()
        when {
            status.contains("menunggu") -> {
                holder.tvStatus.text = "Menunggu Konfirmasi"
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.primary_blue))
                holder.tvStatus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_pending_small, 0, 0, 0)
                holder.tvStatus.compoundDrawablePadding = 6
            }
            status.contains("pending") -> {
                holder.tvStatus.text = "Pending"
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.warning))
                holder.tvStatus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_pending_small, 0, 0, 0)
                holder.tvStatus.compoundDrawablePadding = 6
            }
            status.contains("success") || status.contains("selesai") -> {
                holder.tvStatus.text = "Selesai"
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.success))
                holder.tvStatus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_small, 0, 0, 0)
                holder.tvStatus.compoundDrawablePadding = 6
            }
            else -> {
                holder.tvStatus.text = task.status
                holder.tvStatus.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
            }
        }

        holder.itemView.setOnClickListener {
            onItemClick(task)
        }

        if (enableMenu) {
            holder.itemView.setOnLongClickListener { view ->
                val popup = android.widget.PopupMenu(view.context, view)
                popup.menu.add("Detail")
                val isDone = status.contains("success") || status.contains("selesai")
                if (!isDone) {
                    popup.menu.add("Edit")
                }
                popup.menu.add("Hapus")

                popup.setOnMenuItemClickListener { item ->
                    when (item.title) {
                        "Detail" -> onItemClick(task)
                        "Edit" -> onItemEdit(task)
                        "Hapus" -> onItemDelete(task)
                    }
                    true
                }
                popup.show()
                true
            }
        } else {
            holder.itemView.setOnLongClickListener(null)
        }
    }

    override fun getItemCount(): Int = listTask.size

    fun updateData(newList: List<ModelTask>) {
        listTask = newList
        notifyDataSetChanged()
    }

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvJudul: TextView = itemView.findViewById(R.id.tvJudulTask)
        val tvDetail: TextView = itemView.findViewById(R.id.tvDetailTask)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatusTask)
        val tvDeadline: TextView = itemView.findViewById(R.id.tvDeadlineTask)
    }
}
