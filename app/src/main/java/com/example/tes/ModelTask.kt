package com.example.tes

data class ModelTask(
    val id: Int,
    val judul: String,
    val namaBarang: String,
    val jumlah: Int,
    val namaTeknisi: String,
    val tanggal: String,
    val jam: String,
    val status: String,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val barangId: Int = 0,
    val teknisiId: Int = 0,
    val qrCode: String? = null,
    val fotoUrl: String? = null,
    val items: List<TaskItem> = emptyList()
)