package com.example.tes

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.widget.Toolbar
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : BaseActivity(), BottomNavigationView.OnNavigationItemSelectedListener {

    override fun applyAutoSystemBarPadding(): Boolean = false

    private lateinit var session: SessionManager

    private lateinit var dashboardFragment: FragmentDashboard
    private lateinit var barangFragment: FragmentBarang
    private lateinit var teknisiFragment: FragmentTeknisi
    private lateinit var taskFragment: FragmentTask
    private lateinit var laporanFragment: FragmentLaporan

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        session = SessionManager(this)

        // Setup Toolbar (tambahkan padding atas sesuai status bar agar tidak ketutup notch/pill)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Manajemen Gudang"
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(toolbar) { v, insets ->
            val top = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, top, v.paddingRight, v.paddingBottom)
            insets
        }

        // Inisialisasi Fragment
        dashboardFragment = FragmentDashboard()
        barangFragment = FragmentBarang()
        teknisiFragment = FragmentTeknisi()
        taskFragment = FragmentTask()
        laporanFragment = FragmentLaporan()

        // Setup Bottom Navigation
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        bottomNav.setOnItemSelectedListener(this)

        // Hanya Owner yang bisa mengakses menu Kelola User / Teknisi
        val isOwner = session.getRole() == "owner"
        bottomNav.menu.findItem(R.id.nav_teknisi)?.isVisible = isOwner

        // Tampilkan fragment default (Dashboard) jika baru dibuka
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.frameLayout, dashboardFragment)
                .commit()
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val fragment = when (item.itemId) {
            R.id.nav_dashboard -> dashboardFragment
            R.id.nav_barang -> barangFragment
            R.id.nav_laporan -> laporanFragment
            R.id.nav_teknisi -> teknisiFragment
            R.id.nav_task -> taskFragment
            else -> dashboardFragment
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.frameLayout, fragment)
            .commit()

        return true
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menuLogout -> {
                session.hapusSesi()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
                true
            }
            R.id.menuRefresh -> {
                refreshCurrentFragment()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun refreshCurrentFragment() {
        val currentFragment = supportFragmentManager.findFragmentById(R.id.frameLayout)
        when (currentFragment) {
            is FragmentDashboard -> currentFragment.refreshData()
            is FragmentBarang -> currentFragment.refreshData()
            is FragmentTeknisi -> currentFragment.refreshData()
            is FragmentTask -> currentFragment.refreshData()
            is FragmentLaporan -> currentFragment.refreshData()
        }
    }
}