package com.example.petlog

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class ScheduleListActivity : AppCompatActivity() {

    private lateinit var dbHelper: PetDatabaseHelper
    private lateinit var rvSchedules: RecyclerView
    private lateinit var tvEmptySchedules: TextView
    private lateinit var scheduleAdapter: ScheduleAdapter

    private val schedules = arrayListOf<CareSchedule>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule_list)

        dbHelper = PetDatabaseHelper(this)

        rvSchedules = findViewById(R.id.rvSchedules)
        tvEmptySchedules = findViewById(R.id.tvEmptySchedules)

        scheduleAdapter = ScheduleAdapter(
            schedules,
            onItemClick = { schedule ->
                val intent = Intent(
                    this,
                    ScheduleFormActivity::class.java
                )
                intent.putExtra("SCHEDULE_ID", schedule.id)
                startActivity(intent)
            },
            onItemLongClick = { schedule ->
                showDeleteConfirmation(schedule)
            }
        )

        rvSchedules.layoutManager = LinearLayoutManager(this)
        rvSchedules.adapter = scheduleAdapter

        val fabAddSchedule = findViewById<FloatingActionButton>(
            R.id.fabAddSchedule
        )

        fabAddSchedule.setOnClickListener {
            startActivity(
                Intent(this, ScheduleFormActivity::class.java)
            )
        }

        loadSchedules()
    }

    override fun onResume() {
        super.onResume()

        if (::dbHelper.isInitialized && ::scheduleAdapter.isInitialized) {
            loadSchedules()
        }
    }

    private fun loadSchedules() {
        val data = dbHelper.getAllCareSchedules()

        schedules.clear()
        schedules.addAll(data)

        scheduleAdapter.updateSchedules(schedules)

        if (schedules.isEmpty()) {
            tvEmptySchedules.visibility = View.VISIBLE
            rvSchedules.visibility = View.GONE
        } else {
            tvEmptySchedules.visibility = View.GONE
            rvSchedules.visibility = View.VISIBLE
        }
    }

    private fun showDeleteConfirmation(schedule: CareSchedule) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.schedule_delete_title))
            .setMessage(
                getString(
                    R.string.schedule_delete_confirmation,
                    schedule.title,
                    schedule.petName
                )
            )
            .setPositiveButton(
                getString(R.string.schedule_delete_positive)
            ) { _, _ ->

                val result = dbHelper.deleteCareSchedule(schedule.id)

                if (result > 0) {
                    ReminderScheduler.cancelReminder(
                        this,
                        schedule.id
                    )

                    Toast.makeText(
                        this,
                        getString(R.string.schedule_delete_success),
                        Toast.LENGTH_SHORT
                    ).show()

                    loadSchedules()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.schedule_delete_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(
                getString(R.string.schedule_delete_negative),
                null
            )
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
    }
}
