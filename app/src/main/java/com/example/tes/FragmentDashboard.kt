package com.example.tes

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONException

class FragmentDashboard : Fragment() {

    private lateinit var session: SessionManager
    private lateinit var tvNamaUser: TextView
    private lateinit var tvRoleUser: TextView
    private lateinit var tvTotalBarang: TextView
    private lateinit var tvTotalTeknisi: TextView
    private lateinit var tvTaskPending: TextView
    private lateinit var tvTaskSuccess: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        session = SessionManager(requireContext())

        tvNamaUser = view.findViewById(R.id.tvNamaUser)
        tvRoleUser = view.findViewById(R.id.tvRoleUser)
        tvTotalBarang = view.findViewById(R.id.tvTotalBarang)
        tvTotalTeknisi = view.findViewById(R.id.tvTotalTeknisi)
        tvTaskPending = view.findViewById(R.id.tvTaskPending)
        tvTaskSuccess = view.findViewById(R.id.tvTaskSuccess)

        // Set user info
        tvNamaUser.text = session.getNama()
        tvRoleUser.text = when (session.getRole()) {
            "owner" -> "Owner"
            "admin", "staff" -> "Admin / Staff Gudang"
            else -> "Teknisi Lapangan"
        }

        loadDashboardData()
    }

    override fun onResume() {
        super.onResume()
        loadDashboardData() // Refresh data saat kembali ke fragment
    }

    fun refreshData() {
        loadDashboardData()
    }

    private fun loadDashboardData() {
        val url = VolleyConfig.BASE_URL + "get_dashboard_data.php"
        val queue = Volley.newRequestQueue(requireContext())

        val request = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                if (!isAdded) return@JsonObjectRequest
                try {
                    val success = response.getBoolean("success")
                    if (success) {
                        tvTotalBarang.text = response.getInt("total_barang").toString()
                        tvTotalTeknisi.text = response.getInt("total_teknisi").toString()
                        tvTaskPending.text = response.getInt("task_pending").toString()
                        tvTaskSuccess.text = response.getInt("task_success").toString()
                    } else {
                        if (isAdded) {
                            Toast.makeText(requireContext(), "Gagal load data dashboard", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                    if (isAdded) {
                        Toast.makeText(requireContext(), "Error parsing data", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            { error ->
                if (!isAdded) return@JsonObjectRequest
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            })

        request.setShouldCache(false)
        queue.add(request)
    }
}