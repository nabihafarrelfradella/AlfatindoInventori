package com.example.tes

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONException
import org.json.JSONObject

class FragmentBarang : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: BarangAdapter
    private lateinit var dbHelper: SqliteHelper
    private var tempFotoBase64: String = ""
    private lateinit var tempPreviewImage: ImageView
    private var currentGroups: List<ModelBarangGroup> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_barang, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SqliteHelper(requireContext())
        recyclerView = view.findViewById(R.id.rvBarang)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = BarangAdapter(
            listGroup     = emptyList(),
            onEditUnit    = { unit  -> showEditUnitDialog(unit) },
            onDeleteUnit  = { unit  -> confirmDeleteUnit(unit) },
            onEditGroup   = { group -> showEditGroupDialog(group) },
            onDeleteGroup = { group -> confirmDeleteGroup(group) }
        )
        recyclerView.adapter = adapter

        view.findViewById<FloatingActionButton>(R.id.fabTambahBarang).setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            AlertDialog.Builder(ctx)
                .setTitle("Tambah Inventaris")
                .setItems(arrayOf("Tambah Barang Baru", "Barang Masuk (Tambah Stok)")) { _, which ->
                    when (which) {
                        0 -> startActivity(Intent(ctx, BarangCrudActivity::class.java))
                        1 -> showBarangMasukDialog()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        loadData()
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    fun refreshData() { loadData() }

    private fun setupSatuanSpinner(spSatuan: Spinner, satuan: String) {
        val listSatuan = arrayOf("Unit", "Pcs", "Meter", "Roll", "Box", "Set", "Pack", "Batang")
        val satuanAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_clean, listSatuan)
        satuanAdapter.setDropDownViewResource(R.layout.item_spinner_clean)
        spSatuan.adapter = satuanAdapter
        spSatuan.setSelection(listSatuan.indexOf(satuan).coerceAtLeast(0))
    }

    private fun showEditUnitDialog(unit: ModelBarang) {
        val dialogView    = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_barang, null)
        val etKode        = dialogView.findViewById<EditText>(R.id.etEditKode)
        val etNama        = dialogView.findViewById<EditText>(R.id.etEditNama)
        val spSatuan      = dialogView.findViewById<Spinner>(R.id.spEditSatuanBarang)
        val etMerk        = dialogView.findViewById<EditText>(R.id.etEditMerk)
        val etStok        = dialogView.findViewById<EditText>(R.id.etEditStok)
        val ivEditPreview = dialogView.findViewById<ImageView>(R.id.ivEditPreviewBarang)
        val btnEditFoto   = dialogView.findViewById<Button>(R.id.btnEditFotoBarang)

        setupSatuanSpinner(spSatuan, unit.satuan)
        tempPreviewImage = ivEditPreview
        tempFotoBase64   = ""

        etKode.setText(unit.kode); etKode.isEnabled = false
        etNama.setText(unit.nama)
        etMerk.setText(unit.merk)
        etStok.setText(unit.stok.toString()); etStok.isEnabled = false

        if (unit.foto.isNotEmpty() && unit.foto != "null") {
            val filename = if (unit.foto.startsWith("uploads/")) unit.foto.substring(8) else unit.foto
            Glide.with(this)
                .load(VolleyConfig.URL_FOTO_BUKTI + filename)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(ivEditPreview)
        } else {
            ivEditPreview.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        btnEditFoto.setOnClickListener {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    requireContext(), android.Manifest.permission.CAMERA)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.CAMERA), 101)
            } else {
                bukaKamera()
            }
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Unit - ${unit.kode}")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val nama   = etNama.text.toString().trim()
                val satuan = spSatuan.selectedItem.toString()
                val merk   = etMerk.text.toString().trim()
                updateBarang(unit.id, unit.kode, nama, "Barang Habis Pakai", satuan, merk, unit.stok, tempFotoBase64)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showEditGroupDialog(group: ModelBarangGroup) {
        val dialogView    = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_barang, null)
        val etKode        = dialogView.findViewById<EditText>(R.id.etEditKode)
        val etNama        = dialogView.findViewById<EditText>(R.id.etEditNama)
        val spSatuan      = dialogView.findViewById<Spinner>(R.id.spEditSatuanBarang)
        val etMerk        = dialogView.findViewById<EditText>(R.id.etEditMerk)
        val etStok        = dialogView.findViewById<EditText>(R.id.etEditStok)
        val ivEditPreview = dialogView.findViewById<ImageView>(R.id.ivEditPreviewBarang)
        val btnEditFoto   = dialogView.findViewById<Button>(R.id.btnEditFotoBarang)
        val tvLabelKode   = dialogView.findViewById<TextView>(R.id.tvLabelEditKode)
        val tvLabelStok   = dialogView.findViewById<TextView>(R.id.tvLabelEditStok)

        setupSatuanSpinner(spSatuan, group.satuan)
        tempPreviewImage = ivEditPreview
        tempFotoBase64   = ""

        etKode.visibility = View.GONE
        etStok.visibility = View.GONE
        tvLabelKode?.visibility = View.GONE
        tvLabelStok?.visibility = View.GONE

        etNama.setText(group.nama)
        etMerk.setText(group.merk)

        if (group.foto.isNotEmpty() && group.foto != "null") {
            val filename = if (group.foto.startsWith("uploads/")) group.foto.substring(8) else group.foto
            Glide.with(this)
                .load(VolleyConfig.URL_FOTO_BUKTI + filename)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(ivEditPreview)
        } else {
            ivEditPreview.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        btnEditFoto.setOnClickListener {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    requireContext(), android.Manifest.permission.CAMERA)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.CAMERA), 101)
            } else {
                bukaKamera()
            }
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Semua ${group.totalStok} ${group.satuan} - ${group.nama}")
            .setMessage("Perubahan detail dan foto akan diterapkan ke semua unit dalam grup ini.")
            .setView(dialogView)
            .setPositiveButton("Simpan Semua") { _, _ ->
                val ctx = context ?: return@setPositiveButton
                val newNama   = etNama.text.toString().trim()
                val newSatuan = spSatuan.selectedItem.toString()
                val newMerk   = etMerk.text.toString().trim()

                val ids = org.json.JSONArray()
                group.units.forEach { ids.put(it.id) }

                val params = JSONObject().apply {
                    put("ids", ids)
                    put("barang_nama", newNama)
                    put("jenis_barang", "Barang Habis Pakai")
                    put("satuan", newSatuan)
                    put("merk", newMerk)
                    put("barang_harga", 0)
                    if (tempFotoBase64.isNotEmpty()) put("foto", tempFotoBase64)
                }

                val request = JsonObjectRequest(Request.Method.POST,
                    "${VolleyConfig.URL_CRUD_BARANG}?action=update_group", params,
                    {
                        if (!isAdded) return@JsonObjectRequest
                        Toast.makeText(ctx, "Berhasil memperbarui ${group.totalStok} unit", Toast.LENGTH_SHORT).show()
                        loadData()
                    },
                    { if (isAdded) Toast.makeText(ctx, "Gagal update group", Toast.LENGTH_SHORT).show() })
                request.setShouldCache(false)
                Volley.newRequestQueue(ctx).add(request)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateBarang(id: Int, kode: String, nama: String, jenis: String, satuan: String, merk: String, stok: Int, foto: String) {
        val ctx = context ?: return
        val params = JSONObject().apply {
            put("barang_id", id); put("barang_kode", kode); put("barang_nama", nama)
            put("jenis_barang", jenis); put("satuan", satuan); put("merk", merk)
            put("barang_harga", 0); put("barang_stok", stok)
            if (foto.isNotEmpty()) put("foto", foto)
        }
        val request = JsonObjectRequest(Request.Method.POST,
            "${VolleyConfig.URL_CRUD_BARANG}?action=update", params,
            { if (isAdded) loadData() },
            { if (isAdded) Toast.makeText(ctx, "Gagal update", Toast.LENGTH_SHORT).show() })
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun confirmDeleteUnit(unit: ModelBarang) {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Hapus Unit")
            .setMessage("Hapus unit ${unit.kode} (${unit.nama})?")
            .setPositiveButton("Hapus") { _, _ ->
                val params = JSONObject().apply { put("barang_id", unit.id) }
                val request = JsonObjectRequest(Request.Method.POST,
                    "${VolleyConfig.URL_CRUD_BARANG}?action=delete", params,
                    { if (isAdded) loadData() },
                    { if (isAdded) Toast.makeText(ctx, "Gagal hapus", Toast.LENGTH_SHORT).show() })
                Volley.newRequestQueue(ctx).add(request)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDeleteGroup(group: ModelBarangGroup) {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Hapus Semua Unit")
            .setMessage("Hapus semua ${group.totalStok} ${group.satuan} ${group.nama}?\nSemua kode unik akan dihapus permanen.")
            .setPositiveButton("Hapus Semua") { _, _ ->
                var deletedCount = 0
                group.units.forEach { unit ->
                    val params = JSONObject().apply { put("barang_id", unit.id) }
                    val request = JsonObjectRequest(Request.Method.POST,
                        "${VolleyConfig.URL_CRUD_BARANG}?action=delete", params,
                        {
                            deletedCount++
                            if (deletedCount == group.units.size && isAdded) {
                                Toast.makeText(ctx, "${group.units.size} unit ${group.nama} berhasil dihapus", Toast.LENGTH_SHORT).show()
                                loadData()
                            }
                        },
                        { if (isAdded) Toast.makeText(ctx, "Gagal hapus unit", Toast.LENGTH_SHORT).show() })
                    Volley.newRequestQueue(ctx).add(request)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun bukaKamera() {
        val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        try { startActivityForResult(intent, 102) }
        catch (e: Exception) { Toast.makeText(requireContext(), "Gagal buka kamera", Toast.LENGTH_SHORT).show() }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 102 && resultCode == android.app.Activity.RESULT_OK) {
            val bmp = data?.extras?.get("data") as? android.graphics.Bitmap
            if (bmp != null) {
                tempFotoBase64 = bitmapToBase64(bmp)
                if (::tempPreviewImage.isInitialized) tempPreviewImage.setImageBitmap(bmp)
                Toast.makeText(requireContext(), "Foto baru dipilih", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bitmapToBase64(bitmap: android.graphics.Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, stream)
        return android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.DEFAULT)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty()
            && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            bukaKamera()
        }
    }

    private fun loadData() {
        val ctx = context ?: return
        val request = JsonObjectRequest(Request.Method.GET, VolleyConfig.URL_CRUD_BARANG, null,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                try {
                    val dataArray = response.getJSONArray("data")
                    val flatList  = mutableListOf<ModelBarang>()
                    for (i in 0 until dataArray.length()) {
                        val item = dataArray.getJSONObject(i)
                        val foto = if (item.isNull("foto")) "" else
                            item.optString("foto", "").let { if (it == "null") "" else it }
                        flatList.add(ModelBarang(
                            id = item.getInt("barang_id"),
                            kode = item.getString("barang_kode"),
                            nama = item.getString("barang_nama"),
                            stok = item.getInt("barang_stok"),
                            harga = item.optDouble("barang_harga", 0.0),
                            foto = foto,
                            jenisBarang = item.optString("jenis_barang", "Barang Kembali"),
                            satuan = item.optString("satuan", "Unit"),
                            merk = item.optString("merk", "")
                        ))
                    }
                    val grouped = flatList
                        .groupBy { it.nama }
                        .map { (nama, units) ->
                            val first = units.first()
                            ModelBarangGroup(nama, first.jenisBarang, first.satuan, first.merk, first.foto, units)
                        }
                        .sortedBy { it.nama }

                    currentGroups = grouped
                    adapter.updateData(grouped)
                    dbHelper.simpanCacheBarang(flatList)
                } catch (e: JSONException) { e.printStackTrace() }
            },
            {
                if (!isAdded) return@JsonObjectRequest
                val localData = dbHelper.ambilCacheBarang()
                if (localData.isNotEmpty()) {
                    val grouped = localData
                        .groupBy { it.nama }
                        .map { (nama, units) ->
                            val first = units.first()
                            ModelBarangGroup(nama, first.jenisBarang, first.satuan, first.merk, first.foto, units)
                        }
                        .sortedBy { it.nama }
                    adapter.updateData(grouped)
                    Toast.makeText(ctx, "Mode Offline: Data dimuat dari lokal", Toast.LENGTH_SHORT).show()
                }
            })
        request.setShouldCache(false)
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun showBarangMasukDialog() {
        val ctx = context ?: return
        if (currentGroups.isEmpty()) {
            Toast.makeText(ctx, "Belum ada data barang. Tambah barang baru terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        val dialogView = LayoutInflater.from(ctx).inflate(R.layout.dialog_barang_masuk, null)
        val spBarang = dialogView.findViewById<Spinner>(R.id.spRestokBarang)
        val etJumlah = dialogView.findViewById<EditText>(R.id.etRestokJumlah)
        val etKet = dialogView.findViewById<EditText>(R.id.etRestokKeterangan)

        val names = currentGroups.map { "${it.nama} (Stok: ${it.totalStok} ${it.satuan})" }
        val spAdapter = ArrayAdapter(ctx, R.layout.item_spinner_clean, names)
        spAdapter.setDropDownViewResource(R.layout.item_spinner_clean)
        spBarang.adapter = spAdapter

        AlertDialog.Builder(ctx)
            .setTitle("Barang Masuk (Tambah Stok)")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val selectedGroup = currentGroups[spBarang.selectedItemPosition]
                val jumlah = etJumlah.text.toString().trim().toIntOrNull() ?: 0
                val ket = etKet.text.toString().trim()
                if (jumlah <= 0) {
                    Toast.makeText(ctx, "Jumlah masuk harus lebih dari 0!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val params = JSONObject().apply {
                    put("barang_nama", selectedGroup.nama)
                    put("jumlah", jumlah)
                    put("keterangan", ket)
                }
                val req = JsonObjectRequest(Request.Method.POST,
                    "${VolleyConfig.URL_CRUD_BARANG}?action=restok", params,
                    { res ->
                        if (!isAdded) return@JsonObjectRequest
                        Toast.makeText(ctx, res.optString("message", "Stok ditambahkan"), Toast.LENGTH_LONG).show()
                        loadData()
                    },
                    { if (isAdded) Toast.makeText(ctx, "Gagal menambah stok", Toast.LENGTH_SHORT).show() })
                req.setShouldCache(false)
                Volley.newRequestQueue(ctx).add(req)
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
