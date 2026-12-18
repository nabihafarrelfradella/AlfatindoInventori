package com.example.tes

import android.content.ContentValues
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONException
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ModelLaporan(
    val tipe: String,        // "masuk" atau "keluar"
    val barangNama: String,
    val kode: String,
    val jumlah: Int,
    val satuan: String,
    val tujuan: String,
    val teknisi: String,
    val tanggal: String
)

class LaporanAdapter(
    private var items: List<ModelLaporan>
) : RecyclerView.Adapter<LaporanAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvTipe: TextView = v.findViewById(R.id.tvLapTipe)
        val tvTanggal: TextView = v.findViewById(R.id.tvLapTanggal)
        val tvBarang: TextView = v.findViewById(R.id.tvLapBarang)
        val tvTujuan: TextView = v.findViewById(R.id.tvLapTujuan)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_laporan, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val isMasuk = item.tipe == "masuk"

        holder.tvTipe.text = if (isMasuk) "Barang Masuk" else "Barang Keluar"
        holder.tvTipe.setTextColor(
            holder.itemView.context.getColor(if (isMasuk) R.color.success else R.color.warning)
        )
        holder.tvTipe.setCompoundDrawablesWithIntrinsicBounds(
            if (isMasuk) R.drawable.ic_arrow_down_in else R.drawable.ic_arrow_up_out,
            0, 0, 0
        )
        holder.tvTipe.compoundDrawablePadding = 6

        val sign = if (isMasuk) "+" else "-"
        holder.tvBarang.text = "${item.barangNama} ($sign${item.jumlah} ${item.satuan})"
        holder.tvTanggal.text = item.tanggal.take(16)
        holder.tvTujuan.text = if (isMasuk) {
            "Kode: ${item.kode}\nKeterangan: ${item.tujuan}"
        } else {
            "Kode Unit: ${item.kode}\nTeknisi: ${item.teknisi}  •  Tujuan: ${item.tujuan}"
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newList: List<ModelLaporan>) {
        items = newList
        notifyDataSetChanged()
    }
}

class FragmentLaporan : Fragment() {

    private lateinit var rvLaporan: RecyclerView
    private lateinit var tvKosong: TextView
    private lateinit var rgFilter: RadioGroup
    private lateinit var adapter: LaporanAdapter

    private var allItems: List<ModelLaporan> = emptyList()
    private var currentDisplayed: List<ModelLaporan> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_laporan, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rvLaporan = view.findViewById(R.id.rvLaporan)
        tvKosong = view.findViewById(R.id.tvLaporanKosong)
        rgFilter = view.findViewById(R.id.rgFilterLaporan)
        val btnCetak = view.findViewById<Button>(R.id.btnCetakPdf)

        rvLaporan.layoutManager = LinearLayoutManager(requireContext())
        adapter = LaporanAdapter(emptyList())
        rvLaporan.adapter = adapter

        rgFilter.setOnCheckedChangeListener { _, checkedId ->
            applyFilter(checkedId)
        }

        btnCetak.setOnClickListener {
            cetakPdf()
        }

        loadData()
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    fun refreshData() {
        loadData()
    }

