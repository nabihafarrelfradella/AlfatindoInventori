package com.example.tes

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONException

class FragmentHistory : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: HistoryAdapter
    private var listBarang = ArrayList<ModelSpinnerBarang>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_history, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.rvHistory)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = HistoryAdapter(emptyList())
        recyclerView.adapter = adapter

        // Muat data master barang untuk sinkronisasi nama
        loadSpinnerData()
    }

    override fun onResume() {
        super.onResume()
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
                        loadHistory()
                    }
                } catch (e: JSONException) { 
                    Log.e("FragmentHistory", "Error parsing spinner data", e)
                    loadHistory() 
                }
            }, { 
                loadHistory() 
            })
        Volley.newRequestQueue(requireContext()).add(request)
    }

    private fun loadHistory() {
        val session = SessionManager(requireContext())
        val userId = session.getUserId()
        val role = session.getRole()
        
        val url = "${VolleyConfig.URL_HISTORY}?user_id=$userId&role=$role"

        val request = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                try {
                    if (response.getString("status") == "success") {
                        val dataArray = response.getJSONArray("data")
                        val newList = mutableListOf<ModelHistory>()
                        for (i in 0 until dataArray.length()) {
                            val item = dataArray.getJSONObject(i)
                            
                            val kode = item.optString("barang_kode", "").let { if (it == "null") "" else it }
                            var nama = item.optString("barang_nama", "").let { if (it == "null") "" else it }
                            val tipe = item.optString("tipe", "").let { if (it == "null") "" else it }
                            val user = item.optString("nama_user", "").let { if (it == "null") "" else it }
                            val tgl = item.optString("tanggal", "").let { if (it == "null") "" else it }
                            val ket = item.optString("keterangan", "").let { if (it == "null") "" else it }
                            val bId = item.optInt("barang_id", 0)

                            // Cocokkan nama dari data master (Hanya tampilkan Nama, tanpa Stok)
                            val match = listBarang.find { it.id == bId || (it.kode.isNotEmpty() && it.kode == kode) }
                            if (match != null) {
                                nama = match.nama
                            } else if (nama.isBlank() || nama.lowercase() == "barang") {
                                nama = if (kode.isNotBlank()) "Barang ($kode)" else "Barang"
                            }

                            newList.add(ModelHistory(
                                item.optInt("id", 0),
                                kode,
                                nama,
                                item.optInt("jumlah", 0),
                                tipe,
                                user,
                                tgl,
                                ket
                            ))
                        }
                        adapter.updateData(newList)
                    }
                } catch (e: JSONException) {
                    Log.e("FragmentHistory", "Error parsing history", e)
                }
            },
            { _ ->
                if (isAdded) Toast.makeText(requireContext(), "Gagal memuat histori", Toast.LENGTH_SHORT).show()
            })
        Volley.newRequestQueue(requireContext()).add(request)
    }

    fun refreshData() {
        loadSpinnerData()
    }
}
