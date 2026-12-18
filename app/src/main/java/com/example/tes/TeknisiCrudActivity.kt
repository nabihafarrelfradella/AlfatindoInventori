package com.example.tes

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONException
import org.json.JSONObject

class TeknisiCrudActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teknisi_crud)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Tambah Teknisi"

        val etNama = findViewById<TextInputEditText>(R.id.etNamaTeknisi)
        val etTelp = findViewById<TextInputEditText>(R.id.etNoTelp)
        val etUser = findViewById<TextInputEditText>(R.id.etUsernameTeknisi)
        val etPass = findViewById<TextInputEditText>(R.id.etPasswordTeknisi)
        val btnSimpan = findViewById<Button>(R.id.btnDaftarTeknisi)

        btnSimpan.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val telp = etTelp.text.toString().trim()
            val user = etUser.text.toString().trim()
            val pass = etPass.text.toString().trim()

            if (nama.isEmpty() || telp.isEmpty() || user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Semua form registrasi wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val url = "${VolleyConfig.URL_CRUD_TEKNISI}?action=create"
            val queue = Volley.newRequestQueue(this)

            val params = HashMap<String, String>()
            params["teknisi_nama"] = nama
            params["teknisi_notelp"] = telp
            params["username"] = user
            params["password"] = pass

            val request = object : JsonObjectRequest(
                Method.POST, url, JSONObject(params as Map<*, *>),
                { response ->
                    try {
                        val status = response.getString("status")
                        if (status == "success") {
                            Toast.makeText(this, "Teknisi berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            val message = response.optString("message", "Gagal menyimpan")
                            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: JSONException) {
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                },
                { error ->
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_LONG).show()
                }
            ) {
                override fun getParams(): Map<String, String> = params
            }

            queue.add(request)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}