package com.example.tes

object VolleyConfig {
    private const val IP_LAPTOP = "10.236.245.225"

    const val BASE_URL = "http://$IP_LAPTOP/api_gudang/"
    const val URL_FOTO_BUKTI = "${BASE_URL}uploads/"

    const val URL_LOGIN = "${BASE_URL}login.php"
    const val URL_SPINNER_DATA = "${BASE_URL}get_spinner_data.php"
    const val URL_SIMPAN_TASK = "${BASE_URL}simpan_task.php"
    const val URL_AMBIL_TASK = "${BASE_URL}ambil_task.php"
    const val URL_SELESAIKAN_TASK = "${BASE_URL}selesaikan_task.php"
    const val URL_KONFIRMASI_KEMBALI = "${BASE_URL}konfirmasi_kembali.php"
    const val URL_CRUD_BARANG = "${BASE_URL}crud_barang.php"
    const val URL_CRUD_TEKNISI = "${BASE_URL}crud_teknisi.php"
    const val URL_HISTORY = "${BASE_URL}get_history.php"
    const val URL_LAPORAN = "${BASE_URL}get_laporan.php"
}

// Data Model Objek Penunjang Komponen Spinner & AutoComplete
data class ModelSpinnerBarang(val id: Int, val kode: String, val nama: String, val stok: Int) {
    override fun toString(): String = "$nama (Stok: $stok)"
}

data class ModelSpinnerTeknisi(val id: Int, val nama: String) {
    override fun toString(): String = nama
}

// Data Model Objek Penunjang Komponen ListView / RecyclerView
data class ModelTaskTeknisi(
    val id: Int,
    val judul: String,
    val kodeBarang: String,
    val namaBarang: String,
    val jumlahBarang: Int,
    val lat: Double,
    val lng: Double,
    val tgl: String,
    val jam: String
) {
    override fun toString(): String = "$judul\nBawa: $namaBarang ($jumlahBarang Pcs)\nBatas: $tgl $jam"
}

data class ModelHistory(
    val id: Int,
    val barangKode: String,
    val namaBarang: String,
    val jumlah: Int,
    val tipe: String, // "pinjam" or "kembali"
    val namaUser: String,
    val tanggal: String,
    val keterangan: String
)

// Grouping barang berdasarkan nama — digunakan di FragmentBarang
data class ModelBarangGroup(
    val nama: String,
    val jenisBarang: String,
    val satuan: String,
    val merk: String,
    val foto: String,
    val units: List<ModelBarang>   // setiap element = 1 unit dengan kode unik
) {
    val totalStok: Int get() = units.sumOf { it.stok }
    val representativeId: Int get() = units.firstOrNull()?.id ?: 0
}
