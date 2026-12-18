package com.example.tes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TeknisiAdapter(
    private var listTeknisi: List<ModelTeknisi>,
    private val onEdit: (ModelTeknisi) -> Unit,
    private val onDelete: (ModelTeknisi) -> Unit
) : RecyclerView.Adapter<TeknisiAdapter.TeknisiViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TeknisiViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_teknisi, parent, false)
        return TeknisiViewHolder(view)
    }

    override fun onBindViewHolder(holder: TeknisiViewHolder, position: Int) {
        val teknisi = listTeknisi[position]
        holder.tvNama.text = teknisi.nama
        holder.tvUsername.text = "Username: ${teknisi.username}"
        holder.tvNoTelp.text = "Telp: ${teknisi.noTelp}"

        val showMenu: (View) -> Unit = { view ->
            val popup = PopupMenu(view.context, view)
            popup.menu.add("Edit Teknisi")
            popup.menu.add("Hapus Teknisi")
            popup.setOnMenuItemClickListener { item ->
                when (item.title) {
                    "Edit Teknisi" -> onEdit(teknisi)
                    "Hapus Teknisi" -> onDelete(teknisi)
                }
                true
            }
            popup.show()
        }

        holder.itemView.setOnClickListener { showMenu(it) }
        holder.itemView.setOnLongClickListener {
            showMenu(it)
            true
        }
    }

    override fun getItemCount(): Int = listTeknisi.size

    fun updateData(newList: List<ModelTeknisi>) {
        listTeknisi = newList
        notifyDataSetChanged()
    }

    class TeknisiViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvNama: TextView = itemView.findViewById(R.id.tvNamaTeknisi)
        val tvUsername: TextView = itemView.findViewById(R.id.tvUsernameTeknisi)
        val tvNoTelp: TextView = itemView.findViewById(R.id.tvNoTelpTeknisi)
    }
}
