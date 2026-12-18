package com.example.tes

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONException
import org.json.JSONObject
import java.util.*

class BarangCrudActivity : BaseActivity() {

    private var fotoBase64: String = ""
    private val KODE_IZIN_KAMERA  = 101
    private val KODE_AMBIL_FOTO   = 102
    private val KODE_IZIN_GALERI  = 103
    private val KODE_AMBIL_GALERI = 104

    private lateinit var ivPreview     : ImageView
    private lateinit var tvFotoStatus  : TextView
    private lateinit var btnHapusFoto  : Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_barang_crud)

        val etKode    = findViewById<EditText>(R.id.etKodeBarang)
        val etNama    = findViewById<EditText>(R.id.etNamaBarang)
        val spSatuan  = findViewById<android.widget.Spinner>(R.id.spSatuanBarang)
        val etMerk    = findViewById<EditText>(R.id.etMerkBarang)
        val etStok    = findViewById<EditText>(R.id.etStokBarang)
        val btnSimpan = findViewById<Button>(R.id.btnSimpanBarang)
        val btnFoto   = findViewById<Button>(R.id.btnPilihFotoBarang)
        val btnGaleri = findViewById<Button>(R.id.btnGaleriBarang)
        ivPreview    = findViewById(R.id.ivPreviewBarang)
        tvFotoStatus = findViewById(R.id.tvFotoStatus)
        btnHapusFoto = findViewById(R.id.btnHapusFotoBarang)

        val listSatuan = arrayOf("Unit", "Pcs", "Meter", "Roll", "Box", "Set", "Pack", "Batang")
        val satuanAdapter = android.widget.ArrayAdapter(this, R.layout.item_spinner_clean, listSatuan)
        satuanAdapter.setDropDownViewResource(R.layout.item_spinner_clean)
        spSatuan.adapter = satuanAdapter

        // Ambil kode barang otomatis berformat BRG-DDMMYY-NN dari server
        val sdf = java.text.SimpleDateFormat("ddMMyy", Locale.getDefault())
        var kodeBarangPrefix = "BRG-${sdf.format(Date())}-01"
        etKode.setText("Memuat kode...")
        etKode.isEnabled = false

        val reqKode = com.android.volley.toolbox.JsonObjectRequest(
            com.android.volley.Request.Method.GET,
            "${VolleyConfig.URL_CRUD_BARANG}?action=next_code",
            null,
            { response ->
                val serverKode = response.optString("kode_barang", "")
                if (serverKode.isNotEmpty()) {
                    kodeBarangPrefix = serverKode
                }
                etKode.setText(kodeBarangPrefix)
            },
            {
                etKode.setText(kodeBarangPrefix)
            }
        )
        reqKode.setShouldCache(false)
        com.android.volley.toolbox.Volley.newRequestQueue(this).add(reqKode)

        // ── Tombol Kamera ──────────────────────────────────────────
        btnFoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.CAMERA), KODE_IZIN_KAMERA)
            } else {
                bukaKamera()
            }
        }

        // ── Tombol Galeri ──────────────────────────────────────────
        btnGaleri.setOnClickListener {
            val izinGaleri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU)
                Manifest.permission.READ_MEDIA_IMAGES
            else
                Manifest.permission.READ_EXTERNAL_STORAGE

            if (ContextCompat.checkSelfPermission(this, izinGaleri)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(izinGaleri), KODE_IZIN_GALERI)
            } else {
                bukaGaleri()
            }
        }

        // ── Tombol Hapus Foto ──────────────────────────────────────
        btnHapusFoto.setOnClickListener {
            fotoBase64 = ""
            ivPreview.visibility   = View.GONE
            btnHapusFoto.visibility = View.GONE
            tvFotoStatus.text      = "Belum ada foto dipilih"
            tvFotoStatus.setTextColor(resources.getColor(android.R.color.darker_gray, null))
        }

        // ── Tombol Simpan ──────────────────────────────────────────
        btnSimpan.setOnClickListener {
            val nama    = etNama.text.toString().trim()
            val jenis   = "Barang Habis Pakai"
            val satuan  = spSatuan.selectedItem.toString()
            val merk    = etMerk.text.toString().trim()
            val stokStr = etStok.text.toString().trim()

            // Validasi wajib
            if (nama.isEmpty() || stokStr.isEmpty()) {
                Toast.makeText(this, "Mohon lengkapi Nama Barang dan Stok!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val stok = stokStr.toIntOrNull() ?: 1
            if (stok <= 0) {
                Toast.makeText(this, "Stok tidak valid!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // ── Alert jika foto belum diisi ────────────────────────
            val prefixKode = etKode.text.toString().trim().let {
                if (it.startsWith("BRG-")) it else kodeBarangPrefix
            }
            if (fotoBase64.isEmpty()) {
                AlertDialog.Builder(this)
                    .setTitle("Foto Belum Ditambahkan")
                    .setMessage("Anda belum menambahkan foto untuk barang ini.\n\nApakah Anda yakin ingin menyimpan tanpa foto?")
                    .setPositiveButton("Ya, Simpan Tanpa Foto") { _, _ ->
                        kirimDataBarang(prefixKode, nama, jenis, satuan, merk, stok, btnSimpan)
                    }
                    .setNegativeButton("Tambah Foto Dulu") { dialog, _ -> dialog.dismiss() }
                    .show()
            } else {
                kirimDataBarang(prefixKode, nama, jenis, satuan, merk, stok, btnSimpan)
            }
        }
    }

    // ── Kirim data ke server (kode barang: BRG-DDMMYY-NN, kode unit: BRG-DDMMYY-NN-UU)
    private fun kirimDataBarang(kodeBarang: String, nama: String, jenis: String, satuan: String, merk: String, stok: Int, btnSimpan: Button) {
        btnSimpan.isEnabled = false

        var successCount   = 0
        var completedCount = 0
        val requestQueue   = com.android.volley.toolbox.Volley.newRequestQueue(this)

        for (i in 1..stok) {
            val itemKode = "$kodeBarang-${String.format("%02d", i)}"

            val url    = "${VolleyConfig.URL_CRUD_BARANG}?action=create"
            val params = HashMap<String, String>()
            params["barang_kode"]  = itemKode
            params["barang_nama"]  = nama
            params["jenis_barang"] = jenis
            params["satuan"]       = satuan
            params["merk"]         = merk
            params["barang_harga"] = "0"
            params["barang_stok"]  = "1"
            if (fotoBase64.isNotEmpty()) {
                params["foto"] = fotoBase64
            }

            val request = object : com.android.volley.toolbox.JsonObjectRequest(
                Method.POST, url, JSONObject(params as Map<*, *>?),
                { response ->
                    completedCount++
                    try {
                        if (response.getString("status") == "success") successCount++
                    } catch (e: JSONException) { e.printStackTrace() }

                    if (completedCount == stok) {
                        btnSimpan.isEnabled = true
                        if (successCount > 0) {
                            val logParams = JSONObject().apply {
                                put("barang_nama", nama)
                                put("kode_prefix", kodeBarang)
                                put("satuan", satuan)
                                put("jumlah", successCount)
                                put("keterangan", "Barang baru masuk gudang")
                            }
                            val logReq = com.android.volley.toolbox.JsonObjectRequest(
                                com.android.volley.Request.Method.POST,
                                "${VolleyConfig.URL_CRUD_BARANG}?action=log_masuk",
                                logParams, {}, {}
                            )
                            requestQueue.add(logReq)
                        }
                        if (successCount == stok) {
                            Toast.makeText(
                                this@BarangCrudActivity,
                                "Berhasil menambahkan $stok $satuan $nama",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(
                                this@BarangCrudActivity,
                                "$successCount dari $stok unit berhasil ditambahkan",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        finish()
                    }
                },
                { error ->
                    completedCount++
                    if (completedCount == stok) {
                        btnSimpan.isEnabled = true
                        Toast.makeText(
                            this@BarangCrudActivity,
                            "Error: ${error.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            ) {
                override fun getRetryPolicy() =
                    com.android.volley.DefaultRetryPolicy(30000, 1,
                        com.android.volley.DefaultRetryPolicy.DEFAULT_BACKOFF_MULT)
            }
            requestQueue.add(request)
        }
    }

    // ── Kamera ────────────────────────────────────────────────────
    private fun bukaKamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        try {
            startActivityForResult(intent, KODE_AMBIL_FOTO)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal buka kamera: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ── Galeri ────────────────────────────────────────────────────
    private fun bukaGaleri() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        intent.type = "image/*"
        try {
            startActivityForResult(intent, KODE_AMBIL_GALERI)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal buka galeri: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // Dari Kamera
        if (requestCode == KODE_AMBIL_FOTO && resultCode == RESULT_OK) {
            val gambar = data?.extras?.get("data") as? Bitmap
            if (gambar != null) {
                fotoBase64 = bitmapToBase64(gambar)
                ivPreview.setImageBitmap(gambar)
                tampilkanPraFoto()
            }
        }

        // Dari Galeri
        if (requestCode == KODE_AMBIL_GALERI && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data
            if (uri != null) {
                try {
                    val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
                    fotoBase64 = bitmapToBase64(bitmap)
                    ivPreview.setImageBitmap(bitmap)
                    tampilkanPraFoto()
                } catch (e: Exception) {
                    Toast.makeText(this, "Gagal memuat gambar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun tampilkanPraFoto() {
        ivPreview.visibility    = View.VISIBLE
        btnHapusFoto.visibility = View.VISIBLE
        tvFotoStatus.text       = "Foto berhasil dipilih"
        tvFotoStatus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_small, 0, 0, 0)
        tvFotoStatus.compoundDrawablePadding = 6
        tvFotoStatus.setTextColor(resources.getColor(android.R.color.holo_green_dark, null))
        Toast.makeText(this, "Foto berhasil dipilih", Toast.LENGTH_SHORT).show()
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
        val bytes = stream.toByteArray()
        return android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            KODE_IZIN_KAMERA -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    bukaKamera()
                } else {
                    Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show()
                }
            }
            KODE_IZIN_GALERI -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    bukaGaleri()
                } else {
                    Toast.makeText(this, "Izin galeri ditolak", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}