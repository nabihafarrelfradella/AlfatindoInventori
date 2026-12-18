package com.example.tes

import android.Manifest
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.preference.PreferenceManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.*

class StaffGudangActivity : BaseActivity() {

    private lateinit var mapInput: MapView
    private lateinit var tvKoordinatTerpilih: TextView
    private var listBarang = ArrayList<ModelSpinnerBarang>() 
    private var listTeknisi = ArrayList<ModelSpinnerTeknisi>()
    private var selectedPoint: GeoPoint = GeoPoint(-7.946654, 112.615612)
    private lateinit var marker: Marker

    private val itemsList = mutableListOf<TaskItem>() 
    private lateinit var rvItemList: RecyclerView
    private var selectedTeknisiId: Int = 0
    private lateinit var spTeknisi: Spinner
    private var stringTanggalTerpilih: String = ""
    private var stringJamTerpilih: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this))
        Configuration.getInstance().userAgentValue = "AlfatindoInventori/1.0 ($packageName)"
        setContentView(R.layout.activity_staff_gudang)

        val etJudul = findViewById<EditText>(R.id.etJudulTask)
        val btnTanggal = findViewById<Button>(R.id.btnPilihTanggal)
        val btnJam = findViewById<Button>(R.id.btnPilihJam)
        val btnKirim = findViewById<Button>(R.id.btnKirimTask)
        val btnTambahItem = findViewById<Button>(R.id.btnTambahItem)

        // Default jadwal pengerjaan = hari ini (bisa diubah jika perlu)
        val now = Calendar.getInstance()
        stringTanggalTerpilih = String.format(Locale.getDefault(), "%04d-%02d-%02d", now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
        stringJamTerpilih = String.format(Locale.getDefault(), "%02d:%02d:00", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        btnTanggal.text = stringTanggalTerpilih
        btnJam.text = stringJamTerpilih.substring(0, 5)
        rvItemList = findViewById(R.id.rvItemList)
        spTeknisi = findViewById(R.id.spTeknisi)
        mapInput = findViewById(R.id.mapInput)
        tvKoordinatTerpilih = findViewById(R.id.tvKoordinatTerpilih)
        val etCariLokasi = findViewById<EditText>(R.id.etCariLokasi)
        val btnCariLokasi = findViewById<Button>(R.id.btnCariLokasi)

        btnCariLokasi.setOnClickListener {
            val q = etCariLokasi.text.toString().trim()
            if (q.isEmpty()) {
                Toast.makeText(this, "Masukkan nama wilayah atau tempel link Google Maps", Toast.LENGTH_SHORT).show()
            } else {
                cariAtauParseLokasi(q)
            }
        }
        etCariLokasi.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                val q = etCariLokasi.text.toString().trim()
                if (q.isNotEmpty()) cariAtauParseLokasi(q)
                true
            } else false
        }

        rvItemList.layoutManager = LinearLayoutManager(this)
        refreshItemList()

        val arcGisStreet = object : org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase(
            "ArcGISWorldStreet", 0, 19, 256, ".jpg",
            arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/")
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex)
                val x = org.osmdroid.util.MapTileIndex.getX(pMapTileIndex)
                val y = org.osmdroid.util.MapTileIndex.getY(pMapTileIndex)
                return "$baseUrl$z/$y/$x"
            }
        }
        mapInput.setTileSource(arcGisStreet)
        mapInput.setMultiTouchControls(true)
        mapInput.controller.setZoom(15.0)
        mapInput.controller.setCenter(selectedPoint)

        marker = Marker(mapInput)
        marker.position = selectedPoint
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marker.title = "Lokasi Tugas"
        mapInput.overlays.add(marker)

        mapInput.addMapListener(object : org.osmdroid.events.MapListener {
            override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                val center = mapInput.mapCenter
                selectedPoint = GeoPoint(center.latitude, center.longitude)
                marker.position = selectedPoint
                tvKoordinatTerpilih.text = String.format(Locale.US, "Koordinat: %.5f, %.5f", center.latitude, center.longitude)
                return false
            }
            override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                val center = mapInput.mapCenter
                selectedPoint = GeoPoint(center.latitude, center.longitude)
                marker.position = selectedPoint
                tvKoordinatTerpilih.text = String.format(Locale.US, "Koordinat: %.5f, %.5f", center.latitude, center.longitude)
                return false
            }
        })

        findViewById<ImageButton>(R.id.btnGpsLocation)?.setOnClickListener { ambilLokasiGps() }

        btnTambahItem.setOnClickListener { showAddItemDialog() }

        btnTanggal.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                stringTanggalTerpilih = String.format("%04d-%02d-%02d", y, m + 1, d)
                btnTanggal.text = "Tgl: $stringTanggalTerpilih"
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnJam.setOnClickListener {
            val c = Calendar.getInstance()
            TimePickerDialog(this, { _, h, min ->
                stringJamTerpilih = String.format("%02d:%02d:00", h, min)
                btnJam.text = "Jam: $stringJamTerpilih"
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }

        btnKirim.setOnClickListener {
            val judul = etJudul.text.toString().trim()
            if (judul.isEmpty() || itemsList.isEmpty() || selectedTeknisiId == 0 || stringTanggalTerpilih.isEmpty()) {
                Toast.makeText(this, "Mohon lengkapi semua data form!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            kirimTask(judul, selectedPoint)
        }

        muatDataFormDariServer()
    }

    private fun pindahPetaKe(lat: Double, lng: Double, label: String) {
        val pt = GeoPoint(lat, lng)
        selectedPoint = pt
        marker.position = pt
        mapInput.controller.setZoom(17.0)
        mapInput.controller.animateTo(pt)
        mapInput.invalidate()
        tvKoordinatTerpilih.text = String.format(Locale.US, "Koordinat: %.5f, %.5f", lat, lng)
        Toast.makeText(this, "Lokasi ditemukan: $label", Toast.LENGTH_SHORT).show()
    }

    private fun extractCoordsFromText(text: String): Pair<Double, Double>? {
        val patterns = listOf(
            Regex("""!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)"""),
            Regex("""@(-?\d+\.\d+),(-?\d+\.\d+)"""),
            Regex("""[?&](?:q|ll|query|center)=(-?\d+\.\d+)(?:,|%2C|\s)+(-?\d+\.\d+)"""),
            Regex("""/search/(-?\d+\.\d+),\s*\+?(-?\d+\.\d+)"""),
            Regex("""^\s*(-?\d+\.\d+)\s*[,\s]\s*(-?\d+\.\d+)\s*$""")
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) {
                val lat = m.groupValues[1].toDoubleOrNull()
                val lng = m.groupValues[2].toDoubleOrNull()
                if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                    return Pair(lat, lng)
                }
            }
        }
        return null
    }

    private fun resolveRedirectUrl(startUrl: String): Pair<String, String> {
        var currentUrl = startUrl
        var bodySnippet = ""
        for (i in 0 until 6) {
            val conn = (java.net.URL(currentUrl).openConnection() as java.net.HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            }
            val code = conn.responseCode
            val loc = conn.getHeaderField("Location")
            if (code in 300..399 && !loc.isNullOrBlank()) {
                currentUrl = java.net.URL(java.net.URL(currentUrl), loc).toString()
                conn.disconnect()
                if (extractCoordsFromText(currentUrl) != null) break
            } else {
                bodySnippet = try {
                    conn.inputStream.bufferedReader().use { r ->
                        val buf = CharArray(16384)
                        val n = r.read(buf)
                        if (n > 0) String(buf, 0, n) else ""
                    }
                } catch (_: Exception) { "" }
                conn.disconnect()
                break
            }
        }
        return Pair(currentUrl, bodySnippet)
    }

    private fun geocodeByName(query: String): Triple<Double, Double, String>? {
        val urls = listOf(
            "https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=id&q=${java.net.URLEncoder.encode(query, "UTF-8")}",
            "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${java.net.URLEncoder.encode(query, "UTF-8")}"
        )
        for (u in urls) {
            try {
                val conn = (java.net.URL(u).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "AlfatindoInventori/1.0 ($packageName)")
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val arr = JSONArray(text)
                if (arr.length() > 0) {
                    val obj = arr.getJSONObject(0)
                    val lat = obj.getString("lat").toDouble()
                    val lon = obj.getString("lon").toDouble()
                    val name = obj.optString("display_name", query).split(",").take(2).joinToString(",")
                    return Triple(lat, lon, name)
                }
            } catch (_: Exception) {}
        }
        return try {
            @Suppress("DEPRECATION")
            val res = android.location.Geocoder(this, Locale("id", "ID")).getFromLocationName(query, 1)
            if (!res.isNullOrEmpty()) {
                val a = res[0]
                Triple(a.latitude, a.longitude, a.featureName ?: query)
            } else null
        } catch (_: Exception) { null }
    }

    private fun cariAtauParseLokasi(inputRaw: String) {
        Toast.makeText(this, "Mencari lokasi...", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                // 1. Cek koordinat langsung
                extractCoordsFromText(inputRaw)?.let { (lat, lng) ->
                    runOnUiThread { pindahPetaKe(lat, lng, String.format(Locale.US, "%.5f, %.5f", lat, lng)) }
                    return@Thread
                }

                // 2. Cek apakah mengandung URL Google Maps
                val urlMatch = Regex("""https?://\S+""").find(inputRaw)
                if (urlMatch != null) {
                    val rawUrl = urlMatch.value.trimEnd(')', ',', '.')
                    val (finalUrl, body) = resolveRedirectUrl(rawUrl)
                    val coords = extractCoordsFromText(finalUrl) ?: extractCoordsFromText(body)
                    if (coords != null) {
                        runOnUiThread { pindahPetaKe(coords.first, coords.second, "Link Google Maps") }
                        return@Thread
                    }
                    // Fallback: ambil nama tempat dari /place/<NAMA>/ di URL hasil redirect
                    val placeMatch = Regex("""/place/([^/@?]+)""").find(finalUrl)
                    if (placeMatch != null) {
                        val placeName = java.net.URLDecoder.decode(placeMatch.groupValues[1].replace("+", " "), "UTF-8")
                        geocodeByName(placeName)?.let { (lat, lng, label) ->
                            runOnUiThread { pindahPetaKe(lat, lng, label) }
                            return@Thread
                        }
                    }
                    runOnUiThread {
                        Toast.makeText(this, "Koordinat tidak terbaca dari link. Coba salin link lengkap Google Maps.", Toast.LENGTH_LONG).show()
                    }
                    return@Thread
                }

                // 3. Pencarian nama wilayah / alamat
                val found = geocodeByName(inputRaw)
                runOnUiThread {
                    if (found != null) {
                        pindahPetaKe(found.first, found.second, found.third)
                    } else {
                        Toast.makeText(this, "Lokasi \"$inputRaw\" tidak ditemukan.", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Gagal mencari lokasi: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun ambilLokasiGps() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
            return
        }

        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val userPoint = GeoPoint(location.latitude, location.longitude)
                mapInput.controller.animateTo(userPoint)
                marker.position = userPoint
                selectedPoint = userPoint
                Toast.makeText(this@StaffGudangActivity, "Lokasi ditemukan!", Toast.LENGTH_SHORT).show()
            }
            override fun onStatusChanged(p0: String?, p1: Int, p2: Bundle?) {}
            override fun onProviderEnabled(p0: String) {}
            override fun onProviderDisabled(p0: String) {}
        }, null)
    }

    private fun refreshItemList() {
        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task_item, parent, false)
                return object : RecyclerView.ViewHolder(view) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val item = itemsList[position]
                holder.itemView.findViewById<TextView>(R.id.tvItemNama).text = item.barangNama
                holder.itemView.findViewById<TextView>(R.id.tvItemDetail).text =
                    if (item.barangKode.isNotEmpty()) "Kode Unit: ${item.barangKode}" else "1 unit"
                holder.itemView.findViewById<ImageView>(R.id.ivDeleteItem).setOnClickListener {
                    val idx = listBarang.indexOfFirst { it.id == item.barangId }
                    if (idx != -1) {
                        val cur = listBarang[idx]
                        listBarang[idx] = cur.copy(stok = cur.stok + 1)
                    }
                    itemsList.removeAt(holder.adapterPosition)
                    refreshItemList()
                }
            }
            override fun getItemCount(): Int = itemsList.size
        }
        rvItemList.adapter = adapter
    }

    private fun showAddItemDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_tambah_item, null)
        val acBarang   = dialogView.findViewById<AutoCompleteTextView>(R.id.acDialogBarang)

        val idSudahDipilih = itemsList.map { it.barangId }.toSet()
        val unitTersedia   = listBarang.filter { it.id !in idSudahDipilih && it.stok > 0 }

        if (unitTersedia.isEmpty()) {
            Toast.makeText(this, "Semua unit barang sudah ditambahkan ke task!", Toast.LENGTH_SHORT).show()
            return
        }

        fun displayStr(b: ModelSpinnerBarang) = "${b.nama} - ${b.kode}"

        val displayList = unitTersedia.map { displayStr(it) }
        val adpBarang   = android.widget.ArrayAdapter(
            this, android.R.layout.simple_dropdown_item_1line, displayList
        )
        acBarang.setAdapter(adpBarang)
        acBarang.threshold = 1

        acBarang.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) acBarang.showDropDown()
        }

        var selectedUnit: ModelSpinnerBarang? = null
        acBarang.setOnItemClickListener { parent, _, position, _ ->
            val selectedText = parent.getItemAtPosition(position).toString()
            selectedUnit     = unitTersedia.find { displayStr(it) == selectedText }
        }

        AlertDialog.Builder(this)
            .setTitle("Pilih Kode Unit Barang")
            .setView(dialogView)
            .setPositiveButton("Tambah (1 unit)") { _, _ ->
                if (selectedUnit == null) {
                    val typedText = acBarang.text.toString().trim()
                    selectedUnit  = unitTersedia.find {
                        displayStr(it).equals(typedText, ignoreCase = true) ||
                        it.kode.equals(typedText, ignoreCase = true) ||
                        it.nama.equals(typedText, ignoreCase = true)
                    }
                }

                val target = selectedUnit
                if (target == null) {
                    Toast.makeText(this, "Pilih kode unit dari daftar!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (itemsList.any { it.barangId == target.id }) {
                    Toast.makeText(this, "Kode unit ini sudah ditambahkan!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                itemsList.add(TaskItem(
                    barangId   = target.id,
                    barangNama = target.nama,
                    barangKode = target.kode,
                    jumlah     = 1
                ))
                refreshItemList()

                val idx = listBarang.indexOfFirst { it.id == target.id }
                if (idx != -1) {
                    listBarang[idx] = listBarang[idx].copy(stok = 0)
                }

                Toast.makeText(this, "${target.nama} (${target.kode}) ditambahkan", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun muatDataFormDariServer() {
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

                        val jTeknisi = response.getJSONArray("teknisi")
                        val teknisiNames = mutableListOf<String>()
                        val teknisiMap = mutableMapOf<String, Int>()
                        for (i in 0 until jTeknisi.length()) {
                            val t = jTeknisi.getJSONObject(i)
                            val id = t.getInt("teknisi_id")
                            val nama = t.getString("teknisi_nama")
                            teknisiNames.add(nama)
                            teknisiMap[nama] = id
                        }

                        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, teknisiNames)
                        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spTeknisi.adapter = spinnerAdapter
                        spTeknisi.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                                val selected = parent?.getItemAtPosition(position).toString()
                                selectedTeknisiId = teknisiMap[selected] ?: 0
                            }
                            override fun onNothingSelected(parent: AdapterView<*>?) {}
                        }
                    }
                } catch (e: JSONException) {
                    Toast.makeText(this, "Error parsing data: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                Toast.makeText(this, "Gagal memuat data: ${error.message}", Toast.LENGTH_SHORT).show()
            })
        Volley.newRequestQueue(this).add(request)
    }

    private fun kirimTask(judul: String, lokasi: GeoPoint) {
        val currentCenter = mapInput.mapCenter
        val finalLat = currentCenter.latitude
        val finalLng = currentCenter.longitude
        // Mengisi rincian barang sebagai konten QR Code
        val qrCodeData = itemsList.joinToString("\n") { "${it.barangNama} x${it.jumlah}" }

        val params = JSONObject().apply {
            put("judul_task", judul)
            put("teknisi_id", selectedTeknisiId)
            put("latitude", finalLat)
            put("longitude", finalLng)
            put("deadline_tanggal", stringTanggalTerpilih)
            put("deadline_jam", stringJamTerpilih)
            put("qr_code_verified", qrCodeData)

            val itemsArray = JSONArray()
            itemsList.forEach { 
                itemsArray.put(JSONObject().apply {
                    put("barang_id", it.barangId)
                    put("jumlah", it.jumlah)
                })
            }
            put("items", itemsArray)
        }

        val request = JsonObjectRequest(Request.Method.POST, VolleyConfig.URL_SIMPAN_TASK, params,
            { response ->
                if (response.getString("status") == "success") {
                    Toast.makeText(this, "Task Terkirim!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this, response.optString("message", "Gagal mengirim task"), Toast.LENGTH_SHORT).show()
                }
            }, { error -> 
                Toast.makeText(this, "Error koneksi: ${error.message}", Toast.LENGTH_SHORT).show() 
            })
        Volley.newRequestQueue(this).add(request)
    }

    override fun onResume() { super.onResume(); mapInput.onResume() }
    override fun onPause() { super.onPause(); mapInput.onPause() }
}