    private fun applyFilter(checkedId: Int) {
        currentDisplayed = when (checkedId) {
            R.id.rbLapMasuk -> allItems.filter { it.tipe == "masuk" }
            R.id.rbLapKeluar -> allItems.filter { it.tipe == "keluar" }
            else -> allItems
        }
        adapter.updateData(currentDisplayed)
        tvKosong.visibility = if (currentDisplayed.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun loadData() {
        val ctx = context ?: return
        val request = JsonObjectRequest(Request.Method.GET, VolleyConfig.URL_LAPORAN, null,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                try {
                    if (response.optString("status") == "success") {
                        val arr = response.getJSONArray("data")
                        val list = mutableListOf<ModelLaporan>()
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            list.add(ModelLaporan(
                                tipe = o.optString("tipe", "masuk"),
                                barangNama = o.optString("barang_nama", "-"),
                                kode = o.optString("kode", "-"),
                                jumlah = o.optInt("jumlah", 0),
                                satuan = o.optString("satuan", "Unit"),
                                tujuan = o.optString("tujuan", "-"),
                                teknisi = o.optString("teknisi", "-"),
                                tanggal = o.optString("tanggal", "-")
                            ))
                        }
                        allItems = list
                        applyFilter(rgFilter.checkedRadioButtonId)
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                }
            },
            { error ->
                if (isAdded) Toast.makeText(ctx, "Gagal memuat laporan: ${error.message}", Toast.LENGTH_SHORT).show()
            })
        request.setShouldCache(false)
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        if (text.isEmpty()) return listOf("-")
        val words = text.split(" ")
        var line = ""
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) <= maxWidth) {
                line = test
            } else {
                if (line.isNotEmpty()) result.add(line)
                line = word
            }
        }
        if (line.isNotEmpty()) result.add(line)
        return result
    }

    private fun cetakPdf() {
        val ctx = context ?: return
        if (currentDisplayed.isEmpty()) {
            Toast.makeText(ctx, "Tidak ada data untuk dicetak", Toast.LENGTH_SHORT).show()
            return
        }

        // A4 Landscape agar semua kolom lega dan teks Tujuan tidak terpotong
        val doc = PdfDocument()
        val pageWidth = 842
        val pageHeight = 595
        val margin = 32f
        val tableWidth = pageWidth - margin * 2 // 778f

        val colWidths = floatArrayOf(30f, 86f, 52f, 118f, 118f, 60f, 102f, 212f)
        val colTitles = arrayOf("NO", "TANGGAL", "TIPE", "KODE UNIT", "NAMA BARANG", "JML", "TEKNISI", "TUJUAN / KETERANGAN")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 16f; isFakeBoldText = true; color = Color.BLACK; textAlign = Paint.Align.CENTER }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = Color.DKGRAY; textAlign = Paint.Align.CENTER }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; color = Color.DKGRAY; textAlign = Paint.Align.RIGHT }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; isFakeBoldText = true; color = Color.WHITE; textAlign = Paint.Align.CENTER }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; color = Color.BLACK }
        val navyPaint = Paint().apply { color = Color.parseColor("#26347A") }
        val borderPaint = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val dividerPaint = Paint().apply { color = Color.parseColor("#26347A"); strokeWidth = 1.5f }

        val logoBmp = try {
            android.graphics.BitmapFactory.decodeResource(resources, R.drawable.logo_mitra)
        } catch (_: Exception) { null }

        val filterLabel = when (rgFilter.checkedRadioButtonId) {
            R.id.rbLapMasuk -> "Laporan Barang Masuk"
            R.id.rbLapKeluar -> "Laporan Barang Keluar"
            else -> "Laporan Barang Masuk & Keluar"
        }
        val tglCetak = SimpleDateFormat("dd MMMM yyyy HH:mm", Locale("id", "ID")).format(Date())

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 26f

        fun drawHeader(isFirstPage: Boolean) {
            if (isFirstPage) {
                if (logoBmp != null) {
                    val logoH = 42f
                    val logoW = logoH * (logoBmp.width.toFloat() / logoBmp.height.coerceAtLeast(1))
                    val dest = android.graphics.RectF((pageWidth - logoW) / 2f, y, (pageWidth + logoW) / 2f, y + logoH)
                    canvas.drawBitmap(logoBmp, null, dest, null)
                    y += logoH + 16f
                } else {
                    y += 12f
                }
                canvas.drawText(filterLabel, pageWidth / 2f, y, titlePaint)
                y += 16f
                canvas.drawText("PT. ALFATIH INDO TEKNOLOGI", pageWidth / 2f, y, subPaint)
                y += 14f
                canvas.drawText("Dicetak: $tglCetak", pageWidth - margin, y, rightPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 12f
            }

            // Header tabel navy
            val headerH = 26f
            var x = margin
            for (i in colTitles.indices) {
                canvas.drawRect(x, y, x + colWidths[i], y + headerH, navyPaint)
                canvas.drawRect(x, y, x + colWidths[i], y + headerH, borderPaint)
                canvas.drawText(colTitles[i], x + colWidths[i] / 2f, y + 16.5f, headPaint)
                x += colWidths[i]
            }
            y += headerH
        }

        drawHeader(true)

        val lineHeight = 13f
        val padX = 5f
        val padY = 6f

        currentDisplayed.forEachIndexed { idx, item ->
            val tipeTxt = if (item.tipe == "masuk") "Masuk" else "Keluar"
            val values = arrayOf(
                "${idx + 1}",
                item.tanggal.take(16),
                tipeTxt,
                item.kode.replace(", ", "\n"),
                item.barangNama,
                "${item.jumlah} ${item.satuan}",
                item.teknisi,
                item.tujuan
            )

            // Hitung word-wrap tiap sel (mendukung baris baru \n) agar tidak ada teks terpotong
            val wrappedCols = values.mapIndexed { c, v ->
                v.split("\n").flatMap { part -> wrapText(part, cellPaint, colWidths[c] - padX * 2) }
            }
            val maxLines = wrappedCols.maxOf { it.size }.coerceAtLeast(1)
            val rowH = maxLines * lineHeight + padY * 2

            if (y + rowH > pageHeight - 30) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 30f
                drawHeader(false)
            }

            var x = margin
            for (c in values.indices) {
                canvas.drawRect(x, y, x + colWidths[c], y + rowH, borderPaint)
                var textY = y + padY + 10f
                for (ln in wrappedCols[c]) {
                    canvas.drawText(ln, x + padX, textY, cellPaint)
                    textY += lineHeight
                }
                x += colWidths[c]
            }
            y += rowH
        }

        doc.finishPage(page)

        val fileName = "Laporan_Alfatindo_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.pdf"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    ctx.contentResolver.openOutputStream(uri)?.use { out -> doc.writeTo(out) }
                    Toast.makeText(ctx, "PDF tersimpan di Downloads: $fileName", Toast.LENGTH_LONG).show()
                }
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> doc.writeTo(out) }
                Toast.makeText(ctx, "PDF tersimpan di Downloads: $fileName", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Gagal menyimpan PDF: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            doc.close()
        }
    }
}
