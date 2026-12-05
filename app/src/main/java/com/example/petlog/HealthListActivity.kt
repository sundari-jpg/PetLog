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

class HealthListActivity : AppCompatActivity() {

    private lateinit var dbHelper: PetDatabaseHelper
    private lateinit var adapter: HealthAdapter

    private lateinit var rvHealth: RecyclerView
    private lateinit var tvEmptyHealth: TextView
    private lateinit var fabAddHealth: FloatingActionButton

    private val healthRecords = ArrayList<HealthRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_list)

        dbHelper = PetDatabaseHelper(this)

        rvHealth = findViewById(R.id.rvHealth)
        tvEmptyHealth = findViewById(R.id.tvEmptyHealth)
        fabAddHealth = findViewById(R.id.fabAddHealth)

        adapter = HealthAdapter(
            healthRecords,
            onItemClick = { record ->
                val intent = Intent(
                    this,
                    HealthFormActivity::class.java
                )
                intent.putExtra("health_id", record.id)
                startActivity(intent)
            },
            onItemLongClick = { record ->
                showDeleteDialog(record)
            }
        )

        rvHealth.layoutManager = LinearLayoutManager(this)
        rvHealth.adapter = adapter

        fabAddHealth.setOnClickListener {
            val pets = dbHelper.getAllPets()

            if (pets.isEmpty()) {
                Toast.makeText(
                    this,
                    getString(R.string.health_list_no_pets),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                startActivity(
                    Intent(this, HealthFormActivity::class.java)
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadHealthRecords()
    }

    private fun loadHealthRecords() {
        val records = dbHelper.getAllHealthRecords()

        adapter.updateRecords(records)

        if (records.isEmpty()) {
            rvHealth.visibility = View.GONE
            tvEmptyHealth.visibility = View.VISIBLE
        } else {
            rvHealth.visibility = View.VISIBLE
            tvEmptyHealth.visibility = View.GONE
        }
    }

    private fun showDeleteDialog(record: HealthRecord) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.health_delete_title))
            .setMessage(
                getString(
                    R.string.health_delete_confirmation,
                    record.recordType,
                    record.petName
                )
            )
            .setPositiveButton(
                getString(R.string.health_delete_positive)
            ) { _, _ ->

                val result = dbHelper.deleteHealthRecord(record.id)

                if (result > 0) {
                    Toast.makeText(
                        this,
                        getString(R.string.health_delete_success),
                        Toast.LENGTH_SHORT
                    ).show()

                    loadHealthRecords()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.health_delete_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(
                getString(R.string.health_delete_negative),
                null
            )
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}
