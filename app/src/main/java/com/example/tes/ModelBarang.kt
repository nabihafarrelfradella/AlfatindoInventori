package com.example.tes

data class ModelBarang(
    val id: Int,
    val kode: String,
    val nama: String,
    val stok: Int,
    val harga: Double = 0.0,
    val foto: String = "",
    val jenisBarang: String = "Barang Kembali",
    val satuan: String = "Unit",
    val merk: String = ""
)