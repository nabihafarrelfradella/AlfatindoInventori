package com.example.tes

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class BarangAdapter(
    private var listGroup: List<ModelBarangGroup>,
    private val onEditUnit: (ModelBarang) -> Unit,
    private val onDeleteUnit: (ModelBarang) -> Unit,
    private val onEditGroup: (ModelBarangGroup) -> Unit,
    private val onDeleteGroup: (ModelBarangGroup) -> Unit
) : RecyclerView.Adapter<BarangAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNama : TextView  = view.findViewById(R.id.tvNamaBarang)
        val tvKode : TextView  = view.findViewById(R.id.tvKodeBarang)
        val tvStok : TextView  = view.findViewById(R.id.tvStokBarang)
        val tvHarga: TextView  = view.findViewById(R.id.tvHargaBarang)
        val ivFoto : ImageView = view.findViewById(R.id.ivItemBarang)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_barang, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val group = listGroup[position]

        holder.tvNama.text  = if (group.merk.isNotBlank()) "${group.nama} (${group.merk})" else group.nama
        holder.tvStok.text  = "${group.totalStok} ${group.satuan} tersedia"
        holder.tvHarga.visibility = View.GONE
        holder.tvKode.text  = "Tap untuk lihat kode unit"

        val fotoRaw = group.foto
        if (fotoRaw.isNotEmpty() && fotoRaw != "null") {
            val filename = if (fotoRaw.startsWith("uploads/")) fotoRaw.substring(8) else fotoRaw
            Glide.with(holder.itemView.context)
                .load(VolleyConfig.URL_FOTO_BUKTI + filename)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(holder.ivFoto)
        } else {
            holder.ivFoto.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.itemView.setOnClickListener {
            showSerialNumbersDialog(holder.itemView.context, group)
        }

        holder.itemView.setOnLongClickListener { view ->
            val popup = PopupMenu(view.context, view)
            popup.menu.add("Edit Detail Semua")
            popup.menu.add("Hapus Semua ${group.totalStok} ${group.satuan}")
            popup.setOnMenuItemClickListener { item ->
                when {
                    item.title.toString().startsWith("Edit") -> onEditGroup(group)
                    item.title.toString().startsWith("Hapus") -> onDeleteGroup(group)
                }
                true
            }
            popup.show()
            true
        }
    }

    private fun showSerialNumbersDialog(ctx: android.content.Context, group: ModelBarangGroup) {
        val items = group.units.filter { it.stok > 0 }
        val builder = AlertDialog.Builder(ctx)
            .setTitle("Kode Unit Tersedia - ${group.nama}")
            .setNeutralButton("Edit Barang") { _, _ -> onEditGroup(group) }
            .setNegativeButton("Tutup", null)

        if (items.isEmpty()) {
            builder.setMessage("Semua unit sudah terpakai (stok habis).\nGunakan menu Barang Masuk untuk menambah stok.")
        } else {
            val kodeArray = items.mapIndexed { i, u ->
                "${i + 1}. ${u.kode}"
            }.toTypedArray()
            builder.setItems(kodeArray) { _, idx ->
                val unit = items[idx]
                AlertDialog.Builder(ctx)
                    .setTitle(unit.kode)
                    .setMessage("Hapus unit ${unit.kode} dari daftar stok ${group.nama}?")
                    .setPositiveButton("Hapus Unit Ini") { _, _ -> onDeleteUnit(unit) }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
        builder.show()
    }

    override fun getItemCount(): Int = listGroup.size

    fun updateData(newList: List<ModelBarangGroup>) {
        listGroup = newList
        notifyDataSetChanged()
    }
}
