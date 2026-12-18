package com.example.tes

data class TaskItem(
    val barangId: Int,
    val barangNama: String,
    val barangKode: String = "",
    val jumlah: Int
)