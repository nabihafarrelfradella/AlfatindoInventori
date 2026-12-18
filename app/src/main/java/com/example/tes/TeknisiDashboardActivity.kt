package com.example.tes

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONException

class TeknisiDashboardActivity : BaseActivity() {

    private lateinit var session: SessionManager
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TaskAdapter

    private lateinit var tvTitle: TextView

    private var listBarang = ArrayList<ModelSpinnerBarang>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teknisi_dashboard)

        session = SessionManager(this)

        val tvNamaTeknisi = findViewById<TextView>(R.id.tvNamaTeknisi)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        recyclerView = findViewById(R.id.rvTaskTeknisi)
        tvTitle = findViewById(R.id.tvTeknisiTitle)

        tvNamaTeknisi.text = "Selamat Datang, ${session.getNama()}"
        tvTitle.text = "Daftar Tugas Anda"

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TaskAdapter(
            listTask = emptyList(),
            enableMenu = false,
            onItemClick = { task ->
                val intent = Intent(this, TeknisiActivity::class.java)
                intent.putExtra("task_id", task.id)
                intent.putExtra("task_judul", task.judul)
                intent.putExtra("task_lat", task.lat)
                intent.putExtra("task_lng", task.lng)
                intent.putExtra("task_deadline", "${task.tanggal} ${task.jam}")
                intent.putExtra("task_teknisi", task.namaTeknisi)
                intent.putExtra("task_qrcode", task.qrCode)
                intent.putExtra("task_foto", task.fotoUrl)

                val isPending = task.status.trim().lowercase().contains("pending")
                intent.putExtra("is_readonly", !isPending)

                val formattedItems = ArrayList(task.items.map { item ->
                    val nama = if (item.barangNama.trim().isEmpty()) "Barang #${item.barangId}" else item.barangNama
                    if (item.barangKode.isNotBlank()) {
                        "• $nama (${item.barangKode}) - ${item.jumlah}"
                    } else {
                        "• $nama - ${item.jumlah}"
                    }
                })

                intent.putStringArrayListExtra("items", formattedItems)
                startActivity(intent)
            }
        )
        recyclerView.adapter = adapter

        btnLogout.setOnClickListener {
            session.hapusSesi()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        loadSpinnerData()
    }

    private fun loadSpinnerData() {
        val request = JsonObjectRequest(Request.Method.GET, VolleyConfig.URL_SPINNER_DATA, null,
            { response ->
                try {
                    if (response.getString("status") == "success") {
                        val jBarang = response.getJSONArray("barang")
                        listBarang.clear()
                        for (i in 0 until jBarang.length()) {
                            val b = jBarang.getJSONObject(i)
                            listBarang.add(ModelSpinnerBarang(
                                b.getInt("barang_id"),
                                b.getString("barang_kode"),
                                b.getString("barang_nama"),
                                b.getInt("barang_stok")
                            ))
                        }
                    }
                } catch (e: JSONException) {
                    Log.e("TeknisiDashboard", "Error parsing spinner data", e)
                }
                loadMyTasks()
            }, {
                Log.e("TeknisiDashboard", "Gagal muat spinner data")
                loadMyTasks()
            })
        request.setShouldCache(false)
        Volley.newRequestQueue(this).add(request)
    }

    private fun loadMyTasks() {
        val teknisiId = session.getUserId()
        val url = "${VolleyConfig.URL_AMBIL_TASK}?teknisi_id=$teknisiId"

        val request = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                try {
                    val status = response.getString("status")
                    if (status == "success") {
                        val dataArray = response.getJSONArray("data")
                        val newList = mutableListOf<ModelTask>()

                        for (i in 0 until dataArray.length()) {
                            val item = dataArray.getJSONObject(i)
                            val itemsArray = item.optJSONArray("items")
                            val itemsList = mutableListOf<TaskItem>()

                            if (itemsArray != null) {
                                for (j in 0 until itemsArray.length()) {
                                    val bObj = itemsArray.getJSONObject(j)
                                    val bId = when {
                                        bObj.has("barang_id") -> bObj.optInt("barang_id")
                                        bObj.has("id") -> bObj.optInt("id")
                                        else -> 0
                                    }

                                    var nama = when {
                                        !bObj.isNull("barang_nama") -> bObj.optString("barang_nama")
                                        !bObj.isNull("nama_barang") -> bObj.optString("nama_barang")
                                        !bObj.isNull("nama") -> bObj.optString("nama")
                                        else -> ""
                                    }.let { if (it == "null") "" else it }.trim()

                                    val match = if (bId != 0) listBarang.find { it.id == bId } else null
                                    if (nama.isEmpty() && match != null) {
                                        nama = match.nama.trim()
                                    }

                                    if (nama.isEmpty()) {
                                        nama = if (bId != 0) "Barang #$bId" else "Barang"
                                    }

                                    val kode = bObj.optString("barang_kode", "").let {
                                        if (it.isBlank() || it == "null") (match?.kode ?: "") else it
                                    }

                                    itemsList.add(TaskItem(bId, nama, kode, bObj.optInt("jumlah", 1)))
                                }
                            }

                            val namaBarangRingkas = if (itemsList.isNotEmpty()) {
                                val n = itemsList[0].barangNama
                                if (itemsList.size > 1) "$n + ${itemsList.size - 1} item lain" else n
                            } else {
                                "Tidak ada barang"
                            }

                            newList.add(ModelTask(
                                id = item.getInt("task_id"),
                                judul = item.getString("judul_task"),
                                namaBarang = namaBarangRingkas,
                                jumlah = if (itemsList.isNotEmpty()) itemsList[0].jumlah else 0,
                                namaTeknisi = item.getString("teknisi_nama"),
                                tanggal = item.getString("deadline_tanggal"),
                                jam = item.getString("deadline_jam"),
                                status = item.getString("status"),
                                lat = item.optDouble("latitude", 0.0),
                                lng = item.optDouble("longitude", 0.0),
                                barangId = item.optInt("barang_id", 0),
                                teknisiId = item.optInt("teknisi_id", 0),
                                qrCode = item.optString("qr_code_verified"),
                                fotoUrl = item.optString("foto_bukti"),
                                items = itemsList
                            ))
                        }
                        adapter.updateData(newList)
                    }
                } catch (e: JSONException) {
                    Log.e("TeknisiDashboard", "Error parsing tasks", e)
                }
            },
            { error ->
                if (!isFinishing) Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            })
        request.setShouldCache(false)
        Volley.newRequestQueue(this).add(request)
    }

    override fun onResume() {
        super.onResume()
        loadSpinnerData()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menuRefresh -> {
                loadSpinnerData()
                true
            }
            R.id.menuLogout -> {
                session.hapusSesi()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}