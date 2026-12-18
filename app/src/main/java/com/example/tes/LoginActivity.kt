package com.example.tes

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

class LoginActivity : BaseActivity() {

    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)

        if (session.isLogin()) {
            pindahHalamanUtama()
            return
        }

        setContentView(R.layout.activity_login)

        val etUser = findViewById<EditText>(R.id.etUsername)
        val etPass = findViewById<EditText>(R.id.etPassword)
        etPass.transformationMethod = android.text.method.PasswordTransformationMethod.getInstance()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            try {
                etPass.contentSensitivity = android.view.View.CONTENT_SENSITIVITY_NOT_SENSITIVE
                window.decorView.contentSensitivity = android.view.View.CONTENT_SENSITIVITY_NOT_SENSITIVE
            } catch (_: Throwable) {
                // Abaikan jika perangkat tidak mendukung API sensitivitas konten
            }
        }
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val username = etUser.text.toString().trim()
            val password = etPass.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Username dan Password tidak boleh kosong!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            btnLogin.text = "Memverifikasi..."

            val queue = Volley.newRequestQueue(this)

            val request = object : StringRequest(Request.Method.POST, VolleyConfig.URL_LOGIN,
                { response ->
                    btnLogin.isEnabled = true
                    btnLogin.text = "MASUK"
                    try {
                        val jsonObject = JSONObject(response)
                        if (jsonObject.getString("status") == "success") {
                            val userId = jsonObject.getInt("user_id")
                            val namaUser = jsonObject.getString("nama")
                            val roleUser = jsonObject.getString("role")

                            session.buatSesiLogin(userId, namaUser, roleUser)

                            Toast.makeText(this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show()
                            pindahHalamanUtama()
                        } else {
                            Toast.makeText(this, jsonObject.getString("message"), Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this, "Format respon server tidak valid!", Toast.LENGTH_SHORT).show()
                    }
                },
                { error ->
                    btnLogin.isEnabled = true
                    btnLogin.text = "MASUK"
                    Toast.makeText(this, "Gagal terhubung ke server: ${error.message}", Toast.LENGTH_LONG).show()
                }
            ) {
                override fun getBodyContentType(): String = "application/json; charset=utf-8"

                override fun getBody(): ByteArray {
                    val params = JSONObject()
                    params.put("username", username)
                    params.put("password", password)
                    return params.toString().toByteArray(Charsets.UTF_8)
                }
            }
            queue.add(request)
        }
    }

    private fun pindahHalamanUtama() {
        val role = session.getRole()
        when (role) {
            "owner", "admin", "staff" -> {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            "teknisi" -> {
                startActivity(Intent(this, TeknisiDashboardActivity::class.java))
                finish()
            }
            else -> {
                session.hapusSesi()
                Toast.makeText(this, "Role tidak dikenal", Toast.LENGTH_SHORT).show()
            }
        }
    }
}