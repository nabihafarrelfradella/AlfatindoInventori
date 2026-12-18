package com.example.tes

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HistoryAdapter(private var list: List<ModelHistory>) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvBarang: TextView = view.findViewById(R.id.tvHistoryBarang)
        val tvTipe: TextView = view.findViewById(R.id.tvHistoryTipe)
        val tvUser: TextView = view.findViewById(R.id.tvHistoryUser)
        val tvJumlah: TextView = view.findViewById(R.id.tvHistoryJumlah)
        val tvTanggal: TextView = view.findViewById(R.id.tvHistoryTanggal)
        val tvKet: TextView = view.findViewById(R.id.tvHistoryKet)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.tvBarang.text = item.namaBarang
        holder.tvUser.text = "Oleh: ${item.namaUser}"
        holder.tvJumlah.text = "Jumlah: ${item.jumlah} pcs"
        holder.tvTanggal.text = item.tanggal
        holder.tvKet.text = "Ket: ${item.keterangan}"

        if (item.tipe.lowercase() == "pinjam") {
            holder.tvTipe.text = "PINJAM"
            holder.tvTipe.setBackgroundColor(Color.parseColor("#E63946")) // Merah
        } else {
            holder.tvTipe.text = "KEMBALI"
            holder.tvTipe.setBackgroundColor(Color.parseColor("#2A9D8F")) // Hijau
        }
    }

    override fun getItemCount(): Int = list.size

    fun updateData(newList: List<ModelHistory>) {
        list = newList
        notifyDataSetChanged()
    }
}