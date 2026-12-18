package com.example.tes

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONException
import org.json.JSONObject

class FragmentTeknisi : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TeknisiAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_teknisi, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.rvTeknisi)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = TeknisiAdapter(
            listTeknisi = emptyList(),
            onEdit      = { teknisi -> showEditDialog(teknisi) },
            onDelete    = { teknisi -> confirmDelete(teknisi) }
        )
        recyclerView.adapter = adapter

        view.findViewById<FloatingActionButton>(R.id.fabTambahTeknisi).setOnClickListener {
            startActivity(Intent(requireContext(), TeknisiCrudActivity::class.java))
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

    private fun showEditDialog(teknisi: ModelTeknisi) {
        val ctx = context ?: return
        val dialogView = LayoutInflater.from(ctx).inflate(R.layout.dialog_edit_teknisi, null)
        val etNama = dialogView.findViewById<EditText>(R.id.etEditNama)
        val etUsername = dialogView.findViewById<EditText>(R.id.etEditUsername)
        val etNoTelp = dialogView.findViewById<EditText>(R.id.etEditNoTelp)
        val etPassword = dialogView.findViewById<EditText>(R.id.etEditPassword)

        etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
        etNama.setText(teknisi.nama)
        etUsername.setText(teknisi.username)
        etNoTelp.setText(teknisi.noTelp)

        AlertDialog.Builder(ctx)
            .setTitle("Edit Teknisi")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = etNama.text.toString().trim()
                val user = etUsername.text.toString().trim()
                val telp = etNoTelp.text.toString().trim()
                val pass = etPassword.text.toString().trim()
                if (nama.isNotEmpty() && user.isNotEmpty()) {
                    updateTeknisi(teknisi.id, nama, user, telp, pass)
                } else {
                    Toast.makeText(ctx, "Nama dan Username wajib diisi", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateTeknisi(id: Int, nama: String, user: String, telp: String, pass: String) {
        val ctx = context ?: return
        val params = JSONObject().apply {
            put("teknisi_id", id)
            put("teknisi_nama", nama)
            put("username", user)
            put("teknisi_notelp", telp)
            if (pass.isNotEmpty()) put("password", pass)
        }
        val request = JsonObjectRequest(Request.Method.POST, "${VolleyConfig.URL_CRUD_TEKNISI}?action=update", params,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                val msg = response.optString("message", "Teknisi diperbarui")
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                loadData()
            },
            { if (isAdded) Toast.makeText(ctx, "Gagal update teknisi", Toast.LENGTH_SHORT).show() })
        Volley.newRequestQueue(ctx).add(request)
    }

    private fun confirmDelete(teknisi: ModelTeknisi) {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Hapus Teknisi")
            .setMessage("Hapus akun teknisi ${teknisi.nama} (${teknisi.username})?")
            .setPositiveButton("Hapus") { _, _ ->
                val params = JSONObject().apply { put("teknisi_id", teknisi.id) }
                val request = JsonObjectRequest(Request.Method.POST, "${VolleyConfig.URL_CRUD_TEKNISI}?action=delete", params,
                    { response ->
                        if (!isAdded) return@JsonObjectRequest
                        val msg = response.optString("message", "Teknisi dihapus")
                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                        loadData()
                    },
                    { if (isAdded) Toast.makeText(ctx, "Gagal hapus teknisi", Toast.LENGTH_SHORT).show() })
                Volley.newRequestQueue(ctx).add(request)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun loadData() {
        val ctx = context ?: return
        val request = JsonObjectRequest(Request.Method.GET, VolleyConfig.URL_CRUD_TEKNISI, null,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                try {
                    val dataArray = response.getJSONArray("data")
                    val newList = mutableListOf<ModelTeknisi>()
                    for (i in 0 until dataArray.length()) {
                        val it = dataArray.getJSONObject(i)
                        newList.add(ModelTeknisi(it.getInt("teknisi_id"), it.getString("username"), it.getString("teknisi_nama"), it.optString("teknisi_notelp", "-")))
                    }
                    adapter.updateData(newList)
                } catch (e: JSONException) { e.printStackTrace() }
            }, null)
        Volley.newRequestQueue(ctx).add(request)
    }
}
