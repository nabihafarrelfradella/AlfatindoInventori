package com.example.tes

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import org.json.JSONException
import org.json.JSONObject
import java.util.*

class FragmentTask : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TaskAdapter
    private var listBarang = ArrayList<ModelSpinnerBarang>()
    private var listTeknisi = ArrayList<ModelSpinnerTeknisi>()
    private var fullTaskList = listOf<ModelTask>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_task, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.rvTask)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = TaskAdapter(
            listTask = emptyList(),
            enableMenu = true,
            onItemClick = { showDetailDialog(it) },
            onItemEdit = { showEditDialog(it) },
            onItemDelete = { confirmDelete(it) }
        )
        recyclerView.adapter = adapter

        val rgFilter = view.findViewById<RadioGroup>(R.id.rgFilterStatus)
        rgFilter?.check(R.id.rbPending)
        rgFilter?.setOnCheckedChangeListener { _, checkedId ->
            filterData(checkedId)
        }

        view.findViewById<FloatingActionButton>(R.id.fabTambahTask).setOnClickListener {
            startActivity(Intent(requireContext(), StaffGudangActivity::class.java))
        }

        loadSpinnerData()
    }

    private fun filterData(checkedId: Int) {
        val filtered = when (checkedId) {
            R.id.rbPending -> fullTaskList.filter {
                val st = it.status.trim().lowercase()
                st.contains("pending") || st.contains("menunggu")
            }
            R.id.rbSuccess -> fullTaskList.filter { it.status.trim().lowercase().contains("success") || it.status.trim().lowercase().contains("selesai") }
            else -> fullTaskList
        }
        adapter.updateData(filtered)
    }

    override fun onResume() {
        super.onResume()
        loadSpinnerData() // Refresh everything on resume
    }

    fun refreshData() {
        loadSpinnerData()
    }

    private fun loadSpinnerData() {
        val ctx = context ?: return
        val request = JsonObjectRequest(Request.Method.GET, VolleyConfig.URL_SPINNER_DATA, null,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                try {
                    if (response.getString("status") == "success") {
                        val jBarang = response.getJSONArray("barang")
                        listBarang.clear()
                        for (i in 0 until jBarang.length()) {
                            val b = jBarang.getJSONObject(i)
                            listBarang.add(ModelSpinnerBarang(b.getInt("barang_id"), b.getString("barang_kode"), b.getString("barang_nama"), b.getInt("barang_stok")))
                        }
                        val jTeknisi = response.getJSONArray("teknisi")
                        listTeknisi.clear()
                        for (i in 0 until jTeknisi.length()) {
                            val t = jTeknisi.getJSONObject(i)
                            listTeknisi.add(ModelSpinnerTeknisi(t.getInt("teknisi_id"), t.getString("teknisi_nama")))
                        }
                        if (isAdded) loadData()
                    }
                } catch (e: JSONException) { Log.e("FragmentTask", "Error parsing spinner data", e) }
            }, null)
        request.setShouldCache(false)
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun loadData() {
        val ctx = context ?: return
        val url = VolleyConfig.URL_AMBIL_TASK
        val request = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                try {
                    if (response.getString("status") == "success") {
                        val dataArray = response.getJSONArray("data")
                        val newList = mutableListOf<ModelTask>()
                        for (i in 0 until dataArray.length()) {
                            val item = dataArray.getJSONObject(i)
                            val itemsList = mutableListOf<TaskItem>()
                            val itemsArray = item.optJSONArray("items")
                            if (itemsArray != null) {
                                for (j in 0 until itemsArray.length()) {
                                    val itm = itemsArray.getJSONObject(j)
                                    val bId = itm.getInt("barang_id")
                                    var nama = when {
                                        !itm.isNull("barang_nama") -> itm.optString("barang_nama")
                                        !itm.isNull("nama_barang") -> itm.optString("nama_barang")
                                        !itm.isNull("nama") -> itm.optString("nama")
                                        else -> ""
                                    }.let { if (it == "null") "" else it }
                                    
                                    val match = listBarang.find { it.id == bId }
                                    if (nama.isEmpty() || nama.lowercase() == "barang") {
                                        nama = match?.nama ?: "Barang"
                                    }
                                    
                                    itemsList.add(TaskItem(bId, nama, itm.optString("barang_kode", ""), itm.getInt("jumlah")))
                                }
                            }
                            
                            val qrCodeVal = if (item.isNull("qr_code_verified")) "" else item.optString("qr_code_verified", "").let { if (it == "null") "" else it }
                            val fotoVal = if (item.isNull("foto_bukti")) "" else item.optString("foto_bukti", "").let { if (it == "null") "" else it }

                            newList.add(ModelTask(
                                item.getInt("task_id"), 
                                item.getString("judul_task"), 
                                itemsList.firstOrNull()?.barangNama ?: "Barang", 
                                itemsList.sumOf { it.jumlah },
                                item.getString("teknisi_nama"), 
                                item.getString("deadline_tanggal"), 
                                item.getString("deadline_jam"), 
                                item.getString("status"),
                                item.optDouble("latitude", 0.0), 
                                item.optDouble("longitude", 0.0), 
                                itemsList.firstOrNull()?.barangId ?: 0, 
                                item.optInt("teknisi_id", 0),
                                qrCodeVal, 
                                fotoVal, 
                                itemsList
                            ))
                        }
                        fullTaskList = newList
                        val rgFilter = view?.findViewById<RadioGroup>(R.id.rgFilterStatus)
                        filterData(rgFilter?.checkedRadioButtonId ?: R.id.rbPending)
                    }
                } catch (e: JSONException) { Log.e("FragmentTask", "Error parsing task data", e) }
            }, null)
        request.setShouldCache(false)
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun showDetailDialog(task: ModelTask) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_task_detail, null)
        dialogView.findViewById<TextView>(R.id.tvDetailJudul).text = task.judul
        dialogView.findViewById<TextView>(R.id.tvDetailTeknisi).text = task.namaTeknisi
        dialogView.findViewById<TextView>(R.id.tvDetailTanggal).text = task.tanggal
        dialogView.findViewById<TextView>(R.id.tvDetailJam).text = task.jam
        val tvStatus = dialogView.findViewById<TextView>(R.id.tvDetailStatus)
        
        val statusClean = task.status.trim().lowercase()
        val isPending = statusClean.contains("pending")
        val isMenunggu = statusClean.contains("menunggu")
        tvStatus.text = when {
            isMenunggu -> "Menunggu Konfirmasi"
            isPending -> "Pending"
            else -> "Selesai"
        }
        tvStatus.setCompoundDrawablesWithIntrinsicBounds(
            if (isPending || isMenunggu) R.drawable.ic_pending_small else R.drawable.ic_check_small,
            0, 0, 0
        )
        tvStatus.compoundDrawablePadding = 6
        
        val tvLabelQR = dialogView.findViewById<TextView>(R.id.tvLabelQR)
        val tvDetailQR = dialogView.findViewById<TextView>(R.id.tvDetailQR)
        val ivDetailFoto = dialogView.findViewById<ImageView>(R.id.ivDetailFoto)
        val tvLabelFoto = dialogView.findViewById<TextView>(R.id.tvLabelFoto)
        val tvNoFoto = dialogView.findViewById<TextView>(R.id.tvNoFoto)
        val ivQRCodeImage = dialogView.findViewById<ImageView>(R.id.ivQRCodeImage)

        tvLabelQR.visibility = View.GONE
        tvDetailQR.visibility = View.GONE
        ivQRCodeImage?.visibility = View.GONE

        val isSelesai = statusClean.contains("success") || statusClean.contains("selesai")
        val rawFoto = task.fotoUrl ?: ""
        if (isSelesai) {
            tvLabelFoto.visibility = View.VISIBLE
            if (rawFoto.isNotEmpty() && rawFoto != "null") {
                val filename = if (rawFoto.startsWith("uploads/")) rawFoto.substring(8) else rawFoto
                val fotoUrl = VolleyConfig.URL_FOTO_BUKTI + filename
                Glide.with(this)
                    .load(fotoUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivDetailFoto)
                ivDetailFoto.visibility = View.VISIBLE
                tvNoFoto?.visibility = View.GONE
            } else {
                ivDetailFoto.visibility = View.GONE
                tvNoFoto?.visibility = View.VISIBLE
            }
        } else {
            tvLabelFoto.visibility = View.GONE
            ivDetailFoto.visibility = View.GONE
            tvNoFoto?.visibility = View.GONE
        }
        
        val rv = dialogView.findViewById<RecyclerView>(R.id.rvDetailItems)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(p0: ViewGroup, p1: Int) = object : RecyclerView.ViewHolder(LayoutInflater.from(p0.context).inflate(R.layout.item_detail_barang, p0, false)) {}
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, p: Int) {
                val item = task.items[p]
                val barangMatch = listBarang.find { it.id == item.barangId }
                val baseName = if (barangMatch != null) barangMatch.nama else item.barangNama
                val kode = if (item.barangKode.isNotBlank()) item.barangKode else (barangMatch?.kode ?: "")
                val displayName = if (kode.isNotBlank()) "$baseName ($kode)" else baseName

                h.itemView.findViewById<TextView>(R.id.tvItemNama).text = displayName
                h.itemView.findViewById<TextView>(R.id.tvItemJumlah).text = String.format(Locale.getDefault(), "x%d", item.jumlah)
            }
            override fun getItemCount() = task.items.size
        }
        val builder = AlertDialog.Builder(requireContext()).setView(dialogView)
        if (!isSelesai) {
            builder.setNeutralButton("Edit Task") { _, _ ->
                showEditDialog(task)
            }
        }
        builder.setPositiveButton("Tutup", null)
        builder.show()
    }

    private fun konfirmasiBarangKembali(taskId: Int) {
        val ctx = context ?: return
        val params = JSONObject().apply { put("task_id", taskId) }
        val request = JsonObjectRequest(Request.Method.POST, VolleyConfig.URL_KONFIRMASI_KEMBALI, params,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                val msg = response.optString("message", "Barang kembali dikonfirmasi")
                Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                loadSpinnerData()
            },
            { error ->
                if (!isAdded) return@JsonObjectRequest
                Toast.makeText(ctx, "Gagal konfirmasi: ${error.message}", Toast.LENGTH_SHORT).show()
            })
        request.setShouldCache(false)
        Volley.newRequestQueue(ctx).add(request)
    }



    private fun showEditDialog(task: ModelTask) {
        val ctx = context ?: return
        val statusClean = task.status.trim().lowercase()
        if (statusClean.contains("success") || statusClean.contains("selesai")) {
            Toast.makeText(ctx, "Task yang sudah selesai tidak dapat diedit", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = LayoutInflater.from(ctx).inflate(R.layout.dialog_edit_task_full, null)
        val etJudul = dialogView.findViewById<EditText>(R.id.etEditJudul)
        val llEditBarangList = dialogView.findViewById<LinearLayout>(R.id.llEditBarangList)
        val btnEditTambahBarang = dialogView.findViewById<Button>(R.id.btnEditTambahBarang)
        val spTeknisi = dialogView.findViewById<Spinner>(R.id.spEditTeknisi)
        val tvTanggal = dialogView.findViewById<TextView>(R.id.tvTanggalTerpilih)
        val tvJam = dialogView.findViewById<TextView>(R.id.tvJamTerpilih)

        var selTId = task.teknisiId
        var selTgl = task.tanggal
        var selJam = task.jam
        val originalIds = task.items.map { it.barangId }.toSet()
        val editedItems = task.items.toMutableList()

        fun renderEditItems() {
            llEditBarangList.removeAllViews()
            if (editedItems.isEmpty()) {
                val tvEmpty = TextView(ctx).apply {
                    text = "Belum ada barang dipilih"
                    textSize = 12f
                    setTextColor(android.graphics.Color.parseColor("#6B7280"))
                    setPadding(4, 6, 4, 6)
                }
                llEditBarangList.addView(tvEmpty)
                return
            }
            editedItems.forEachIndexed { idx, itm ->
                val row = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(8, 6, 8, 6)
                    setBackgroundColor(android.graphics.Color.parseColor("#F3F4F6"))
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.bottomMargin = 6
                    layoutParams = lp
                }
                val match = listBarang.find { it.id == itm.barangId }
                val baseName = match?.nama ?: itm.barangNama
                val kode = if (itm.barangKode.isNotBlank()) itm.barangKode else (match?.kode ?: "")
                val tvName = TextView(ctx).apply {
                    text = if (kode.isNotBlank()) "$baseName ($kode)" else baseName
                    textSize = 12f
                    setTextColor(android.graphics.Color.parseColor("#111827"))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                val btnHapus = TextView(ctx).apply {
                    text = "Hapus"
                    textSize = 12f
                    setTextColor(android.graphics.Color.parseColor("#DC2626"))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setPadding(12, 4, 4, 4)
                    setOnClickListener {
                        editedItems.removeAt(idx)
                        renderEditItems()
                    }
                }
                row.addView(tvName)
                row.addView(btnHapus)
                llEditBarangList.addView(row)
            }
        }
        renderEditItems()

        btnEditTambahBarang.setOnClickListener {
            val selectedIds = editedItems.map { it.barangId }.toSet()
            val available = listBarang.filter { b ->
                (b.stok > 0 || b.id in originalIds) && b.id !in selectedIds
            }
            if (available.isEmpty()) {
                Toast.makeText(ctx, "Tidak ada unit barang tersedia untuk ditambahkan", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val labels = available.map { "${it.nama} (${it.kode})" }.toTypedArray()
            AlertDialog.Builder(ctx)
                .setTitle("Pilih Unit Barang")
                .setItems(labels) { _, which ->
                    val chosen = available[which]
                    editedItems.add(TaskItem(chosen.id, chosen.nama, chosen.kode, 1))
                    renderEditItems()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        etJudul.setText(task.judul)
        tvTanggal.text = String.format(Locale.getDefault(), "Tanggal: %s", selTgl)
        tvJam.text = String.format(Locale.getDefault(), "Jam: %s", selJam)

        val listNamaTeknisi = listTeknisi.map { it.nama }
        val spAdapter = ArrayAdapter(ctx, R.layout.item_spinner_clean, listNamaTeknisi)
        spAdapter.setDropDownViewResource(R.layout.item_spinner_clean)
        spTeknisi.adapter = spAdapter
        
        val currentTeknisiIndex = listTeknisi.indexOfFirst { it.id == task.teknisiId }
        if (currentTeknisiIndex != -1) spTeknisi.setSelection(currentTeknisiIndex)

        spTeknisi.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                if (p2 in listTeknisi.indices) selTId = listTeknisi[p2].id
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        dialogView.findViewById<Button>(R.id.btnEditTanggal).setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(ctx, { _, y, m, d ->
                selTgl = String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d)
                tvTanggal.text = String.format(Locale.getDefault(), "Tanggal: %s", selTgl)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        dialogView.findViewById<Button>(R.id.btnEditJam).setOnClickListener {
            val c = Calendar.getInstance()
            TimePickerDialog(ctx, { _, h, min ->
                selJam = String.format(Locale.getDefault(), "%02d:%02d:00", h, min)
                tvJam.text = String.format(Locale.getDefault(), "Jam: %s", selJam)
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }

        AlertDialog.Builder(ctx)
            .setTitle("Edit Task")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val newJudul = etJudul.text.toString().trim()
                if (newJudul.isEmpty()) {
                    Toast.makeText(ctx, "Judul task tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (editedItems.isEmpty()) {
                    Toast.makeText(ctx, "Minimal pilih 1 barang untuk task ini", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                updateTask(task.id, newJudul, selTId, selTgl, selJam, editedItems)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateTask(id: Int, judul: String, tId: Int, tgl: String, jam: String, items: List<TaskItem>) {
        val itemsArr = org.json.JSONArray()
        items.forEach { itm ->
            itemsArr.put(JSONObject().apply {
                put("barang_id", itm.barangId)
                put("jumlah", itm.jumlah)
            })
        }
        val params = JSONObject().apply {
            put("task_id", id)
            put("judul_task", judul)
            put("teknisi_id", tId)
            put("deadline_tanggal", tgl)
            put("deadline_jam", jam)
            put("items", itemsArr)
        }
        val ctx = context ?: return
        val request = JsonObjectRequest(Request.Method.POST, "${VolleyConfig.URL_AMBIL_TASK}?action=update", params,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                val status = response.optString("status")
                val message = response.optString("message", "Update Berhasil")
                Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
                if (status == "success") {
                    loadSpinnerData()
                }
            }, { error ->
                if (!isAdded) return@JsonObjectRequest
                Toast.makeText(ctx, "Gagal Update: ${error.message}", Toast.LENGTH_SHORT).show()
            })
        request.setShouldCache(false)
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun confirmDelete(task: ModelTask) {
        AlertDialog.Builder(requireContext())
            .setMessage("Hapus task ${task.judul}?")
            .setPositiveButton("HAPUS") { _, _ ->
                // URL ini memicu kondisi if ($_GET['action'] == 'delete') di PHP Anda
                val url = "${VolleyConfig.URL_AMBIL_TASK}?action=delete"

                // Membuat JSON body untuk dikirim ke PHP
                val params = JSONObject()
                try {
                    params.put("task_id", task.id)
                } catch (e: JSONException) {
                    e.printStackTrace()
                }

                val request = JsonObjectRequest(Request.Method.POST, url, params,
                    { response ->
                        val status = response.optString("status")
                        val message = response.optString("message", "Berhasil dihapus")

                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()

                        if (status == "success") {
                            // Memanggil ulang data agar UI terupdate (menghilangkan task yang dihapus)
                            loadSpinnerData()
                        }
                    },
                    { error ->
                        Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                    })

                request.setShouldCache(false)
                Volley.newRequestQueue(requireContext()).add(request)
            }
            .setNegativeButton("BATAL", null)
            .show()
    }
}
