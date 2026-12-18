package com.example.tes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.preference.PreferenceManager
import android.provider.MediaStore
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.bumptech.glide.Glide
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanIntentResult
import com.journeyapps.barcodescanner.ScanOptions
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.*

class TeknisiActivity : BaseActivity() {

    private lateinit var session: SessionManager
    private lateinit var mapPreview: MapView

    private var currentTaskId: Int = 0
    private var currentTaskLat: Double = 0.0
    private var currentTaskLng: Double = 0.0
    private var fotoBase64: String = ""
    private var qrResult: String = ""
    private var expectedQrCode: String = "" 

    private val KODE_IZIN_KAMERA = 101
    private val KODE_AMBIL_FOTO = 102

    private val scannerLauncher = registerForActivityResult(ScanContract()) { result: ScanIntentResult ->
        if (result.contents == null) {
            Toast.makeText(this, "Scan dibatalkan", Toast.LENGTH_SHORT).show()
        } else {
            qrResult = result.contents
            Toast.makeText(this, "QR Terbaca: $qrResult", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this))
        Configuration.getInstance().userAgentValue = "AlfatindoInventori/1.0 ($packageName)"
        setContentView(R.layout.activity_teknisi)

        session = SessionManager(this)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Selesaikan Tugas"

        mapPreview = findViewById(R.id.mapPreview)
        val btnFoto = findViewById<Button>(R.id.btnAmbilFoto)
        val btnSelesai = findViewById<Button>(R.id.btnSelesaikanTugas)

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
        mapPreview.setTileSource(arcGisStreet)
        mapPreview.setMultiTouchControls(true)
        mapPreview.controller.setZoom(15.0)

        currentTaskId = intent.getIntExtra("task_id", 0)
        currentTaskLat = intent.getDoubleExtra("task_lat", 0.0)
        currentTaskLng = intent.getDoubleExtra("task_lng", 0.0)
        val taskJudul = intent.getStringExtra("task_judul") ?: ""
        val taskDeadline = intent.getStringExtra("task_deadline") ?: ""
        val taskTeknisi = intent.getStringExtra("task_teknisi") ?: ""
        val itemsList = intent.getStringArrayListExtra("items") ?: ArrayList()
        expectedQrCode = intent.getStringExtra("task_qrcode") ?: ""
        val isReadonly = intent.getBooleanExtra("is_readonly", false)
        val taskFoto = intent.getStringExtra("task_foto") ?: ""

        val cvFotoBukti = findViewById<androidx.cardview.widget.CardView>(R.id.cvFotoBukti)
        val ivPreviewFotoBukti = findViewById<ImageView>(R.id.ivPreviewFotoBukti)

        findViewById<TextView>(R.id.tvJudulTaskDetail).text = taskJudul
        findViewById<TextView>(R.id.tvDeadlineTask).text = "Deadline: $taskDeadline"
        findViewById<TextView>(R.id.tvTeknisiTask).text = "Teknisi: $taskTeknisi"

        val itemsText = if (itemsList.isNotEmpty()) {
            itemsList.joinToString("\n")
        } else {
            "Tidak ada barang"
        }
        findViewById<TextView>(R.id.tvItemsTask).text = itemsText

        if (currentTaskLat != 0.0 && currentTaskLng != 0.0) {
            val point = GeoPoint(currentTaskLat, currentTaskLng)
            mapPreview.controller.setCenter(point)
            mapPreview.controller.setZoom(15.0)
            val marker = Marker(mapPreview)
            marker.position = point
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.title = taskJudul
            mapPreview.overlays.add(marker)
            mapPreview.invalidate()
        }

        val btnNavigasi = findViewById<Button>(R.id.btnNavigasiMaps)
        btnNavigasi.setOnClickListener {
            if (currentTaskLat == 0.0 && currentTaskLng == 0.0) {
                Toast.makeText(this, "Koordinat lokasi tugas belum diatur", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val navUri = android.net.Uri.parse("google.navigation:q=$currentTaskLat,$currentTaskLng")
            val mapIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage("com.google.android.apps.maps")
            }
            try {
                startActivity(mapIntent)
            } catch (_: Exception) {
                val webUri = android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$currentTaskLat,$currentTaskLng")
                startActivity(Intent(Intent.ACTION_VIEW, webUri))
            }
        }

        if (isReadonly) {
            btnFoto.visibility = View.GONE
            btnSelesai.visibility = View.GONE
            supportActionBar?.title = "Detail Tugas"

            if (!taskFoto.isNullOrEmpty() && taskFoto != "null") {
                cvFotoBukti.visibility = View.VISIBLE
                val fotoUrl = VolleyConfig.URL_FOTO_BUKTI + taskFoto
                Glide.with(this)
                    .load(fotoUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivPreviewFotoBukti)
            } else {
                cvFotoBukti.visibility = View.GONE
            }
        }

        btnFoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), KODE_IZIN_KAMERA)
            } else {
                bukaKamera()
            }
        }

        btnSelesai.setOnClickListener {
            if (currentTaskId == 0) {
                Toast.makeText(this, "Error: Task tidak valid", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (fotoBase64.isEmpty()) {
                Toast.makeText(this, "Ambil foto bukti pengerjaan terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            selesaikanTask()
        }
    }

    private fun bukaKamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        try {
            startActivityForResult(intent, KODE_AMBIL_FOTO)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal buka kamera: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun selesaikanTask() {
        val url = VolleyConfig.URL_SELESAIKAN_TASK
        val params = JSONObject().apply {
            put("task_id", currentTaskId)
            put("qr_code_verified", qrResult)
            put("foto_base64", fotoBase64)
        }

        val request = JsonObjectRequest(Request.Method.POST, url, params,
            { response ->
                val status = response.getString("status")
                val message = response.optString("message", "Task selesai")
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                if (status == "success") {
                    finish()
                }
            },
            { error ->
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            })
        Volley.newRequestQueue(this).add(request)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == KODE_AMBIL_FOTO && resultCode == RESULT_OK) {
            val gambar = data?.extras?.get("data") as? Bitmap
            if (gambar != null) {
                fotoBase64 = bitmapToBase64(gambar)
                val cvFotoBukti = findViewById<androidx.cardview.widget.CardView>(R.id.cvFotoBukti)
                val ivPreviewFotoBukti = findViewById<ImageView>(R.id.ivPreviewFotoBukti)
                val tvLabelFotoBukti = findViewById<TextView>(R.id.tvLabelFotoBukti)
                
                tvLabelFotoBukti.text = "Preview Foto Bukti"
                ivPreviewFotoBukti.setImageBitmap(gambar)
                cvFotoBukti.visibility = View.VISIBLE
                
                Toast.makeText(this, "Foto berhasil diambil", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
        val bytes = stream.toByteArray()
        return android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == KODE_IZIN_KAMERA && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            bukaKamera()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}