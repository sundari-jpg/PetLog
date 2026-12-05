package com.example.petlog

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: PetDatabaseHelper

    private lateinit var tvGreeting: TextView
    private lateinit var tvTotalPets: TextView
    private lateinit var tvTotalSchedules: TextView

    private lateinit var layoutNoSchedule: View
    private lateinit var layoutNextSchedule: View

    private lateinit var tvNextScheduleTitle: TextView
    private lateinit var tvNextSchedulePet: TextView
    private lateinit var tvNextScheduleDateTime: TextView

    private lateinit var bottomNavigation: BottomNavigationView

    // Meminta izin notifikasi Android 13 ke atas
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                Toast.makeText(
                    this,
                    "Izin notifikasi berhasil diberikan",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Notifikasi tidak diizinkan. Fitur lainnya tetap dapat digunakan.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = PetDatabaseHelper(this)

        // Membuat notification channel
        NotificationHelper.createNotificationChannel(this)

        // Meminta izin notifikasi
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        // Menghubungkan komponen Dashboard
        tvGreeting = findViewById(R.id.tvDashboardGreeting)
        tvTotalPets = findViewById(R.id.tvTotalPets)
        tvTotalSchedules = findViewById(R.id.tvTotalSchedules)

        layoutNoSchedule = findViewById(R.id.layoutNoSchedule)
        layoutNextSchedule = findViewById(R.id.layoutNextSchedule)

        tvNextScheduleTitle = findViewById(R.id.tvNextScheduleTitle)
        tvNextSchedulePet = findViewById(R.id.tvNextSchedulePet)
        tvNextScheduleDateTime = findViewById(
            R.id.tvNextScheduleDateTime
        )

        bottomNavigation = findViewById(R.id.bottomNavigation)

        // Mengatur sapaan pengguna
        updateGreeting()

        // Menghubungkan tombol jadwal terdekat
        findViewById<View>(R.id.cardNextSchedule).setOnClickListener {
            openSchedulePage()
        }

        findViewById<TextView>(R.id.btnViewAllSchedules)
            .setOnClickListener {
                openSchedulePage()
            }

        // Navigasi bawah
        setupBottomNavigation()

        // Memperbarui ringkasan Dashboard
        refreshDashboard()
    }

    // ==========================================
    // SAPAAN PENGGUNA
    // ==========================================

    private fun updateGreeting() {

        val user = FirebaseAuth.getInstance().currentUser

        val name = user?.displayName?.takeIf {
            it.isNotBlank()
        }

        tvGreeting.text = if (name != null) {
            "Halo, $name! 🐾"
        } else {
            "Halo, Pet Lover! 🐾"
        }
    }

    // ==========================================
    // BOTTOM NAVIGATION
    // ==========================================

    private fun setupBottomNavigation() {

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_bottom_home -> {
                    refreshDashboard()
                    true
                }

                R.id.nav_bottom_pets -> {
                    startActivity(
                        Intent(this, PetListActivity::class.java)
                    )
                    true
                }

                R.id.nav_bottom_health -> {
                    startActivity(
                        Intent(this, HealthListActivity::class.java)
                    )
                    true
                }

                R.id.nav_bottom_schedule -> {
                    startActivity(
                        Intent(this, ScheduleListActivity::class.java)
                    )
                    true
                }

                R.id.nav_bottom_profile -> {
                    startActivity(
                        Intent(this, ProfileActivity::class.java)
                    )
                    true
                }

                else -> false
            }
        }

        bottomNavigation.selectedItemId = R.id.nav_bottom_home
    }

    private fun openSchedulePage() {
        startActivity(
            Intent(this, ScheduleListActivity::class.java)
        )
    }

    // ==========================================
    // UPDATE DASHBOARD
    // ==========================================

    private fun refreshDashboard() {

        val pets = dbHelper.getAllPets()
        val schedules = dbHelper.getAllCareSchedules()

        // Jumlah seluruh hewan milik pengguna
        tvTotalPets.text = pets.size.toString()

        // Mengambil jadwal yang belum lewat
        val currentTime = Date()

        val upcomingSchedules = schedules.mapNotNull { schedule ->

            val scheduleDate = parseScheduleDateTime(schedule)

            if (
                scheduleDate != null &&
                !scheduleDate.before(currentTime)
            ) {
                Pair(schedule, scheduleDate)
            } else {
                null
            }

        }.sortedBy { it.second }

        // Jumlah jadwal yang masih akan datang
        tvTotalSchedules.text = upcomingSchedules.size.toString()

        // Menampilkan jadwal paling dekat
        if (upcomingSchedules.isEmpty()) {

            layoutNoSchedule.visibility = View.VISIBLE
            layoutNextSchedule.visibility = View.GONE

        } else {

            layoutNoSchedule.visibility = View.GONE
            layoutNextSchedule.visibility = View.VISIBLE

            val nearestSchedule = upcomingSchedules.first().first
            val nearestDate = upcomingSchedules.first().second

            val displayDate = SimpleDateFormat(
                "dd MMMM yyyy",
                Locale("id", "ID")
            ).format(nearestDate)

            tvNextScheduleTitle.text = nearestSchedule.title

            tvNextSchedulePet.text =
                "Untuk: ${nearestSchedule.petName}"

            tvNextScheduleDateTime.text =
                "$displayDate • ${nearestSchedule.scheduleTime}"
        }
    }

    // ==========================================
    // KONVERSI TANGGAL JADWAL
    // ==========================================

    private fun parseScheduleDateTime(
        schedule: CareSchedule
    ): Date? {

        return try {

            val formatter = SimpleDateFormat(
                "yyyy-MM-dd HH:mm",
                Locale.US
            )

            formatter.isLenient = false

            formatter.parse(
                "${schedule.scheduleDate} ${schedule.scheduleTime}"
            )

        } catch (e: Exception) {

            null
        }
    }

    // ==========================================
    // REFRESH KETIKA KEMBALI KE DASHBOARD
    // ==========================================

    override fun onResume() {
        super.onResume()

        if (::dbHelper.isInitialized && ::tvTotalPets.isInitialized) {
            refreshDashboard()
        }

        if (::bottomNavigation.isInitialized) {
            bottomNavigation.selectedItemId =
                R.id.nav_bottom_home
        }
    }

    override fun onDestroy() {
        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }

        super.onDestroy()
    }
}
